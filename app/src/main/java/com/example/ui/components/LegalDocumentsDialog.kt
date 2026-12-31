package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SecurityValidators
import com.example.ui.theme.LocalVybColors

enum class LegalDocumentTab {
    PRIVACY,
    TERMS
}

@Composable
fun LegalDocumentsDialog(
    initialTab: LegalDocumentTab = LegalDocumentTab.PRIVACY,
    externalUrl: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val scrollState = rememberScrollState()
    val safeExternalUrl = remember(externalUrl, activeTab) {
        val validatedBase = SecurityValidators.requireHttpsUrl(externalUrl) ?: return@remember null
        val trimmed = validatedBase.trimEnd('/')
        val hasExplicitLegalPath = trimmed.endsWith("/privacidad") ||
            trimmed.endsWith("/terminos") ||
            trimmed.endsWith("/privacy") ||
            trimmed.endsWith("/terms")
        if (hasExplicitLegalPath) {
            trimmed
        } else {
            val suffix = if (activeTab == LegalDocumentTab.PRIVACY) "/privacidad" else "/terminos"
            SecurityValidators.requireHttpsUrl(trimmed + suffix)
        }
    }

    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (activeTab == LegalDocumentTab.PRIVACY) {
                    "Política de Privacidad"
                } else {
                    "Términos de Uso"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("legal_documents_dialog")
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = vybColors.glassSurface,
                    border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            Triple(LegalDocumentTab.PRIVACY, "Privacidad", "legal_tab_privacy"),
                            Triple(LegalDocumentTab.TERMS, "Términos", "legal_tab_terms")
                        )
                        tabs.forEach { (tab, label, tag) ->
                            val selected = activeTab == tab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    androidx.compose.ui.graphics.Color.Transparent
                                },
                                border = if (selected) {
                                    BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeTab = tab }
                                    .testTag(tag)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (tab == LegalDocumentTab.PRIVACY) {
                                            Icons.Filled.PrivacyTip
                                        } else {
                                            Icons.Filled.Gavel
                                        },
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 240.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == LegalDocumentTab.PRIVACY) {
                        LegalSection(
                            title = "1. Datos que recopilamos",
                            body = "VYB guarda únicamente la información necesaria para tu cuenta y comunicación: nombre visible, @usuario, correo o teléfono opcional, foto de perfil, mensajes de chat, historias temporales y preferencias de privacidad."
                        )
                        LegalSection(
                            title = "2. Permisos opcionales",
                            body = "El acceso a cámara, micrófono, contactos, notificaciones y ubicación en vivo se solicita solo cuando activas esas funciones y puedes revocarlo en cualquier momento desde los ajustes de Android."
                        )
                        LegalSection(
                            title = "3. Seguridad y cifrado",
                            body = "Toda la comunicación entre tu dispositivo y los servidores viaja cifrada mediante HTTPS/TLS. Los respaldos automáticos de datos locales en la nube están desactivados para proteger tu sesión."
                        )
                        LegalSection(
                            title = "4. Control y eliminación de tu cuenta",
                            body = "Puedes bloquear usuarios, ajustar tu privacidad y eliminar tu cuenta permanentemente en cualquier momento desde Configuración > Cuenta y Seguridad > Eliminar cuenta."
                        )
                    } else {
                        LegalSection(
                            title = "1. Uso responsable de VYB",
                            body = "Al crear una cuenta aceptas utilizar VYB de forma respetuosa. Está prohibido enviar spam, contenido ilegal, acoso, suplantación de identidad o archivos maliciosos."
                        )
                        LegalSection(
                            title = "2. Contenido de los usuarios e historias",
                            body = "Eres responsable de los mensajes, notas de voz, stickers e historias que compartes. Cualquier usuario puede reportar contenido o cuentas que infrinjan estas normas y bloquear contactos al instante."
                        )
                        LegalSection(
                            title = "3. Pagos y referencias SINPE",
                            body = "VYB facilita compartir datos y comprobantes de referencia SINPE Móvil, pero no procesa fondos ni actúa como entidad financiera."
                        )
                        LegalSection(
                            title = "4. Suspensión y cierre de cuenta",
                            body = "Podemos restringir cuentas ante reportes verificados de abuso grave. También puedes cerrar y eliminar tu cuenta cuando lo desees desde la app."
                        )
                    }
                }

                if (safeExternalUrl != null) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeExternalUrl)))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("legal_open_web_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir versión web")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("legal_close_button")
            ) {
                Text("Entendido", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun LegalSection(
    title: String,
    body: String
) {
    val vybColors = LocalVybColors.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = vybColors.secondaryText
        )
    }
}
