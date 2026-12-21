package com.example.core

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "CloudflareTurnClient"
private const val REQUEST_TTL_SECONDS = 86_400L // 24 hours
private const val CACHE_VALIDITY_MS = 12L * 60L * 60L * 1000L // Refresh after 12h so credentials never expire mid-call
private const val CONNECT_TIMEOUT_MS = 3_000
private const val READ_TIMEOUT_MS = 3_000

/**
 * Fetches short-lived ICE/TURN relay credentials from Cloudflare Realtime TURN
 * (or an optional Cloudflare Worker proxy URL) and caches them in memory so calls
 * start instantly across Wi-Fi and 4G/5G mobile data networks.
 */
object CloudflareTurnClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheLock = Any()
    private var cachedServers: List<IceServerDescriptor> = emptyList()
    private var cacheExpiresAtMs: Long = 0L

    fun isDynamicTurnConfigured(
        proxyUrl: String = BuildConfig.TURN_CREDENTIALS_URL,
        keyId: String = BuildConfig.CLOUDFLARE_TURN_KEY_ID,
        apiToken: String = BuildConfig.CLOUDFLARE_TURN_API_TOKEN
    ): Boolean {
        val hasProxy = proxyUrl.trim().startsWith("https://", ignoreCase = true)
        val hasDirect = keyId.trim().isNotEmpty() && apiToken.trim().isNotEmpty()
        return hasProxy || hasDirect
    }

    fun getCachedIceServers(nowMs: Long = System.currentTimeMillis()): List<IceServerDescriptor> {
        synchronized(cacheLock) {
            return if (cachedServers.isNotEmpty() && nowMs < cacheExpiresAtMs) {
                cachedServers
            } else {
                emptyList()
            }
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            cachedServers = emptyList()
            cacheExpiresAtMs = 0L
        }
    }

    suspend fun fetchDynamicIceServers(
        customIdentifier: String? = null,
        forceRefresh: Boolean = false
    ): List<IceServerDescriptor> {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = getCachedIceServers(now)
            if (cached.isNotEmpty()) return cached
        }

        val proxyUrl = BuildConfig.TURN_CREDENTIALS_URL.trim()
        val keyId = BuildConfig.CLOUDFLARE_TURN_KEY_ID.trim()
        val apiToken = BuildConfig.CLOUDFLARE_TURN_API_TOKEN.trim()

        if (!isDynamicTurnConfigured(proxyUrl, keyId, apiToken)) {
            return emptyList()
        }

        return withContext(Dispatchers.IO) {
            val fetched = when {
                proxyUrl.startsWith("https://", ignoreCase = true) -> {
                    requestIceServersJson(
                        endpointUrl = proxyUrl,
                        bearerToken = null,
                        customIdentifier = customIdentifier
                    )
                }
                keyId.isNotEmpty() && apiToken.isNotEmpty() -> {
                    val safeKeyId = keyId.replace(Regex("[^a-zA-Z0-9_-]"), "")
                    if (safeKeyId.isEmpty()) {
                        emptyList()
                    } else {
                        val endpoint =
                            "https://rtc.live.cloudflare.com/v1/turn/keys/$safeKeyId/credentials/generate-ice-servers"
                        requestIceServersJson(
                            endpointUrl = endpoint,
                            bearerToken = apiToken,
                            customIdentifier = customIdentifier
                        )
                    }
                }
                else -> emptyList()
            }

            if (fetched.isNotEmpty()) {
                synchronized(cacheLock) {
                    cachedServers = fetched
                    cacheExpiresAtMs = System.currentTimeMillis() + CACHE_VALIDITY_MS
                }
            }
            fetched
        }
    }

    private fun requestIceServersJson(
        endpointUrl: String,
        bearerToken: String?,
        customIdentifier: String?
    ): List<IceServerDescriptor> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
            }

            val payload = buildJsonObject {
                put("ttl", REQUEST_TTL_SECONDS)
                val safeId = customIdentifier?.trim()
                    ?.replace(Regex("[^a-zA-Z0-9_.-]"), "")
                    ?.take(64)
                if (!safeId.isNullOrBlank()) {
                    put("customIdentifier", safeId)
                }
            }.toString()

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = connection.responseCode
            if (code in 200..299) {
                val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
                parseCloudflareIceServersJson(body)
            } else {
                Log.w(TAG, "TURN credentials request returned HTTP $code")
                emptyList()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch Cloudflare TURN credentials: ${e.message}")
            emptyList()
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    /**
     * Parses Cloudflare's generate-ice-servers response:
     * `{ "iceServers": [ { "urls": [...], "username": "...", "credential": "..." } ] }`
     * Also supports a single object under `"iceServers"` or a top-level array.
     */
    fun parseCloudflareIceServersJson(jsonBody: String): List<IceServerDescriptor> {
        val trimmed = jsonBody.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val element = json.parseToJsonElement(trimmed)
            val entries: List<JsonObject> = when (element) {
                is JsonArray -> element.mapNotNull { it as? JsonObject }
                is JsonObject -> when (val iceNode = element["iceServers"]) {
                    is JsonArray -> iceNode.mapNotNull { it as? JsonObject }
                    is JsonObject -> listOf(iceNode)
                    else -> emptyList()
                }
                else -> emptyList()
            }

            val result = mutableListOf<IceServerDescriptor>()
            entries.forEach { entry ->
                val username = (entry["username"] as? JsonPrimitive)
                    ?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val credential = (entry["credential"] as? JsonPrimitive)
                    ?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val rawUrls = when (val urlsNode = entry["urls"]) {
                    is JsonArray -> urlsNode.mapNotNull {
                        runCatching { it.jsonPrimitive.contentOrNull?.trim() }.getOrNull()
                            ?.takeIf { u -> u.isNotEmpty() }
                    }
                    is JsonPrimitive -> listOfNotNull(
                        urlsNode.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                    )
                    else -> emptyList()
                }
                rawUrls.forEach { uri ->
                    val isValidScheme = uri.startsWith("turn:", ignoreCase = true) ||
                        uri.startsWith("turns:", ignoreCase = true) ||
                        uri.startsWith("stun:", ignoreCase = true) ||
                        uri.startsWith("stuns:", ignoreCase = true)
                    if (!isValidScheme) return@forEach
                    val isTurn = uri.startsWith("turn:", ignoreCase = true) ||
                        uri.startsWith("turns:", ignoreCase = true)
                    result.add(
                        IceServerDescriptor(
                            uri = uri,
                            username = if (isTurn) username else null,
                            credential = if (isTurn) credential else null
                        )
                    )
                }
            }
            result.distinctBy { "${it.uri.lowercase()}|${it.username.orEmpty()}" }
        }.getOrElse {
            runCatching { Log.w(TAG, "Invalid Cloudflare TURN JSON payload: ${it.message}") }
            emptyList()
        }
    }
}
