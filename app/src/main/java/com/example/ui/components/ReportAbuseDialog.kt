package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReportTargetRequest
import com.example.data.model.SafetyReportReason
import com.example.ui.theme.LocalVybColors

@Composable
fun ReportAbuseDialog(
    request: ReportTargetRequest,
    onSubmitReport: (
        reason: SafetyReportReason,
        details: String?,
        onDone: (success: Boolean, message: String) -> Unit
    ) -> Unit,
    onBlockUser: (uid: String, displayName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    var selectedReason by remember(request) { mutableStateOf<SafetyReportReason?>(null) }
    var details by remember(request) { mutableStateOf("") }
    var isSubmitting by remember(request) { mutableStateOf(false) }
    var submitted by remember(request) { mutableStateOf(false) }
    var errorMsg by remember(request) { mutableStateOf<String?>(null) }

    VybGlassAlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (submitted) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                    contentDescription = null,
                    tint = if (submitted) vybColors.sinpeEmerald else vybColors.destructiveRed,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (submitted) {
                        "Reporte enviado"
                    } else {
                        "Reportar ${request.targetType.label}"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            if (!submitted) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("report_abuse_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Selecciona el motivo para reportar a ${request.targetDisplayName}. Tu reporte es confidencial.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )

                    SafetyReportReason.entries.forEach { reason ->
                        val isSelected = selectedReason == reason
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                vybColors.glassSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    vybColors.hairlineBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isSubmitting) {
                                    selectedReason = reason
                                    errorMsg = null
                                }
                                .testTag("report_reason_${reason.wireValue}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reason.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = reason.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it.take(400) },
                        label = { Text("Detalles adicionales (opcional)") },
                        placeholder = { Text("Cuéntanos brevemente qué ocurrió...") },
                        enabled = !isSubmitting,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_details_input")
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_submitted_confirmation"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Recibimos tu reporte sobre ${request.targetDisplayName}. Gracias por ayudar a mantener VYB seguro.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "¿También quieres bloquear a ${request.targetDisplayName} ahora para dejar de recibir sus mensajes y llamadas?",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    Button(
                        onClick = {
                            onBlockUser(request.targetUid, request.targetDisplayName)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vybColors.destructiveRed,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("report_block_now_button")
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bloquear ahora")
                    }
                }
            }
        },
        confirmButton = {
            if (!submitted) {
                Button(
                    onClick = {
                        val chosen = selectedReason ?: return@Button
                        isSubmitting = true
                        errorMsg = null
                        onSubmitReport(chosen, details.trim().takeIf { it.isNotEmpty() }) { ok, msg ->
                            isSubmitting = false
                            if (ok) {
                                submitted = true
                            } else {
                                errorMsg = msg
                            }
                        }
                    },
                    enabled = selectedReason != null && !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("report_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Enviar reporte")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("report_done_button")
                ) {
                    Text("Listo", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = if (!submitted) {
            {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        } else {
            null
        }
    )
}
