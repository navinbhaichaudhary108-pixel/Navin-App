package com.example.core.orchestrator

import com.example.core.localization.AppLanguage

data class GeneratedMcqItem(
    val question: String,
    val options: List<String>,
    val correctOption: String,
    val explanation: String
)

data class VerificationReport(
    val passed: Boolean,
    val warnings: List<String>,
    val duplicateQuestionCount: Int,
    val hasVerifiedSources: Boolean,
    val languageMatches: Boolean,
    val fabricatedClaimRisk: Boolean
)

/**
 * Verifies Chief Orchestrator responses before surfacing them to learners.
 * Enforces completeness, language consistency, duplicate MCQ checks,
 * source availability honesty, and PYQ fabrication checks.
 */
object ResponseVerifier {

    private val sourceClaimRegex = Regex("""https?://\S+|\baccording to (?:gpsc|upsc) official paper \d{4}\b""", RegexOption.IGNORE_CASE)

    fun verify(
        query: String,
        responseText: String,
        expectedLanguage: AppLanguage,
        mcqs: List<GeneratedMcqItem> = emptyList(),
        sourcesProvided: List<String> = emptyList(),
        involvedNotConnectedAgents: List<String> = emptyList()
    ): VerificationReport {
        val warnings = mutableListOf<String>()
        val trimmed = responseText.trim()

        // 1. Completeness check
        if (trimmed.length < 20 && mcqs.isEmpty()) {
            warnings.add("Response is too brief or incomplete.")
        }

        // 2. Language correctness check
        val languageMatches = if (trimmed.length >= 25) {
            val detected = LanguageDetector.detectScriptLanguage(trimmed, fallback = expectedLanguage)
            detected == expectedLanguage
        } else {
            true
        }
        if (!languageMatches) {
            warnings.add("Output script may differ from requested language (${expectedLanguage.englishName}).")
        }

        // 3. Duplicate MCQ check
        val duplicateCount = countDuplicateQuestions(mcqs)
        if (duplicateCount > 0) {
            warnings.add("Detected $duplicateCount duplicate MCQ stem(s).")
        }

        // 4. Option validity check (must have 4 options A-D)
        val invalidMcqCount = mcqs.count { it.options.size != 4 || it.correctOption.uppercase() !in setOf("A", "B", "C", "D") }
        if (invalidMcqCount > 0) {
            warnings.add("$invalidMcqCount MCQ item(s) had invalid A/B/C/D options.")
        }

        // 5. Unsupported claim / fabricated source detection
        val fabricatedClaimRisk = sourcesProvided.isEmpty() && sourceClaimRegex.containsMatchIn(trimmed)
        if (fabricatedClaimRisk) {
            warnings.add("Response mentions an unverified external link or official paper without a verified source record.")
        }

        // 6. Source availability notice
        val hasVerifiedSources = sourcesProvided.isNotEmpty()
        if (!hasVerifiedSources && involvedNotConnectedAgents.isEmpty() && query.isNotBlank()) {
            warnings.add("No live external citations attached; verify official syllabus/gazette facts before exams.")
        }

        // 7. Honest notice when Phase 3 specialist is required
        if (involvedNotConnectedAgents.isNotEmpty()) {
            warnings.add("Specialist module(s) pending Phase 3 integration: ${involvedNotConnectedAgents.joinToString(", ")}.")
        }

        val fatalFailure = (trimmed.length < 20 && mcqs.isEmpty()) || fabricatedClaimRisk || invalidMcqCount > 0
        return VerificationReport(
            passed = !fatalFailure,
            warnings = warnings,
            duplicateQuestionCount = duplicateCount,
            hasVerifiedSources = hasVerifiedSources,
            languageMatches = languageMatches,
            fabricatedClaimRisk = fabricatedClaimRisk
        )
    }

    fun countDuplicateQuestions(mcqs: List<GeneratedMcqItem>): Int {
        if (mcqs.size <= 1) return 0
        val seen = mutableSetOf<String>()
        var duplicates = 0
        for (item in mcqs) {
            val normalized = item.question.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            if (normalized.isNotEmpty() && !seen.add(normalized)) {
                duplicates++
            }
        }
        return duplicates
    }
}
