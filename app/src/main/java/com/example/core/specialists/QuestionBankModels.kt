package com.example.core.specialists

import com.example.core.orchestrator.GeneratedMcqItem

data class QuestionBankItem(
    val id: String,
    val questionText: String,
    val options: List<String>,
    val correctOption: String, // "A".."D" or ""
    val explanation: String,
    val examTrack: String,
    val year: Int,
    val subject: String,
    val topic: String,
    val difficulty: String, // "easy" | "medium" | "hard" | "unknown"
    val originType: String, // "verified_pyq" | "model_question" | "verified_news"
    val sourceRef: String,
    val answerVerified: Boolean,
    val bookmarked: Boolean = false,
    val revised: Boolean = false
)

data class QuestionBankFilterState(
    val examTrackFilter: String? = null,
    val topicFilter: String? = null,
    val difficultyFilter: String? = null,
    val verifiedOnly: Boolean = false,
    val bookmarksOnly: Boolean = false,
    val searchQuery: String = ""
)

object QuestionBankAssembler {

    fun assemble(
        pyqs: List<PyqQuestionDoc>,
        mockTests: List<MockTestDoc>,
        newsMcqs: List<GeneratedMcqItem>,
        bookmarkedIds: Set<String>,
        revisedIds: Set<String>
    ): List<QuestionBankItem> {
        val seenHashes = mutableSetOf<String>()
        val result = mutableListOf<QuestionBankItem>()

        pyqs.forEach { q ->
            val h = q.contentHash.ifBlank { DeduplicationHash.sha256(q.questionText) }
            if (seenHashes.add(h)) {
                val id = "qb_${h.take(18)}"
                result.add(
                    QuestionBankItem(
                        id = id,
                        questionText = q.questionText,
                        options = q.options,
                        correctOption = q.correctOption.uppercase(),
                        explanation = q.explanation,
                        examTrack = q.examTrack,
                        year = q.year,
                        subject = q.subject.ifBlank { "General Studies" },
                        topic = q.topic.ifBlank { q.subject },
                        difficulty = "medium",
                        originType = q.originType,
                        sourceRef = if (q.originType == "verified_pyq") "Imported PYQ (${q.year.takeIf { it > 0 } ?: "---"})" else "Model Question",
                        answerVerified = q.correctOption in setOf("A", "B", "C", "D"),
                        bookmarked = id in bookmarkedIds || q.id in bookmarkedIds,
                        revised = id in revisedIds || q.id in revisedIds
                    )
                )
            }
        }

        mockTests.forEach { test ->
            test.parsedQuestions().forEach { mq ->
                val h = DeduplicationHash.sha256(mq.question)
                if (seenHashes.add(h)) {
                    val id = "qb_${h.take(18)}"
                    result.add(
                        QuestionBankItem(
                            id = id,
                            questionText = mq.question,
                            options = mq.options,
                            correctOption = mq.correctOption.uppercase(),
                            explanation = mq.explanation,
                            examTrack = test.examTrack,
                            year = 0,
                            subject = mq.subject.ifBlank { "General Studies" },
                            topic = mq.topic.ifBlank { mq.subject },
                            difficulty = test.difficulty,
                            originType = "model_question",
                            sourceRef = test.title,
                            answerVerified = mq.correctOption in setOf("A", "B", "C", "D"),
                            bookmarked = id in bookmarkedIds,
                            revised = id in revisedIds
                        )
                    )
                }
            }
        }

        newsMcqs.forEach { nm ->
            val h = DeduplicationHash.sha256(nm.question)
            if (seenHashes.add(h)) {
                val id = "qb_${h.take(18)}"
                result.add(
                    QuestionBankItem(
                        id = id,
                        questionText = nm.question,
                        options = nm.options,
                        correctOption = nm.correctOption.uppercase(),
                        explanation = nm.explanation,
                        examTrack = "gpsc_1_2",
                        year = 0,
                        subject = "Current Affairs",
                        topic = "Verified News",
                        difficulty = "medium",
                        originType = "verified_news",
                        sourceRef = "Grounded Current Affairs",
                        answerVerified = nm.correctOption in setOf("A", "B", "C", "D"),
                        bookmarked = id in bookmarkedIds,
                        revised = id in revisedIds
                    )
                )
            }
        }
        return result
    }

    fun applyFilter(items: List<QuestionBankItem>, filter: QuestionBankFilterState): List<QuestionBankItem> {
        val q = filter.searchQuery.trim().lowercase()
        return items.filter { item ->
            (filter.examTrackFilter == null || item.examTrack == filter.examTrackFilter) &&
                (filter.topicFilter == null || item.topic.equals(filter.topicFilter, ignoreCase = true) || item.subject.equals(filter.topicFilter, ignoreCase = true)) &&
                (filter.difficultyFilter == null || item.difficulty.equals(filter.difficultyFilter, ignoreCase = true)) &&
                (!filter.verifiedOnly || (item.answerVerified && item.originType != "model_question")) &&
                (!filter.bookmarksOnly || item.bookmarked) &&
                (q.isEmpty() || item.questionText.lowercase().contains(q) || item.topic.lowercase().contains(q) || item.subject.lowercase().contains(q))
        }
    }
}
