package com.example.core

import android.content.Context
import android.location.Geocoder
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

data class UnlockPlaceChoice(
    val label: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

data class UnlockEvaluation(
    val timeReady: Boolean,
    val remainingMillis: Long,
    val locationReady: Boolean,
    val distanceMeters: Double?,
    val needsGps: Boolean
) {
    val canUnlockNow: Boolean get() = timeReady && locationReady
}

object MessageUnlockEvaluator {

    private val CR_LOCALE: Locale = Locale.Builder()
        .setLanguage("es")
        .setRegion("CR")
        .build()

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val KNOWN_PLACES: List<UnlockPlaceChoice> = listOf(
        UnlockPlaceChoice("San José", "Costa Rica", 9.9281, -84.0907),
        UnlockPlaceChoice("Cartago", "Costa Rica", 9.8644, -83.9194),
        UnlockPlaceChoice("Heredia", "Costa Rica", 9.9981, -84.1198),
        UnlockPlaceChoice("Alajuela", "Costa Rica", 10.0162, -84.2116),
        UnlockPlaceChoice("Escazú", "San José, Costa Rica", 9.9189, -84.1398),
        UnlockPlaceChoice("Santa Ana", "San José, Costa Rica", 9.9326, -84.1825),
        UnlockPlaceChoice("Curridabat", "San José, Costa Rica", 9.9154, -84.0358),
        UnlockPlaceChoice("San Pedro", "Montes de Oca, San José", 9.9347, -84.0510),
        UnlockPlaceChoice("La Sabana", "San José, Costa Rica", 9.9355, -84.1030),
        UnlockPlaceChoice("Rohrmoser", "Pavas, San José", 9.9410, -84.1225),
        UnlockPlaceChoice("Moravia", "San José, Costa Rica", 9.9612, -84.0485),
        UnlockPlaceChoice("Desamparados", "San José, Costa Rica", 9.8981, -84.0637),
        UnlockPlaceChoice("Tibás", "San José, Costa Rica", 9.9616, -84.0793),
        UnlockPlaceChoice("Guadalupe", "Goicoechea, San José", 9.9478, -84.0563),
        UnlockPlaceChoice("Tres Ríos", "La Unión, Cartago", 9.9064, -83.9876),
        UnlockPlaceChoice("Paraíso", "Cartago, Costa Rica", 9.8384, -83.8656),
        UnlockPlaceChoice("Turrialba", "Cartago, Costa Rica", 9.9047, -83.6835),
        UnlockPlaceChoice("Belén", "Heredia, Costa Rica", 9.9794, -84.1856),
        UnlockPlaceChoice("Santo Domingo", "Heredia, Costa Rica", 9.9803, -84.0908),
        UnlockPlaceChoice("Grecia", "Alajuela, Costa Rica", 10.0734, -84.3125),
        UnlockPlaceChoice("San Ramón", "Alajuela, Costa Rica", 10.0882, -84.4704),
        UnlockPlaceChoice("La Fortuna", "San Carlos, Alajuela", 10.4709, -84.6453),
        UnlockPlaceChoice("Ciudad Quesada", "San Carlos, Alajuela", 10.3238, -84.4271),
        UnlockPlaceChoice("Liberia", "Guanacaste, Costa Rica", 10.6346, -85.4407),
        UnlockPlaceChoice("Tamarindo", "Guanacaste, Costa Rica", 10.2993, -85.8371),
        UnlockPlaceChoice("Nosara", "Guanacaste, Costa Rica", 9.9789, -85.6512),
        UnlockPlaceChoice("Puntarenas", "Costa Rica", 9.9763, -84.8384),
        UnlockPlaceChoice("Jacó", "Garabito, Puntarenas", 9.6150, -84.6267),
        UnlockPlaceChoice("Manuel Antonio", "Quepos, Puntarenas", 9.3923, -84.1369),
        UnlockPlaceChoice("Monteverde", "Puntarenas, Costa Rica", 10.3009, -84.8190),
        UnlockPlaceChoice("Limón", "Costa Rica", 9.9907, -83.0360),
        UnlockPlaceChoice("Puerto Viejo", "Talamanca, Limón", 9.6559, -82.7539),
        UnlockPlaceChoice("San Isidro de El General", "Pérez Zeledón", 9.3739, -83.7034),
        UnlockPlaceChoice("Ciudad de Panamá", "Panamá", 8.9824, -79.5199),
        UnlockPlaceChoice("Ciudad de México", "México", 19.4326, -99.1332),
        UnlockPlaceChoice("Bogotá", "Colombia", 4.7110, -74.0721),
        UnlockPlaceChoice("Medellín", "Colombia", 6.2442, -75.5812),
        UnlockPlaceChoice("Madrid", "España", 40.4168, -3.7038),
        UnlockPlaceChoice("Miami", "Florida, EE. UU.", 25.7617, -80.1918)
    )

    fun maskedChatPreview(config: MessageUnlockConfig?): String? {
        if (config == null || config.type == MessageUnlockType.NONE) return null
        return when (config.type) {
            MessageUnlockType.INVISIBLE_INK -> "🌫️ Tinta invisible"
            MessageUnlockType.TIME,
            MessageUnlockType.LOCATION,
            MessageUnlockType.TIME_AND_LOCATION -> "🔑 Mensaje con llave"
            else -> null
        }
    }

    fun maskedReplySnippet(message: ChatMessage, fallbackBase: String): String {
        val cfg = message.unlockConfig
        if (cfg != null) {
            if (cfg.isActiveLocked()) return "🔑 Mensaje con llave"
            if (cfg.isInvisibleInk()) return "🌫️ Tinta invisible"
        }
        return fallbackBase.replace('\n', ' ').trim().ifBlank { "Archivo" }.take(64)
    }

    fun isUnreadByOthers(message: ChatMessage, currentUid: String, chat: Chat?): Boolean {
        if (message.readBy.any { it != currentUid }) return false
        val msgSeconds = message.createdAt?.seconds ?: return true
        val otherReadTs = chat?.lastReadAt
            ?.filterKeys { it != currentUid }
            ?.values
            ?: emptyList()
        // If any peer read timestamp is strictly after message creation (+2s tolerance), consider read.
        if (otherReadTs.any { it.seconds > msgSeconds + 2L }) return false
        return true
    }

    fun canTransformMessage(message: ChatMessage, currentUid: String, chat: Chat?): Boolean {
        if (message.senderId != currentUid) return false
        if (message.messageType != "text") return false
        if (message.deletedForEveryone == true) return false
        if (message.bombDurationSec != null) return false
        if (message.unlockConfig?.isUnlocked == true) return false
        return isUnreadByOthers(message, currentUid, chat)
    }

    fun evaluate(
        config: MessageUnlockConfig,
        nowMs: Long = System.currentTimeMillis(),
        currentLat: Double? = null,
        currentLng: Double? = null
    ): UnlockEvaluation {
        if (!config.isKeyLocked() || config.isUnlocked) {
            return UnlockEvaluation(
                timeReady = true,
                remainingMillis = 0L,
                locationReady = true,
                distanceMeters = 0.0,
                needsGps = false
            )
        }

        val timeReady: Boolean
        val remainingMillis: Long
        if (config.requiresTime()) {
            val targetMs = config.unlockTimestamp ?: 0L
            remainingMillis = max(0L, targetMs - nowMs)
            timeReady = nowMs >= targetMs
        } else {
            remainingMillis = 0L
            timeReady = true
        }

        val locationReady: Boolean
        val distanceMeters: Double?
        val needsGps: Boolean
        if (config.requiresLocation()) {
            val tLat = config.targetLat
            val tLng = config.targetLng
            val radius = (config.radiusMeters ?: 100).coerceIn(25, 5000).toDouble()
            if (tLat == null || tLng == null) {
                locationReady = false
                distanceMeters = null
                needsGps = false
            } else if (currentLat == null || currentLng == null) {
                locationReady = false
                distanceMeters = null
                needsGps = true
            } else {
                val dist = LocationHelper.distanceMetersBetween(currentLat, currentLng, tLat, tLng)
                distanceMeters = dist
                locationReady = dist <= radius
                needsGps = false
            }
        } else {
            locationReady = true
            distanceMeters = null
            needsGps = false
        }

        return UnlockEvaluation(
            timeReady = timeReady,
            remainingMillis = remainingMillis,
            locationReady = locationReady,
            distanceMeters = distanceMeters,
            needsGps = needsGps
        )
    }

    fun formatCompactClosedLine(
        config: MessageUnlockConfig,
        nowMs: Long = System.currentTimeMillis(),
        isReadyForReceiver: Boolean = false
    ): String {
        if (isReadyForReceiver) {
            return "Listo · Toca para abrir"
        }
        val timePart = config.unlockTimestamp?.let { formatShortUnlockTime(it, nowMs) }
        val placeName = config.targetLabel?.trim()?.takeIf { it.isNotBlank() }?.substringBefore(",")?.trim()
            ?: "el lugar elegido"
        return when (config.type) {
            MessageUnlockType.TIME -> {
                if (timePart != null) "Se abre $timePart" else "Se abre pronto"
            }
            MessageUnlockType.LOCATION -> {
                "Se abre al llegar a $placeName"
            }
            MessageUnlockType.TIME_AND_LOCATION -> {
                val shortTime = timePart?.replaceFirstChar { it.uppercaseChar() } ?: "Programado"
                "$shortTime · $placeName"
            }
            else -> "Mensaje protegido"
        }
    }

    fun formatShortUnlockTime(targetMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMs }
        val timeFmt = SimpleDateFormat("h:mm a", CR_LOCALE)
        val formattedTime = timeFmt.format(Date(targetMs)).lowercase(CR_LOCALE)
            .replace("am", "a.m.")
            .replace("pm", "p.m.")

        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val dayDiff = targetCal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "hoy a las $formattedTime"
            sameYear && dayDiff == 1 -> "mañana a las $formattedTime"
            else -> {
                val dateFmt = SimpleDateFormat("d MMM", CR_LOCALE)
                "${dateFmt.format(Date(targetMs))} a las $formattedTime"
            }
        }
    }

    fun formatBlockedFeedback(
        config: MessageUnlockConfig,
        evaluation: UnlockEvaluation
    ): String {
        val parts = mutableListOf<String>()
        if (config.requiresTime() && !evaluation.timeReady) {
            val totalMinutes = ceil(evaluation.remainingMillis / 60_000.0).toLong().coerceAtLeast(1L)
            val timeWait = when {
                totalMinutes < 60L -> "Faltan $totalMinutes min"
                totalMinutes < 24L * 60L -> {
                    val h = totalMinutes / 60L
                    val m = totalMinutes % 60L
                    if (m == 0L) "Faltan ${h} h" else "Faltan ${h} h ${m} min"
                }
                else -> {
                    val d = totalMinutes / (24L * 60L)
                    if (d == 1L) "Falta 1 día" else "Faltan $d días"
                }
            }
            parts += timeWait
        }
        if (config.requiresLocation() && !evaluation.locationReady) {
            val place = config.targetLabel?.trim()?.takeIf { it.isNotBlank() }?.substringBefore(",")?.trim()
                ?: "el destino"
            val radius = (config.radiusMeters ?: 100).coerceIn(25, 5000)
            parts += if (evaluation.needsGps || evaluation.distanceMeters == null) {
                "Activa el GPS para comprobar tu llegada a $place"
            } else {
                val distLabel = if (evaluation.distanceMeters < 1000.0) {
                    "${evaluation.distanceMeters.roundToInt()} m"
                } else {
                    String.format(CR_LOCALE, "%.1f km", evaluation.distanceMeters / 1000.0)
                }
                "Estás a $distLabel de $place (radio ${radius} m)"
            }
        }
        return if (parts.isEmpty()) "Aún no se cumplen las condiciones." else parts.joinToString(" · ")
    }

    fun computeOneHourShortcutMs(nowMs: Long = System.currentTimeMillis()): Long {
        return nowMs + 60L * 60L * 1000L
    }

    fun computeTomorrowEightAmMs(nowMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeTodaySixPmOrTomorrowMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs + 5 * 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun normalize(text: String): String {
        val n = Normalizer.normalize(text.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(n, "")
    }

    fun searchLocalPlaces(query: String, limit: Int = 6): List<UnlockPlaceChoice> {
        val clean = normalize(query)
        if (clean.isBlank()) return KNOWN_PLACES.take(limit)
        val prefix = mutableListOf<UnlockPlaceChoice>()
        val contains = mutableListOf<UnlockPlaceChoice>()
        for (place in KNOWN_PLACES) {
            val nLabel = normalize(place.label)
            val nFull = normalize("${place.label} ${place.subtitle}")
            if (nLabel.startsWith(clean)) prefix += place
            else if (nFull.contains(clean)) contains += place
        }
        return (prefix + contains).distinctBy { it.label }.take(limit)
    }

    @Suppress("DEPRECATION")
    suspend fun searchPlacesWithCoordinates(
        context: Context,
        query: String,
        limit: Int = 5
    ): List<UnlockPlaceChoice> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val local = searchLocalPlaces(trimmed, limit)
        if (trimmed.length < 3) return@withContext local
        val geocoded = try {
            val geocoder = Geocoder(context, CR_LOCALE)
            val addrs = geocoder.getFromLocationName(trimmed, limit)
            addrs?.mapNotNull { addr ->
                val primary = addr.featureName?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
                    ?: addr.locality?.takeIf { it.isNotBlank() }
                    ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                    ?: addr.adminArea?.takeIf { it.isNotBlank() }
                    ?: trimmed
                val subParts = listOfNotNull(
                    addr.locality?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) },
                    addr.adminArea?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) },
                    addr.countryName?.takeIf { it.isNotBlank() }
                )
                UnlockPlaceChoice(
                    label = primary.take(60),
                    subtitle = subParts.joinToString(", ").ifBlank {
                        String.format(Locale.US, "%.4f, %.4f", addr.latitude, addr.longitude)
                    },
                    latitude = addr.latitude,
                    longitude = addr.longitude
                )
            }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        (local + geocoded)
            .distinctBy { normalize(it.label) }
            .take(limit)
    }
}
