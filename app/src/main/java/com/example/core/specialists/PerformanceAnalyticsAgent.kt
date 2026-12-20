package com.example.core.specialists

import com.example.core.model.ExamTrack
import kotlin.math.round

data class AnalyticsComputation(
    val report: PerformanceReportDoc,
    val subjectStats: List<SubjectStat>,
    val improvementDeltaPercent: Double?,
    val summaryText: String
)

/**
 * Specialist Agent 4: Performance Analytics Agent.
 * Computes ALL metrics deterministically from real student test_attempts and test_answers.
 * NEVER fabricates scores, accuracies, or topic rankings.
 */
object PerformanceAnalyticsAgent {

    fun computeReport(
        attempts: List<TestAttemptDoc>,
        answers: List<TestAnswerDoc>,
        examTrack: ExamTrack,
        periodType: String = "overall", // "overall" | "weekly" | "monthly"
        nowMs: Long = System.currentTimeMillis()
    ): AnalyticsComputation {
        val windowMs = when (periodType) {
            "weekly" -> 7L * 24L * 60L * 60L * 1000L
            "monthly" -> 30L * 24L * 60L * 60L * 1000L
            else -> Long.MAX_VALUE
        }
        val filteredAttempts = attempts
            .filter { it.status == "submitted" }
            .filter { windowMs == Long.MAX_VALUE || it.completedAtMs == 0L || (nowMs - it.completedAtMs) <= windowMs }
            .sortedBy { it.completedAtMs }

        if (filteredAttempts.isEmpty()) {
            val emptyReport = PerformanceReportDoc(
                periodType = periodType,
                examTrack = examTrack.id,
                attemptsAnalyzed = 0,
                overallAccuracy = 0.0,
                avgSecondsPerQuestion = 0.0,
                weakTopics = emptyList(),
                strongTopics = emptyList(),
                recommendedRevision = listOf("Complete your first mock test to unlock verified performance analytics."),
                subjectBreakdown = emptyList()
            )
            return AnalyticsComputation(
                report = emptyReport,
                subjectStats = emptyList(),
                improvementDeltaPercent = null,
                summaryText = "No submitted mock test attempts found for the selected period ($periodType). Complete a test to generate real analytics."
            )
        }

        val attemptIds = filteredAttempts.map { it.id }.toSet()
        val scopedAnswers = answers.filter { attemptIds.contains(it.attemptId) }

        val totalCorrect = filteredAttempts.sumOf { it.correctCount }
        val totalWrong = filteredAttempts.sumOf { it.wrongCount }
        val totalAnswered = totalCorrect + totalWrong
        val totalQuestions = filteredAttempts.sumOf { it.totalQuestions }.coerceAtLeast(1)
        val totalTimeSec = filteredAttempts.sumOf { it.totalTimeSeconds }

        val overallAccuracy = if (totalAnswered > 0) round2((totalCorrect.toDouble() / totalAnswered.toDouble()) * 100.0) else 0.0
        val avgSecPerQ = round2(totalTimeSec.toDouble() / totalQuestions.toDouble())

        // Improvement over time: compare last attempt vs first attempt when >= 2 exist
        val improvementDelta = if (filteredAttempts.size >= 2) {
            round2(filteredAttempts.last().accuracyPercent - filteredAttempts.first().accuracyPercent)
        } else {
            null
        }

        // Subject breakdown from real test_answers
        val subjectStats = scopedAnswers
            .groupBy { it.subject.ifBlank { "General Studies" } }
            .map { (subject, rows) ->
                val cor = rows.count { it.resultStatus == "correct" }
                val wrg = rows.count { it.resultStatus == "wrong" }
                val skp = rows.count { it.resultStatus == "skipped" }
                val att = cor + wrg
                val acc = if (att > 0) round2((cor.toDouble() / att.toDouble()) * 100.0) else 0.0
                val avgSec = if (rows.isNotEmpty()) round2(rows.sumOf { it.timeSpentSeconds }.toDouble() / rows.size.toDouble()) else 0.0
                SubjectStat(
                    subject = subject,
                    attempted = att,
                    correct = cor,
                    wrong = wrg,
                    skipped = skp,
                    accuracyPercent = acc,
                    avgSeconds = avgSec
                )
            }
            .sortedBy { it.accuracyPercent }

        val weakTopics = subjectStats.filter { it.attempted > 0 && it.accuracyPercent < 60.0 }.map { it.subject }
        val strongTopics = subjectStats.filter { it.attempted > 0 && it.accuracyPercent >= 75.0 }.map { it.subject }

        val recommendations = buildList {
            weakTopics.forEach { add("Revise $it (accuracy below 60%)") }
            if (avgSecPerQ > 65.0) add("Practice timed drills to reduce average time per question (${avgSecPerQ}s).")
            if (isEmpty() && filteredAttempts.isNotEmpty()) {
                add("Maintain consistency and take a higher-difficulty mock test next.")
            }
        }

        val summaryText = buildString {
            appendLine("Attempts analyzed ($periodType): ${filteredAttempts.size}")
            appendLine("Overall accuracy: $overallAccuracy% | Avg time/question: ${avgSecPerQ}s")
            improvementDelta?.let {
                val sign = if (it >= 0) "+" else ""
                appendLine("Improvement trend: $sign$it% (first vs latest attempt)")
            }
            if (weakTopics.isNotEmpty()) appendLine("Weak subjects: ${weakTopics.joinToString(", ")}")
            if (strongTopics.isNotEmpty()) appendLine("Strong subjects: ${strongTopics.joinToString(", ")}")
            if (recommendations.isNotEmpty()) appendLine("Recommended: ${recommendations.joinToString("; ")}")
        }.trim()

        val report = PerformanceReportDoc(
            periodType = periodType,
            examTrack = examTrack.id,
            attemptsAnalyzed = filteredAttempts.size,
            overallAccuracy = overallAccuracy,
            avgSecondsPerQuestion = avgSecPerQ,
            weakTopics = weakTopics,
            strongTopics = strongTopics,
            recommendedRevision = recommendations,
            subjectBreakdown = subjectStats.map { it.toJsonString() }
        )

        return AnalyticsComputation(
            report = report,
            subjectStats = subjectStats,
            improvementDeltaPercent = improvementDelta,
            summaryText = summaryText
        )
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
