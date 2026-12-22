package com.example.core.pyq

import android.content.Context
import android.net.Uri
import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.specialists.PdfTextExtractor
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

sealed interface PyqExtractResult {
    data class Success(val records: List<PyqRecord>, val modelUsed: String) : PyqExtractResult
    data class Error(val message: String) : PyqExtractResult
}

/**
 * Gemini AI extractor & trend analyst for verified PYQs via Firebase AI Logic.
 * Strictly preserves literal questions present in user-provided PDFs/photos — never invents fake PYQs.
 */
object PyqAiExtractor {

    private const val MAX_IMAGE_DIM = 1600
    private const val AI_CHUNK_CHARS = 12_000
    private const val MAX_AI_CHUNKS = 12
    private const val PRIMARY_TIMEOUT_MS = 24_000L
    private const val FALLBACK_TIMEOUT_MS = 34_000L

    private val pyqExtractSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "examName" to Schema.string("Exam name such as PSI, GPSC Class 1-2, DySO, CCE."),
                            "year" to Schema.integer("4-digit exam year if visible, else 0."),
                            "subject" to Schema.string("Primary subject (e.g., બંધારણ, ઇતિહાસ, Polity, Reasoning)."),
                            "topic" to Schema.string("Specific topic (e.g., આમુખ / Preamble)."),
                            "questionText" to Schema.string("Exact literal question text without number prefix."),
                            "options" to Schema.array(Schema.string("Option text without A/B/C/D prefix.")),
                            "correctOption" to Schema.string("Single letter A, B, C, or D if clearly shown, else empty string."),
                            "difficulty" to Schema.string("easy, medium, or hard."),
                            "explanation" to Schema.string("Short explanation ONLY if present in source, else empty string.")
                        )
                    )
                )
            )
        )
    }

    private val trendInsightSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "trendHeadline" to Schema.string("Short 1-line trend summary grounded strictly in the provided PYQs."),
                "insights" to Schema.array(Schema.string("Concise actionable bullet insight (max 3 items).")),
                "patternNote" to Schema.string("Short 1-2 sentence question pattern takeaway.")
            )
        )
    }

    private fun buildModel(modelId: String, schema: Schema, systemPrompt: String): GenerativeModel {
        val level = if (modelId == OrchestratorAiGateway.FALLBACK_MODEL_ID) {
            ThinkingLevel.MINIMAL
        } else {
            // Never use ThinkingLevel.MINIMAL on gemini-4-hydrogen or gemini-3.8-flash
            ThinkingLevel.LOW
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 8192
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    suspend fun parsePdfTextWithAi(
        rawText: String,
        defaultExam: String,
        defaultYear: Int,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID,
        onProgress: (stage: String) -> Unit = {}
    ): PyqExtractResult {
        val trimmed = rawText.trim()
        if (trimmed.length < 15) {
            return PyqExtractResult.Error(
                when (language) {
                    AppLanguage.GU -> "PDF માંથી પૂરતું લખાણ મળ્યું નથી."
                    AppLanguage.HI -> "PDF से पर्याप्त पाठ नहीं मिला।"
                    AppLanguage.EN -> "Not enough readable text found in the PDF."
                }
            )
        }
        val chunks = PdfTextExtractor.splitTextForAiChunks(
            rawText = trimmed,
            chunkChars = AI_CHUNK_CHARS,
            overlapChars = 400,
            maxChunks = MAX_AI_CHUNKS
        )
        val collected = linkedMapOf<String, PyqRecord>()
        var lastModel = preferredModelId
        var lastError: String? = null

        for ((index, chunkText) in chunks.withIndex()) {
            if (chunks.size > 1) {
                onProgress(
                    when (language) {
                        AppLanguage.GU -> "AI પ્રશ્નો અલગ કરી રહ્યું છે (ભાગ ${index + 1}/${chunks.size})..."
                        AppLanguage.HI -> "AI प्रश्न निकाल रहा है (भाग ${index + 1}/${chunks.size})..."
                        AppLanguage.EN -> "Extracting PYQs (chunk ${index + 1} of ${chunks.size})..."
                    }
                )
            }
            val prompt = content {
                text(
                    "Default Exam: $defaultExam | Default Year: $defaultYear | Chunk ${index + 1}/${chunks.size}\n" +
                        "Extract EVERY literal exam question present in the PDF text below. " +
                        "Preserve Gujarati, Hindi, or English script as written. " +
                        "Auto-tag subject and topic accurately. If year is not printed, use $defaultYear. " +
                        "If no exam questions appear, return {\"questions\": []}.\n\n" +
                        chunkText
                )
            }
            when (val res = executeExtraction(prompt, defaultExam, defaultYear, PyqSourceType.PDF, preferredModelId, language)) {
                is PyqExtractResult.Success -> {
                    lastModel = res.modelUsed
                    res.records.forEach { collected.putIfAbsent(it.contentHash, it) }
                }
                is PyqExtractResult.Error -> {
                    lastError = res.message
                }
            }
        }

        if (collected.isEmpty()) {
            return PyqExtractResult.Error(lastError ?: genericError(language))
        }
        return PyqExtractResult.Success(records = collected.values.toList(), modelUsed = lastModel)
    }

    suspend fun parsePhotoWithAi(
        context: Context,
        imageUri: Uri,
        defaultExam: String,
        defaultYear: Int,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ): PyqExtractResult {
        val sizeError = PdfTextExtractor.validateImageSize(context, imageUri, language)
        if (sizeError != null) return PyqExtractResult.Error(sizeError)

        val bitmap = withContext(Dispatchers.IO) {
            PdfTextExtractor.decodeBoundedBitmap(context, imageUri, MAX_IMAGE_DIM)
        } ?: return PyqExtractResult.Error(
            when (language) {
                AppLanguage.GU -> "ફોટો ખોલી શકાયો નથી. સ્પષ્ટ ફોટો પસંદ કરો."
                AppLanguage.HI -> "फ़ोटो खोला नहीं जा सका। स्पष्ट फ़ोटो चुनें।"
                AppLanguage.EN -> "Could not open photo. Please try a clearer image."
            }
        )
        return try {
            val prompt = content {
                image(bitmap)
                text(
                    "Default Exam: $defaultExam | Default Year: $defaultYear\n" +
                        "Read all printed or handwritten MCQ / exam questions from this photo (Gujarati, Hindi, or English). " +
                        "Auto-tag subject, topic, year, options (without A/B/C/D prefix), and correctOption if marked. " +
                        "If unreadable or no questions exist, return {\"questions\": []}."
                )
            }
            executeExtraction(prompt, defaultExam, defaultYear, PyqSourceType.PHOTO, preferredModelId, language)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun generateTrendInsightsWithAi(
        records: List<PyqRecord>,
        topicQuery: String,
        mode: PyqAnalysisMode,
        yearFilter: PyqYearFilter,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ): PyqAiInsightResult? {
        if (records.isEmpty()) return null
        val localStats = computeLocalTrendAnalytics(records, topicQuery, language)
        if (localStats.isEmpty) return null

        val sampleLines = records.take(22).joinToString("\n") {
            "- [${it.examName} ${it.year}] ${it.subject} > ${it.topic} (${it.difficulty.storageKey}): ${it.questionText.take(140)}"
        }
        val yearLine = localStats.yearBreakdown.joinToString(", ") { "${it.first}: ${it.second}" }
        val topicLine = localStats.rankedTopics.take(6).joinToString(", ") { "${it.topic} (${it.count})" }

        val prompt = content {
            text(
                "Language: ${language.englishName} (respond strictly in this language).\n" +
                    "Analysis mode: ${mode.name} | Year filter: ${yearFilter.name} | Focus query: ${topicQuery.ifBlank { "All topics" }}\n" +
                    "Exact dataset count: ${localStats.totalMatching}\n" +
                    "Year breakdown: $yearLine\n" +
                    "Top topics: $topicLine\n" +
                    "Sample real PYQs imported by user:\n$sampleLines\n\n" +
                    "Provide a crisp trendHeadline, 2-3 high-value insights bullets, and a short patternNote based ONLY on these real records."
            )
        }
        val systemPrompt =
            "You are the Navin App PYQ Trend Analyst for Gujarat competitive exams (PSI, GPSC, DySO, CCE). " +
                "Analyze ONLY the exact user-imported PYQs supplied. Never invent fake question counts or claim papers exist that are not listed. " +
                "Be concise, practical, and exam-focused."

        val primaryId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                buildModel(primaryId, trendInsightSchema, systemPrompt).generateContent(prompt).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID && (e is TimeoutCancellationException || shouldFailover(e))) {
                runCatching {
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        buildModel(OrchestratorAiGateway.FALLBACK_MODEL_ID, trendInsightSchema, systemPrompt)
                            .generateContent(prompt).text.orEmpty()
                    }
                }.getOrDefault("")
            } else {
                ""
            }
        }

        return parseTrendInsightsJson(rawJson, topicQuery, localStats.totalMatching)
    }

    private suspend fun executeExtraction(
        prompt: Content,
        defaultExam: String,
        defaultYear: Int,
        sourceType: PyqSourceType,
        preferredModelId: String,
        language: AppLanguage
    ): PyqExtractResult {
        val systemPrompt =
            "You are the PYQ Extractor for Navin App. Extract ONLY literal competitive exam questions visible in the provided input. " +
                "Never invent or fabricate questions. Keep text faithful to its original script (Gujarati, Hindi, or English). " +
                "Provide up to 4 clean options without prefix letters."
        val primaryId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }

        val (rawJson, modelUsed) = try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) {
                buildModel(primaryId, pyqExtractSchema, systemPrompt).generateContent(prompt)
            }
            res.text.orEmpty().trim() to primaryId
        } catch (e: TimeoutCancellationException) {
            if (primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                runExtractionFallback(prompt, systemPrompt)
            } else {
                return PyqExtractResult.Error(timeoutMessage(language))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (shouldFailover(e) && primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                try {
                    runExtractionFallback(prompt, systemPrompt)
                } catch (fe: Exception) {
                    return PyqExtractResult.Error(fe.message ?: genericError(language))
                }
            } else {
                return PyqExtractResult.Error(e.message ?: genericError(language))
            }
        }

        val parsed = parsePyqsJson(rawJson, defaultExam, defaultYear, sourceType)
        if (parsed.isEmpty()) {
            return PyqExtractResult.Error(
                when (language) {
                    AppLanguage.GU -> "આ ફાઈલ/ફોટોમાંથી કોઈ સ્પષ્ટ પ્રશ્ન મળ્યો નથી. વધુ સ્પષ્ટ ફોટો અથવા ટેક્સ્ટ અજમાવો."
                    AppLanguage.HI -> "इस फ़ाइल/फ़ोटो से कोई स्पष्ट प्रश्न नहीं मिला। कृपया स्पष्ट फ़ोटो आज़माएं।"
                    AppLanguage.EN -> "No clear exam questions were extracted. Try a clearer image or PDF."
                }
            )
        }
        return PyqExtractResult.Success(records = parsed, modelUsed = modelUsed)
    }

    private suspend fun runExtractionFallback(prompt: Content, systemPrompt: String): Pair<String, String> {
        val res = withTimeout(FALLBACK_TIMEOUT_MS) {
            buildModel(OrchestratorAiGateway.FALLBACK_MODEL_ID, pyqExtractSchema, systemPrompt).generateContent(prompt)
        }
        return res.text.orEmpty().trim() to OrchestratorAiGateway.FALLBACK_MODEL_ID
    }

    fun parsePyqsJson(
        rawJson: String,
        defaultExam: String,
        defaultYear: Int,
        sourceType: PyqSourceType
    ): List<PyqRecord> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("questions") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val qText = obj.optString("questionText").trim()
                    if (qText.length < 5) continue
                    val exam = obj.optString("examName").trim().ifBlank { defaultExam.ifBlank { "PSI" } }
                    val rawYear = obj.optInt("year", 0)
                    val year = if (rawYear in 1950..2035) rawYear else defaultYear.coerceIn(1950, 2035)
                    val subject = obj.optString("subject").trim().ifBlank { "General Studies" }
                    val topic = obj.optString("topic").trim().ifBlank { subject }
                    val optsArr = obj.optJSONArray("options")
                    val opts = buildList {
                        if (optsArr != null) {
                            for (j in 0 until minOf(4, optsArr.length())) {
                                val opt = optsArr.optString(j).trim()
                                if (opt.isNotBlank()) add(opt)
                            }
                        }
                    }
                    val correctRaw = obj.optString("correctOption").trim().uppercase().take(1)
                    val correct = if (correctRaw in setOf("A", "B", "C", "D")) correctRaw else ""
                    val diff = PyqDifficulty.fromKey(obj.optString("difficulty"))
                    val explanation = obj.optString("explanation").trim()
                    add(
                        PyqRecord(
                            examName = exam,
                            year = year,
                            subject = subject,
                            topic = topic,
                            questionText = qText,
                            options = opts,
                            correctOption = correct,
                            explanation = explanation,
                            difficulty = diff,
                            sourceType = sourceType
                        )
                    )
                }
            }.distinctBy { it.contentHash }
        }.getOrDefault(emptyList())
    }

    fun parseTrendInsightsJson(
        rawJson: String,
        querySnapshot: String,
        analyzedCount: Int
    ): PyqAiInsightResult? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val headline = root.optString("trendHeadline").trim()
            val patternNote = root.optString("patternNote").trim()
            val arr = root.optJSONArray("insights")
            val insights = buildList {
                if (arr != null) {
                    for (i in 0 until minOf(4, arr.length())) {
                        val line = arr.optString(i).trim()
                        if (line.isNotBlank()) add(line)
                    }
                }
            }
            if (headline.isBlank() && insights.isEmpty()) return@runCatching null
            PyqAiInsightResult(
                trendHeadline = headline,
                insights = insights,
                patternNote = patternNote,
                querySnapshot = querySnapshot,
                analyzedCount = analyzedCount
            )
        }.getOrNull()
    }

    private fun shouldFailover(error: Throwable): Boolean = when (error) {
        is RequestTimeoutException, is QuotaExceededException -> true
        is ServerException -> {
            val msg = error.message.orEmpty().lowercase()
            msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("quota") || msg.contains("unavailable") || msg.contains("resource_exhausted")
        }
        else -> false
    }

    private fun timeoutMessage(language: AppLanguage) = when (language) {
        AppLanguage.GU -> "AI પ્રક્રિયામાં વધુ સમય લાગ્યો. ફરી પ્રયાસ કરો."
        AppLanguage.HI -> "AI प्रक्रिया में अधिक समय लगा। पुनः प्रयास करें।"
        AppLanguage.EN -> "AI parsing timed out. Please try again."
    }

    private fun genericError(language: AppLanguage) = when (language) {
        AppLanguage.GU -> "પ્રશ્નો વાંચતી વખતે ભૂલ આવી. ઇન્ટરનેટ તપાસો."
        AppLanguage.HI -> "प्रश्न पढ़ने में त्रुटि हुई। इंटरनेट जांचें।"
        AppLanguage.EN -> "Error extracting questions. Please check your connection."
    }
}
