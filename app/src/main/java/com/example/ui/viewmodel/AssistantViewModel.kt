package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaUtils
import com.example.data.model.AiModelChoice
import com.example.data.model.AiTargetLanguage
import com.example.data.model.AiTranslationResult
import com.example.data.model.AiVoiceTranscription
import com.example.data.model.AssistantChatEntry
import com.example.data.model.ChatCopilotSuggestions
import com.example.data.model.ChatMessage
import com.example.data.model.DraftRewriteMode
import com.example.data.model.ScannedReceipt
import com.example.data.model.StrategistAnalysis
import com.example.data.model.StructuredChatSummary
import com.example.data.model.ToneVariants
import com.example.data.repository.AiRepository
import com.example.ui.components.GoogleAiAccessHelper
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private const val TAG = "AssistantViewModel"

data class AssistantUiState(
    val entries: List<AssistantChatEntry> = listOf(
        AssistantChatEntry(
            id = "welcome",
            isUser = false,
            text = "Elige una herramienta o escríbeme directo abajo.",
            timestampLabel = "Ahora"
        )
    ),
    val isStreaming: Boolean = false,
    val isToolLoading: Boolean = false,
    val activeModelNotice: String? = null,
    val lastFailedPrompt: String? = null,
    val lastFailedImageUri: Uri? = null,
    val summaryResult: StructuredChatSummary? = null,
    val toneVariants: ToneVariants? = null,
    val scannedReceipt: ScannedReceipt? = null,
    val errorMessage: String? = null,
    val isStrategistLoading: Boolean = false,
    val strategistResult: StrategistAnalysis? = null,
    val strategistError: String? = null,
    val translationsByMessageId: Map<String, AiTranslationResult> = emptyMap(),
    val translatingMessageIds: Set<String> = emptySet(),
    val translationErrorsByMessageId: Map<String, String> = emptyMap(),
    val transcriptionsByMessageId: Map<String, AiVoiceTranscription> = emptyMap(),
    val transcribingMessageIds: Set<String> = emptySet(),
    val transcriptionErrorsByMessageId: Map<String, String> = emptyMap(),
    val isCopilotLoading: Boolean = false,
    val copilotSuggestions: ChatCopilotSuggestions? = null,
    val copilotError: String? = null,
    val isRewritingDraft: Boolean = false
)

class AssistantViewModel(
    private val aiRepository: AiRepository = AiRepository(),
    private val isGoogleLinkedProvider: () -> Boolean = { GoogleAiAccessHelper.isGoogleLinked() }
) : ViewModel() {

    private fun requireGoogleLinkedForAi(): Boolean {
        if (isGoogleLinkedProvider()) return true
        _uiState.update {
            it.copy(
                errorMessage = "Vincula tu cuenta de Google para activar las funciones de Gemini IA."
            )
        }
        return false
    }

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val history = mutableListOf<Content>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("America/Costa_Rica")
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private var strategistVariationCounter: Int = 0

    fun clearTools() {
        _uiState.update {
            it.copy(summaryResult = null, toneVariants = null, scannedReceipt = null, errorMessage = null)
        }
    }

    fun clearStrategist() {
        strategistVariationCounter = 0
        _uiState.update {
            it.copy(
                isStrategistLoading = false,
                strategistResult = null,
                strategistError = null
            )
        }
    }

    fun analyzeChatForStrategist(
        modelChoice: AiModelChoice,
        messages: List<ChatMessage>,
        currentUserId: String,
        regenerate: Boolean = false
    ) {
        if (_uiState.value.isStrategistLoading) return
        if (!isGoogleLinkedProvider()) {
            _uiState.update {
                it.copy(
                    strategistError = "Vincula tu cuenta de Google para activar Estratega VYB."
                )
            }
            return
        }
        val formattedHistory = buildStrategistTranscript(messages, currentUserId)
        if (formattedHistory.isBlank()) {
            _uiState.update {
                it.copy(
                    isStrategistLoading = false,
                    strategistResult = null,
                    strategistError = "Aún no hay mensajes de texto suficientes en este chat para analizar la dinámica."
                )
            }
            return
        }
        val seed = if (regenerate) ++strategistVariationCounter else {
            strategistVariationCounter = 0
            0
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isStrategistLoading = true,
                    strategistError = null
                )
            }
            val res = aiRepository.analyzeChatDynamics(
                modelChoice = modelChoice,
                formattedHistory = formattedHistory,
                variationSeed = seed
            )
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isStrategistLoading = false,
                        strategistResult = res.getOrNull(),
                        strategistError = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isStrategistLoading = false,
                        strategistError = res.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo analizar la dinámica del chat."
                    )
                }
            }
        }
    }

    fun retryLastMessage(context: Context, modelChoice: AiModelChoice, privateAreaLabel: String?) {
        val prompt = _uiState.value.lastFailedPrompt ?: return
        val imageUri = _uiState.value.lastFailedImageUri
        _uiState.update { it.copy(lastFailedPrompt = null, lastFailedImageUri = null, errorMessage = null) }
        sendChatMessage(
            context = context,
            modelChoice = modelChoice,
            prompt = prompt,
            imageUri = imageUri,
            privateAreaLabel = privateAreaLabel
        )
    }

    fun sendChatMessage(
        context: Context,
        modelChoice: AiModelChoice,
        prompt: String,
        imageUri: Uri? = null,
        privateAreaLabel: String? = null
    ) {
        if (_uiState.value.isStreaming) return
        if (!requireGoogleLinkedForAi()) return
        val clean = prompt.trim()
        if (clean.isBlank() && imageUri == null) return

        viewModelScope.launch {
            val bitmap: Bitmap? = if (imageUri != null) {
                MediaUtils.decodeBitmapFromUri(context, imageUri, maxDim = 768)
            } else null

            val userEntry = AssistantChatEntry(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = if (bitmap != null && clean.isBlank()) "Analiza esta imagen" else clean,
                timestampLabel = timeFormat.format(Date())
            )
            val botId = UUID.randomUUID().toString()
            val botPlaceholder = AssistantChatEntry(
                id = botId,
                isUser = false,
                text = "",
                timestampLabel = timeFormat.format(Date()),
                isStreaming = true
            )

            _uiState.update {
                it.copy(
                    entries = it.entries + userEntry + botPlaceholder,
                    isStreaming = true,
                    errorMessage = null,
                    lastFailedPrompt = null,
                    lastFailedImageUri = null
                )
            }

            val effectivePrompt = clean.ifBlank {
                "Analiza esta imagen con claridad. Si es una factura o recibo, extrae comercio, detalle y monto total en colones (₡) y sugiere cómo dividir la cuenta."
            }
            var finalBotText = ""

            try {
                aiRepository.streamAssistantResponse(
                    modelChoice = modelChoice,
                    history = history.toList(),
                    prompt = effectivePrompt,
                    attachedImage = bitmap,
                    privateAreaLabel = privateAreaLabel
                ).collect { chunk ->
                    finalBotText = chunk.accumulatedText
                    val notice = if (chunk.usedFallback) {
                        "Respondiendo con respaldo automático"
                    } else null
                    _uiState.update { state ->
                        state.copy(
                            activeModelNotice = notice,
                            entries = state.entries.map {
                                if (it.id == botId) it.copy(text = chunk.accumulatedText) else it
                            }
                        )
                    }
                }

                if (finalBotText.isBlank()) {
                    throw IllegalStateException("El asistente no generó texto. Intenta nuevamente.")
                }

                history.add(content("user") { text(effectivePrompt) })
                history.add(content("model") { text(finalBotText) })
                if (history.size > 16) {
                    repeat(history.size - 16) { history.removeAt(0) }
                }

                _uiState.update { state ->
                    state.copy(
                        isStreaming = false,
                        entries = state.entries.map {
                            if (it.id == botId) it.copy(isStreaming = false) else it
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to receive assistant response", e)
                val errorText = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "No se pudo obtener respuesta en este momento. Verifica tu conexión."
                _uiState.update { state ->
                    state.copy(
                        isStreaming = false,
                        errorMessage = errorText,
                        lastFailedPrompt = clean,
                        lastFailedImageUri = imageUri,
                        entries = state.entries.mapNotNull { entry ->
                            when {
                                entry.id == botId && entry.text.isBlank() -> entry.copy(
                                    text = "No pude responder en este intento ($errorText). Toca «Reintentar» arriba para volver a enviarlo.",
                                    isStreaming = false
                                )
                                entry.id == botId -> entry.copy(isStreaming = false)
                                else -> entry
                            }
                        }
                    )
                }
            }
        }
    }

    fun summarizeMessages(modelChoice: AiModelChoice, messages: List<ChatMessage>) {
        if (!requireGoogleLinkedForAi()) return
        val transcript = buildSanitizedTranscript(messages)
        if (transcript.isBlank()) {
            _uiState.update { it.copy(errorMessage = "No hay mensajes suficientes en este chat para resumir.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isToolLoading = true, summaryResult = null, errorMessage = null) }
            val res = aiRepository.summarizeConversation(modelChoice, transcript)
            if (res.isSuccess) {
                _uiState.update { it.copy(isToolLoading = false, summaryResult = res.getOrNull()) }
            } else {
                _uiState.update {
                    it.copy(
                        isToolLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "No se pudo resumir el chat."
                    )
                }
            }
        }
    }

    companion object {
        fun sanitizeLine(raw: String, maxLen: Int): String {
            val cleaned = buildString(raw.length) {
                for (ch in raw) {
                    when {
                        ch == '\n' || ch == '\r' || ch == '\t' -> append(' ')
                        ch.code < 0x20 || ch.code == 0x7F -> Unit
                        else -> append(ch)
                    }
                }
            }
            return cleaned.replace(Regex("\\s+"), " ").trim().take(maxLen)
        }

        fun buildSanitizedTranscript(messages: List<ChatMessage>): String {
            return messages
                .filter { it.deletedForEveryone != true && it.text.isNotBlank() }
                .takeLast(60)
                .mapNotNull { msg ->
                    val sender = sanitizeLine(msg.senderName, 50).ifBlank { "Usuario" }
                    val text = sanitizeLine(msg.text, 500)
                    if (text.isBlank()) null else "$sender: $text"
                }
                .joinToString("\n")
                .take(8000)
        }

        fun buildStrategistTranscript(
            messages: List<ChatMessage>,
            currentUserId: String
        ): String {
            return messages
                .filter { it.deletedForEveryone != true && it.text.isNotBlank() }
                .takeLast(15)
                .mapNotNull { msg ->
                    val text = sanitizeLine(msg.text, 450)
                    if (text.isBlank()) return@mapNotNull null
                    val rolePrefix = if (msg.senderId == currentUserId) {
                        "[TÚ]"
                    } else {
                        val contactName = sanitizeLine(msg.senderName, 40).ifBlank { "Contacto" }
                        "[CONTACTO - $contactName]"
                    }
                    "$rolePrefix: $text"
                }
                .joinToString("\n")
                .take(6000)
        }
    }

    fun generateToneVariants(modelChoice: AiModelChoice, draft: String) {
        if (!requireGoogleLinkedForAi()) return
        if (draft.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Escribe un borrador primero para transformarlo.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isToolLoading = true, toneVariants = null, errorMessage = null) }
            val res = aiRepository.rewriteTones(modelChoice, draft.trim())
            if (res.isSuccess) {
                _uiState.update { it.copy(isToolLoading = false, toneVariants = res.getOrNull()) }
            } else {
                _uiState.update {
                    it.copy(
                        isToolLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "No se pudieron generar los tonos."
                    )
                }
            }
        }
    }

    fun scanReceipt(context: Context, modelChoice: AiModelChoice, imageUri: Uri, peopleCount: Int) {
        if (!requireGoogleLinkedForAi()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isToolLoading = true, scannedReceipt = null, errorMessage = null) }
            val bitmap = MediaUtils.decodeBitmapFromUri(context, imageUri, maxDim = 1024)
            if (bitmap == null) {
                _uiState.update { it.copy(isToolLoading = false, errorMessage = "No se pudo leer la imagen de la factura.") }
                return@launch
            }
            val res = aiRepository.scanReceiptForSinpe(modelChoice, bitmap, peopleCount)
            if (res.isSuccess) {
                _uiState.update { it.copy(isToolLoading = false, scannedReceipt = res.getOrNull()) }
            } else {
                _uiState.update {
                    it.copy(
                        isToolLoading = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "No se pudo escanear la factura."
                    )
                }
            }
        }
    }

    fun translateChatMessage(
        modelChoice: AiModelChoice,
        messageId: String,
        text: String,
        targetLanguage: AiTargetLanguage = AiTargetLanguage.SPANISH
    ) {
        if (messageId.isBlank() || text.isBlank()) return
        if (!isGoogleLinkedProvider()) {
            _uiState.update {
                it.copy(
                    translationErrorsByMessageId = it.translationErrorsByMessageId +
                        (messageId to "Vincula tu cuenta de Google para usar Traducción IA.")
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    translatingMessageIds = it.translatingMessageIds + messageId,
                    translationErrorsByMessageId = it.translationErrorsByMessageId - messageId
                )
            }
            val res = aiRepository.translateMessage(modelChoice, text, targetLanguage)
            if (res.isSuccess) {
                val translation = res.getOrThrow()
                _uiState.update {
                    it.copy(
                        translatingMessageIds = it.translatingMessageIds - messageId,
                        translationsByMessageId = it.translationsByMessageId + (messageId to translation)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        translatingMessageIds = it.translatingMessageIds - messageId,
                        translationErrorsByMessageId = it.translationErrorsByMessageId +
                            (messageId to (res.exceptionOrNull()?.localizedMessage ?: "No se pudo traducir."))
                    )
                }
            }
        }
    }

    fun dismissMessageTranslation(messageId: String) {
        _uiState.update {
            it.copy(
                translationsByMessageId = it.translationsByMessageId - messageId,
                translationErrorsByMessageId = it.translationErrorsByMessageId - messageId,
                translatingMessageIds = it.translatingMessageIds - messageId
            )
        }
    }

    fun transcribeVoiceNoteMessage(
        modelChoice: AiModelChoice,
        messageId: String,
        loadAudioBytes: suspend () -> Pair<String, ByteArray>?
    ) {
        if (messageId.isBlank() || messageId in _uiState.value.transcribingMessageIds) return
        if (!isGoogleLinkedProvider()) {
            _uiState.update {
                it.copy(
                    transcriptionErrorsByMessageId = it.transcriptionErrorsByMessageId +
                        (messageId to "Vincula tu cuenta de Google para transcribir audios con IA.")
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    transcribingMessageIds = it.transcribingMessageIds + messageId,
                    transcriptionErrorsByMessageId = it.transcriptionErrorsByMessageId - messageId
                )
            }
            val loaded = runCatching { loadAudioBytes() }.getOrNull()
            if (loaded == null || loaded.second.isEmpty()) {
                _uiState.update {
                    it.copy(
                        transcribingMessageIds = it.transcribingMessageIds - messageId,
                        transcriptionErrorsByMessageId = it.transcriptionErrorsByMessageId +
                            (messageId to "No se pudo descargar el audio para transcribir.")
                    )
                }
                return@launch
            }
            val res = aiRepository.transcribeVoiceNote(
                modelChoice = modelChoice,
                audioBytes = loaded.second,
                mimeType = loaded.first
            )
            if (res.isSuccess) {
                val result = res.getOrThrow()
                _uiState.update {
                    it.copy(
                        transcribingMessageIds = it.transcribingMessageIds - messageId,
                        transcriptionsByMessageId = it.transcriptionsByMessageId + (messageId to result)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        transcribingMessageIds = it.transcribingMessageIds - messageId,
                        transcriptionErrorsByMessageId = it.transcriptionErrorsByMessageId +
                            (messageId to (res.exceptionOrNull()?.localizedMessage ?: "No se pudo transcribir la nota."))
                    )
                }
            }
        }
    }

    fun loadChatCopilot(
        modelChoice: AiModelChoice,
        messages: List<ChatMessage>,
        currentUserId: String
    ) {
        if (_uiState.value.isCopilotLoading) return
        if (!isGoogleLinkedProvider()) {
            _uiState.update {
                it.copy(copilotError = "Vincula tu cuenta de Google para usar Copiloto VYB.")
            }
            return
        }
        val transcript = buildStrategistTranscript(messages, currentUserId)
        if (transcript.isBlank()) {
            _uiState.update {
                it.copy(copilotError = "Aún no hay mensajes recientes en esta conversación.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCopilotLoading = true, copilotError = null) }
            val res = aiRepository.generateChatCopilotSuggestions(modelChoice, transcript)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        isCopilotLoading = false,
                        copilotSuggestions = res.getOrNull(),
                        copilotError = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isCopilotLoading = false,
                        copilotError = res.exceptionOrNull()?.localizedMessage ?: "No se pudo analizar el chat."
                    )
                }
            }
        }
    }

    fun rewriteComposerDraft(
        modelChoice: AiModelChoice,
        draftText: String,
        mode: DraftRewriteMode,
        onRewritten: (String) -> Unit
    ) {
        if (_uiState.value.isRewritingDraft || draftText.isBlank()) return
        if (!isGoogleLinkedProvider()) {
            _uiState.update {
                it.copy(copilotError = "Vincula tu cuenta de Google para reescribir borradores con IA.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRewritingDraft = true, copilotError = null) }
            val res = aiRepository.rewriteDraft(modelChoice, draftText, mode)
            _uiState.update { it.copy(isRewritingDraft = false) }
            if (res.isSuccess) {
                res.getOrNull()?.let(onRewritten)
            } else {
                _uiState.update {
                    it.copy(
                        copilotError = res.exceptionOrNull()?.localizedMessage ?: "No se pudo reescribir el borrador."
                    )
                }
            }
        }
    }
}
