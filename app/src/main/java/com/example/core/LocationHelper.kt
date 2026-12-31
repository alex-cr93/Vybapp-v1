package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.media.ExifInterface
import android.net.Uri
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import com.example.data.model.PrivateLocationInfo
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class LocationHelper(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)

    @SuppressLint("MissingPermission")
    suspend fun fetchPrivateLocation(): Result<PrivateLocationInfo> = withContext(Dispatchers.IO) {
        try {
            val location = suspendCancellableCoroutine { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            cont.resume(loc)
                        } else {
                            fusedClient.lastLocation
                                .addOnSuccessListener { last -> cont.resume(last) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener { cont.resume(null) }
            }

            if (location == null) {
                return@withContext Result.failure(
                    IllegalStateException("No se pudo obtener la ubicación actual del dispositivo.")
                )
            }

            val areaLabel = reverseGeocodeArea(location.latitude, location.longitude)
            val suggestions = buildLocalSuggestions(areaLabel)

            Result.success(
                PrivateLocationInfo(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    areaLabel = areaLabel,
                    suggestions = suggestions
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLiveLocationUpdates(intervalMs: Long = 8000L): Flow<Location> = callbackFlow {
        val isPowerSave = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
        val batteryPct = runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            pct?.takeIf { it in 1..100 }
        }.getOrNull()

        val adaptive = resolveAdaptiveLocationConfig(
            isPowerSaveMode = isPowerSave,
            batteryPercent = batteryPct,
            requestedIntervalMs = intervalMs
        )

        val request = LocationRequest.Builder(adaptive.priority, adaptive.intervalMs)
            .setMinUpdateIntervalMillis(adaptive.minUpdateIntervalMs)
            .setMinUpdateDistanceMeters(adaptive.minUpdateDistanceMeters)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        fusedClient.lastLocation.addOnSuccessListener { last ->
            if (last != null) trySend(last)
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    /**
     * Reads embedded GPS coordinates from a selected photo's EXIF metadata using zero broad
     * storage permissions and reverse-geocodes them into a human-readable city/area label.
     * Returns null when the media has no EXIF GPS tags or cannot be parsed.
     */
    @Suppress("DEPRECATION")
    suspend fun extractPhotoLocationLabel(uri: Uri): String? = withContext(Dispatchers.IO) {
        val latLong = FloatArray(2)
        val hasGps = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exif.getLatLong(latLong)
            } ?: false
        }.getOrDefault(false)

        if (!hasGps) return@withContext null

        val lat = latLong[0].toDouble()
        val lon = latLong[1].toDouble()
        val validCoords = lat.isFinite() && lon.isFinite() &&
            lat in -90.0..90.0 && lon in -180.0..180.0 &&
            !(lat == 0.0 && lon == 0.0)
        if (!validCoords) return@withContext null

        reverseGeocodeArea(lat, lon).takeIf { it.isNotBlank() }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeArea(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull()
            val city = addr?.locality?.trim()?.takeIf { it.isNotBlank() }
                ?: addr?.subAdminArea?.trim()?.takeIf { it.isNotBlank() }
            val province = addr?.adminArea
                ?.removePrefix("Provincia de ")
                ?.removePrefix("Province of ")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val country = addr?.countryName?.trim()?.takeIf { it.isNotBlank() }
            val parts = buildList {
                if (city != null) add(city)
                if (province != null && !province.equals(city, ignoreCase = true)) add(province)
                if (country != null && !country.equals(province, ignoreCase = true) && !country.equals(city, ignoreCase = true)) {
                    add(country)
                }
            }
            if (parts.isNotEmpty()) parts.joinToString(", ")
            else String.format(Locale.US, "%.3f, %.3f", lat, lon)
        } catch (_: Exception) {
            String.format(Locale.US, "%.3f, %.3f", lat, lon)
        }
    }

    private fun buildLocalSuggestions(areaLabel: String): List<String> = listOf(
        "Cafeterías y espacios de trabajo cerca de $areaLabel",
        "Restaurantes populares en $areaLabel",
        "Eventos culturales y parques en $areaLabel"
    )

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        fun distanceMetersBetween(
            lat1: Double,
            lng1: Double,
            lat2: Double,
            lng2: Double
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(rLat1) * cos(rLat2) * sin(dLng / 2) * sin(dLng / 2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return EARTH_RADIUS_METERS * c
        }

        private val CR_LOCALE: Locale = Locale.Builder()
            .setLanguage("es")
            .setRegion("CR")
            .build()

        fun formatDistanceLabel(meters: Double): String {
            return when {
                meters < 15.0 -> "Aquí mismo"
                meters < 1000.0 -> "A ${meters.roundToInt()} m"
                else -> String.format(CR_LOCALE, "A %.1f km", meters / 1000.0)
            }
        }

        internal data class AdaptiveLocationConfig(
            val priority: Int,
            val intervalMs: Long,
            val minUpdateIntervalMs: Long,
            val minUpdateDistanceMeters: Float
        )

        /**
         * Transparently adapts GPS polling cadence and accuracy priority to device battery
         * conditions and Android Power Saver mode without requiring user settings.
         */
        internal fun resolveAdaptiveLocationConfig(
            isPowerSaveMode: Boolean,
            batteryPercent: Int?,
            requestedIntervalMs: Long = 8_000L
        ): AdaptiveLocationConfig {
            val lowPower = isPowerSaveMode || (batteryPercent != null && batteryPercent <= 20)
            return if (lowPower) {
                AdaptiveLocationConfig(
                    priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    intervalMs = requestedIntervalMs.coerceAtLeast(25_000L),
                    minUpdateIntervalMs = 15_000L,
                    minUpdateDistanceMeters = 20f
                )
            } else {
                val safeInterval = requestedIntervalMs.coerceAtLeast(5_000L)
                AdaptiveLocationConfig(
                    priority = Priority.PRIORITY_HIGH_ACCURACY,
                    intervalMs = safeInterval,
                    minUpdateIntervalMs = (safeInterval / 2L).coerceAtLeast(4_000L),
                    minUpdateDistanceMeters = 10f
                )
            }
        }

        /**
         * Filters redundant Firestore coordinate writes when the user is stationary while
         * still publishing a periodic freshness heartbeat.
         */
        internal fun shouldPublishLiveLocationUpdate(
            lastLat: Double?,
            lastLng: Double?,
            lastPublishedMs: Long,
            newLat: Double,
            newLng: Double,
            nowMs: Long,
            minDisplacementMeters: Double = 8.0,
            heartbeatIntervalMs: Long = 25_000L
        ): Boolean {
            if (lastLat == null || lastLng == null || lastPublishedMs <= 0L) return true
            if (nowMs - lastPublishedMs >= heartbeatIntervalMs) return true
            return distanceMetersBetween(lastLat, lastLng, newLat, newLng) >= minDisplacementMeters
        }
    }
}

