package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.VybQrCodeGenerator
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.delay

/**
 * Clean frosted-glass Profile QR card dialog allowing instant in-person discovery,
 * link copying, and native Android sharing.
 */
@Composable
fun ProfileQrCardDialog(
    displayName: String,
    username: String,
    avatarUrl: String?,
    isVerified: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vybColors = LocalVybColors.current
    val cleanUsername = username.trim().removePrefix("@")
    val profileLink = remember(cleanUsername) { "https://vyb.app/@$cleanUsername" }
    val qrMatrix = remember(profileLink) { VybQrCodeGenerator.encode(profileLink) }

    var linkCopied by remember { mutableStateOf(false) }
    LaunchedEffect(linkCopied) {
        if (linkCopied) {
            delay(1800L)
            linkCopied = false
        }
    }

    val dialogShape = RoundedCornerShape(28.dp)
    val glassBaseColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (vybColors.isDark) 0.94f else 0.96f
    )
    val topSheen = Brush.verticalGradient(
        colors = if (vybColors.isDark) {
            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.44f), Color.Transparent)
        }
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = dialogShape,
            color = glassBaseColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(0.95.dp, vybColors.glassBorderBrush),
            tonalElevation = 0.dp,
            shadowElevation = if (vybColors.isDark) 18.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 420.dp)
                .testTag("profile_qr_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(topSheen)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tu código QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("profile_qr_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar tarjeta QR",
                            tint = vybColors.secondaryText
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                VybAvatar(
                    avatarUrl = avatarUrl,
                    displayName = displayName.ifBlank { "VYB" },
                    size = 56.dp,
                    showGradientRing = true,
                    isVerified = isVerified
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = displayName.ifBlank { "Usuario VYB" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@$cleanUsername",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(16.dp))

                // Pure-white quiet-zone container ensures reliable camera scanning in AMOLED dark mode
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = if (vybColors.isDark) 4.dp else 2.dp,
                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .aspectRatio(1f)
                        .testTag("profile_qr_matrix_canvas")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics {
                                    contentDescription = "Código QR escaneable para conectar con @$cleanUsername en VYB"
                                }
                        ) {
                            val count = qrMatrix.size
                            if (count <= 0) return@Canvas
                            val moduleSize = size.minDimension / count.toFloat()
                            val startX = (size.width - moduleSize * count) / 2f
                            val startY = (size.height - moduleSize * count) / 2f
                            val darkInk = Color(0xFF0B0E17)
                            val radius = CornerRadius(moduleSize * 0.24f, moduleSize * 0.24f)

                            for (y in 0 until count) {
                                for (x in 0 until count) {
                                    if (!qrMatrix[y][x]) continue
                                    val isFinder =
                                        (x < 7 && y < 7) ||
                                            (x >= count - 7 && y < 7) ||
                                            (x < 7 && y >= count - 7)
                                    val inset = if (isFinder) 0f else moduleSize * 0.04f
                                    drawRoundRect(
                                        color = darkInk,
                                        topLeft = Offset(
                                            startX + x * moduleSize + inset,
                                            startY + y * moduleSize + inset
                                        ),
                                        size = Size(
                                            moduleSize - inset * 2f,
                                            moduleSize - inset * 2f
                                        ),
                                        cornerRadius = if (isFinder) {
                                            CornerRadius(moduleSize * 0.12f, moduleSize * 0.12f)
                                        } else {
                                            radius
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Escanea con la cámara para encontrar @$cleanUsername en VYB",
                    style = MaterialTheme.typography.labelSmall,
                    color = vybColors.secondaryText,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Enlace VYB", profileLink))
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            linkCopied = true
                            Toast.makeText(context, "Enlace copiado", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.9.dp, vybColors.glassBorderBrush),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_qr_copy_link_button")
                    ) {
                        AnimatedContent(
                            targetState = linkCopied,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f)) togetherWith
                                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.8f))
                            },
                            label = "qr_copy_state"
                        ) { copied ->
                            Icon(
                                imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = if (copied) vybColors.sinpeEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (linkCopied) "Copiado" else "Copiar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Agrégame en VYB: @$cleanUsername\n$profileLink"
                                )
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Compartir perfil VYB"))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_qr_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Compartir",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
