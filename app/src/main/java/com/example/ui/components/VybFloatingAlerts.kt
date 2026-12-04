package com.example.ui.components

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
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVybColors

/**
 * Unified VYB Material 3 floating alert pill for system feedback across both
 * Light Mode and AMOLED Dark Mode, replacing inconsistent raw snackbars.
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

    val isError = lower.contains("error") ||
        lower.contains("no se pudo") ||
        lower.contains("falló") ||
        lower.contains("bloqueado") ||
        lower.contains("permiso") ||
        lower.contains("inválid")
    val isSuccess = !isError && (
        lower.contains("actualiz") ||
            lower.contains("guardad") ||
            lower.contains("copiad") ||
            lower.contains("enviad") ||
            lower.contains("publicad") ||
            lower.contains("activad") ||
            lower.contains("listo") ||
            lower.contains("eliminad")
        )

    val accentColor = when {
        isError -> MaterialTheme.colorScheme.error
        isSuccess -> vybColors.sageGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when {
        isError -> Icons.Filled.ErrorOutline
        isSuccess -> Icons.Filled.CheckCircle
        else -> Icons.Filled.Info
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (vybColors.isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.inverseSurface
            },
            contentColor = if (vybColors.isDark) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.inverseOnSurface
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isError) {
                    accentColor.copy(alpha = 0.45f)
                } else if (vybColors.isDark) {
                    vybColors.hairlineBorder
                } else {
                    MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.14f)
                }
            ),
            shadowElevation = 8.dp,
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
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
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
                            color = if (vybColors.isDark) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.inversePrimary
                            }
                        )
                    }
                }
            }
        }
    }
}
