package com.example.core.orchestrator

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiGatewayResponse(
    val rawJson: String,
    val modelUsed: String,
    val fallbackUsed: Boolean
)

/**
 * Abstracted AI inference contract enabling unit testing of timeouts, retries,
 * invalid structured JSON, and model failover without live network calls.
 */
interface OrchestratorAiGateway {
    suspend fun generateStructuredJson(
        prompt: String,
        systemInstruction: String,
        responseSchemaType: StructuredSchemaType,
        preferredModelId: String = PRIMARY_MODEL_ID,
        timeoutMs: Long = PRIMARY_TIMEOUT_MS
    ): AiGatewayResponse

    companion object {
        const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
        // Fast failover from gemini-4-hydrogen to gemini-3.5-flash-lite when primary is slow
        const val PRIMARY_TIMEOUT_MS = 14_000L
        const val FALLBACK_TIMEOUT_MS = 26_000L
        // Slightly larger than PRIMARY + FALLBACK (40s) so outer timeout never kills fallback mid-flight
        const val TASK_TIMEOUT_MS = 42_000L
    }
}

enum class StructuredSchemaType {
    AGENT_OUTPUT,
    MCQ_BATCH
}

/**
 * Live Gemini client powered exclusively by Firebase AI Logic (`Firebase.ai`) + App Check.
 * Zero API keys exist in client code.
 */
class GeminiOrchestratorClient : OrchestratorAiGateway {

    private val agentOutputSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Concise headline summary in the requested language."),
                "body" to Schema.string("Detailed, structured educational response in the requested language."),
                "keyPoints" to Schema.array(Schema.string("Bullet-style key point or article fact.")),
                "sourcesNote" to Schema.string("Honest note about source availability. Never invent URLs or PYQ paper codes.")
            )
        )
    }

    private val mcqBatchSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Short overview of the generated MCQ set."),
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string("Exam-grade question stem."),
                            "options" to Schema.array(Schema.string("Exactly 4 clean answer options without bullet prefixes.")),
                            "correctOption" to Schema.string("Single letter: A, B, C, or D."),
                            "explanation" to Schema.string("Concise factual explanation.")
                        )
                    )
                )
            )
        )
    }

    private fun buildModel(
        modelId: String,
        systemInstruction: String,
        schemaType: StructuredSchemaType
    ): GenerativeModel {
        val level = if (modelId == OrchestratorAiGateway.FALLBACK_MODEL_ID) {
            ThinkingLevel.MINIMAL
        } else {
            // Never set ThinkingLevel.MINIMAL on gemini-4-hydrogen or gemini-3.8-flash (HTTP 400)
            ThinkingLevel.LOW
        }
        val schema = when (schemaType) {
            StructuredSchemaType.AGENT_OUTPUT -> agentOutputSchema
            StructuredSchemaType.MCQ_BATCH -> mcqBatchSchema
        }
        val maxTokens = if (schemaType == StructuredSchemaType.MCQ_BATCH) 8192 else 4096

        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = maxTokens
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemInstruction)
            }
        )
    }

    private val primaryAgentModel by lazy {
        buildModel(
            modelId = OrchestratorAiGateway.PRIMARY_MODEL_ID,
            systemInstruction = DEFAULT_SYSTEM_GUARDRAIL,
            schemaType = StructuredSchemaType.AGENT_OUTPUT
        )
    }

    private val fallbackAgentModel by lazy {
        buildModel(
            modelId = OrchestratorAiGateway.FALLBACK_MODEL_ID,
            systemInstruction = DEFAULT_SYSTEM_GUARDRAIL,
            schemaType = StructuredSchemaType.AGENT_OUTPUT
        )
    }

    override suspend fun generateStructuredJson(
        prompt: String,
        systemInstruction: String,
        responseSchemaType: StructuredSchemaType,
        preferredModelId: String,
        timeoutMs: Long
    ): AiGatewayResponse {
        val primaryId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
        val useCachedAgentModel = responseSchemaType == StructuredSchemaType.AGENT_OUTPUT &&
            primaryId == OrchestratorAiGateway.PRIMARY_MODEL_ID &&
            systemInstruction == DEFAULT_SYSTEM_GUARDRAIL

        val primaryModel = if (useCachedAgentModel) {
            primaryAgentModel
        } else {
            buildModel(primaryId, systemInstruction, responseSchemaType)
        }

        return try {
            val raw = collectStreamWithTimeout(primaryModel, prompt, timeoutMs)
            validateJsonObject(raw)
            AiGatewayResponse(
                rawJson = raw,
                modelUsed = primaryId,
                fallbackUsed = false
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException && primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                executeFallback(prompt, systemInstruction, responseSchemaType, useCachedAgentModel)
            } else {
                throw e
            }
        } catch (e: Exception) {
            if (shouldFailover(e) && primaryId != OrchestratorAiGateway.FALLBACK_MODEL_ID) {
                executeFallback(prompt, systemInstruction, responseSchemaType, useCachedAgentModel)
            } else {
                throw e
            }
        }
    }

    private suspend fun executeFallback(
        prompt: String,
        systemInstruction: String,
        responseSchemaType: StructuredSchemaType,
        useCachedAgentModel: Boolean
    ): AiGatewayResponse {
        val fallbackModel = if (useCachedAgentModel) {
            fallbackAgentModel
        } else {
            buildModel(OrchestratorAiGateway.FALLBACK_MODEL_ID, systemInstruction, responseSchemaType)
        }
        val raw = collectStreamWithTimeout(
            fallbackModel,
            prompt,
            OrchestratorAiGateway.FALLBACK_TIMEOUT_MS
        )
        validateJsonObject(raw)
        return AiGatewayResponse(
            rawJson = raw,
            modelUsed = OrchestratorAiGateway.FALLBACK_MODEL_ID,
            fallbackUsed = true
        )
    }

    private suspend fun collectStreamWithTimeout(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long
    ): String = withTimeout(timeoutMs) {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        buffer.toString().trim()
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

    private fun validateJsonObject(raw: String) {
        if (raw.isBlank()) {
            throw IllegalStateException("Empty structured response received from Gemini.")
        }
        // Strict direct JSON parsing — no regex fence stripping
        JSONObject(raw)
    }

    companion object {
        const val DEFAULT_SYSTEM_GUARDRAIL =
            "You are the Chief Orchestrator AI for Navin App, a Gujarat Government Competitive Exams and UPSC preparation platform. " +
                "Always respond strictly in valid JSON matching the requested schema. " +
                "Always write content in the target language specified by the prompt (Gujarati, Hindi, or English). " +
                "Never fabricate PYQs, official exam paper codes, dates, statistics, or external URLs. " +
                "If verified data or sources are unavailable, state that honestly."
    }
}
