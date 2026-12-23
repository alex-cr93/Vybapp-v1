package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class NetworkTransport {
    NONE,
    WIFI,
    CELLULAR,
    OTHER
}

data class NetworkStatusSnapshot(
    val isOnline: Boolean,
    val transport: NetworkTransport = if (isOnline) NetworkTransport.OTHER else NetworkTransport.NONE,
    val networkHandle: Long = 0L
)

class ConnectivityObserver(context: Context) {
    private val connectivityManager: ConnectivityManager? = runCatching {
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    fun observeIsOnline(): Flow<Boolean> =
        observeNetworkStatus()
            .map { it.isOnline }
            .distinctUntilChanged()

    fun observeNetworkStatus(): Flow<NetworkStatusSnapshot> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(NetworkStatusSnapshot(isOnline = true, transport = NetworkTransport.OTHER))
            awaitClose { }
            return@callbackFlow
        }

        fun safeNetworkHandle(network: Network?): Long =
            runCatching { network?.networkHandle ?: 0L }.getOrDefault(0L)

        fun snapshotForNetwork(network: Network, caps: NetworkCapabilities): NetworkStatusSnapshot? {
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return null
            val transport = resolveTransport(
                hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                hasEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
                hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
                hasInternet = true
            )
            return NetworkStatusSnapshot(
                isOnline = true,
                transport = transport,
                networkHandle = safeNetworkHandle(network)
            )
        }

        fun evaluateActiveNetwork(): NetworkStatusSnapshot = runCatching {
            val active = cm.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            if (active != null && activeCaps != null) {
                snapshotForNetwork(active, activeCaps)?.let { return@runCatching it }
            }

            // During brief Wi-Fi <-> Cellular handoffs, activeNetwork can momentarily be null
            // while the replacement network (e.g. LTE) is already active in allNetworks.
            @Suppress("DEPRECATION")
            val candidates = runCatching { cm.allNetworks.toList() }.getOrDefault(emptyList())
            val bestCandidate = candidates
                .mapNotNull { net ->
                    val caps = cm.getNetworkCapabilities(net) ?: return@mapNotNull null
                    val snap = snapshotForNetwork(net, caps) ?: return@mapNotNull null
                    val validatedScore = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) 2 else 1
                    snap to validatedScore
                }
                .maxByOrNull { it.second }
                ?.first

            bestCandidate ?: NetworkStatusSnapshot(isOnline = false, transport = NetworkTransport.NONE, networkHandle = 0L)
        }.getOrDefault(NetworkStatusSnapshot(isOnline = true, transport = NetworkTransport.OTHER))

        var offlineDebounceJob: Job? = null

        fun emitSnapshot(snapshot: NetworkStatusSnapshot) {
            if (snapshot.isOnline) {
                offlineDebounceJob?.cancel()
                offlineDebounceJob = null
                trySend(snapshot)
            } else {
                if (offlineDebounceJob?.isActive == true) return
                offlineDebounceJob = launch {
                    delay(OFFLINE_HANDOFF_DEBOUNCE_MS)
                    val rechecked = evaluateActiveNetwork()
                    trySend(rechecked)
                }
            }
        }

        val initial = evaluateActiveNetwork()
        trySend(initial)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull()
                val snap = if (caps != null) {
                    snapshotForNetwork(network, caps) ?: evaluateActiveNetwork()
                } else {
                    NetworkStatusSnapshot(
                        isOnline = true,
                        transport = NetworkTransport.OTHER,
                        networkHandle = safeNetworkHandle(network)
                    )
                }
                emitSnapshot(snap)
            }

            override fun onLost(network: Network) {
                emitSnapshot(evaluateActiveNetwork())
            }

            override fun onUnavailable() {
                emitSnapshot(evaluateActiveNetwork())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val snap = snapshotForNetwork(network, networkCapabilities) ?: evaluateActiveNetwork()
                emitSnapshot(snap)
            }
        }

        // DefaultNetworkCallback tracks ONLY the active system default route (Wi-Fi / LTE / 5G)
        // and avoids false "offline" signals from secondary/carrier-internal networks (IMS/VoLTE).
        val registeredDefault = runCatching {
            cm.registerDefaultNetworkCallback(callback)
        }.isSuccess

        if (!registeredDefault) {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            runCatching {
                cm.registerNetworkCallback(request, callback)
            }.onFailure {
                trySend(evaluateActiveNetwork())
            }
        }

        awaitClose {
            offlineDebounceJob?.cancel()
            runCatching {
                cm.unregisterNetworkCallback(callback)
            }
        }
    }.distinctUntilChanged()

    companion object {
        const val OFFLINE_HANDOFF_DEBOUNCE_MS = 1_500L

        fun resolveTransport(
            hasWifi: Boolean,
            hasCellular: Boolean,
            hasEthernet: Boolean,
            hasVpn: Boolean,
            hasInternet: Boolean
        ): NetworkTransport = when {
            !hasInternet -> NetworkTransport.NONE
            hasWifi -> NetworkTransport.WIFI
            hasCellular -> NetworkTransport.CELLULAR
            hasEthernet || hasVpn -> NetworkTransport.OTHER
            else -> NetworkTransport.OTHER
        }

        fun didActiveNetworkSwitch(
            previous: NetworkStatusSnapshot?,
            current: NetworkStatusSnapshot
        ): Boolean {
            if (!current.isOnline || previous == null) return false
            if (!previous.isOnline) return true
            if (previous.transport != current.transport) return true
            return previous.networkHandle != 0L &&
                current.networkHandle != 0L &&
                previous.networkHandle != current.networkHandle
        }
    }
}
