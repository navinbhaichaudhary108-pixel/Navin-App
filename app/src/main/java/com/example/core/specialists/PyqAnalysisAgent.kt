package com.example.core.specialists

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StructuredSchemaType
import org.json.JSONArray
import org.json.JSONObject

data class PyqTrendReport(
    val totalVerifiedQuestions: Int,
    val totalModelQuestions: Int,
    val byExam: Map<String, Int>,
    val byYear: Map<Int, Int>,
    val bySubject: Map<String, Int>,
    val recurringTopics: List<Pair<String, Int>>,
    val repeatedQuestionCount: Int,
    val summaryText: String
)

/**
 * Specialist Agent 1: PYQ Analysis Agent.
 * - Analyzes verified imported PYQs strictly from user Firestore records.
 * - Extracts structured questions from real uploaded PDF chunks.
 * - Never fabricates exam names, years, or original PYQs.
 */
class PyqAnalysisAgent(
    private val aiGateway: OrchestratorAiGateway
) {

    fun analyzeRecords(
        questions: List<PyqQuestionDoc>,
        language: AppLanguage
    ): PyqTrendReport {
        if (questions.isEmpty()) {
            val msg = when (language) {
                AppLanguage.GU -> "હજી કોઈ ચકાસાયેલ PYQ પેપર આયાત કરેલું નથી. કૃપા કરીને Knowledge Base માં PDF અપલોડ કરીને PYQ એક્સટ્રેક્ટ કરો. Navin App નકલી PYQ બનાવતું નથી."
                AppLanguage.HI -> "अभी कोई सत्यापित PYQ पेपर आयात नहीं किया गया है। कृपया Knowledge Base में PDF अपलोड कर PYQ निकालें। Navin App नकली PYQ नहीं बनाता।"
                AppLanguage.EN -> "No verified PYQ papers have been imported yet. Upload a real question paper PDF in PDF Knowledge Base to extract and analyze PYQs. Navin App never fabricates original PYQs."
            }
            return PyqTrendReport(
                totalVerifiedQuestions = 0,
                totalModelQuestions = 0,
                byExam = emptyMap(),
                byYear = emptyMap(),
                bySubject = emptyMap(),
                recurringTopics = emptyList(),
                repeatedQuestionCount = 0,
                summaryText = msg
            )
        }

        val verified = questions.count { it.originType == "verified_pyq" }
        val model = questions.count { it.originType != "verified_pyq" }
        val byExam = questions.groupingBy { it.examTrack }.eachCount()
        val byYear = questions.filter { it.year > 0 }.groupingBy { it.year }.eachCount().toSortedMap(compareByDescending { it })
        val bySubject = questions.groupingBy { it.subject.ifBlank { "General Studies" } }.eachCount()
            .entries.sortedByDescending { it.value }.associate { it.key to it.value }
        val recurringTopics = questions
            .map { it.topic.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key to it.value }

        val seenHashes = mutableSetOf<String>()
        var repeated = 0
        questions.forEach { q ->
            val h = q.contentHash.ifBlank { DeduplicationHash.sha256(q.questionText) }
            if (!seenHashes.add(h)) repeated++
        }

        val summary = buildString {
            appendLine("Verified PYQs: $verified | Model Questions: $model | Repeated detected: $repeated")
            if (byYear.isNotEmpty()) {
                appendLine("Years covered: " + byYear.entries.joinToString(", ") { "${it.key} (${it.value})" })
            }
            if (bySubject.isNotEmpty()) {
                appendLine("Top subjects: " + bySubject.entries.take(5).joinToString(", ") { "${it.key}: ${it.value}" })
            }
            if (recurringTopics.isNotEmpty()) {
                appendLine("Recurring topics: " + recurringTopics.take(5).joinToString(", ") { "${it.first} (${it.second}x)" })
            }
        }.trim()

        return PyqTrendReport(
            totalVerifiedQuestions = verified,
            totalModelQuestions = model,
            byExam = byExam,
            byYear = byYear,
            bySubject = bySubject,
            recurringTopics = recurringTopics,
            repeatedQuestionCount = repeated,
            summaryText = summary
        )
    }

    /**
     * Extracts real questions strictly from supplied PDF text chunks.
     * Marks originType = "verified_pyq" because the text comes from a real uploaded paper.
     */
    suspend fun extractQuestionsFromPdfChunks(
        chunks: List<KnowledgeChunkDoc>,
        examTrack: ExamTrack,
        year: Int,
        sourceId: String,
        language: AppLanguage
    ): List<PyqQuestionDoc> {
        if (chunks.isEmpty()) return emptyList()
        val combinedText = chunks.take(6).joinToString("\n\n") { "[Page ${it.pageNumber}]\n${it.text}" }.take(7000)
        val prompt = buildString {
            appendLine("TASK: Extract ONLY actual multiple-choice questions that literally appear in the PDF excerpt below.")
            appendLine("DO NOT invent or fabricate any question that is not present in the excerpt.")
            appendLine("If an answer key is not visible in the text, set correctOption to \"\" (empty) and explanation to \"Answer key not found in excerpt\".")
            appendLine("EXAM: ${examTrack.shortCode}, YEAR: $year, LANGUAGE: ${language.englishName}")
            appendLine("PDF EXCERPT:\n$combinedText")
        }

        val response = aiGateway.generateStructuredJson(
            prompt = prompt,
            systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
            responseSchemaType = StructuredSchemaType.MCQ_BATCH
        )
        return parseExtractedPyqs(response.rawJson, examTrack, year, sourceId, language)
    }

    private fun parseExtractedPyqs(
        rawJson: String,
        examTrack: ExamTrack,
        year: Int,
        sourceId: String,
        language: AppLanguage
    ): List<PyqQuestionDoc> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("questions") ?: JSONArray()
        val out = mutableListOf<PyqQuestionDoc>()
        val seen = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val qText = item.optString("question").trim()
            if (qText.length < 5) continue
            val optsArr = item.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }
            if (opts.size != 4) continue
            val hash = DeduplicationHash.sha256(qText)
            if (!seen.add(hash)) continue
            val ans = item.optString("correctOption").trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: ""
            out.add(
                PyqQuestionDoc(
                    sourceId = sourceId,
                    examTrack = examTrack.id,
                    year = year,
                    subject = item.optString("subject", "General Studies").ifBlank { "General Studies" },
                    topic = item.optString("topic", ""),
                    questionText = qText,
                    options = opts,
                    correctOption = ans,
                    explanation = item.optString("explanation", ""),
                    originType = "verified_pyq",
                    contentHash = hash,
                    language = language.code
                )
            )
        }
        return out
    }
}
