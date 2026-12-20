package com.example.core.specialists

import android.graphics.Bitmap
import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.OrchestratorAiGateway
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

interface PageOcrGateway {
    suspend fun recognizePageText(
        bitmap: Bitmap,
        pageNumber: Int,
        preferredLanguage: AppLanguage
    ): OcrPageResult
}

data class OcrPageResult(
    val pageNumber: Int,
    val text: String,
    val modelUsed: String,
    val fallbackUsed: Boolean,
    val unreadable: Boolean,
    val errorMessage: String = ""
)

/**
 * Multilingual OCR engine supporting Gujarati, Hindi, and English scanned PDF pages.
 * Uses Firebase AI Logic multimodal Gemini vision (zero client API keys, App Check secured)
 * because standard on-device ML Kit Text Recognition does not support Gujarati script.
 */
class GeminiMultilingualOcrClient : PageOcrGateway {

    private fun buildModel(modelId: String): GenerativeModel {
        val level = if (modelId == OrchestratorAiGateway.FALLBACK_MODEL_ID) {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                temperature = 0.0f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a precise multilingual OCR engine for Gujarati (ગુજરાતી), Hindi (हिन्दी), and English exam documents. " +
                        "Transcribe all visible text faithfully including question numbers, A/B/C/D options, headings, and tables. " +
                        "Never invent, summarize, or translate text. If the page image is blank, blurry, or unreadable, respond with exactly: [UNREADABLE_PAGE]"
                )
            }
        )
    }

    private val primaryModel by lazy { buildModel(OrchestratorAiGateway.PRIMARY_MODEL_ID) }
    private val fallbackModel by lazy { buildModel(OrchestratorAiGateway.FALLBACK_MODEL_ID) }

    override suspend fun recognizePageText(
        bitmap: Bitmap,
        pageNumber: Int,
        preferredLanguage: AppLanguage
    ): OcrPageResult {
        val prompt = content {
            image(bitmap)
            text(
                "Transcribe every visible line on page $pageNumber exactly as printed. " +
                    "Document may contain Gujarati, Hindi, and/or English (primary hint: ${preferredLanguage.englishName}). " +
                    "Return plain transcribed text only, or exactly [UNREADABLE_PAGE] if unreadable."
            )
        }

        val (rawText, modelUsed, usedFallback) = try {
            val res = withTimeout(OrchestratorAiGateway.PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContent(prompt)
            }
            Triple(res.text.orEmpty().trim(), OrchestratorAiGateway.PRIMARY_MODEL_ID, false)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            runFallback(prompt, pageNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientOrQuota(e)) {
                runFallback(prompt, pageNumber)
            } else {
                return OcrPageResult(
                    pageNumber = pageNumber,
                    text = "",
                    modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                    fallbackUsed = false,
                    unreadable = true,
                    errorMessage = e.message ?: "OCR failed on page $pageNumber"
                )
            }
        }

        if (rawText.isBlank() || rawText.contains("[UNREADABLE_PAGE]", ignoreCase = true)) {
            return OcrPageResult(
                pageNumber = pageNumber,
                text = "",
                modelUsed = modelUsed,
                fallbackUsed = usedFallback,
                unreadable = true,
                errorMessage = "Page $pageNumber appears blank or unreadable."
            )
        }
        return OcrPageResult(
            pageNumber = pageNumber,
            text = rawText,
            modelUsed = modelUsed,
            fallbackUsed = usedFallback,
            unreadable = false
        )
    }

    private suspend fun runFallback(prompt: com.google.firebase.ai.type.Content, pageNumber: Int): Triple<String, String, Boolean> {
        val res = withTimeout(OrchestratorAiGateway.FALLBACK_TIMEOUT_MS) {
            fallbackModel.generateContent(prompt)
        }
        return Triple(res.text.orEmpty().trim(), OrchestratorAiGateway.FALLBACK_MODEL_ID, true)
    }

    private fun isTransientOrQuota(error: Throwable): Boolean = when (error) {
        is RequestTimeoutException, is QuotaExceededException -> true
        is ServerException -> {
            val msg = error.message.orEmpty().lowercase()
            !msg.contains("app check") && !msg.contains("403") && !msg.contains("400") && (
                msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                    msg.contains("quota") || msg.contains("unavailable") || msg.contains("resource_exhausted")
                )
        }
        else -> false
    }
}
