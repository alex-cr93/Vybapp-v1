package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiTargetLanguage
import com.example.data.model.AiTranslationResult
import com.example.data.model.AiVoiceTranscription
import com.example.data.model.ChatCopilotSuggestions
import com.example.data.model.DraftRewriteMode
import com.example.data.model.ExtractedChatAction
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybMagenta
import com.example.ui.theme.VybViolet

/**
 * Inline AI translation card shown directly inside a text message bubble.
 */
@Composable
fun InlineAiTranslationCard(
    result: AiTranslationResult?,
    isLoading: Boolean,
    errorMessage: String?,
    isFromMe: Boolean,
    onChangeLanguage: (AiTargetLanguage) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isFromMe) Color.White else VybElectricBlue
    val bg = if (isFromMe) Color.Black.copy(alpha = 0.22f) else VybElectricBlue.copy(alpha = 0.10f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_ai_translation_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            isLoading -> "Traduciendo con IA..."
                            result != null -> "${result.detectedLanguage} → ${result.targetLanguage.flag} ${result.targetLanguage.label}"
                            else -> "Traducción IA"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Ocultar traducción",
                        tint = accent.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            when {
                isLoading -> {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                }
                !errorMessage.isNullOrBlank() -> {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                result != null -> {
                    Text(
                        text = result.translatedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AiTargetLanguage.entries) { lang ->
                            val selected = lang == result.targetLanguage
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.28f) else Color.Transparent,
                                border = BorderStroke(0.7.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { onChangeLanguage(lang) }
                            ) {
                                Text(
                                    text = "${lang.flag} ${lang.code.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Inline Gemini multimodal voice-note transcription shown inside audio message bubbles.
 */
@Composable
fun InlineVoiceTranscriptionCard(
    transcription: AiVoiceTranscription?,
    isLoading: Boolean,
    errorMessage: String?,
    isFromMe: Boolean,
    onRequestTranscribe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isFromMe) Color.White else VybViolet
    val bg = if (isFromMe) Color.Black.copy(alpha = 0.2f) else VybViolet.copy(alpha = 0.12f)

    if (transcription == null && !isLoading && errorMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
            modifier = modifier
                .clickable(onClick = onRequestTranscribe)
                .testTag("transcribe_voice_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Transcribir con IA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_transcription_result")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (isLoading) "Transcribiendo nota de voz..." else "Transcripción IA · ${transcription?.detectedLanguage.orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp)
                    )
                }
                !errorMessage.isNullOrBlank() -> {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                transcription != null -> {
                    Text(
                        text = transcription.transcript,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    if (transcription.summaryLine.isNotBlank() &&
                        transcription.summaryLine != transcription.transcript
                    ) {
                        Text(
                            text = "Resumen: ${transcription.summaryLine}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * In-Chat AI Copilot Bottom Sheet:
 * 1) 1-tap contextual Smart Replies
 * 2) Auto-extracted SINPE payments, Calendar Events & Tasks from conversation
 * 3) Draft polish / shorten / warm / English translation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybAiCopilotSheet(
    draftText: String,
    isLoadingSuggestions: Boolean,
    isRewritingDraft: Boolean,
    suggestions: ChatCopilotSuggestions?,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onRefreshSuggestions: () -> Unit,
    onInsertReply: (String) -> Unit,
    onSendReplyNow: (String) -> Unit,
    onRewriteDraft: (DraftRewriteMode) -> Unit,
    onTriggerSinpeAction: (ExtractedChatAction) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("vyb_ai_copilot_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = VybMagenta,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Copiloto VYB",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Respuestas rápidas, acciones SINPE y reescritura IA",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRefreshSuggestions,
                    enabled = !isLoadingSuggestions,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Analizar")
                }
            }

            // Draft Rewrite Tools (when user has text in composer)
            if (draftText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pulir tu borrador actual",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DraftRewriteMode.entries) { mode ->
                            FilterChip(
                                selected = false,
                                enabled = !isRewritingDraft,
                                onClick = { onRewriteDraft(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("copilot_rewrite_${mode.key}")
                            )
                        }
                    }
                    if (isRewritingDraft) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Reescribiendo borrador...",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                }
            }

            if (isLoadingSuggestions) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Leyendo el contexto reciente del chat...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vybColors.secondaryText
                    )
                }
            } else if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (suggestions != null) {
                // Smart Replies
                if (suggestions.smartReplies.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Respuestas sugeridas",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        suggestions.smartReplies.forEachIndexed { idx, reply ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = vybColors.glassCardSurface,
                                border = BorderStroke(0.9.dp, VybElectricBlue.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onInsertReply(reply)
                                        onDismiss()
                                    }
                                    .testTag("copilot_reply_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = reply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            onSendReplyNow(reply)
                                            onDismiss()
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Enviar ahora",
                                            tint = VybElectricBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Extracted Smart Actions
                if (suggestions.actions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Acciones detectadas automáticamente",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        suggestions.actions.forEachIndexed { idx, action ->
                            val (icon, tint, badge) = when (action.kind) {
                                "sinpe" -> Triple(Icons.Filled.Payments, Color(0xFF10B981), "SINPE")
                                "event" -> Triple(Icons.Filled.Event, VybViolet, "EVENTO")
                                else -> Triple(Icons.Filled.TaskAlt, VybElectricBlue, "TAREA")
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = vybColors.glassSurface,
                                border = BorderStroke(0.9.dp, tint.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("copilot_action_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$badge · ${action.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildString {
                                                append(action.detail)
                                                if (action.amountColones != null && action.amountColones > 0L) {
                                                    append(" · ₡${action.amountColones}")
                                                }
                                                if (!action.whenLabel.isNullOrBlank()) {
                                                    append(" · ${action.whenLabel}")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = vybColors.secondaryText
                                        )
                                    }
                                    if (action.kind == "sinpe") {
                                        OutlinedButton(
                                            onClick = {
                                                onTriggerSinpeAction(action)
                                                onDismiss()
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Cobrar")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                onInsertReply("📌 ${action.title}${action.whenLabel?.let { " ($it)" }.orEmpty()}: ${action.detail}")
                                                onDismiss()
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Citar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
