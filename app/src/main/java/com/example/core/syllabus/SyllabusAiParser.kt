package com.example.core.syllabus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.core.data.SyllabusSubject
import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.OrchestratorAiGateway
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

sealed interface SyllabusParseResult {
    data class Success(val subjects: List<SyllabusSubject>, val modelUsed: String) : SyllabusParseResult
    data class Error(val message: String) : SyllabusParseResult
}

/**
 * Syllabus Agent AI parser powered by Firebase AI Logic (`Firebase.ai` + App Check).
 * Converts extracted PDF text or photographed printed syllabus pages directly into the
 * structured 4-level hierarchy: Subject -> Topic -> Micro-topic -> Nano-topic.
 */
object SyllabusAiParser {

    private const val MAX_IMAGE_DIM = 1600
    private const val MAX_PDF_TEXT_CHARS = 16_000
    private const val PRIMARY_TIMEOUT_MS = 22_000L
    private const val FALLBACK_TIMEOUT_MS = 32_000L

    private val syllabusSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "subjects" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Subject name (વિષય)."),
                            "topics" to Schema.array(
                                Schema.obj(
                                    properties = mapOf(
                                        "title" to Schema.string("Topic name (ટોપિક)."),
                                        "microTopics" to Schema.array(
                                            Schema.obj(
                                                properties = mapOf(
                                                    "title" to Schema.string("Micro-topic name (માઈક્રો ટોપિક)."),
                                                    "nanoTopics" to Schema.array(
                                                        Schema.string("Actionable Nano-topic / study unit (નેનો ટોપિક).")
                                                    )
                                                )
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )
    }

    private fun buildModel(modelId: String): GenerativeModel {
        val level = if (modelId == OrchestratorAiGateway.FALLBACK_MODEL_ID) {
            ThinkingLevel.MINIMAL
        } else {
            // Never set ThinkingLevel.MINIMAL on gemini-4-hydrogen or gemini-3.8-flash
            ThinkingLevel.LOW
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                temperature = 0.15f
                maxOutputTokens = 8192
                responseMimeType = "application/json"
                responseSchema = syllabusSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the Syllabus Agent for Navin App (Gujarat competitive exams & UPSC). " +
                        "Extract and organize ONLY the syllabus content present in the provided text or image into a clean 4-level hierarchy: " +
                        "subjects -> topics -> microTopics -> nanoTopics. " +
                        "Keep headings faithful to the original language (Gujarati, Hindi, or English; if mixed, preserve the source script). " +
                        "Do not invent extra unrelated exam subjects. Ensure every subject has at least 1 topic, every topic has at least 1 microTopic, and every microTopic has at least 1 concise nanoTopic."
                )
            }
        )
    }

    suspend fun parseTextWithAi(
        rawText: String,
        examName: String,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ): SyllabusParseResult {
        val clipped = rawText.trim().take(MAX_PDF_TEXT_CHARS)
        if (clipped.length < 10) {
            return SyllabusParseResult.Error(
                when (language) {
                    AppLanguage.GU -> "PDF માંથી વાંચી શકાય તેવું પૂરતું લખાણ મળ્યું નથી."
                    AppLanguage.HI -> "PDF से पढ़ने योग्य पर्याप्त पाठ नहीं मिला।"
                    AppLanguage.EN -> "Not enough readable text found in the PDF."
                }
            )
        }
        val prompt = content {
            text(
                "Exam: $examName\n" +
                    "Output language preference (keep source script if already Gujarati/Hindi/English): ${language.englishName}\n" +
                    "Structure the following syllabus text into subjects -> topics -> microTopics -> nanoTopics:\n\n" +
                    clipped
            )
        }
        return executeStructuredCall(prompt, preferredModelId, language)
    }

    suspend fun parsePhotoWithAi(
        context: Context,
        imageUri: Uri,
        examName: String,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ): SyllabusParseResult {
        val bitmap = withContext(Dispatchers.IO) { decodeBoundedBitmap(context, imageUri) }
            ?: return SyllabusParseResult.Error(
                when (language) {
                    AppLanguage.GU -> "ફોટો ખોલી શકાયો નથી. કૃપા કરીને સ્પષ્ટ ફોટો પસંદ કરો."
                    AppLanguage.HI -> "फ़ोटो खोला नहीं जा सका। कृपया स्पष्ट फ़ोटो चुनें।"
                    AppLanguage.EN -> "Could not open the selected photo. Please try a clearer image."
                }
            )
        return try {
            val prompt = content {
                image(bitmap)
                text(
                    "Exam: $examName\n" +
                        "Read all printed or handwritten syllabus text from this image (Gujarati, Hindi, and/or English) " +
                        "and structure it cleanly into subjects -> topics -> microTopics -> nanoTopics. " +
                        "If the image is unreadable or contains no syllabus, return {\"subjects\": []}."
                )
            }
            executeStructuredCall(prompt, preferredModelId, language)
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun executeStructuredCall(
        prompt: Content,
        preferredModelId: String,
        language: AppLanguage
    ): SyllabusParseResult {
        val primaryId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
        val (rawJson, modelUsed) = try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) {
                buildModel(primaryId).generateContent(prompt)
            }
            res.text.orEmpty().trim() to primaryId
        } catch (e: TimeoutCancellationException) {
            if (primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                runFallback(prompt)
            } else {
                return SyllabusParseResult.Error(timeoutMessage(language))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (shouldFailover(e) && primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                try {
                    runFallback(prompt)
                } catch (fe: Exception) {
                    return SyllabusParseResult.Error(fe.message ?: genericError(language))
                }
            } else {
                return SyllabusParseResult.Error(e.message ?: genericError(language))
            }
        }

        val subjects = parseSubjectsJson(rawJson)
        if (subjects.isEmpty()) {
            return SyllabusParseResult.Error(
                when (language) {
                    AppLanguage.GU -> "આ ફાઈલ/ફોટોમાંથી કોઈ સ્પષ્ટ સિલેબસ મળ્યો નથી. વધુ સ્પષ્ટ ફોટો અથવા ટેક્સ્ટ અજમાવો."
                    AppLanguage.HI -> "इस फ़ाइल/फ़ोटो से स्पष्ट सिलेबस नहीं मिला। कृपया साफ़ फ़ोटो या टेक्स्ट आज़माएं।"
                    AppLanguage.EN -> "No clear syllabus structure could be extracted. Try a clearer image or PDF."
                }
            )
        }
        return SyllabusParseResult.Success(subjects = subjects, modelUsed = modelUsed)
    }

    private suspend fun runFallback(prompt: Content): Pair<String, String> {
        val res = withTimeout(FALLBACK_TIMEOUT_MS) {
            buildModel(OrchestratorAiGateway.FALLBACK_MODEL_ID).generateContent(prompt)
        }
        return res.text.orEmpty().trim() to OrchestratorAiGateway.FALLBACK_MODEL_ID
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

    fun parseSubjectsJson(rawJson: String): List<SyllabusSubject> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val subjectsArr = root.optJSONArray("subjects") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until subjectsArr.length()) {
                    val sObj = subjectsArr.optJSONObject(i) ?: continue
                    val sTitle = sObj.optString("title").trim()
                    if (sTitle.isBlank()) continue
                    val topicsArr = sObj.optJSONArray("topics") ?: continue
                    val topics = buildList {
                        for (j in 0 until topicsArr.length()) {
                            val tObj = topicsArr.optJSONObject(j) ?: continue
                            val tTitle = tObj.optString("title").trim()
                            if (tTitle.isBlank()) continue
                            val microsArr = tObj.optJSONArray("microTopics")
                            val micros = buildList {
                                if (microsArr != null) {
                                    for (k in 0 until microsArr.length()) {
                                        val mObj = microsArr.optJSONObject(k) ?: continue
                                        val mTitle = mObj.optString("title").trim()
                                        if (mTitle.isBlank()) continue
                                        val nanosArr = mObj.optJSONArray("nanoTopics")
                                        val nanos = buildList {
                                            if (nanosArr != null) {
                                                for (n in 0 until nanosArr.length()) {
                                                    val nText = nanosArr.optString(n).trim()
                                                    if (nText.isNotBlank()) {
                                                        add(SyllabusHierarchyCodec.makeUniformNano(nText))
                                                    }
                                                }
                                            }
                                        }
                                        add(
                                            SyllabusHierarchyCodec.makeUniformMicro(
                                                title = mTitle,
                                                nanos = nanos.ifEmpty { listOf(SyllabusHierarchyCodec.makeUniformNano(mTitle)) }
                                            )
                                        )
                                    }
                                }
                            }
                            add(
                                SyllabusHierarchyCodec.makeUniformTopic(
                                    title = tTitle,
                                    micros = micros.ifEmpty {
                                        listOf(
                                            SyllabusHierarchyCodec.makeUniformMicro(
                                                title = tTitle,
                                                nanos = listOf(SyllabusHierarchyCodec.makeUniformNano(tTitle))
                                            )
                                        )
                                    }
                                )
                            )
                        }
                    }
                    if (topics.isNotEmpty()) {
                        add(SyllabusHierarchyCodec.makeUniformSubject(sTitle, topics))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeBoundedBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide <= 0) return null
        var sample = 1
        while (maxSide / sample > MAX_IMAGE_DIM) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }.getOrNull()

    private fun timeoutMessage(language: AppLanguage) = when (language) {
        AppLanguage.GU -> "AI પ્રક્રિયામાં વધુ સમય લાગ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
        AppLanguage.HI -> "AI प्रक्रिया में अधिक समय लगा। कृपया पुनः प्रयास करें।"
        AppLanguage.EN -> "AI parsing timed out. Please try again."
    }

    private fun genericError(language: AppLanguage) = when (language) {
        AppLanguage.GU -> "સિલેબસ વાંચતી વખતે ભૂલ આવી. ઇન્ટરનેટ તપાસો."
        AppLanguage.HI -> "सिलेबस पढ़ने में त्रुटि हुई। इंटरनेट जांचें।"
        AppLanguage.EN -> "Error while parsing syllabus. Please check your connection."
    }
}
