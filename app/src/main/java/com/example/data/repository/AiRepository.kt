package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.example.core.recordAiFailureDiagnostic
import com.example.core.recordAiSuccessDiagnostic
import com.example.core.trySwitchReleaseAppCheckProvider
import com.example.data.model.AiModelChoice
import com.example.data.model.AiTargetLanguage
import com.example.data.model.AiTranslationResult
import com.example.data.model.AiVoiceTranscription
import com.example.data.model.ChatCopilotSuggestions
import com.example.data.model.DraftRewriteMode
import com.example.data.model.ExtractedChatAction
import com.example.data.model.ScannedReceipt
import com.example.data.model.StrategistAnalysis
import com.example.data.model.StrategistOption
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
                    recordAiSuccessDiagnostic()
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
        if (raw.isNotBlank()) {
            recordAiFailureDiagnostic(raw)
        }
        runCatching { Log.e(TAG, "Formatting AI error (${error?.javaClass?.simpleName}): $raw", error) }
        val isAppCheck = isAppCheckFailure(error)
        return when {
            raw.contains("404", ignoreCase = true) || raw.contains("not found", ignoreCase = true) ->
                "El servicio de IA no respondió ahora. Inténtalo de nuevo en unos segundos."
            isAppCheck && isDebugBuild ->
                "No se pudo verificar App Check en modo depuración. Copia el token de depuración abajo y regístralo en Firebase Console → App Check."
            isAppCheck && !isDebugBuild ->
                "App Check bloqueó la solicitud IA en esta compilación Release. Verifica en Firebase Console → App Check → Apps que tu SHA-256 esté registrado en Play Integrity o que reCAPTCHA Enterprise pertenezca al mismo proyecto (no solo en Configuración del proyecto)."
            raw.contains("403", ignoreCase = true) ->
                "El servicio de Gemini IA rechazó la solicitud (403). Verifica App Check en Firebase Console → App Check → Apps e inténtalo nuevamente."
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
                recordAiSuccessDiagnostic()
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

    private val strategistSystemInstruction by lazy {
        content {
            text(
                """
Eres un estratega experto en psicología de la comunicación y dinámicas interpersonales. Analiza el historial de este chat, detecta el tono real, la intención oculta y si la otra persona está intentando generar culpa, probar límites o manipular la conversación. Responde ÚNICAMENTE en formato JSON válido con esta estructura exacta:
{
  "analisis": "Resumen directo en máximo 2 líneas de lo que realmente está pasando en la dinámica de la conversación.",
  "opciones": [
    {
      "tipo": "desapego",
      "enfoque": "DESAPEGO SERENO",
      "respuesta": "Texto exacto listo para enviar, natural y humano, sin sonar robótico.",
      "estrategia": "Explicación de 1 línea de por qué esta respuesta te da el control."
    },
    {
      "tipo": "inversion",
      "enfoque": "INVERSIÓN TÁCTICA",
      "respuesta": "Texto exacto listo para enviar.",
      "estrategia": "Explicación de 1 línea."
    },
    {
      "tipo": "limite",
      "enfoque": "LÍMITE FIRME",
      "respuesta": "Texto exacto listo para enviar.",
      "estrategia": "Explicación de 1 línea."
    }
  ]
}
Las 3 opciones deben cubrir siempre estos 3 enfoques:
1) Desapego Sereno: desactiva reproches o drama con calma, sin justificarse ni disculparse.
2) Inversión Táctica: devuelve la carga emocional o la pregunta de forma neutra para exigir claridad.
3) Límite Firme: corta la dinámica reactiva de inmediato y marca espacio propio.
                """.trimIndent()
            )
        }
    }

    suspend fun analyzeChatDynamics(
        modelChoice: AiModelChoice,
        formattedHistory: String,
        variationSeed: Int = 0
    ): Result<StrategistAnalysis> {
        val optionSchema = Schema.obj(
            properties = mapOf(
                "tipo" to Schema.enumeration(
                    values = listOf("desapego", "inversion", "limite"),
                    description = "Identificador del enfoque táctico"
                ),
                "enfoque" to Schema.string("Título corto en mayúsculas del enfoque"),
                "respuesta" to Schema.string("Texto exacto listo para enviar, natural y humano"),
                "estrategia" to Schema.string("Explicación en 1 línea de por qué esta respuesta da el control")
            )
        )
        val schema = Schema.obj(
            properties = mapOf(
                "analisis" to Schema.string("Resumen directo en máximo 2 líneas de lo que pasa en la dinámica"),
                "opciones" to Schema.array(
                    items = optionSchema,
                    description = "Exactamente 3 opciones tácticas: desapego, inversion y limite"
                )
            )
        )
        val isRegeneration = variationSeed > 0
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = if (isRegeneration) 0.85f else 0.55f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                systemInstruction = strategistSystemInstruction
            )
            val regenerationDirective = if (isRegeneration) {
                "\n\nNota: Esta es una regeneración (#$variationSeed). Propón 3 respuestas completamente nuevas, frescas y distintas en redacción, manteniendo exactamente los 3 enfoques."
            } else {
                ""
            }
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text(
                        "Historial reciente del chat (los mensajes marcados como [TÚ] son del usuario y los marcados como [CONTACTO] son de la otra persona):\n\n$formattedHistory$regenerationDirective"
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se recibió análisis de la conversación.")
            val json = parseJsonObjectPayload(raw)
            val analisis = json.optString("analisis", "").trim()
            if (analisis.isBlank()) {
                throw IllegalStateException("El análisis estratégico llegó incompleto. Intenta nuevamente.")
            }
            val optionsArray = json.optJSONArray("opciones")
                ?: throw IllegalStateException("No se generaron opciones estratégicas. Intenta nuevamente.")

            val parsedOptions = mutableListOf<StrategistOption>()
            for (i in 0 until optionsArray.length()) {
                val obj = optionsArray.optJSONObject(i) ?: continue
                val rawTipo = obj.optString("tipo", "").trim().lowercase()
                val normalizedTipo = when {
                    rawTipo.contains("desapego") -> "desapego"
                    rawTipo.contains("inver") -> "inversion"
                    rawTipo.contains("limit") || rawTipo.contains("límit") -> "limite"
                    else -> when (i) {
                        0 -> "desapego"
                        1 -> "inversion"
                        else -> "limite"
                    }
                }
                val defaultEnfoque = when (normalizedTipo) {
                    "desapego" -> "DESAPEGO SERENO"
                    "inversion" -> "INVERSIÓN TÁCTICA"
                    else -> "LÍMITE FIRME"
                }
                val enfoque = obj.optString("enfoque", "").trim().uppercase().ifBlank { defaultEnfoque }
                val respuesta = obj.optString("respuesta", "").trim()
                val estrategia = obj.optString("estrategia", "").trim()
                if (respuesta.isNotBlank()) {
                    parsedOptions.add(
                        StrategistOption(
                            tipo = normalizedTipo,
                            enfoque = enfoque,
                            respuesta = respuesta,
                            estrategia = estrategia
                        )
                    )
                }
            }
            if (parsedOptions.isEmpty()) {
                throw IllegalStateException("No se pudieron interpretar las opciones de respuesta.")
            }
            val order = mapOf("desapego" to 0, "inversion" to 1, "limite" to 2)
            val orderedOptions = parsedOptions
                .distinctBy { it.tipo }
                .sortedBy { order[it.tipo] ?: 99 }

            StrategistAnalysis(
                analisis = analisis,
                opciones = orderedOptions
            )
        }
    }

    suspend fun translateMessage(
        modelChoice: AiModelChoice,
        text: String,
        targetLanguage: AiTargetLanguage
    ): Result<AiTranslationResult> {
        val clean = text.trim().take(3500)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("No hay texto para traducir."))
        }
        val schema = Schema.obj(
            properties = mapOf(
                "idiomaDetectado" to Schema.string("Nombre del idioma detectado en español"),
                "traduccion" to Schema.string("Traducción natural, fiel y moderna en el idioma destino")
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
                    thinkingConfig = thinkingConfig { thinkingLevel = level }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text(
                        "Detecta el idioma original de este mensaje de chat y tradúcelo de forma natural y precisa al idioma ${targetLanguage.label} (${targetLanguage.code}). " +
                            "Conserva emojis, nombres propios y tono.\n\nMensaje:\n$clean"
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se pudo traducir el mensaje.")
            parseTranslationJson(parseJsonObjectPayload(raw), clean, targetLanguage)
        }
    }

    suspend fun transcribeVoiceNote(
        modelChoice: AiModelChoice,
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4"
    ): Result<AiVoiceTranscription> {
        if (audioBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("El audio está vacío."))
        }
        val safeMime = mimeType.trim().ifBlank { "audio/mp4" }
        val schema = Schema.obj(
            properties = mapOf(
                "transcripcion" to Schema.string("Transcripción fiel y clara del audio con puntuación natural"),
                "resumen" to Schema.string("Resumen ultra breve en máximo 12 palabras"),
                "idioma" to Schema.string("Idioma principal hablado en el audio")
            )
        )
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.2f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig { thinkingLevel = level }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    inlineData(audioBytes, safeMime)
                    text(
                        "Transcribe esta nota de voz con precisión y naturalidad (respetando expresiones locales de Costa Rica si aparecen). " +
                            "Incluye además un resumen de una línea y el idioma detectado. Si solo hay silencio o ruido, indícalo claramente."
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se pudo transcribir la nota de voz.")
            parseVoiceTranscriptionJson(parseJsonObjectPayload(raw))
        }
    }

    suspend fun generateChatCopilotSuggestions(
        modelChoice: AiModelChoice,
        recentTranscript: String
    ): Result<ChatCopilotSuggestions> {
        val clean = recentTranscript.trim().take(6000)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("No hay mensajes recientes para analizar."))
        }
        val actionSchema = Schema.obj(
            properties = mapOf(
                "tipo" to Schema.enumeration(
                    values = listOf("sinpe", "event", "task"),
                    description = "Tipo de acción detectada en el chat"
                ),
                "titulo" to Schema.string("Título corto de la acción"),
                "detalle" to Schema.string("Resumen breve y práctico"),
                "montoColones" to Schema.integer("Monto en colones si es un cobro o pago SINPE, o 0 si no aplica"),
                "cuando" to Schema.string("Fecha u hora detectada si es un evento/tarea, o vacío")
            )
        )
        val schema = Schema.obj(
            properties = mapOf(
                "respuestasRapidas" to Schema.array(
                    items = Schema.string("Respuesta natural lista para enviar en 1 toque"),
                    description = "Exactamente 3 respuestas contextuales breves y naturales"
                ),
                "acciones" to Schema.array(
                    items = actionSchema,
                    description = "Lista de cobros SINPE, eventos o tareas detectadas en el chat (máximo 4)"
                )
            )
        )
        return withModelFallback(modelChoice) { modelId ->
            val level = thinkingLevelForModel(modelId)
            val model = Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    temperature = 0.5f
                    maxOutputTokens = STRUCTURED_JSON_MAX_OUTPUT_TOKENS
                    responseMimeType = "application/json"
                    responseSchema = schema
                    thinkingConfig = thinkingConfig { thinkingLevel = level }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text(
                        "Eres el Copiloto VYB integrado en un chat. Analiza los mensajes recientes y devuelve JSON con:\n" +
                            "1) 'respuestasRapidas': 3 respuestas cortas, humanas y listas para enviar en español (usando 'tú', nunca robóticas).\n" +
                            "2) 'acciones': detecta hasta 4 acciones concretas mencionadas en la charla: pagos/deudas ('sinpe' con montoColones entero si se menciona), citas/planes ('event' con 'cuando') o pendientes ('task'). Si no hay acciones claras, devuelve lista vacía.\n\n" +
                            "Mensajes recientes:\n$clean"
                    )
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se pudieron generar sugerencias.")
            parseChatCopilotJson(parseJsonObjectPayload(raw))
        }
    }

    suspend fun rewriteDraft(
        modelChoice: AiModelChoice,
        draftText: String,
        mode: DraftRewriteMode
    ): Result<String> {
        val clean = draftText.trim().take(2500)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Escribe un borrador primero."))
        }
        val schema = Schema.obj(
            properties = mapOf(
                "texto" to Schema.string("Mensaje reescrito listo para enviar")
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
                    thinkingConfig = thinkingConfig { thinkingLevel = level }
                }
            )
            val raw = streamStructuredJson(
                model = model,
                prompt = content {
                    text("${mode.instruction}\nDevuelve solo el mensaje reescrito en JSON.\n\nBorrador:\n$clean")
                }
            )
            if (raw.isBlank()) throw IllegalStateException("No se pudo reescribir el borrador.")
            val json = parseJsonObjectPayload(raw)
            val rewritten = json.optString("texto", "").trim()
            if (rewritten.isBlank()) throw IllegalStateException("La IA devolvió un texto vacío.")
            rewritten
        }
    }

    companion object {
        fun parseTranslationJson(
            json: JSONObject,
            originalText: String,
            targetLanguage: AiTargetLanguage
        ): AiTranslationResult {
            val detected = json.optString("idiomaDetectado", "Detectado").trim().ifBlank { "Detectado" }
            val translated = json.optString("traduccion", "").trim()
            require(translated.isNotBlank()) { "La traducción llegó vacía." }
            return AiTranslationResult(
                originalText = originalText,
                detectedLanguage = detected,
                targetLanguage = targetLanguage,
                translatedText = translated
            )
        }

        fun parseVoiceTranscriptionJson(json: JSONObject): AiVoiceTranscription {
            val transcript = json.optString("transcripcion", "").trim()
            require(transcript.isNotBlank()) { "No se detectó voz entendible en el audio." }
            val summary = json.optString("resumen", "").trim().ifBlank { transcript.take(90) }
            val lang = json.optString("idioma", "Español").trim().ifBlank { "Español" }
            return AiVoiceTranscription(
                transcript = transcript,
                summaryLine = summary,
                detectedLanguage = lang
            )
        }

        fun parseChatCopilotJson(json: JSONObject): ChatCopilotSuggestions {
            val repliesArr = json.optJSONArray("respuestasRapidas")
            val replies = buildList {
                if (repliesArr != null) {
                    for (i in 0 until repliesArr.length()) {
                        val item = repliesArr.optString(i, "").trim()
                        if (item.isNotBlank()) add(item.take(220))
                    }
                }
            }.distinct().take(3)

            val actionsArr = json.optJSONArray("acciones")
            val actions = buildList {
                if (actionsArr != null) {
                    for (i in 0 until actionsArr.length()) {
                        val obj = actionsArr.optJSONObject(i) ?: continue
                        val rawKind = obj.optString("tipo", "task").trim().lowercase()
                        val kind = when (rawKind) {
                            "sinpe", "event", "task" -> rawKind
                            else -> "task"
                        }
                        val title = obj.optString("titulo", "").trim().take(80)
                        val detail = obj.optString("detalle", "").trim().take(180)
                        if (title.isBlank()) continue
                        val amount = obj.optLong("montoColones", 0L).takeIf { it > 0L }
                        val whenLabel = obj.optString("cuando", "").trim().takeIf { it.isNotBlank() }?.take(60)
                        add(
                            ExtractedChatAction(
                                kind = kind,
                                title = title,
                                detail = detail.ifBlank { title },
                                amountColones = amount,
                                whenLabel = whenLabel
                            )
                        )
                    }
                }
            }.take(4)

            return ChatCopilotSuggestions(
                smartReplies = replies,
                actions = actions
            )
        }
    }
}

