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
    val fallbackUsed: Boolean,
    val retrievalMode: String = "lexical" // "lexical" | "hybrid_semantic"
)

/**
 * Specialist Agent 5: Knowledge Base Agent (Phase 4 upgraded).
 * - Hybrid Unicode lexical scoring (Gujarati, Hindi, English) + optional semantic reranking
 *   via Firebase AI Logic for cross-lingual and conceptual retrieval.
 * - Strictly grounded Q&A with exact document + page citations.
 * - Actively rejects unsupported answers when passages lack the requested information.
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
        val phraseLower = query.trim().lowercase()
        if (queryTokens.isEmpty()) return allChunks.take(topK)

        return allChunks
            .map { chunk ->
                val chunkTextLower = chunk.text.lowercase()
                val chunkTokens = tokenize(chunk.text)
                val metaText = "${chunk.subject} ${chunk.topic}".lowercase()
                var score = 0
                if (phraseLower.length >= 6 && chunkTextLower.contains(phraseLower)) {
                    score += 8
                }
                queryTokens.forEach { qt ->
                    if (qt in chunkTokens) score += 3
                    else if (chunkTextLower.contains(qt)) score += 1
                    if (metaText.contains(qt)) score += 2
                }
                chunk to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    /**
     * Semantic passage selector for cross-lingual or paraphrased queries when lexical match
     * misses conceptually relevant chunks. Falls back gracefully on quota or network error.
     */
    suspend fun semanticSelectChunks(
        query: String,
        candidates: List<KnowledgeChunkDoc>,
        topK: Int = 4
    ): List<KnowledgeChunkDoc> {
        if (candidates.isEmpty()) return emptyList()
        val bounded = candidates.take(18)
        val catalog = bounded.mapIndexed { idx, ch ->
            "[$idx] p.${ch.pageNumber} (${ch.subject}): ${ch.text.take(260).replace('\n', ' ')}"
        }.joinToString("\n")

        val prompt = buildString {
            appendLine("SEMANTIC RETRIEVAL TASK:")
            appendLine("Select up to $topK passage indices that directly help answer the STUDENT QUESTION (supports cross-lingual GU/HI/EN matching).")
            appendLine("Return ONLY indices in JSON key 'summary' separated by commas (example: '2,0,5'), or 'NONE' if no passage is relevant.")
            appendLine("QUESTION: $query")
            appendLine("PASSAGES:\n$catalog")
        }

        return runCatching {
            val res = aiGateway.generateStructuredJson(
                prompt = prompt,
                systemInstruction = "You are a strict semantic passage ranker. Output 'NONE' if unrelated. Never hallucinate indices.",
                responseSchemaType = StructuredSchemaType.AGENT_OUTPUT
            )
            val summary = JSONObject(res.rawJson).optString("summary").trim()
            if (summary.equals("NONE", ignoreCase = true) || summary.isBlank()) {
                emptyList()
            } else {
                Regex("\\d+").findAll(summary)
                    .mapNotNull { it.value.toIntOrNull() }
                    .distinct()
                    .filter { it in bounded.indices }
                    .take(topK)
                    .map { bounded[it] }
                    .toList()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun answerFromDocuments(
        query: String,
        documents: List<KnowledgeDocumentDoc>,
        chunks: List<KnowledgeChunkDoc>,
        language: AppLanguage,
        enableSemanticFallback: Boolean = true
    ): GroundedKnowledgeAnswer {
        val processedDocs = documents.filter { it.processingStatus == "processed" }.associateBy { it.id }
        if (processedDocs.isEmpty() || chunks.isEmpty()) {
            val msg = when (language) {
                AppLanguage.GU -> "હજી કોઈ પ્રોસેસ્ડ PDF દસ્તાવેજ ઉપલબ્ધ નથી. કૃપા કરીને PDF Knowledge Base મોડ્યુલમાં PDF અપલોડ કરો."
                AppLanguage.HI -> "अभी कोई प्रोसेस्ड PDF दस्तावेज़ उपलब्ध नहीं है। कृपया PDF Knowledge Base मॉड्यूल में PDF अपलोड करें।"
                AppLanguage.EN -> "No processed PDF documents are available yet. Upload a selectable-text or scannable PDF in PDF Knowledge Base first."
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

        val scopedChunks = chunks.filter { it.documentId in processedDocs }
        var retrievalMode = "lexical"
        var relevant = retrieveRelevantChunks(query, scopedChunks)

        if (relevant.isEmpty() && enableSemanticFallback) {
            val semantic = semanticSelectChunks(query, scopedChunks)
            if (semantic.isNotEmpty()) {
                relevant = semantic
                retrievalMode = "hybrid_semantic"
            }
        }

        if (relevant.isEmpty()) {
            val lower = query.lowercase()
            if (lower.contains("summarize") || lower.contains("summary") || lower.contains("સારાંશ") || lower.contains("सारांश")) {
                relevant = scopedChunks.take(4)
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
                fallbackUsed = false,
                retrievalMode = retrievalMode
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
            appendLine("If the excerpts do NOT contain the answer, respond with summary starting with '[NOT_IN_DOCUMENT]' and explain briefly.")
            appendLine("Always mention exact page number(s). Write in ${language.englishName}.")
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
        val unsupported = summary.contains("[NOT_IN_DOCUMENT]", ignoreCase = true) ||
            body.contains("[NOT_IN_DOCUMENT]", ignoreCase = true)

        if (unsupported) {
            val cleanedMsg = when (language) {
                AppLanguage.GU -> "અપલોડ કરેલા PDF માં આ પ્રશ્નનો સ્પષ્ટ જવાબ મળ્યો નથી."
                AppLanguage.HI -> "अपलोड किए गए PDF में इस प्रश्न का स्पष्ट उत्तर नहीं मिला।"
                AppLanguage.EN -> "The uploaded PDF passages do not contain enough evidence to answer this question."
            }
            return GroundedKnowledgeAnswer(
                answer = cleanedMsg,
                citations = emptyList(),
                infoAvailable = false,
                matchedChunks = emptyList(),
                modelUsed = res.modelUsed,
                fallbackUsed = res.fallbackUsed,
                retrievalMode = retrievalMode
            )
        }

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
            fallbackUsed = res.fallbackUsed,
            retrievalMode = retrievalMode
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
