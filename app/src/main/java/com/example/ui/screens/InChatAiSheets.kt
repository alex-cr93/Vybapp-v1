package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.getActiveDebugAppCheckToken
import com.example.data.model.AiModelChoice
import com.example.data.model.ChatMessage
import com.example.data.model.StructuredChatSummary
import com.example.ui.components.GoogleAiAccessHelper
import com.example.ui.components.GoogleAiLinkGateCard
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.formatColones
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.AssistantViewModel

enum class InChatAiMode(
    val title: String,
    val subtitle: String
) {
    SUMMARY(
        title = "Resumen IA",
        subtitle = "Extrae lo más importante, decisiones y tareas de este chat"
    ),
    TONE(
        title = "Ajuste de tono IA",
        subtitle = "Reescribe tu borrador en 3 estilos profesionales listos para enviar"
    ),
    RECEIPT(
        title = "Escáner de factura",
        subtitle = "Lee el monto total en colones y divide la cuenta con tus amigos"
    ),
    QUICK_CHAT(
        title = "Asistente en este chat",
        subtitle = "Consulta rápida con inserción directa en tu conversación"
    )
}

private data class ToneCardStyle(
    val title: String,
    val subtitle: String,
    val content: String,
    val icon: ImageVector,
    val accentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InChatAiSheet(
    mode: InChatAiMode,
    assistantViewModel: AssistantViewModel,
    modelChoice: AiModelChoice,
    onSelectModelChoice: (AiModelChoice) -> Unit,
    messages: List<ChatMessage>,
    initialDraft: String = "",
    initialPrompt: String? = null,
    privateAreaLabel: String? = null,
    savedSummary: StructuredChatSummary? = null,
    onSaveLocalSummary: (StructuredChatSummary) -> Unit = {},
    onShareSummary: (StructuredChatSummary) -> Unit,
    onPutToneInDraft: (String) -> Unit,
    onSendTextToChat: (String) -> Unit,
    onSendSinpeFromReceipt: (totalAmount: Long, splitCount: Int, reason: String) -> Unit,
    onGoogleLinked: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val uiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isGoogleLinked by remember { mutableStateOf(GoogleAiAccessHelper.isGoogleLinked()) }

    var toneDraft by remember(initialDraft, mode) { mutableStateOf(initialDraft) }
    var receiptUri by remember(mode) { mutableStateOf<Uri?>(null) }
    var receiptPeopleCount by remember(mode) { mutableIntStateOf(2) }
    var customTotalOverride by remember(mode) { mutableStateOf("") }
    var quickPromptInput by remember(initialPrompt, mode) { mutableStateOf(initialPrompt.orEmpty()) }

    val receiptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        receiptUri = uri
        if (uri != null) {
            assistantViewModel.scanReceipt(context, modelChoice, uri, receiptPeopleCount)
        }
    }

    LaunchedEffect(mode, initialPrompt, isGoogleLinked) {
        if (isGoogleLinked && mode == InChatAiMode.QUICK_CHAT && !initialPrompt.isNullOrBlank()) {
            assistantViewModel.sendChatMessage(
                context = context,
                modelChoice = modelChoice,
                prompt = initialPrompt,
                privateAreaLabel = privateAreaLabel
            )
        }
    }

    LaunchedEffect(uiState.scannedReceipt) {
        uiState.scannedReceipt?.let {
            customTotalOverride = it.totalColones.toString()
            receiptPeopleCount = it.suggestedPeople.coerceIn(1, 20)
        }
    }

    val headerIcon = when (mode) {
        InChatAiMode.SUMMARY -> Icons.Filled.Summarize
        InChatAiMode.TONE -> Icons.Filled.Tune
        InChatAiMode.RECEIPT -> Icons.Filled.DocumentScanner
        InChatAiMode.QUICK_CHAT -> Icons.Filled.AutoAwesome
    }
    val headerAccent = when (mode) {
        InChatAiMode.RECEIPT -> vybColors.sageGreen
        InChatAiMode.TONE -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val summarizableMessages = remember(messages) {
        messages.filter { it.deletedForEveryone != true && it.text.isNotBlank() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .heightIn(max = 660.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Refined top drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                // Editorial Material 3 Header Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(headerAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = headerAccent,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("inchat_ai_close_button")
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Cerrar herramienta",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!isGoogleLinked) {
                    GoogleAiLinkGateCard(
                        featureTitle = mode.title,
                        autoLaunchSelector = true,
                        onLinked = {
                            isGoogleLinked = true
                            assistantViewModel.clearError()
                            onGoogleLinked()
                        },
                        onDismiss = onDismiss
                    )
                } else {
                    // Segmented speed selector pill bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AiModelChoice.entries.forEach { choice ->
                                val selected = modelChoice == choice
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    border = if (selected) {
                                        BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectModelChoice(choice) }
                                        .testTag("inchat_ai_mode_${choice.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = choice.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Error card with 1-tap Debug App Check token copy helper when applicable
                    AnimatedVisibility(visible = uiState.errorMessage != null, enter = fadeIn(), exit = fadeOut()) {
                        uiState.errorMessage?.let { err ->
                            val isAppCheckError = err.contains("App Check", ignoreCase = true)
                            val localDebugToken = remember(isAppCheckError) {
                                if (isAppCheckError && BuildConfig.DEBUG) {
                                    getActiveDebugAppCheckToken(context)
                                } else {
                                    null
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            lineHeight = 18.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { assistantViewModel.clearError() }) {
                                            Text("Cerrar", color = MaterialTheme.colorScheme.onErrorContainer)
                                        }
                                    }
                                    if (!localDebugToken.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", localDebugToken))
                                                Toast.makeText(
                                                    context,
                                                    "Token debug copiado. Regístralo en Firebase App Check o GitHub Secrets.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Key,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Copiar token de depuración",
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (mode) {
                        InChatAiMode.SUMMARY -> {
                            // Message context summary pill
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forum,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (summarizableMessages.isEmpty()) {
                                            "Envía al menos un mensaje en este chat para resumirlo."
                                        } else {
                                            "${summarizableMessages.size} mensajes listos para analizar en esta conversación"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            VybPrimaryGradientButton(
                                text = if (uiState.summaryResult != null || savedSummary != null) {
                                    "Actualizar resumen ahora"
                                } else {
                                    "Resumir conversación ahora"
                                },
                                enabled = summarizableMessages.isNotEmpty(),
                                isLoading = uiState.isToolLoading,
                                onClick = { assistantViewModel.summarizeMessages(modelChoice, summarizableMessages) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "inchat_summary_generate_button"
                            )

                            val activeSummary = uiState.summaryResult ?: savedSummary
                            activeSummary?.let { summary ->
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        if (summary.topic.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = summary.topic,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Main executive summary sub-card
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "PUNTO PRINCIPAL",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                Text(
                                                    text = summary.mainPoint,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 22.sp
                                                )
                                            }
                                        }

                                        if (summary.decisions.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "DECISIONES ACORDADAS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = vybColors.sageGreen,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                summary.decisions.forEach { d ->
                                                    Row(
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            tint = vybColors.sageGreen,
                                                            modifier = Modifier
                                                                .padding(top = 2.dp)
                                                                .size(16.dp)
                                                        )
                                                        Text(
                                                            text = d,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            lineHeight = 20.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (summary.pendingTasks.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "PENDIENTES",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                                summary.pendingTasks.forEach { t ->
                                                    Row(
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.TaskAlt,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier
                                                                .padding(top = 2.dp)
                                                                .size(16.dp)
                                                        )
                                                        Text(
                                                            text = t,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            lineHeight = 20.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(
                                            thickness = 0.75.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    onSaveLocalSummary(summary)
                                                    Toast.makeText(
                                                        context,
                                                        "Resumen guardado solo para tu vista.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    onDismiss()
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.BookmarkBorder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Solo para mí",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    onShareSummary(summary)
                                                    onDismiss()
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("inchat_summary_share_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Compartir aquí",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        InChatAiMode.TONE -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "TU BORRADOR",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${toneDraft.length}/600",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedTextField(
                                        value = toneDraft,
                                        onValueChange = { toneDraft = it.take(600) },
                                        placeholder = {
                                            Text("Ej. No puedo llegar hoy, mejor lo vemos mañana...")
                                        },
                                        minLines = 3,
                                        maxLines = 5,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("inchat_tone_input"),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                }
                            }

                            VybPrimaryGradientButton(
                                text = "Generar 3 estilos",
                                isLoading = uiState.isToolLoading,
                                enabled = toneDraft.isNotBlank(),
                                onClick = { assistantViewModel.generateToneVariants(modelChoice, toneDraft) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "inchat_tone_generate_button"
                            )

                            uiState.toneVariants?.let { tones ->
                                val toneCards = listOf(
                                    ToneCardStyle(
                                        title = "Formal",
                                        subtitle = "Cortés y profesional",
                                        content = tones.formal,
                                        icon = Icons.Filled.WorkOutline,
                                        accentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    ToneCardStyle(
                                        title = "Casual y cercano",
                                        subtitle = "Natural y amigable",
                                        content = tones.casual,
                                        icon = Icons.Filled.SentimentSatisfied,
                                        accentColor = vybColors.sageGreen
                                    ),
                                    ToneCardStyle(
                                        title = "Directo",
                                        subtitle = "Claro y conciso",
                                        content = tones.direct,
                                        icon = Icons.Filled.Bolt,
                                        accentColor = MaterialTheme.colorScheme.secondary
                                    )
                                )
                                toneCards.forEach { card ->
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            card.accentColor.copy(alpha = 0.30f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(card.accentColor.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = card.icon,
                                                        contentDescription = null,
                                                        tint = card.accentColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = card.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = card.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("VYB Tono", card.content))
                                                        Toast.makeText(context, "Texto copiado", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.ContentCopy,
                                                        contentDescription = "Copiar texto",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = card.content,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 22.sp,
                                                    modifier = Modifier.padding(14.dp)
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        onPutToneInDraft(card.content)
                                                        onDismiss()
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.EditNote,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        "Al borrador",
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Button(
                                                    onClick = {
                                                        onSendTextToChat(card.content)
                                                        onDismiss()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = card.accentColor,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Enviar", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        InChatAiMode.RECEIPT -> {
                            Text("Dividir entre personas:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3, 4, 5, 6).forEach { count ->
                                    FilterChip(
                                        selected = receiptPeopleCount == count,
                                        onClick = { receiptPeopleCount = count },
                                        label = { Text("$count ${if (count == 1) "persona" else "personas"}") }
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    receiptPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("inchat_receipt_pick_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (receiptUri == null) "Seleccionar foto de factura" else "Elegir otra imagen",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (uiState.isToolLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Leyendo montos de la factura...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            uiState.scannedReceipt?.let { receipt ->
                                val totalColones = customTotalOverride.toLongOrNull() ?: receipt.totalColones
                                val perPerson = ((totalColones + receiptPeopleCount.coerceAtLeast(1) - 1) / receiptPeopleCount.coerceAtLeast(1)).coerceAtLeast(1L)

                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = vybColors.sinpeContainer),
                                    border = BorderStroke(1.25.dp, vybColors.sageGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = vybColors.sageGreen)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = receipt.merchant,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text("Concepto: ${receipt.concept}", style = MaterialTheme.typography.bodySmall)
                                        OutlinedTextField(
                                            value = customTotalOverride,
                                            onValueChange = { customTotalOverride = it.filter { c -> c.isDigit() } },
                                            label = { Text("Monto total (₡)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "Cuota por persona: ${formatColones(perPerson)}",
                                            style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                            color = vybColors.sageGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(
                                            onClick = {
                                                onSendSinpeFromReceipt(
                                                    totalColones,
                                                    receiptPeopleCount,
                                                    "${receipt.merchant} · ${receipt.concept}"
                                                )
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = vybColors.sageGreen,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("inchat_receipt_send_bill_split_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Enviar división de cuenta", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }

                        InChatAiMode.QUICK_CHAT -> {
                            val lastBotEntry = uiState.entries.lastOrNull { !it.isUser && it.id != "welcome" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = quickPromptInput,
                                    onValueChange = { quickPromptInput = it },
                                    label = { Text("Tu consulta @vyb") },
                                    placeholder = { Text("Ej. Redacta una invitación amable...") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (!uiState.isStreaming && quickPromptInput.isNotBlank()) {
                                            assistantViewModel.sendChatMessage(
                                                context = context,
                                                modelChoice = modelChoice,
                                                prompt = quickPromptInput,
                                                privateAreaLabel = privateAreaLabel
                                            )
                                        }
                                    },
                                    enabled = !uiState.isStreaming && quickPromptInput.isNotBlank(),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(VybGradientBrush)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Consultar", tint = Color.White)
                                }
                            }

                            lastBotEntry?.let { entry ->
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (entry.isStreaming && entry.text.isBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                Text("Pensando...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        } else {
                                            Text(
                                                text = entry.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                lineHeight = 22.sp
                                            )
                                            if (!entry.isStreaming && entry.text.isNotBlank()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                            cm.setPrimaryClip(ClipData.newPlainText("Asistente VYB", entry.text))
                                                            Toast.makeText(context, "Respuesta copiada", Toast.LENGTH_SHORT).show()
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                    ) {
                                                        Text("Copiar", maxLines = 1, softWrap = false)
                                                    }
                                                    Button(
                                                        onClick = {
                                                            onSendTextToChat(entry.text)
                                                            onDismiss()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = VybElectricBlue,
                                                            contentColor = Color.White
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                    ) {
                                                        Text("Enviar aquí", maxLines = 1, softWrap = false)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
