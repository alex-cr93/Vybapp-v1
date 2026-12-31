package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SafetyReportTargetType(val wireValue: String, val label: String) {
    USER("user", "usuario"),
    STORY("story", "historia"),
    CHAT("chat", "chat")
}

enum class SafetyReportReason(val wireValue: String, val title: String, val subtitle: String) {
    SPAM("spam", "Spam o fraude", "Enlaces sospechosos, estafas o mensajes masivos"),
    HARASSMENT("harassment", "Acoso o intimidación", "Insultos, amenazas o comportamiento abusivo"),
    INAPPROPRIATE("inappropriate", "Contenido inapropiado", "Contenido sexual explícito, violencia o ilegal"),
    IMPERSONATION("impersonation", "Suplantación de identidad", "Finge ser otra persona o entidad"),
    OTHER("other", "Otro motivo", "Otro comportamiento que infringe las normas de VYB")
}

@Immutable
data class ReportTargetRequest(
    val targetUid: String,
    val targetDisplayName: String,
    val targetType: SafetyReportTargetType,
    val targetId: String? = null
)

@Immutable
data class AccountDeletionUiState(
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

enum class SafetyReportStatus(val wireValue: String, val label: String) {
    OPEN("open", "Abierto"),
    IN_REVIEW("in_review", "En revisión"),
    RESOLVED("resolved", "Resuelto"),
    DISMISSED("dismissed", "Descartado");

    companion object {
        fun fromWireValue(raw: String?): SafetyReportStatus =
            entries.firstOrNull { it.wireValue == raw?.trim()?.lowercase() } ?: OPEN
    }
}

@Immutable
data class SafetyReportItem(
    val reportId: String,
    val reporterUid: String,
    val targetUid: String,
    val targetType: SafetyReportTargetType,
    val targetId: String? = null,
    val targetDisplayName: String? = null,
    val reason: SafetyReportReason,
    val details: String? = null,
    val status: SafetyReportStatus = SafetyReportStatus.OPEN,
    val moderatorNote: String? = null,
    val reviewedBy: String? = null,
    val createdAtMs: Long = 0L
)

