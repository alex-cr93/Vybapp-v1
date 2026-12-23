package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CallQualityTelemetry
import com.example.core.CallSignalLevel
import com.example.core.NetworkTransport
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle

@Composable
fun CallSignalQualityPill(
    telemetry: CallQualityTelemetry,
    isVideoCall: Boolean,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val activeBars = when (telemetry.level) {
        CallSignalLevel.EXCELLENT -> 4
        CallSignalLevel.GOOD -> 3
        CallSignalLevel.FAIR -> 2
        CallSignalLevel.POOR -> 1
    }
    val accentColor = when (telemetry.level) {
        CallSignalLevel.EXCELLENT -> vybColors.sageGreen
        CallSignalLevel.GOOD -> MaterialTheme.colorScheme.primary
        CallSignalLevel.FAIR -> MaterialTheme.colorScheme.tertiary
        CallSignalLevel.POOR -> MaterialTheme.colorScheme.error
    }
    val transportLabel = when (telemetry.transport) {
        NetworkTransport.WIFI -> "Wi-Fi"
        NetworkTransport.CELLULAR -> "4G/5G"
        NetworkTransport.OTHER -> "Red"
        NetworkTransport.NONE -> "Sin red"
    }
    val statusLabel = when (telemetry.level) {
        CallSignalLevel.EXCELLENT -> if (isVideoCall && telemetry.isHdVideo) "Óptima · $transportLabel" else "Excelente · $transportLabel"
        CallSignalLevel.GOOD -> "Estable · $transportLabel"
        CallSignalLevel.FAIR -> "Media · $transportLabel"
        CallSignalLevel.POOR -> "Señal débil"
    }
    val rttSuffix = telemetry.rttMs?.takeIf { it in 1..999 }?.let { " · ${it}ms" } ?: ""
    val fullLabel = "$statusLabel$rttSuffix"
    val accessibilityText = stringResource(R.string.call_quality_cd, fullLabel)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier
            .semantics { contentDescription = accessibilityText }
            .testTag("call_signal_quality_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 4-bar ascending signal strength meter
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val barHeights = listOf(5.dp, 8.dp, 11.dp, 14.dp)
                barHeights.forEachIndexed { idx, barHeight ->
                    val isLit = idx < activeBars
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isLit) accentColor else Color.White.copy(alpha = 0.24f)
                            )
                    )
                }
            }

            if (isVideoCall && telemetry.isHdVideo) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.22f),
                    border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.72f))
                ) {
                    Text(
                        text = "HD",
                        style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            Text(
                text = fullLabel,
                style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                color = Color.White.copy(alpha = 0.94f),
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
