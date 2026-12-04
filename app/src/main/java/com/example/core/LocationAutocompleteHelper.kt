package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

data class LocationSuggestion(
    val fullLabel: String,
    val primaryText: String,
    val secondaryText: String,
    val fromGooglePlaces: Boolean = false
)

/**
 * Predictive location search for "Ciudad o zona" in Edit Profile.
 * Uses Google Places Autocomplete REST API when a valid Maps API key is configured,
 * and seamlessly falls back to a comprehensive local Costa Rica & LatAm index when
 * offline, unconfigured, or if Places API returns REQUEST_DENIED / OVER_QUERY_LIMIT.
 */
object LocationAutocompleteHelper {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val LOCAL_LOCATIONS: List<Pair<String, String>> = listOf(
        // Costa Rica — GAM & San José
        "San José" to "Costa Rica",
        "Escazú" to "San José, Costa Rica",
        "Santa Ana" to "San José, Costa Rica",
        "Curridabat" to "San José, Costa Rica",
        "San Pedro, Montes de Oca" to "San José, Costa Rica",
        "Moravia" to "San José, Costa Rica",
        "Desamparados" to "San José, Costa Rica",
        "Tibás" to "San José, Costa Rica",
        "Guadalupe, Goicoechea" to "San José, Costa Rica",
        "Rohrmoser, Pavas" to "San José, Costa Rica",
        "La Sabana" to "San José, Costa Rica",
        "Alajuelita" to "San José, Costa Rica",
        "Coronado" to "San José, Costa Rica",
        "Ciudad Colón, Mora" to "San José, Costa Rica",
        "Puriscal" to "San José, Costa Rica",
        "San Isidro de El General, Pérez Zeledón" to "San José, Costa Rica",
        // Heredia
        "Heredia" to "Costa Rica",
        "Belén" to "Heredia, Costa Rica",
        "Santo Domingo" to "Heredia, Costa Rica",
        "San Francisco" to "Heredia, Costa Rica",
        "Barva" to "Heredia, Costa Rica",
        "San Rafael" to "Heredia, Costa Rica",
        "Flores" to "Heredia, Costa Rica",
        "Sarapiquí" to "Heredia, Costa Rica",
        // Alajuela
        "Alajuela" to "Costa Rica",
        "Ciudad Quesada, San Carlos" to "Alajuela, Costa Rica",
        "La Fortuna, San Carlos" to "Alajuela, Costa Rica",
        "Grecia" to "Alajuela, Costa Rica",
        "San Ramón" to "Alajuela, Costa Rica",
        "Naranjo" to "Alajuela, Costa Rica",
        "Palmares" to "Alajuela, Costa Rica",
        "Atenas" to "Alajuela, Costa Rica",
        "Sarchí" to "Alajuela, Costa Rica",
        "Poás" to "Alajuela, Costa Rica",
        "Orotina" to "Alajuela, Costa Rica",
        "Upala" to "Alajuela, Costa Rica",
        // Cartago
        "Cartago" to "Costa Rica",
        "Tres Ríos, La Unión" to "Cartago, Costa Rica",
        "Paraíso" to "Cartago, Costa Rica",
        "Turrialba" to "Cartago, Costa Rica",
        "Oreamuno" to "Cartago, Costa Rica",
        "El Guarco" to "Cartago, Costa Rica",
        // Guanacaste
        "Liberia" to "Guanacaste, Costa Rica",
        "Tamarindo" to "Guanacaste, Costa Rica",
        "Santa Cruz" to "Guanacaste, Costa Rica",
        "Nicoya" to "Guanacaste, Costa Rica",
        "Nosara" to "Guanacaste, Costa Rica",
        "Playas del Coco" to "Guanacaste, Costa Rica",
        "Playa Flamingo" to "Guanacaste, Costa Rica",
        "Sámara" to "Guanacaste, Costa Rica",
        "Cañas" to "Guanacaste, Costa Rica",
        "Tilarán" to "Guanacaste, Costa Rica",
        // Puntarenas
        "Puntarenas" to "Costa Rica",
        "Jacó, Garabito" to "Puntarenas, Costa Rica",
        "Quepos" to "Puntarenas, Costa Rica",
        "Manuel Antonio" to "Puntarenas, Costa Rica",
        "Uvita, Osa" to "Puntarenas, Costa Rica",
        "Dominical" to "Puntarenas, Costa Rica",
        "Santa Teresa, Cóbano" to "Puntarenas, Costa Rica",
        "Monteverde" to "Puntarenas, Costa Rica",
        "Esparza" to "Puntarenas, Costa Rica",
        "Golfito" to "Puntarenas, Costa Rica",
        "Ciudad Neily, Corredores" to "Puntarenas, Costa Rica",
        // Limón
        "Limón" to "Costa Rica",
        "Puerto Viejo de Talamanca" to "Limón, Costa Rica",
        "Cahuita" to "Limón, Costa Rica",
        "Guápiles, Pococí" to "Limón, Costa Rica",
        "Siquirres" to "Limón, Costa Rica",
        "Guácimo" to "Limón, Costa Rica",
        // LatAm & International popular cities
        "Ciudad de Panamá" to "Panamá",
        "David, Chiriquí" to "Panamá",
        "Ciudad de México" to "México",
        "Guadalajara" to "Jalisco, México",
        "Monterrey" to "Nuevo León, México",
        "Cancún" to "Quintana Roo, México",
        "Bogotá" to "Colombia",
        "Medellín" to "Antioquia, Colombia",
        "Cali" to "Colombia",
        "Cartagena" to "Colombia",
        "San Salvador" to "El Salvador",
        "Ciudad de Guatemala" to "Guatemala",
        "Antigua Guatemala" to "Guatemala",
        "Managua" to "Nicaragua",
        "Tegucigalpa" to "Honduras",
        "San Pedro Sula" to "Honduras",
        "Santo Domingo" to "República Dominicana",
        "Lima" to "Perú",
        "Santiago" to "Chile",
        "Buenos Aires" to "Argentina",
        "Montevideo" to "Uruguay",
        "Quito" to "Ecuador",
        "Guayaquil" to "Ecuador",
        "Madrid" to "España",
        "Barcelona" to "España",
        "Miami" to "Florida, EE. UU.",
        "Orlando" to "Florida, EE. UU.",
        "Nueva York" to "EE. UU.",
        "Los Ángeles" to "California, EE. UU.",
        "Toronto" to "Canadá"
    )

    internal fun normalizeForSearch(input: String): String {
        val normalized = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(normalized, "")
    }

    /**
     * Pure local fallback search — synchronous, deterministic, and unit-testable.
     */
    fun searchLocal(rawQuery: String, limit: Int = 6): List<LocationSuggestion> {
        val clean = normalizeForSearch(rawQuery)
        if (clean.length < 2) return emptyList()
        val prefixMatches = mutableListOf<LocationSuggestion>()
        val containsMatches = mutableListOf<LocationSuggestion>()

        for ((primary, secondary) in LOCAL_LOCATIONS) {
            val full = "$primary, $secondary"
            val normPrimary = normalizeForSearch(primary)
            val normFull = normalizeForSearch(full)
            if (normPrimary.startsWith(clean)) {
                prefixMatches += LocationSuggestion(full, primary, secondary, fromGooglePlaces = false)
            } else if (normFull.contains(clean)) {
                containsMatches += LocationSuggestion(full, primary, secondary, fromGooglePlaces = false)
            }
        }
        return (prefixMatches + containsMatches).distinctBy { it.fullLabel }.take(limit)
    }

    /**
     * Queries Google Places Autocomplete REST API first (if API key is configured),
     * falling back automatically to [searchLocal] on network failure, empty results,
     * or API key/billing restriction errors.
     */
    suspend fun search(context: Context, rawQuery: String, limit: Int = 5): List<LocationSuggestion> {
        val query = rawQuery.trim()
        if (query.length < 2) return emptyList()

        return withContext(Dispatchers.IO) {
            val apiKey = MapsConfigHelper.resolveMapsApiKey(context)
            val remote = if (apiKey.isNotBlank()) {
                queryGooglePlacesAutocomplete(query, apiKey, limit)
            } else {
                emptyList()
            }
            if (remote.isNotEmpty()) {
                remote
            } else {
                searchLocal(query, limit)
            }
        }
    }

    private fun queryGooglePlacesAutocomplete(
        query: String,
        apiKey: String,
        limit: Int
    ): List<LocationSuggestion> {
        var conn: HttpURLConnection? = null
        return try {
            val encodedInput = URLEncoder.encode(query, "UTF-8")
            val encodedTypes = URLEncoder.encode("(regions)", "UTF-8")
            val endpoint =
                "https://maps.googleapis.com/maps/api/place/autocomplete/json" +
                    "?input=$encodedInput&types=$encodedTypes&language=es&key=$apiKey"
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 3000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return emptyList()
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val status = json.optString("status")
            if (status != "OK") {
                return emptyList()
            }
            val predictions = json.optJSONArray("predictions") ?: return emptyList()
            val out = ArrayList<LocationSuggestion>(minOf(predictions.length(), limit))
            for (i in 0 until minOf(predictions.length(), limit)) {
                val item = predictions.optJSONObject(i) ?: continue
                val description = item.optString("description").trim()
                if (description.isBlank()) continue
                val structured = item.optJSONObject("structured_formatting")
                val mainText = structured?.optString("main_text")?.takeIf { it.isNotBlank() }
                    ?: description.substringBefore(",").trim()
                val secondaryText = structured?.optString("secondary_text")?.takeIf { it.isNotBlank() }
                    ?: description.substringAfter(",", "").trim()
                out += LocationSuggestion(
                    fullLabel = description.take(80),
                    primaryText = mainText,
                    secondaryText = secondaryText,
                    fromGooglePlaces = true
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
