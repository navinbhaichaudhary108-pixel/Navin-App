package com.example.core.specialists

import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StructuredSchemaType
import org.json.JSONObject

data class GroundedKnowledgeAnswer(
    val answer: String,
    val citations: List<String>,
    val infoAvailable: Boolean,
    val matchedChunks: List<KnowledgeChunkDoc>,
    val modelUsed: String,
    val fallbackUsed: Boolean
)

/**
 * Specialist Agent 5: Knowledge Base Agent.
 * Retrieves relevant passages from real processed PDF chunks (Gujarati, Hindi, English),
 * answers strictly using retrieved context, cites exact page references,
 * and honestly reports when information is unavailable.
 */
class KnowledgeBaseAgent(
    private val aiGateway: OrchestratorAiGateway
) {

    fun retrieveRelevantChunks(
        query: String,
        allChunks: List<KnowledgeChunkDoc>,
        topK: Int = 4
    ): List<KnowledgeChunkDoc> {
        if (allChunks.isEmpty()) return emptyList()
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return allChunks.take(topK)

        return allChunks
            .map { chunk ->
                val chunkTextLower = chunk.text.lowercase()
                val chunkTokens = tokenize(chunk.text)
                var score = 0
                queryTokens.forEach { qt ->
                    if (qt in chunkTokens) score += 3
                    else if (chunkTextLower.contains(qt)) score += 1
                }
                chunk to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    suspend fun answerFromDocuments(
        query: String,
        documents: List<KnowledgeDocumentDoc>,
        chunks: List<KnowledgeChunkDoc>,
        language: AppLanguage
    ): GroundedKnowledgeAnswer {
        val processedDocs = documents.filter { it.processingStatus == "processed" }.associateBy { it.id }
        if (processedDocs.isEmpty() || chunks.isEmpty()) {
            val msg = when (language) {
                AppLanguage.GU -> "હજી કોઈ પ્રોસેસ્ડ PDF દસ્તાવેજ ઉપલબ્ધ નથી. કૃપા કરીને PDF Knowledge Base મોડ્યુલમાં PDF અપલોડ કરો."
                AppLanguage.HI -> "अभी कोई प्रोसेस्ड PDF दस्तावेज़ उपलब्ध नहीं है। कृपया PDF Knowledge Base मॉड्यूल में PDF अपलोड करें।"
                AppLanguage.EN -> "No processed PDF documents are available yet. Upload a selectable-text PDF in PDF Knowledge Base first."
            }
            return GroundedKnowledgeAnswer(
                answer = msg,
                citations = emptyList(),
                infoAvailable = false,
                matchedChunks = emptyList(),
                modelUsed = "retrieval_only",
                fallbackUsed = false
            )
        }

        val relevant = retrieveRelevantChunks(query, chunks.filter { it.documentId in processedDocs })
            .ifEmpty {
                // Broad summarization requests can inspect initial chunks of the latest processed doc
                val lower = query.lowercase()
                if (lower.contains("summarize") || lower.contains("summary") || lower.contains("સારાંશ") || lower.contains("सारांश")) {
                    chunks.filter { it.documentId in processedDocs }.take(4)
                } else {
                    emptyList()
                }
            }

        if (relevant.isEmpty()) {
            val msg = when (language) {
                AppLanguage.GU -> "તમારા અપલોડ કરેલા PDF દસ્તાવેજોમાં આ પ્રશ્ન માટે સંબંધિત માહિતી ઉપલબ્ધ નથી."
                AppLanguage.HI -> "आपके अपलोड किए गए PDF दस्तावेज़ों में इस प्रश्न से संबंधित जानकारी उपलब्ध नहीं है।"
                AppLanguage.EN -> "The requested information was not found in your uploaded PDF documents."
            }
            return GroundedKnowledgeAnswer(
                answer = msg,
                citations = emptyList(),
                infoAvailable = false,
                matchedChunks = emptyList(),
                modelUsed = "retrieval_only",
                fallbackUsed = false
            )
        }

        val citations = relevant.map { ch ->
            val file = processedDocs[ch.documentId]?.fileName ?: ch.documentId
            "$file • p.${ch.pageNumber}"
        }.distinct()

        val contextBlock = relevant.joinToString("\n\n") { ch ->
            val file = processedDocs[ch.documentId]?.fileName ?: ch.documentId
            "[Source: $file, Page ${ch.pageNumber}]\n${ch.text}"
        }

        val prompt = buildString {
            appendLine("STRICT GROUNDING TASK:")
            appendLine("Answer the user's question using ONLY the PDF excerpts provided below.")
            appendLine("If the answer is not in the excerpts, explicitly state that the information is unavailable in the uploaded document.")
            appendLine("Always mention the page number(s) referenced. Write in ${language.englishName}.")
            appendLine("EXCERPTS:\n$contextBlock")
            appendLine("QUESTION:\n$query")
        }

        val res = aiGateway.generateStructuredJson(
            prompt = prompt,
            systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
            responseSchemaType = StructuredSchemaType.AGENT_OUTPUT
        )
        val obj = JSONObject(res.rawJson)
        val summary = obj.optString("summary").trim()
        val body = obj.optString("body").trim()
        val answerText = buildString {
            if (summary.isNotBlank()) appendLine(summary)
            if (body.isNotBlank()) {
                appendLine()
                appendLine(body)
            }
            appendLine()
            append("References: ${citations.joinToString(", ")}")
        }.trim()

        return GroundedKnowledgeAnswer(
            answer = answerText,
            citations = citations,
            infoAvailable = true,
            matchedChunks = relevant,
            modelUsed = res.modelUsed,
            fallbackUsed = res.fallbackUsed
        )
    }

    /**
     * Unicode-aware tokenizer supporting Gujarati, Devanagari/Hindi, and English words.
     */
    fun tokenize(text: String): Set<String> {
        val stopWords = setOf(
            "the", "and", "for", "with", "that", "this", "from", "what", "which", "are", "was",
            "were", "how", "about", "into", "your", "have", "has", "summarize", "summary", "explain", "pdf"
        )
        return text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}\\p{M}]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }
}
