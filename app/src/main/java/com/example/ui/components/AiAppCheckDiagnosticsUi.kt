package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.AppCheckDiagnosticsSnapshot
import com.example.core.AppCheckProbeResult
import com.example.core.getActiveDebugAppCheckToken
import com.example.core.getAppCheckDiagnostics
import com.example.core.runLiveAppCheckProbe
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import kotlinx.coroutines.launch

private fun copyDiagnosticText(context: Context, label: String, text: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

/**
 * Expandable technical diagnostics panel displayed inside AI error cards when Firebase App Check
 * or HTTP 403 rejects a request. Shows exact project ID, active provider, reCAPTCHA / Play Integrity
 * outcomes, raw Firebase exception, and 1-tap copy actions for SHA-256 and full report.
 */
@Composable
fun AiAppCheckDiagnosticPanel(
    errorMessage: String,
    modifier: Modifier = Modifier
) {
    val shouldOfferDiagnostics = remember(errorMessage) {
        errorMessage.contains("App Check", ignoreCase = true) ||
            errorMessage.contains("403", ignoreCase = true) ||
            errorMessage.contains("SHA-256", ignoreCase = true)
    }
    if (!shouldOfferDiagnostics) return

    val context = LocalContext.current
    var expanded by remember(errorMessage) { mutableStateOf(false) }
    var snapshot by remember(errorMessage) { mutableStateOf(getAppCheckDiagnostics(context)) }
    val localDebugToken = remember(errorMessage) {
        if (BuildConfig.DEBUG) getActiveDebugAppCheckToken(context) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.08f))
                .clickable {
                    snapshot = getAppCheckDiagnostics(context)
                    expanded = !expanded
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("ai_error_toggle_diagnostics"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (expanded) "Ocultar diagnóstico técnico" else "Ver diagnóstico técnico",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Contraer diagnóstico" else "Expandir diagnóstico",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_error_diagnostics_details")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiagnosticKeyValueLine("Proyecto Firebase", snapshot.firebaseProjectId)
                    DiagnosticKeyValueLine("Compilación / Modo", "${snapshot.buildMode} · ${snapshot.activeProviderLabel}")
                    DiagnosticKeyValueLine("reCAPTCHA", "${snapshot.recaptchaKeySource} (${snapshot.recaptchaKeyPrefix})")
                    DiagnosticKeyValueLine("Estado reCAPTCHA", snapshot.lastRecaptchaResult)
                    DiagnosticKeyValueLine("Estado Play Integrity", snapshot.lastPlayIntegrityResult)
                    DiagnosticKeyValueLine("SHA-256 instalado", snapshot.installedSha256, monospace = true)
                    if (snapshot.lastAiErrorRaw.isNotBlank()) {
                        DiagnosticKeyValueLine("Causa exacta Firebase", snapshot.lastAiErrorRaw)
                    }

                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )

                    Text(
                        text = "En Firebase Console abre Compilación → App Check → Apps → ${snapshot.packageName} " +
                            "(no solo Configuración del proyecto) y registra Play Integrity con este SHA-256 o una clave reCAPTCHA Enterprise del proyecto ${snapshot.firebaseProjectId}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyDiagnosticText(
                                    context = context,
                                    label = "VYB SHA-256",
                                    text = snapshot.installedSha256,
                                    toastMessage = "SHA-256 copiado al portapapeles"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_diag_copy_sha256")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Copiar SHA-256",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                copyDiagnosticText(
                                    context = context,
                                    label = "Reporte App Check VYB",
                                    text = snapshot.toShareableReport(),
                                    toastMessage = "Reporte técnico copiado"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_diag_copy_report")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Copiar reporte",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    if (!localDebugToken.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                copyDiagnosticText(
                                    context = context,
                                    label = "App Check Debug Token",
                                    text = localDebugToken,
                                    toastMessage = "Token debug copiado. Regístralo en Firebase App Check."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_diag_copy_debug_token")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Copiar token de depuración")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings card allowing the user to inspect active Firebase project ID, App Check provider,
 * installed SHA-256, and trigger a live App Check token verification probe directly on device.
 */
@Composable
fun SettingsAiAppCheckDiagnosticsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf(getAppCheckDiagnostics(context)) }
    var probeResult by remember { mutableStateOf<AppCheckProbeResult?>(null) }
    var isProbing by remember { mutableStateOf(false) }
    var expandedDetails by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = vybColors.cardElevationDp,
        shadowElevation = vybColors.cardElevationDp,
        border = BorderStroke(0.85.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("settings_ai_appcheck_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estado de IA y App Check",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${snapshot.activeProviderLabel} · ${snapshot.firebaseProjectId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            probeResult?.let { result ->
                val bannerBg = if (result.success) {
                    vybColors.sageContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                }
                val bannerInk = if (result.success) {
                    vybColors.sageOnContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bannerBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_appcheck_probe_result")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (result.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = bannerInk,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = result.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = bannerInk,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isProbing) {
                            isProbing = true
                            scope.launch {
                                val res = runLiveAppCheckProbe(context)
                                probeResult = res
                                snapshot = res.snapshot
                                expandedDetails = true
                                isProbing = false
                            }
                        }
                    },
                    enabled = !isProbing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_probe_appcheck_button")
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Probando...",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Probar App Check",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        snapshot = getAppCheckDiagnostics(context)
                        expandedDetails = !expandedDetails
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_toggle_appcheck_details")
                ) {
                    Text(
                        text = if (expandedDetails) "Ocultar" else "Detalles",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            AnimatedVisibility(
                visible = expandedDetails,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = vybColors.tileSurface,
                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiagnosticKeyValueLine("Proyecto Firebase", snapshot.firebaseProjectId)
                        DiagnosticKeyValueLine("Clave reCAPTCHA", "${snapshot.recaptchaKeySource} (${snapshot.recaptchaKeyPrefix})")
                        DiagnosticKeyValueLine("reCAPTCHA Enterprise", snapshot.lastRecaptchaResult)
                        DiagnosticKeyValueLine("Play Integrity", snapshot.lastPlayIntegrityResult)
                        DiagnosticKeyValueLine("SHA-256 instalado", snapshot.installedSha256, monospace = true)
                        if (snapshot.lastAiErrorRaw.isNotBlank()) {
                            DiagnosticKeyValueLine("Último error Firebase", snapshot.lastAiErrorRaw)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyDiagnosticText(
                                        context = context,
                                        label = "VYB SHA-256",
                                        text = snapshot.installedSha256,
                                        toastMessage = "SHA-256 copiado"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_copy_sha256_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("SHA-256", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    copyDiagnosticText(
                                        context = context,
                                        label = "Reporte App Check VYB",
                                        text = snapshot.toShareableReport(),
                                        toastMessage = "Reporte completo copiado"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_copy_appcheck_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Reporte", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticKeyValueLine(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = if (monospace) {
                MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle).copy(fontSize = 11.sp)
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 16.sp
        )
    }
}
