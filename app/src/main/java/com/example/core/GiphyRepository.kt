package com.example.core

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GiphyGifItem(
    val id: String,
    val title: String,
    val previewUrl: String,
    val fullUrl: String,
    val aspectRatio: Float = 1f
)

sealed interface GiphyLoadResult {
    data class Success(val items: List<GiphyGifItem>) : GiphyLoadResult
    data class Error(val message: String) : GiphyLoadResult
}

/**
 * Lightweight GIPHY v1 API client for real trending & instant GIF search inside VYB.
 * Reads [BuildConfig.GIPHY_API_KEY] injected at compile time (env / GitHub Actions Secrets / .env).
 */
class GiphyRepository(
    private val apiKeyProvider: () -> String = { BuildConfig.GIPHY_API_KEY }
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private fun resolvedApiKey(): String =
        apiKeyProvider().trim().trim('"', '\'')

    suspend fun fetchTrending(limit: Int = 24): GiphyLoadResult = withContext(Dispatchers.IO) {
        val key = resolvedApiKey()
        if (key.isEmpty()) {
            return@withContext GiphyLoadResult.Error(
                "El servicio de GIFs no está disponible en esta compilación."
            )
        }
        val safeLimit = limit.coerceIn(1, 40)
        val endpoint =
            "https://api.giphy.com/v1/gifs/trending?api_key=${encodeParam(key)}&limit=$safeLimit&rating=pg-13"
        executeRequest(endpoint)
    }

    suspend fun searchGifs(query: String, limit: Int = 24): GiphyLoadResult = withContext(Dispatchers.IO) {
        val key = resolvedApiKey()
        if (key.isEmpty()) {
            return@withContext GiphyLoadResult.Error(
                "El servicio de GIFs no está disponible en esta compilación."
            )
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext fetchTrending(limit)
        val safeLimit = limit.coerceIn(1, 40)
        val endpoint =
            "https://api.giphy.com/v1/gifs/search?api_key=${encodeParam(key)}&q=${encodeParam(trimmed)}&limit=$safeLimit&rating=pg-13&lang=es"
        executeRequest(endpoint)
    }

    private fun executeRequest(endpoint: String): GiphyLoadResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            when {
                code in 200..299 -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    GiphyLoadResult.Success(parseGiphyResponse(body, jsonParser))
                }
                code == 401 || code == 403 -> {
                    GiphyLoadResult.Error("No se pudo autenticar el servicio de GIFs (HTTP $code).")
                }
                code == 429 -> {
                    GiphyLoadResult.Error("Límite temporal de búsquedas de GIFs alcanzado. Intenta en un momento.")
                }
                else -> {
                    GiphyLoadResult.Error("No se pudieron cargar los GIFs (HTTP $code).")
                }
            }
        } catch (_: Exception) {
            GiphyLoadResult.Error("Sin conexión para cargar GIFs en este momento.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun encodeParam(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    companion object {
        private val defaultJson = Json { ignoreUnknownKeys = true }

        /**
         * Pure JSON parser for GIPHY API v1 `data` payloads. Exposed for deterministic unit tests.
         */
        fun parseGiphyResponse(rawJson: String, json: Json = defaultJson): List<GiphyGifItem> {
            val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
                ?: return emptyList()
            val dataArray = root["data"]?.jsonArray ?: return emptyList()
            val results = ArrayList<GiphyGifItem>(dataArray.size)

            for (element in dataArray) {
                val obj = runCatching { element.jsonObject }.getOrNull() ?: continue
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isEmpty()) continue
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val images = runCatching { obj["images"]?.jsonObject }.getOrNull() ?: continue

                val fixedWidth = runCatching { images["fixed_width"]?.jsonObject }.getOrNull()
                val fixedSmall = runCatching { images["fixed_width_small"]?.jsonObject }.getOrNull()
                val downsized = runCatching { images["downsized_medium"]?.jsonObject }.getOrNull()
                    ?: runCatching { images["downsized"]?.jsonObject }.getOrNull()
                val original = runCatching { images["original"]?.jsonObject }.getOrNull()

                val previewUrl = extractBestGifUrl(fixedSmall)
                    ?: extractBestGifUrl(fixedWidth)
                    ?: extractBestGifUrl(downsized)
                    ?: extractBestGifUrl(original)
                    ?: continue

                val fullUrl = extractBestGifUrl(fixedWidth)
                    ?: extractBestGifUrl(downsized)
                    ?: extractBestGifUrl(original)
                    ?: previewUrl

                val dimSource = fixedWidth ?: fixedSmall ?: original
                val w = dimSource?.get("width")?.jsonPrimitive?.contentOrNull?.toFloatOrNull() ?: 200f
                val h = dimSource?.get("height")?.jsonPrimitive?.contentOrNull?.toFloatOrNull() ?: 200f
                val aspect = if (w > 0f && h > 0f) (w / h).coerceIn(0.55f, 2.2f) else 1f

                results.add(
                    GiphyGifItem(
                        id = id,
                        title = title,
                        previewUrl = previewUrl,
                        fullUrl = fullUrl,
                        aspectRatio = aspect
                    )
                )
            }
            return results
        }

        private fun extractBestGifUrl(rendition: JsonObject?): String? {
            if (rendition == null) return null
            val webp = rendition["webp"]?.jsonPrimitive?.contentOrNull?.trim()
            if (!webp.isNullOrBlank() && webp.startsWith("http")) return webp
            val gif = rendition["url"]?.jsonPrimitive?.contentOrNull?.trim()
            if (!gif.isNullOrBlank() && gif.startsWith("http")) return gif
            return null
        }
    }
}
