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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.VoiceEffectProfile
import com.example.ui.theme.LocalVybColors

fun voiceEffectIcon(profile: VoiceEffectProfile): ImageVector = when (profile) {
    VoiceEffectProfile.NORMAL -> Icons.Filled.RecordVoiceOver
    VoiceEffectProfile.WOMAN -> Icons.Filled.Face3
    VoiceEffectProfile.MAN -> Icons.Filled.Face6
    VoiceEffectProfile.RADIO_HOST -> Icons.Filled.Radio
    VoiceEffectProfile.ROBOT -> Icons.Filled.SmartToy
    VoiceEffectProfile.CHIPMUNK -> Icons.Filled.Pets
    VoiceEffectProfile.ALIEN -> Icons.Filled.RocketLaunch
    VoiceEffectProfile.MEGAPHONE -> Icons.Filled.Campaign
    VoiceEffectProfile.ECHO -> Icons.Filled.SurroundSound
}

/**
 * Discreet 48.dp voice-effect toggle button placed in both the pre-record chat composer
 * and the voice note preview bar.
 */
@Composable
fun VoiceEffectToggleButton(
    selectedProfile: VoiceEffectProfile,
    isExpanded: Boolean,
    isProcessing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isActiveEffect = selectedProfile != VoiceEffectProfile.NORMAL
    val containerColor by animateColorAsState(
        targetValue = when {
            isExpanded || isActiveEffect -> MaterialTheme.colorScheme.primary.copy(
                alpha = if (vybColors.isDark) 0.22f else 0.14f
            )
            else -> Color.Transparent
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "voice_effect_btn_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isExpanded || isActiveEffect -> MaterialTheme.colorScheme.primary
            else -> vybColors.secondaryText
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "voice_effect_btn_tint"
    )

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(48.dp)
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
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.45f else 0.35f),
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
                    imageVector = if (isActiveEffect) voiceEffectIcon(selectedProfile) else Icons.Filled.GraphicEq,
                    contentDescription = "Efecto de voz: ${selectedProfile.label}",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (isActiveEffect && !isProcessing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/**
 * Compact Liquid Glass 9-profile voice modulator selector floating above the chat composer
 * or voice preview bar.
 */
@Composable
fun VoiceEffectLiquidGlassPicker(
    selectedProfile: VoiceEffectProfile,
    isProcessing: Boolean,
    isPreviewMode: Boolean,
    onSelectProfile: (VoiceEffectProfile) -> Unit,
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
            .testTag("voice_effect_picker_panel")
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
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.22f else 0.14f))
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
                            text = "Efecto de voz",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isProcessing -> "Aplicando ${selectedProfile.label}..."
                                isPreviewMode -> "${selectedProfile.label} · Toca otro para escuchar"
                                else -> "Activo: ${selectedProfile.label} · ${selectedProfile.subtitle}"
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
                        .testTag("voice_effect_picker_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar efectos de voz",
                        tint = vybColors.secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val rows = VoiceEffectProfile.entries.chunked(3)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
            ) {
                rows.forEach { rowProfiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowProfiles.forEach { profile ->
                            val isSelected = profile == selectedProfile
                            val tileBg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (vybColors.isDark) 0.24f else 0.14f
                                    )
                                    vybColors.isDark -> Color(0xCC1B2033)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_bg_${profile.id}"
                            )
                            val tileBorder by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.72f else 0.58f)
                                    vybColors.isDark -> Color.White.copy(alpha = 0.10f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_border_${profile.id}"
                            )
                            val tileContentTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "voice_tile_tint_${profile.id}"
                            )

                            val tileShape = RoundedCornerShape(16.dp)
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
                                    .clickable { onSelectProfile(profile) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("voice_effect_option_${profile.id}")
                            ) {
                                Icon(
                                    imageVector = voiceEffectIcon(profile),
                                    contentDescription = profile.label,
                                    tint = tileContentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = profile.shortLabel,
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
