package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CallLogEventData
import com.example.core.CallLogMessageCodec
import com.example.core.CallLogOutcome
import com.example.ui.theme.LocalVybColors

/**
 * Compact, theme-reactive Material 3 card rendered inline inside a chat thread
 * whenever a voice or video call finishes, is missed, cancelled, or rejected.
 * Includes a 48dp accessible callback action to return the call directly.
 */
@Composable
fun CallLogEventCard(
    event: CallLogEventData,
    viewerUid: String,
    timeLabel: String,
    messageId: String,
    onReturnCall: (isVideo: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isAlert = CallLogMessageCodec.isMissedOrRejectedForViewer(event, viewerUid)
    val title = CallLogMessageCodec.resolveDisplayTitle(event, viewerUid)
    val detail = CallLogMessageCodec.resolveDisplayDetail(event, viewerUid)

    val leadingIcon = when {
        event.isVideo && isAlert -> Icons.Filled.VideocamOff
        event.isVideo -> Icons.Filled.Videocam
        isAlert && event.outcome == CallLogOutcome.REJECTED -> Icons.Filled.CallEnd
        isAlert -> Icons.AutoMirrored.Filled.PhoneMissed
        else -> Icons.Filled.Call
    }

    val accentColor = when {
        isAlert -> MaterialTheme.colorScheme.error
        event.outcome == CallLogOutcome.CANCELLED -> vybColors.secondaryText
        else -> MaterialTheme.colorScheme.primary
    }

    val iconBgColor = accentColor.copy(alpha = if (vybColors.isDark) 0.20f else 0.12f)
    val cardContainerColor = if (vybColors.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val cardBorderColor = if (isAlert) {
        MaterialTheme.colorScheme.error.copy(alpha = if (vybColors.isDark) 0.42f else 0.30f)
    } else {
        vybColors.hairlineBorder
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardContainerColor,
            border = BorderStroke(1.dp, cardBorderColor),
            tonalElevation = if (vybColors.isDark) 0.dp else 1.dp,
            shadowElevation = if (vybColors.isDark) 0.dp else 1.dp,
            modifier = Modifier
                .widthIn(max = 336.dp)
                .fillMaxWidth(0.92f)
                .testTag("call_log_card_$messageId")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAlert) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (timeLabel.isNotBlank()) "$detail · $timeLabel" else detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onReturnCall(event.isVideo) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_log_callback_$messageId")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.22f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (event.isVideo) Icons.Filled.Videocam else Icons.AutoMirrored.Filled.PhoneCallback,
                            contentDescription = if (event.isVideo) "Devolver videollamada" else "Devolver llamada de voz",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
