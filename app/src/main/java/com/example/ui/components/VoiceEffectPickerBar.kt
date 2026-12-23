package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.Face6
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.VoiceEffectId
import com.example.ui.theme.LocalVybColors

fun voiceEffectIcon(effect: VoiceEffectId): ImageVector = when (effect) {
    VoiceEffectId.ORIGINAL -> Icons.Filled.RecordVoiceOver
    VoiceEffectId.MUJER -> Icons.Filled.Face3
    VoiceEffectId.HOMBRE -> Icons.Filled.Face6
    VoiceEffectId.LOCUTOR -> Icons.Filled.Radio
    VoiceEffectId.ROBOT -> Icons.Filled.SmartToy
    VoiceEffectId.ARDILLA -> Icons.Filled.Pets
    VoiceEffectId.ALIEN -> Icons.Filled.RocketLaunch
    VoiceEffectId.MEGAFONO -> Icons.Filled.Campaign
    VoiceEffectId.ECO -> Icons.Filled.SurroundSound
}

/**
 * Separated waves icon button placed to the left of the circular blue microphone button
 * (and in the voice preview bar). Displays a subtle active badge dot whenever a non-original
 * voice effect is active and exposes a descriptive accessibility label.
 */
@Composable
fun VoiceEffectWavesButton(
    selectedEffect: VoiceEffectId,
    isExpanded: Boolean,
    isProcessing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isActiveEffect = selectedEffect.isEffectActive
    val containerColor by animateColorAsState(
        targetValue = when {
            isExpanded || isActiveEffect -> MaterialTheme.colorScheme.primary.copy(
                alpha = if (vybColors.isDark) 0.22f else 0.14f
            )
            else -> Color.Transparent
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "voice_waves_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isExpanded || isActiveEffect -> MaterialTheme.colorScheme.primary
            else -> vybColors.secondaryText
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "voice_waves_tint"
    )
    val a11yDescription = if (isActiveEffect) {
        "Selector de efectos de voz. Efecto activo: ${selectedEffect.label}"
    } else {
        "Selector de efectos de voz. Efecto original sin filtro"
    }

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = a11yDescription }
            .testTag(testTagName)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(containerColor)
                .then(
                    if (isExpanded || isActiveEffect) {
                        Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(
                                alpha = if (vybColors.isDark) 0.45f else 0.35f
                            ),
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isProcessing) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            if (isActiveEffect && !isProcessing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(
                            width = 1.2.dp,
                            color = if (vybColors.isDark) Color(0xFF131624) else MaterialTheme.colorScheme.surface,
                            shape = CircleShape
                        )
                        .testTag("${testTagName}_active_badge")
                )
            }
        }
    }
}

/**
 * Compact floating Liquid Glass menu above the composer or voice preview bar displaying
 * Original plus the 8 on-device voice effects without interrupting typing or the mic button.
 */
@Composable
fun VoiceEffectFloatingGlassMenu(
    selectedEffect: VoiceEffectId,
    isProcessing: Boolean,
    isPreviewMode: Boolean,
    onSelectEffect: (VoiceEffectId) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val cardShape = RoundedCornerShape(24.dp)
    val glassBg = if (vybColors.isDark) {
        Color(0xEB131726)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    }
    val topSheen = Brush.verticalGradient(
        colors = if (vybColors.isDark) {
            listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.65f), Color.Transparent)
        }
    )

    Surface(
        shape = cardShape,
        color = glassBg,
        border = BorderStroke(
            width = 1.dp,
            brush = if (vybColors.isDark) {
                vybColors.glassBorderBrush
            } else {
                SolidColor(MaterialTheme.colorScheme.outlineVariant)
            }
        ),
        shadowElevation = if (vybColors.isDark) 8.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("voice_effects_floating_menu")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(topSheen)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(
                                    alpha = if (vybColors.isDark) 0.22f else 0.14f
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Efectos de voz",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isProcessing -> "Procesando ${selectedEffect.label}..."
                                isPreviewMode -> "${selectedEffect.label} · Toca otro para probar"
                                else -> "Activo: ${selectedEffect.label} · ${selectedEffect.subtitle}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isProcessing) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_effects_menu_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar menú de efectos de voz",
                        tint = vybColors.secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val rows = VoiceEffectId.entries.chunked(3)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
            ) {
                rows.forEach { rowEffects ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEffects.forEach { effect ->
                            val isSelected = effect == selectedEffect
                            val tileBg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (vybColors.isDark) 0.24f else 0.14f
                                    )
                                    vybColors.isDark -> Color(0xCC1B2033)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_bg_${effect.id}"
                            )
                            val tileBorder by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (vybColors.isDark) 0.72f else 0.58f
                                    )
                                    vybColors.isDark -> Color.White.copy(alpha = 0.10f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_border_${effect.id}"
                            )
                            val tileContentTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_tint_${effect.id}"
                            )

                            val tileShape = RoundedCornerShape(16.dp)
                            val itemA11y = if (isSelected) {
                                "Efecto ${effect.label}, seleccionado"
                            } else {
                                "Seleccionar efecto ${effect.label}: ${effect.subtitle}"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(tileShape)
                                    .background(tileBg)
                                    .border(
                                        width = if (isSelected) 1.25.dp else 0.9.dp,
                                        color = tileBorder,
                                        shape = tileShape
                                    )
                                    .semantics { contentDescription = itemA11y }
                                    .clickable { onSelectEffect(effect) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("voice_effect_option_${effect.id}")
                            ) {
                                Icon(
                                    imageVector = voiceEffectIcon(effect),
                                    contentDescription = null,
                                    tint = tileContentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = effect.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tileContentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
