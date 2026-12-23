package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVybColors

/**
 * Unified VYB Material 3 floating alert pill with modern translucent glass finish,
 * subtle luminous border, and gentle spring entrance across Light, AMOLED Dark,
 * gradient themes, and custom backgrounds.
 */
@Composable
fun VybFloatingSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("vyb_floating_alert_host")
    ) { data ->
        VybFloatingAlertPill(data = data)
    }
}

@Composable
private fun VybFloatingAlertPill(data: SnackbarData) {
    val vybColors = LocalVybColors.current
    val msg = data.visuals.message
    val lower = msg.lowercase()

    val entranceScale = remember(data) { Animatable(0.94f) }
    val entranceAlpha = remember(data) { Animatable(0f) }
    LaunchedEffect(data) {
        entranceAlpha.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
    }
    LaunchedEffect(data) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val isError = lower.contains("error") ||
        lower.contains("no se pudo") ||
        lower.contains("falló") ||
        lower.contains("bloqueado") ||
        lower.contains("permiso") ||
        lower.contains("inválid")
    val isSuccess = !isError && (
        lower.contains("aplicad") ||
            lower.contains("actualiz") ||
            lower.contains("guardad") ||
            lower.contains("copiad") ||
            lower.contains("enviad") ||
            lower.contains("publicad") ||
            lower.contains("activad") ||
            lower.contains("restaurad") ||
            lower.contains("cambiad") ||
            lower.contains("listo") ||
            lower.contains("eliminad")
        )

    val containerBg = vybColors.glassNavContainer
    val contentInk = MaterialTheme.colorScheme.onSurface
    val pillBorder = when {
        isError -> BorderStroke(1.1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.72f))
        isSuccess -> BorderStroke(1.dp, vybColors.horizontalAccentBrush)
        else -> BorderStroke(1.dp, vybColors.glassBorderBrush)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
                alpha = entranceAlpha.value
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = containerBg,
            contentColor = contentInk,
            border = pillBorder,
            tonalElevation = if (vybColors.isDark) 4.dp else 2.dp,
            shadowElevation = if (vybColors.isDark) 14.dp else 10.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("vyb_floating_alert_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isError) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(vybColors.accentBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Filled.Check else Icons.Filled.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentInk,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
