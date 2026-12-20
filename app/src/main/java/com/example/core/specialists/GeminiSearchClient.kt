package com.example.core.specialists

import com.example.core.orchestrator.OrchestratorAiGateway
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

data class GroundedSource(
    val title: String,
    val url: String
)

data class GroundedSearchResponse(
    val text: String,
    val webSearchQueries: List<String>,
    val sources: List<GroundedSource>,
    val modelUsed: String,
    val fallbackUsed: Boolean
)

interface GroundedSearchGateway {
    suspend fun searchAndSummarize(
        prompt: String,
        systemInstruction: String,
        timeoutMs: Long = OrchestratorAiGateway.PRIMARY_TIMEOUT_MS
    ): GroundedSearchResponse
}

/**
 * Real Google Search grounding client powered by Firebase AI Logic `Tool.googleSearch()`.
 * Extracts verified groundingChunks (real web title + URI) directly from the API response.
 * Never fabricates live news URLs or citations.
 */
class GeminiSearchClient : GroundedSearchGateway {

    private fun buildSearchModel(modelId: String, systemInstruction: String): GenerativeModel {
        val level = if (modelId == OrchestratorAiGateway.FALLBACK_MODEL_ID) {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemInstruction)
            }
        )
    }

    override suspend fun searchAndSummarize(
        prompt: String,
        systemInstruction: String,
        timeoutMs: Long
    ): GroundedSearchResponse {
        val primary = buildSearchModel(OrchestratorAiGateway.PRIMARY_MODEL_ID, systemInstruction)
        return try {
            execute(primary, prompt, timeoutMs, OrchestratorAiGateway.PRIMARY_MODEL_ID, false)
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                val fallback = buildSearchModel(OrchestratorAiGateway.FALLBACK_MODEL_ID, systemInstruction)
                execute(fallback, prompt, OrchestratorAiGateway.FALLBACK_TIMEOUT_MS, OrchestratorAiGateway.FALLBACK_MODEL_ID, true)
            } else {
                throw e
            }
        } catch (e: Exception) {
            if (shouldFailover(e)) {
                val fallback = buildSearchModel(OrchestratorAiGateway.FALLBACK_MODEL_ID, systemInstruction)
                execute(fallback, prompt, OrchestratorAiGateway.FALLBACK_TIMEOUT_MS, OrchestratorAiGateway.FALLBACK_MODEL_ID, true)
            } else {
                throw e
            }
        }
    }

    private suspend fun execute(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long,
        modelId: String,
        fallbackUsed: Boolean
    ): GroundedSearchResponse = withTimeout(timeoutMs) {
        val response = model.generateContent(prompt)
        val text = response.text.orEmpty().trim()
        val metadata = response.candidates.firstOrNull()?.groundingMetadata
        val queries = metadata?.webSearchQueries.orEmpty()
        val sources = metadata?.groundingChunks.orEmpty().mapNotNull { chunk ->
            val web = chunk.web ?: return@mapNotNull null
            val url = web.uri?.trim().orEmpty()
            val title = web.title?.trim().orEmpty().ifBlank { url }
            if (url.startsWith("http://") || url.startsWith("https://")) {
                GroundedSource(title = title.take(180), url = url.take(600))
            } else null
        }.distinctBy { it.url }

        GroundedSearchResponse(
            text = text,
            webSearchQueries = queries,
            sources = sources,
            modelUsed = modelId,
            fallbackUsed = fallbackUsed
        )
    }

    private fun shouldFailover(error: Throwable): Boolean = when (error) {
        is RequestTimeoutException,
        is QuotaExceededException -> true
        is ServerException -> {
            val msg = error.message.orEmpty()
            msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                msg.contains("UNAVAILABLE", ignoreCase = true)
        }
        else -> false
    }
}
