package com.example.core.specialists

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StructuredSchemaType
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.round

data class ExamMarkingScheme(
    val positiveMarks: Double,
    val negativeMarks: Double,
    val minutesPerQuestion: Double
)

data class ScoredMockResult(
    val attempt: TestAttemptDoc,
    val answers: List<TestAnswerDoc>
)

/**
 * Specialist Agent 3: Mock Test Agent.
 * - Supports 25, 50, and 100 question tests across difficulty levels.
 * - Generates in safe chunks of up to 10 unique MCQs per AI call (never truncates).
 * - Implements deterministic exam scoring with negative marking and per-question timing.
 */
class MockTestAgent(
    private val aiGateway: OrchestratorAiGateway
) {

    fun markingSchemeFor(track: ExamTrack): ExamMarkingScheme = when (track) {
        ExamTrack.UPSC_CSE -> ExamMarkingScheme(positiveMarks = 2.0, negativeMarks = 0.66, minutesPerQuestion = 1.2)
        ExamTrack.GPSC_1_2, ExamTrack.DYSO, ExamTrack.STI -> ExamMarkingScheme(positiveMarks = 1.0, negativeMarks = 0.30, minutesPerQuestion = 0.9)
        ExamTrack.TALATI, ExamTrack.CLERK, ExamTrack.GSSSB, ExamTrack.CCE -> ExamMarkingScheme(positiveMarks = 1.0, negativeMarks = 0.33, minutesPerQuestion = 0.6)
        ExamTrack.PSI, ExamTrack.FOREST_GUARD -> ExamMarkingScheme(positiveMarks = 1.0, negativeMarks = 0.25, minutesPerQuestion = 0.75)
    }

    suspend fun generateMockTest(
        title: String,
        examTrack: ExamTrack,
        requestedCount: Int, // 25, 50, or 100
        difficulty: String,
        language: AppLanguage,
        subjects: List<String> = listOf("Indian Polity", "History", "Geography", "Economy", "Gujarat GK", "Science & Tech"),
        existingPyqs: List<PyqQuestionDoc> = emptyList(),
        onProgress: (generated: Int, target: Int) -> Unit = { _, _ -> }
    ): MockTestDoc {
        val targetCount = when {
            requestedCount >= 100 -> 100
            requestedCount >= 50 -> 50
            else -> 25
        }
        val scheme = markingSchemeFor(examTrack)
        val collected = mutableListOf<MockQuestionItem>()
        val seenHashes = mutableSetOf<String>()

        // Seed with real verified user PYQs matching the track when available
        existingPyqs
            .filter { it.examTrack == examTrack.id && it.correctOption in setOf("A", "B", "C", "D") && it.options.size == 4 }
            .forEach { pyq ->
                if (collected.size < targetCount) {
                    val h = DeduplicationHash.sha256(pyq.questionText)
                    if (seenHashes.add(h)) {
                        collected.add(
                            MockQuestionItem(
                                index = collected.size,
                                question = pyq.questionText,
                                options = pyq.options,
                                correctOption = pyq.correctOption,
                                explanation = pyq.explanation,
                                subject = pyq.subject,
                                topic = pyq.topic.ifBlank { "Verified PYQ" }
                            )
                        )
                    }
                }
            }
        onProgress(collected.size, targetCount)

        // Generate remaining questions in safe chunks of 10 (prevents maxOutputTokens truncation)
        var batchIndex = 0
        val maxBatches = (targetCount / 10) + 3
        while (collected.size < targetCount && batchIndex < maxBatches) {
            val remaining = (targetCount - collected.size).coerceAtMost(10)
            val subject = subjects[batchIndex % subjects.size]
            val prompt = buildString {
                appendLine("Generate exactly $remaining UNIQUE exam-grade MCQs for ${examTrack.shortCode}.")
                appendLine("SUBJECT FOCUS: $subject")
                appendLine("DIFFICULTY: $difficulty")
                appendLine("LANGUAGE: ${language.englishName} (write EVERYTHING in ${language.englishName}).")
                appendLine("Each item must have exactly 4 clean options (no bullet prefixes), correctOption A/B/C/D, and concise explanation.")
            }
            val res = aiGateway.generateStructuredJson(
                prompt = prompt,
                systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
                responseSchemaType = StructuredSchemaType.MCQ_BATCH
            )
            val arr = JSONObject(res.rawJson).optJSONArray("questions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                if (collected.size >= targetCount) break
                val o = arr.optJSONObject(i) ?: continue
                val q = o.optString("question").trim()
                val opts = o.optJSONArray("options")?.let { a -> (0 until a.length()).map { a.optString(it).trim() } }.orEmpty()
                val ans = o.optString("correctOption").trim().uppercase()
                if (q.length < 5 || opts.size != 4 || ans !in setOf("A", "B", "C", "D")) continue
                val hash = DeduplicationHash.sha256(q)
                if (!seenHashes.add(hash)) continue
                collected.add(
                    MockQuestionItem(
                        index = collected.size,
                        question = q,
                        options = opts,
                        correctOption = ans,
                        explanation = o.optString("explanation").trim(),
                        subject = subject,
                        topic = subject
                    )
                )
            }
            batchIndex++
            onProgress(collected.size, targetCount)
        }

        if (collected.isEmpty()) {
            throw IllegalStateException("Mock Test Agent could not generate valid questions.")
        }

        val durationMinutes = (collected.size * scheme.minutesPerQuestion).toInt().coerceAtLeast(10)
        return MockTestDoc(
            title = title.ifBlank { "${examTrack.shortCode} ${collected.size}-Q Mock Test" },
            examTrack = examTrack.id,
            questionCount = collected.size,
            difficulty = difficulty.lowercase().takeIf { it in setOf("easy", "medium", "hard", "mixed") } ?: "medium",
            durationMinutes = durationMinutes,
            positiveMarks = scheme.positiveMarks,
            negativeMarks = scheme.negativeMarks,
            language = language.code,
            questions = collected.map { it.toJsonString() },
            status = "ready"
        )
    }

    /**
     * Pure deterministic scorer supporting positive marks, negative marking, skipped items,
     * accuracy percentage, and per-question timing.
     */
    fun scoreAttempt(
        test: MockTestDoc,
        selectedAnswers: Map<Int, String>, // questionIndex -> "A".."D"
        timeSpentByQuestion: Map<Int, Int>, // questionIndex -> seconds
        markedForReview: Set<Int>,
        startedAtMs: Long,
        completedAtMs: Long,
        attemptId: String = "att_local"
    ): ScoredMockResult {
        val questions = test.parsedQuestions()
        var correct = 0
        var wrong = 0
        var skipped = 0
        val answerDocs = mutableListOf<TestAnswerDoc>()

        questions.forEach { q ->
            val selected = selectedAnswers[q.index]?.trim()?.uppercase().orEmpty()
                .takeIf { it in setOf("A", "B", "C", "D") }.orEmpty()
            val status = when {
                selected.isEmpty() -> {
                    skipped++
                    "skipped"
                }
                selected == q.correctOption.uppercase() -> {
                    correct++
                    "correct"
                }
                else -> {
                    wrong++
                    "wrong"
                }
            }
            answerDocs.add(
                TestAnswerDoc(
                    attemptId = attemptId,
                    testId = test.id,
                    questionIndex = q.index,
                    subject = q.subject,
                    topic = q.topic,
                    selectedOption = selected,
                    correctOption = q.correctOption.uppercase(),
                    resultStatus = status,
                    timeSpentSeconds = (timeSpentByQuestion[q.index] ?: 0).coerceIn(0, 7200),
                    markedForReview = q.index in markedForReview
                )
            )
        }

        val totalQ = questions.size.coerceAtLeast(1)
        val answered = correct + wrong
        val rawScore = round2((correct * test.positiveMarks) - (wrong * test.negativeMarks))
        val maxScore = round2(totalQ * test.positiveMarks)
        val accuracy = if (answered > 0) round2((correct.toDouble() / answered.toDouble()) * 100.0) else 0.0
        val totalTime = ((completedAtMs - startedAtMs) / 1000L).toInt().coerceAtLeast(timeSpentByQuestion.values.sum())

        val attempt = TestAttemptDoc(
            id = attemptId,
            testId = test.id,
            testTitle = test.title,
            examTrack = test.examTrack,
            status = "submitted",
            totalQuestions = totalQ,
            answeredCount = answered,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            rawScore = rawScore,
            maxScore = maxScore,
            accuracyPercent = accuracy,
            totalTimeSeconds = totalTime,
            startedAtMs = startedAtMs,
            completedAtMs = completedAtMs
        )
        return ScoredMockResult(attempt = attempt, answers = answerDocs)
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
