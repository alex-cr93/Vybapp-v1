package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.example.core.trySwitchReleaseAppCheckProvider
import com.example.data.model.AiModelChoice
import com.example.data.model.ScannedReceipt
import com.example.data.model.StructuredChatSummary
import com.example.data.model.ToneVariants
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "AiRepository"
private const val MAX_HISTORY_TURNS = 8
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val STRUCTURED_JSON_MAX_OUTPUT_TOKENS = 4096

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)
private val APP_CHECK_ERROR_PHRASES = listOf(
    "app check",
    "appcheck",
    "attestation",
    "recaptcha",
    "play integrity",
    "playintegrity",
    "placeholder token"
)

data class AssistantStreamChunk(
    val accumulatedText: String,
    val usedFallback: Boolean
)

class AiRepository(
    private val releaseAppCheckFallback: suspend () -> Boolean = { trySwitchReleaseAppCheckProvider() },
    private val isDebugBuild: Boolean = BuildConfig.DEBUG
) {

    private val chatModels = ConcurrentHashMap<String, GenerativeModel>()

    private val systemPromptContent by lazy {
        content {
            text(
                "Eres Asistente VYB, el asistente integrado en VYB. " +
                    "Responde siempre en español neutral, claro y cercano usando 'tú' (nunca 'vos'). " +
                    "Sé directo, práctico y conciso, y si conoces la zona privada aproximada del usuario, " +
                    "úsala de forma discreta solo cuando aporte valor a una recomendación local."
            )
        }
    }

    private fun thinkingLevelForModel(modelId: String): ThinkingLevel =
        if (modelId.contains("flash-lite", ignoreCase = true)) {
            ThinkingLevel.MINIMAL
        } else {
            // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
            ThinkingLevel.LOW
        }

    private fun collectErrorMessageChain(error: Throwable?): String {
        if (error == null) return ""
        val parts = mutableListOf<String>()
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 4) {
            val msg = current.localizedMessage ?: current.message
            if (!msg.isNullOrBlank() && parts.none { it.equals(msg, ignoreCase = true) }) {
                parts.add(msg)
            }
            current = current.cause
            depth++
        }
        return parts.joinToString(" | ")
    }

    internal fun isAppCheckFailure(error: Throwable?): Boolean {
        val combined = collectErrorMessageChain(error).lowercase()
        if (combined.isBlank()) return false
        return APP_CHECK_ERROR_PHRASES.any { phrase -> phrase in combined } ||
            ("403" in combined && ("firebaseappcheck" in combined || "token" in combined || "forbidden" in combined))
    }

    private fun isTransientAiFailure(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val message = collectErrorMessageChain(e).lowercase()
        if (e is ServerException) {
            if (isAppCheckFailure(e) || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun getOrCreateChatModel(modelId: String): GenerativeModel =
        chatModels.getOrPut(modelId) {
            val level = thinkingLevelForModel(modelId)
            Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.65f
                    maxOutputTokens = 2048
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                systemInstruction = systemPromptContent
            )
        }

    fun streamAssistantResponse(
        modelChoice: AiModelChoice,
        history: List<Content>,
        prompt: String,
        attachedImage: Bitmap?,
        privateAreaLabel: String?
    ): Flow<AssistantStreamChunk> = flow {
        val contextPrefix = if (!privateAreaLabel.isNullOrBlank()) {
            "[Zona local: $privateAreaLabel] "
        } else ""

        val userContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(contextPrefix + prompt)
        }

        val recentHistory = if (history.size > MAX_HISTORY_TURNS) {
            history.takeLast(MAX_HISTORY_TURNS)
        } else {
            history
        }

        val candidates = listOf(modelChoice.modelId, modelChoice.fallbackModelId).distinct()
        var lastError: Throwable? = null
        var attemptedReleaseProviderFallback = false

        var index = 0
        while (index < candidates.size) {
            val modelId = candidates[index]
            val isFallback = index > 0
            val attemptTimeout = if (isFallback) FALLBACK_TIMEOUT_MS else PRIMARY_TIMEOUT_MS
            val accumulated = StringBuilder()
            try {
                val model = getOrCreateChatModel(modelId)
                val chat = model.startChat(history = recentHistory)

                withTimeout(attemptTimeout) {
                    chat.sendMessageStream(userContent).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(
                                AssistantStreamChunk(
                                    accumulatedText = accumulated.toString(),
                                    usedFallback = isFallback
                                )
                            )
                        }
                    }

                    if (accumulated.isBlank()) {
                        val fallbackUnary = chat.sendMessage(userContent).text.orEmpty()
                        if (fallbackUnary.isNotBlank()) {
                            accumulated.append(fallbackUnary)
                            emit(
                                AssistantStreamChunk(
                                    accumulatedText = accumulated.toString(),
                                    usedFallback = isFallback
                                )
                            )
                        }
                    }
                }

                if (accumulated.isNotBlank()) {
                    return@flow
                }
                lastError = IllegalStateException("El asistente no generó texto en este intento.")
                index++
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Assistant timed out on candidate index=$index after ${attemptTimeout}ms", e)
                lastError = IllegalStateException("La respuesta tardó más de lo esperado.")
                index++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Assistant failed on candidate index=$index: ${e.message}", e)
                if (!isDebugBuild && !attemptedReleaseProviderFallback && isAppCheckFailure(e)) {
                    attemptedReleaseProviderFallback = true
                    chatModels.clear()
                    if (releaseAppCheckFallback()) {
                        continue
                    }
                }
                if (!isTransientAiFailure(e)) {
                    throw IllegalStateException(formatAiError(e), e)
                }
                lastError = e
                index++
            }
        }

        throw IllegalStateException(formatAiError(lastError))
    }

    internal fun formatAiError(error: Throwable?): String {
        val raw = collectErrorMessageChain(error)
        runCatching { Log.e(TAG, "Formatting AI error (${error?.javaClass?.simpleName}): $raw", error) }
        val isAppCheck = isAppCheckFailure(error)
        return when {
            raw.contains("404", ignoreCase = true) || raw.contains("not found", ignoreCase = true) ->
                "El servicio de IA no respondió ahora. Inténtalo de nuevo en unos segundos."
            isAppCheck && isDebugBuild ->
                "No se pudo verificar App Check en modo depuración. Copia el token de depuración abajo y regístralo en Firebase Console → App Check."
            isAppCheck && !isDebugBuild ->
                "No se pudo verificar la seguridad de esta compilación (App Check). Comprueba tu conexión o verifica en Firebase Console que el SHA-256 de tu firma Release esté registrado en App Check."
            raw.contains("403", ignoreCase = true) ->
                "El servicio de Gemini IA rechazó la solicitud (403). Revisa tu conexión e inténtalo nuevamente en unos momentos."
            raw.contains("429", ignoreCase = true) || raw.contains("quota", ignoreCase = true) || raw.contains("resource exhausted", ignoreCase = true) ->
                "El asistente está recibiendo muchas consultas en este momento. Intenta en unos segundos."
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("network", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ||
                raw.contains("tardó", ignoreCase = true) ->
                "La conexión está lenta o inestable. Revisa tu red e intenta otra vez."
            raw.contains("gemini", ignoreCase = true) || raw.contains("flash", ignoreCase = true) || raw.contains("hydrogen", ignoreCase = true) ->
                "No se pudo completar la respuesta en este momento. Inténtalo de nuevo."
            raw.isNotBlank() -> raw
            else -> "No se pudo obtener respuesta del asistente. Inténtalo de nuevo."
        }
    }

    private suspend fun <T> withModelFallback(
        modelChoice: AiModelChoice,
        block: suspend (modelId: String) -> T
    ): Result<T> {
        val candidates = listOf(modelChoice.modelId, modelChoice.fallbackModelId).distinct()
        var lastError: Throwable? = null
        var attemptedReleaseProviderFallback = false
        var index = 0
        while (index < candidates.size) {
            val modelId = candidates[index]
            val attemptTimeout = if (index > 0) FALLBACK_TIMEOUT_MS else PRIMARY_TIMEOUT_MS
            try {
                val res = withTimeout(attemptTimeout) { block(modelId) }
                return Result.success(res)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "AI tool timed out on candidate index=$index after ${attemptTimeout}ms", e)
                lastError = IllegalStateException("La solicitud tardó más de lo esperado.")
                index++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI tool failed on candidate index=$index: ${e.message}", e)
                if (!isDebugBuild && !attemptedReleaseProviderFallback && isAppCheckFailure(e)) {
                    attemptedReleaseProviderFallback = true
                    chatModels.clear()
                    if (releaseAppCheckFallback()) {
                        continue
                    }
                }
                if (!isTransientAiFailure(e)) {
                    return Result.failure(IllegalStateException(formatAiError(e), e))
                }
                lastError = e
                index++
            }
        }
        return Result.failure(IllegalStateException(formatAiError(lastError)))
    }

    private suspend fun streamStructuredJson(model: GenerativeModel, prompt: Content): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        val streamed = buffer.toString().trim()
        if (streamed.isNotEmpty()) return streamed
        return model.generateContent(prompt).text.orEmpty().trim()
    }

    internal fun parseJsonObjectPayload(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val candidate = if (start >= 0 && end > start) {
            cleaned.substring(start, end + 1)
        } else {
            cleaned
        }
        return JSONObject(candidate)
    }

    suspend fun summarizeConversation(
        modelChoice: AiModelChoice,
        transcript: String
    ): Result<StructuredChatSummary> {
        val schema = Schema.obj(
            properties = mapOf(
                "temaPrincipal" to Schema.string("Tema principal breve de la conversación en máximo 6 palabras"),
                "loPrincipal" to Schema.string("Resumen breve de lo principal tratado en el chat"),
                "decisionesTomadas" to Schema.array(
                    items = Schema.string(),
                    description = "Lista corta de decisiones concretas acordadas"
                ),
                "tareasPendientes" to Schema.array(
                    items = Schema.string(),
                    description = "Tareas pendientes incluyendo el nombre del responsable cuando exista"
                )
            )
        )
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.35f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text(
                        "Resume de forma breve y clara esta conversación en español neutral (tú), extrayendo el tema principal (máximo 6 palabras), lo principal, decisiones y pendientes:\n\n$transcript"
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se recibió contenido para resumir.")
            val json = parseJsonObjectPayload(raw)
            val topic = json.optString("temaPrincipal", "").trim().take(80)
            val main = json.optString("loPrincipal", "Sin resumen disponible.").ifBlank { "Sin resumen disponible." }
            val decisionsArr = json.optJSONArray("decisionesTomadas")
            val decisions = if (decisionsArr != null) {
                (0 until decisionsArr.length()).mapNotNull { decisionsArr.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList()
            val tasksArr = json.optJSONArray("tareasPendientes")
            val tasks = if (tasksArr != null) {
                (0 until tasksArr.length()).mapNotNull { tasksArr.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList()

            StructuredChatSummary(
                mainPoint = main,
                decisions = decisions,
                pendingTasks = tasks,
                topic = topic
            )
        }
    }

    suspend fun rewriteTones(
        modelChoice: AiModelChoice,
        draft: String
    ): Result<ToneVariants> {
        val schema = Schema.obj(
            properties = mapOf(
                "formal" to Schema.string("Versión formal y cordial en español neutral"),
                "casual" to Schema.string("Versión casual, amable y cercana usando tú"),
                "directo" to Schema.string("Versión breve, clara y directa al punto")
            )
        )
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.45f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text("Reescribe este mensaje en 3 variantes naturales en español neutral:\n\n\"$draft\"")
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se generaron opciones de tono.")
            val json = parseJsonObjectPayload(raw)
            val formal = json.optString("formal", "").trim().ifBlank { draft }
            val casual = json.optString("casual", "").trim().ifBlank { draft }
            val direct = json.optString("directo", "").trim().ifBlank { draft }
            ToneVariants(
                formal = formal,
                casual = casual,
                direct = direct
            )
        }
    }

    suspend fun scanReceiptForSinpe(
        modelChoice: AiModelChoice,
        receiptImage: Bitmap,
        peopleCount: Int
    ): Result<ScannedReceipt> {
        val schema = Schema.obj(
            properties = mapOf(
                "comercio" to Schema.string("Nombre del comercio o establecimiento"),
                "concepto" to Schema.string("Resumen corto del consumo o factura"),
                "totalColones" to Schema.integer("Monto total en colones costarricenses (entero)"),
                "personasSugeridas" to Schema.integer("Número sugerido de personas para dividir")
            )
        )
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.25f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    image(receiptImage)
                    text(
                        "Lee este recibo y extrae comercio, concepto breve y monto total entero en colones (₡). " +
                            "Usa el total final si incluye impuesto o servicio. Personas: $peopleCount."
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se pudo interpretar la imagen del recibo.")
            val json = parseJsonObjectPayload(raw)
            ScannedReceipt(
                merchant = json.optString("comercio", "Factura").ifBlank { "Factura" },
                concept = json.optString("concepto", "Cuenta compartida").ifBlank { "Cuenta compartida" },
                totalColones = json.optLong("totalColones", 0L).coerceAtLeast(1L),
                suggestedPeople = peopleCount.coerceIn(1, 50)
            )
        }
    }
}
