package com.example.core.specialists

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONObject
import java.security.MessageDigest

object DeduplicationHash {
    fun sha256(input: String): String {
        val normalized = input.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun docId(prefix: String, content: String): String = "${prefix}_${sha256(content).take(20)}"
}

// ---- PYQ Models ----

@Keep
@IgnoreExtraProperties
data class PyqSourceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val examTrack: String = "gpsc_1_2",
    val year: Int = 0,
    val documentId: String = "",
    val sourceRef: String = "",
    val questionCount: Int = 0,
    val verifiedSource: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PyqQuestionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourceId: String = "",
    val examTrack: String = "gpsc_1_2",
    val year: Int = 0,
    val subject: String = "General Studies",
    val topic: String = "",
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val explanation: String = "",
    val originType: String = "verified_pyq", // "verified_pyq" | "model_question"
    val contentHash: String = "",
    val language: String = "gu",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ---- Current Affairs Models ----

@Keep
@IgnoreExtraProperties
data class CurrentAffairsSourceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val domain: String = "",
    val lastFetchedDate: String = "",
    val itemCount: Int = 0,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CurrentAffairsItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "general",
    val region: String = "India",
    val examTrack: String = "gpsc_1_2",
    val language: String = "gu",
    val publishedDate: String = "",
    val sourceUrl: String = "",
    val sourceTitle: String = "",
    val outdated: Boolean = false,
    val staticGkLinks: List<String> = emptyList(),
    val contentHash: String = "",
    val verifiedGrounded: Boolean = false,
    val createdAt: Timestamp? = null
)

// ---- Mock Test Models ----

data class MockQuestionItem(
    val index: Int,
    val question: String,
    val options: List<String>,
    val correctOption: String,
    val explanation: String,
    val subject: String = "General Studies",
    val topic: String = "Mixed"
) {
    fun toJsonString(): String = JSONObject().apply {
        put("i", index)
        put("q", question)
        put("opts", org.json.JSONArray(options))
        put("ans", correctOption)
        put("exp", explanation)
        put("sub", subject)
        put("top", topic)
    }.toString()

    companion object {
        fun fromJsonString(raw: String, fallbackIndex: Int = 0): MockQuestionItem? = runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("opts") ?: return@runCatching null
            val opts = (0 until arr.length()).map { arr.optString(it) }
            if (opts.size != 4) return@runCatching null
            MockQuestionItem(
                index = obj.optInt("i", fallbackIndex),
                question = obj.optString("q"),
                options = opts,
                correctOption = obj.optString("ans").uppercase(),
                explanation = obj.optString("exp"),
                subject = obj.optString("sub", "General Studies"),
                topic = obj.optString("top", "Mixed")
            )
        }.getOrNull()
    }
}

@Keep
@IgnoreExtraProperties
data class MockTestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val examTrack: String = "gpsc_1_2",
    val questionCount: Int = 25,
    val difficulty: String = "medium",
    val durationMinutes: Int = 30,
    val positiveMarks: Double = 1.0,
    val negativeMarks: Double = 0.30,
    val language: String = "gu",
    val questions: List<String> = emptyList(),
    val status: String = "ready",
    val createdAt: Timestamp? = null
) {
    fun parsedQuestions(): List<MockQuestionItem> =
        questions.mapIndexedNotNull { idx, raw -> MockQuestionItem.fromJsonString(raw, idx) }
}

@Keep
@IgnoreExtraProperties
data class TestAttemptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val examTrack: String = "gpsc_1_2",
    val status: String = "in_progress",
    val totalQuestions: Int = 0,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val skippedCount: Int = 0,
    val rawScore: Double = 0.0,
    val maxScore: Double = 1.0,
    val accuracyPercent: Double = 0.0,
    val totalTimeSeconds: Int = 0,
    val startedAtMs: Long = 0L,
    val completedAtMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestAnswerDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val attemptId: String = "",
    val testId: String = "",
    val questionIndex: Int = 0,
    val subject: String = "General Studies",
    val topic: String = "",
    val selectedOption: String = "",
    val correctOption: String = "A",
    val resultStatus: String = "skipped",
    val timeSpentSeconds: Int = 0,
    val markedForReview: Boolean = false,
    val createdAt: Timestamp? = null
)

// ---- Analytics Models ----

data class SubjectStat(
    val subject: String,
    val attempted: Int,
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val accuracyPercent: Double,
    val avgSeconds: Double
) {
    fun toJsonString(): String = JSONObject().apply {
        put("subject", subject)
        put("attempted", attempted)
        put("correct", correct)
        put("wrong", wrong)
        put("skipped", skipped)
        put("accuracy", accuracyPercent)
        put("avgSec", avgSeconds)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): SubjectStat? = runCatching {
            val o = JSONObject(raw)
            SubjectStat(
                subject = o.optString("subject", "General Studies"),
                attempted = o.optInt("attempted", 0),
                correct = o.optInt("correct", 0),
                wrong = o.optInt("wrong", 0),
                skipped = o.optInt("skipped", 0),
                accuracyPercent = o.optDouble("accuracy", 0.0),
                avgSeconds = o.optDouble("avgSec", 0.0)
            )
        }.getOrNull()
    }
}

@Keep
@IgnoreExtraProperties
data class PerformanceReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodType: String = "overall", // "overall" | "weekly" | "monthly"
    val examTrack: String = "gpsc_1_2",
    val attemptsAnalyzed: Int = 0,
    val overallAccuracy: Double = 0.0,
    val avgSecondsPerQuestion: Double = 0.0,
    val weakTopics: List<String> = emptyList(),
    val strongTopics: List<String> = emptyList(),
    val recommendedRevision: List<String> = emptyList(),
    val subjectBreakdown: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

// ---- Knowledge Base Models ----

@Keep
@IgnoreExtraProperties
data class KnowledgeDocumentDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val fileName: String = "",
    val subject: String = "General Studies",
    val topic: String = "",
    val pageCount: Int = 0,
    val chunkCount: Int = 0,
    val fileSizeBytes: Long = 0L,
    val language: String = "en",
    val processingStatus: String = "pending", // pending|processing|processed|failed|no_text_ocr_required
    val errorMessage: String = "",
    val contentHash: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeChunkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val documentId: String = "",
    val subject: String = "General Studies",
    val topic: String = "",
    val pageNumber: Int = 1,
    val chunkIndex: Int = 0,
    val text: String = "",
    val language: String = "en",
    val tokenEstimate: Int = 0,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeQueryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val documentId: String = "",
    val query: String = "",
    val answer: String = "",
    val citations: List<String> = emptyList(),
    val infoAvailable: Boolean = false,
    val language: String = "en",
    val createdAt: Timestamp? = null
)
