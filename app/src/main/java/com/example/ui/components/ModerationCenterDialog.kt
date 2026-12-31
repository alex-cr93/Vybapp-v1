package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SafetyReportItem
import com.example.data.model.SafetyReportStatus
import com.example.ui.theme.LocalVybColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModerationCenterDialog(
    reports: List<SafetyReportItem>,
    onReviewReport: (
        report: SafetyReportItem,
        nextStatus: SafetyReportStatus,
        moderatorNote: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    var selectedFilter by remember { mutableStateOf<SafetyReportStatus?>(null) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var savingReportId by remember { mutableStateOf<String?>(null) }

    val filteredReports = remember(reports, selectedFilter) {
        if (selectedFilter == null) reports else reports.filter { it.status == selectedFilter }
    }
    val openCount = remember(reports) { reports.count { it.status == SafetyReportStatus.OPEN } }

    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Centro de Moderación",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$openCount abiertos · ${reports.size} totales",
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("moderation_center_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("Todos (${reports.size})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("moderation_filter_all")
                    )
                    SafetyReportStatus.entries.forEach { status ->
                        val count = reports.count { it.status == status }
                        FilterChip(
                            selected = selectedFilter == status,
                            onClick = { selectedFilter = status },
                            label = { Text("${status.label} ($count)") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("moderation_filter_${status.wireValue}")
                        )
                    }
                }

                feedbackBanner?.let { (isOk, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOk) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isOk) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderation_feedback_banner")
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                if (filteredReports.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vybColors.glassSurface,
                        border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderation_empty_state")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "No hay reportes en esta categoría.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        filteredReports.forEach { report ->
                            ModerationReportCard(
                                report = report,
                                isSaving = savingReportId == report.reportId,
                                onSave = { nextStatus, note ->
                                    savingReportId = report.reportId
                                    onReviewReport(report, nextStatus, note) { ok, msg ->
                                        savingReportId = null
                                        feedbackBanner = ok to msg
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("moderation_close_button")
            ) {
                Text("Cerrar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModerationReportCard(
    report: SafetyReportItem,
    isSaving: Boolean,
    onSave: (SafetyReportStatus, String) -> Unit
) {
    val vybColors = LocalVybColors.current
    var draftStatus by remember(report.reportId, report.status) { mutableStateOf(report.status) }
    var draftNote by remember(report.reportId, report.moderatorNote) {
        mutableStateOf(report.moderatorNote.orEmpty())
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vybColors.glassSurface,
        border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("moderation_report_card_${report.reportId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = report.targetDisplayName?.takeIf { it.isNotBlank() } ?: report.targetUid,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = report.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Tipo: ${report.targetType.label} · Motivo: ${report.reason.title}",
                style = MaterialTheme.typography.labelMedium,
                color = vybColors.secondaryText
            )

            Text(
                text = report.details?.takeIf { it.isNotBlank() } ?: "Sin descripción adicional.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SafetyReportStatus.entries.forEach { status ->
                    FilterChip(
                        selected = draftStatus == status,
                        onClick = { draftStatus = status },
                        label = { Text(status.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("moderation_status_${report.reportId}_${status.wireValue}")
                    )
                }
            }

            OutlinedTextField(
                value = draftNote,
                onValueChange = { draftNote = it.take(500) },
                label = { Text("Nota interna de moderación") },
                placeholder = { Text("Resumen de revisión (máx. 500 caracteres)") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("moderation_note_input_${report.reportId}")
            )

            Button(
                onClick = { onSave(draftStatus, draftNote.trim()) },
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("moderation_save_${report.reportId}")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Guardando...")
                } else {
                    Text("Guardar revisión", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
