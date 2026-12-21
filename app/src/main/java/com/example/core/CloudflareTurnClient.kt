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
private const val AUTH_FAILURE_COOLDOWN_MS = 2L * 60L * 1000L // Avoid hammering Cloudflare when token is rejected
private const val CONNECT_TIMEOUT_MS = 3_000
private const val READ_TIMEOUT_MS = 3_000

enum class CloudflareTurnStatus {
    UNCONFIGURED,
    READY,
    AUTH_ERROR,
    NETWORK_ERROR
}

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
    private var authCooldownUntilMs: Long = 0L
    @Volatile
    private var currentStatus: CloudflareTurnStatus = CloudflareTurnStatus.UNCONFIGURED

    fun lastStatus(): CloudflareTurnStatus = currentStatus

    fun isDynamicTurnConfigured(
        proxyUrl: String = BuildConfig.TURN_CREDENTIALS_URL,
        keyId: String = BuildConfig.CLOUDFLARE_TURN_KEY_ID,
        apiToken: String = BuildConfig.CLOUDFLARE_TURN_API_TOKEN
    ): Boolean {
        val hasProxy = proxyUrl.trim().startsWith("https://", ignoreCase = true)
        val hasDirect = keyId.trim().isNotEmpty() && apiToken.trim().isNotEmpty()
        return hasProxy || hasDirect
    }

    fun buildUserAgent(versionName: String = BuildConfig.VERSION_NAME): String {
        val cleanVersion = versionName.trim().ifEmpty { "1.3.1" }
        return "VYB-Android/$cleanVersion"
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
            authCooldownUntilMs = 0L
            currentStatus = CloudflareTurnStatus.UNCONFIGURED
        }
    }

    fun resolveHttpMethod(endpointUrl: String): String {
        val lower = endpointUrl.trim().lowercase()
        val isMetered = lower.contains("metered.live") ||
            lower.contains("metered.ca") ||
            lower.contains("apikey=")
        return if (isMetered) "GET" else "POST"
    }

    fun shouldPreferStaticNonCloudflareTurn(
        proxyUrl: String = BuildConfig.TURN_CREDENTIALS_URL,
        staticTurnUrls: String = BuildConfig.TURN_SERVER_URLS,
        staticUsername: String = BuildConfig.TURN_USERNAME,
        staticCredential: String = BuildConfig.TURN_CREDENTIAL
    ): Boolean {
        if (proxyUrl.trim().startsWith("https://", ignoreCase = true)) return false
        if (staticUsername.trim().isEmpty() || staticCredential.trim().isEmpty()) return false
        val parsed = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = staticTurnUrls,
            turnUsername = staticUsername,
            turnCredential = staticCredential
        )
        return parsed.any {
            (it.uri.startsWith("turn:", ignoreCase = true) ||
                it.uri.startsWith("turns:", ignoreCase = true)) &&
                !WebRtcCallManager.isCloudflareTurnUri(it.uri)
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
            synchronized(cacheLock) {
                if (currentStatus == CloudflareTurnStatus.AUTH_ERROR && now < authCooldownUntilMs) {
                    return emptyList()
                }
            }
        }

        val proxyUrl = BuildConfig.TURN_CREDENTIALS_URL.trim()
        val keyId = BuildConfig.CLOUDFLARE_TURN_KEY_ID.trim()
        val apiToken = BuildConfig.CLOUDFLARE_TURN_API_TOKEN.trim()

        // If static Metered/custom TURN is already configured and no HTTPS credentials URL is set,
        // use static TURN immediately without spending time calling Cloudflare.
        if (shouldPreferStaticNonCloudflareTurn(proxyUrl = proxyUrl)) {
            currentStatus = CloudflareTurnStatus.READY
            return emptyList()
        }

        if (!isDynamicTurnConfigured(proxyUrl, keyId, apiToken)) {
            currentStatus = CloudflareTurnStatus.UNCONFIGURED
            return emptyList()
        }

        return withContext(Dispatchers.IO) {
            val outcome = when {
                proxyUrl.startsWith("https://", ignoreCase = true) -> {
                    val preferredMethod = resolveHttpMethod(proxyUrl)
                    val first = requestIceServersJson(
                        endpointUrl = proxyUrl,
                        method = preferredMethod,
                        bearerToken = null,
                        customIdentifier = customIdentifier
                    )
                    if (preferredMethod == "POST" && first.httpCode == 405) {
                        requestIceServersJson(
                            endpointUrl = proxyUrl,
                            method = "GET",
                            bearerToken = null,
                            customIdentifier = customIdentifier
                        )
                    } else {
                        first
                    }
                }
                keyId.isNotEmpty() && apiToken.isNotEmpty() -> {
                    val safeKeyId = keyId.replace(Regex("[^a-zA-Z0-9_-]"), "")
                    if (safeKeyId.isEmpty()) {
                        FetchOutcome(emptyList(), CloudflareTurnStatus.AUTH_ERROR)
                    } else {
                        val endpoint =
                            "https://rtc.live.cloudflare.com/v1/turn/keys/$safeKeyId/credentials/generate-ice-servers"
                        requestIceServersJson(
                            endpointUrl = endpoint,
                            method = "POST",
                            bearerToken = apiToken,
                            customIdentifier = customIdentifier
                        )
                    }
                }
                else -> FetchOutcome(emptyList(), CloudflareTurnStatus.UNCONFIGURED)
            }

            synchronized(cacheLock) {
                currentStatus = outcome.status
                if (outcome.servers.isNotEmpty()) {
                    cachedServers = outcome.servers
                    cacheExpiresAtMs = System.currentTimeMillis() + CACHE_VALIDITY_MS
                    authCooldownUntilMs = 0L
                } else if (outcome.status == CloudflareTurnStatus.AUTH_ERROR) {
                    authCooldownUntilMs = System.currentTimeMillis() + AUTH_FAILURE_COOLDOWN_MS
                }
            }
            outcome.servers
        }
    }

    private data class FetchOutcome(
        val servers: List<IceServerDescriptor>,
        val status: CloudflareTurnStatus,
        val httpCode: Int = 0
    )

    private fun requestIceServersJson(
        endpointUrl: String,
        method: String,
        bearerToken: String?,
        customIdentifier: String?
    ): FetchOutcome {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            val isPost = method.equals("POST", ignoreCase = true)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = if (isPost) "POST" else "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = isPost
                setRequestProperty("User-Agent", buildUserAgent())
                setRequestProperty("Accept", "application/json")
                if (isPost) {
                    setRequestProperty("Content-Type", "application/json")
                }
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
            }

            if (isPost) {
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
            }

            val code = connection.responseCode
            when {
                code in 200..299 -> {
                    val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use {
                        it.readText()
                    }
                    val parsed = parseCloudflareIceServersJson(body)
                    val status = if (WebRtcCallManager.hasTurnServer(parsed)) {
                        CloudflareTurnStatus.READY
                    } else {
                        CloudflareTurnStatus.NETWORK_ERROR
                    }
                    FetchOutcome(parsed, status, code)
                }
                code == 401 || code == 403 -> {
                    runCatching { Log.w(TAG, "TURN credentials rejected by server (HTTP $code)") }
                    FetchOutcome(emptyList(), CloudflareTurnStatus.AUTH_ERROR, code)
                }
                else -> {
                    runCatching { Log.w(TAG, "TURN credentials request returned HTTP $code") }
                    FetchOutcome(emptyList(), CloudflareTurnStatus.NETWORK_ERROR, code)
                }
            }
        } catch (e: Exception) {
            runCatching { Log.w(TAG, "Failed to fetch dynamic TURN credentials: ${e.message}") }
            FetchOutcome(emptyList(), CloudflareTurnStatus.NETWORK_ERROR)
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
