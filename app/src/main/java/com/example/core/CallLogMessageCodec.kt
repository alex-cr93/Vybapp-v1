package com.example.core

/**
 * Outcome of a voice or video call logged inside a VYB chat conversation.
 */
enum class CallLogOutcome(val wireKey: String) {
    MISSED("missed"),
    CANCELLED("cancelled"),
    REJECTED("rejected"),
    ENDED("ended");

    companion object {
        fun fromWireKey(raw: String?): CallLogOutcome? =
            entries.firstOrNull { it.wireKey.equals(raw?.trim(), ignoreCase = true) }
    }
}

/**
 * Structured representation of an automatic call log entry stored inside a chat thread.
 */
data class CallLogEventData(
    val isVideo: Boolean,
    val outcome: CallLogOutcome,
    val durationSeconds: Long,
    val callerUid: String
)

/**
 * Deterministic encoder/decoder for automatic in-chat call log events.
 * Uses standard messageType = "text" payloads so it remains 100% compatible with existing
 * Firestore security rules and legacy clients while rendering rich call cards in VYB.
 */
object CallLogMessageCodec {
    private const val PREFIX = "[[VYB_CALL_LOG]]"

    fun deterministicMessageId(callId: String): String {
        val safe = callId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(96).ifBlank { "call" }
        return "call_log_$safe"
    }

    fun encode(
        isVideo: Boolean,
        outcome: CallLogOutcome,
        durationSeconds: Long,
        callerUid: String
    ): String {
        val typeToken = if (isVideo) "video" else "audio"
        val safeDuration = durationSeconds.coerceAtLeast(0L)
        val safeCaller = callerUid.replace("|", "").trim().take(128)
        return "$PREFIX|$typeToken|${outcome.wireKey}|$safeDuration|$safeCaller"
    }

    fun isCallLogMessage(rawText: String?): Boolean =
        rawText != null && rawText.startsWith("$PREFIX|")

    fun parse(rawText: String?): CallLogEventData? {
        if (rawText == null || !rawText.startsWith("$PREFIX|")) return null
        val parts = rawText.split("|")
        if (parts.size < 4) return null
        val isVideo = when (parts[1].trim().lowercase()) {
            "video" -> true
            "audio" -> false
            else -> return null
        }
        val outcome = CallLogOutcome.fromWireKey(parts[2]) ?: return null
        val duration = parts[3].trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val callerUid = parts.getOrNull(4)?.trim().orEmpty()
        return CallLogEventData(
            isVideo = isVideo,
            outcome = outcome,
            durationSeconds = duration,
            callerUid = callerUid
        )
    }

    fun formatDuration(durationSeconds: Long): String {
        val total = durationSeconds.coerceAtLeast(0L)
        val hours = total / 3600L
        val minutes = (total % 3600L) / 60L
        val seconds = total % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    /**
     * Human-readable summary persisted to the chat document's lastMessageText preview.
     */
    fun buildChatPreview(
        isVideo: Boolean,
        outcome: CallLogOutcome,
        durationSeconds: Long
    ): String {
        val kind = if (isVideo) "Videollamada" else "Llamada de voz"
        return when (outcome) {
            CallLogOutcome.MISSED -> "$kind perdida"
            CallLogOutcome.CANCELLED -> "$kind cancelada"
            CallLogOutcome.REJECTED -> "$kind rechazada"
            CallLogOutcome.ENDED -> {
                if (durationSeconds > 0L) {
                    "$kind · ${formatDuration(durationSeconds)}"
                } else {
                    "$kind finalizada"
                }
            }
        }
    }

    /**
     * Primary headline shown inside the in-chat CallLogEventCard, adapted to the current viewer.
     */
    fun resolveDisplayTitle(event: CallLogEventData, viewerUid: String): String {
        val isCaller = event.callerUid.isNotBlank() && event.callerUid == viewerUid
        val kind = if (event.isVideo) "Videollamada" else "Llamada de voz"
        return when (event.outcome) {
            CallLogOutcome.MISSED -> if (event.isVideo) "Videollamada perdida" else "Llamada perdida"
            CallLogOutcome.CANCELLED -> if (isCaller) {
                if (event.isVideo) "Videollamada cancelada" else "Llamada cancelada"
            } else {
                if (event.isVideo) "Videollamada perdida" else "Llamada perdida"
            }
            CallLogOutcome.REJECTED -> if (event.isVideo) "Videollamada rechazada" else "Llamada rechazada"
            CallLogOutcome.ENDED -> kind
        }
    }

    /**
     * Secondary detail shown inside the in-chat CallLogEventCard (duration or outcome note).
     */
    fun resolveDisplayDetail(event: CallLogEventData, viewerUid: String): String {
        val isCaller = event.callerUid.isNotBlank() && event.callerUid == viewerUid
        return when (event.outcome) {
            CallLogOutcome.MISSED -> if (isCaller) "Sin respuesta" else "No contestada"
            CallLogOutcome.CANCELLED -> if (isCaller) "Cancelada antes de contestar" else "No contestada"
            CallLogOutcome.REJECTED -> "Rechazada"
            CallLogOutcome.ENDED -> if (event.durationSeconds > 0L) {
                "Duración ${formatDuration(event.durationSeconds)}"
            } else {
                "Finalizada"
            }
        }
    }

    /**
     * Returns true when the event should display with missed/alert visual emphasis for this viewer.
     */
    fun isMissedOrRejectedForViewer(event: CallLogEventData, viewerUid: String): Boolean {
        val isCaller = event.callerUid.isNotBlank() && event.callerUid == viewerUid
        return when (event.outcome) {
            CallLogOutcome.MISSED -> true
            CallLogOutcome.REJECTED -> true
            CallLogOutcome.CANCELLED -> !isCaller
            CallLogOutcome.ENDED -> false
        }
    }
}
