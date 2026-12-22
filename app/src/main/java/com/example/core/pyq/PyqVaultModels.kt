package com.example.core.pyq

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.specialists.PyqImportParser
import org.json.JSONArray
import java.security.MessageDigest
import java.util.UUID

enum class PyqDifficulty(val storageKey: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard");

    fun label(language: AppLanguage): String = when (this) {
        EASY -> when (language) {
            AppLanguage.GU -> "સરળ"
            AppLanguage.HI -> "आसान"
            AppLanguage.EN -> "Easy"
        }
        MEDIUM -> when (language) {
            AppLanguage.GU -> "મધ્યમ"
            AppLanguage.HI -> "मध्यम"
            AppLanguage.EN -> "Medium"
        }
        HARD -> when (language) {
            AppLanguage.GU -> "કઠિન"
            AppLanguage.HI -> "कठिन"
            AppLanguage.EN -> "Hard"
        }
    }

    companion object {
        fun fromKey(raw: String): PyqDifficulty = when (raw.trim().lowercase()) {
            "easy", "સરળ", "आसान" -> EASY
            "hard", "difficult", "કઠિન", "कठिन" -> HARD
            else -> MEDIUM
        }
    }
}

enum class PyqSourceType(val storageKey: String) {
    PDF("pdf"),
    PHOTO("photo"),
    MANUAL("manual"),
    BULK_TEXT("bulk_text");

    fun label(language: AppLanguage): String = when (this) {
        PDF -> "PDF"
        PHOTO -> when (language) {
            AppLanguage.GU -> "ફોટો OCR"
            AppLanguage.HI -> "फ़ोटो OCR"
            AppLanguage.EN -> "Photo OCR"
        }
        MANUAL -> when (language) {
            AppLanguage.GU -> "મેન્યુઅલ"
            AppLanguage.HI -> "मैनुअल"
            AppLanguage.EN -> "Manual"
        }
        BULK_TEXT -> when (language) {
            AppLanguage.GU -> "પેસ્ટ"
            AppLanguage.HI -> "पेस्ट"
            AppLanguage.EN -> "Bulk Paste"
        }
    }

    companion object {
        fun fromKey(raw: String): PyqSourceType =
            entries.firstOrNull { it.storageKey.equals(raw.trim(), ignoreCase = true) } ?: MANUAL
    }
}

enum class PyqAnalysisMode {
    TREND, WEIGHTAGE, PATTERN, IMPORTANT;

    fun label(language: AppLanguage): String = when (this) {
        TREND -> when (language) {
            AppLanguage.GU -> "ટ્રેન્ડ"
            AppLanguage.HI -> "ट्रेंड"
            AppLanguage.EN -> "Trend"
        }
        WEIGHTAGE -> when (language) {
            AppLanguage.GU -> "વેઈટેજ"
            AppLanguage.HI -> "वेटेज"
            AppLanguage.EN -> "Weightage"
        }
        PATTERN -> when (language) {
            AppLanguage.GU -> "પેટર્ન વિશ્લેષણ"
            AppLanguage.HI -> "पैटर्न विश्लेषण"
            AppLanguage.EN -> "Pattern Analysis"
        }
        IMPORTANT -> when (language) {
            AppLanguage.GU -> "મહત્વના પ્રશ્નો"
            AppLanguage.HI -> "महत्वपूर्ण प्रश्न"
            AppLanguage.EN -> "Important Questions"
        }
    }
}

enum class PyqYearFilter {
    ALL, Y2024, Y2023, Y2022_2021;

    fun label(language: AppLanguage): String = when (this) {
        ALL -> when (language) {
            AppLanguage.GU -> "બધા વર્ષો"
            AppLanguage.HI -> "सभी वर्ष"
            AppLanguage.EN -> "All Years"
        }
        Y2024 -> "2024"
        Y2023 -> "2023"
        Y2022_2021 -> "2022–2021"
    }

    fun matches(year: Int): Boolean = when (this) {
        ALL -> true
        Y2024 -> year == 2024
        Y2023 -> year == 2023
        Y2022_2021 -> year == 2022 || year == 2021
    }
}

enum class PyqPriorityTier {
    VERY_HIGH, HIGH, MEDIUM;

    fun label(language: AppLanguage): String = when (this) {
        VERY_HIGH -> when (language) {
            AppLanguage.GU -> "મહત્વ: અતિ ઊંચું 🔥"
            AppLanguage.HI -> "महत्व: अति उच्च 🔥"
            AppLanguage.EN -> "Priority: Very High 🔥"
        }
        HIGH -> when (language) {
            AppLanguage.GU -> "ઊંચું"
            AppLanguage.HI -> "उच्च"
            AppLanguage.EN -> "High"
        }
        MEDIUM -> when (language) {
            AppLanguage.GU -> "મધ્યમ"
            AppLanguage.HI -> "मध्यम"
            AppLanguage.EN -> "Medium"
        }
    }
}

data class PyqRecord(
    val id: String = "pyq_${UUID.randomUUID().toString().replace("-", "").take(16)}",
    val examName: String,
    val year: Int,
    val subject: String,
    val topic: String,
    val questionText: String,
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val explanation: String = "",
    val difficulty: PyqDifficulty = PyqDifficulty.MEDIUM,
    val sourceType: PyqSourceType = PyqSourceType.MANUAL,
    val contentHash: String = computePyqContentHash(examName, year, questionText),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class PyqTopicWeight(
    val subject: String,
    val topic: String,
    val count: Int,
    val percent: Int,
    val fraction: Float,
    val priority: PyqPriorityTier
)

data class PyqTrendAnalytics(
    val totalMatching: Int,
    val trendLabel: String,
    val yearBreakdown: List<Pair<Int, Int>>,
    val rankedTopics: List<PyqTopicWeight>,
    val keyInsights: List<String>,
    val isEmpty: Boolean
)

data class PyqAiInsightResult(
    val trendHeadline: String,
    val insights: List<String>,
    val patternNote: String,
    val querySnapshot: String,
    val analyzedCount: Int,
    val generatedAtMs: Long = System.currentTimeMillis()
)

val DEFAULT_PYQ_EXAM_CHIPS = listOf("PSI", "GPSC Class 1-2", "DySO", "CCE")

fun computePyqContentHash(examName: String, year: Int, questionText: String): String {
    val norm = "${examName.trim().lowercase()}|$year|${
        questionText.trim().lowercase().replace(Regex("\\s+"), " ")
    }"
    val digest = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(24)
}

fun encodeOptionsJson(options: List<String>): String {
    val arr = JSONArray()
    options.take(4).forEach { arr.put(it.trim()) }
    return arr.toString()
}

fun decodeOptionsJson(json: String): List<String> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val value = arr.optString(i).trim()
                if (value.isNotBlank()) add(value)
            }
        }
    }.getOrDefault(emptyList())
}

fun matchesPyqExamFilter(recordExam: String, selectedChip: String): Boolean {
    if (selectedChip.isBlank() || selectedChip == "ALL") return true
    val r = recordExam.trim().lowercase()
    val s = selectedChip.trim().lowercase()
    if (r == s) return true
    return when {
        s.contains("gpsc") -> r.contains("gpsc")
        s.contains("psi") -> r.contains("psi") || r.contains("police")
        s.contains("dyso") -> r.contains("dyso") || r.contains("deputy")
        s.contains("cce") -> r.contains("cce") || r.contains("gsssb")
        else -> r.contains(s) || s.contains(r)
    }
}

/**
 * Splits bulk pasted text (or JSON/CSV via existing PyqImportParser) into clean,
 * verified PyqRecord drafts without fabricating any missing questions.
 */
fun parseBulkPyqText(
    rawText: String,
    defaultExam: String,
    defaultYear: Int,
    defaultSubject: String,
    defaultTopic: String
): List<PyqRecord> {
    val trimmed = rawText.trim()
    if (trimmed.length < 5) return emptyList()

    val safeExam = defaultExam.trim().ifBlank { "PSI" }
    val safeSubject = defaultSubject.trim().ifBlank { "General Studies" }
    val safeTopic = defaultTopic.trim().ifBlank { safeSubject }
    val safeYear = if (defaultYear in 1950..2035) defaultYear else 2024

    // Reuse existing JSON/CSV parser when pasted payload is structured
    if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
        val parsed = PyqImportParser.parseJson(
            rawJson = trimmed,
            defaultExamTrack = ExamTrack.PSI,
            defaultYear = safeYear,
            defaultLanguage = AppLanguage.GU,
            sourceId = "bulk_paste"
        )
        if (parsed.drafts.isNotEmpty()) {
            return parsed.drafts.map { q ->
                val cleanOpts = q.options.filter { it.isNotBlank() && it != "-" }
                PyqRecord(
                    examName = safeExam,
                    year = if (q.year in 1950..2035) q.year else safeYear,
                    subject = q.subject.ifBlank { safeSubject },
                    topic = q.topic.ifBlank { safeTopic },
                    questionText = q.questionText.trim(),
                    options = cleanOpts,
                    correctOption = q.correctOption.trim().uppercase(),
                    explanation = q.explanation.trim(),
                    difficulty = PyqDifficulty.MEDIUM,
                    sourceType = PyqSourceType.BULK_TEXT
                )
            }
        }
    }

    val questionStartRegex = Regex(
        """^(?:Q\.?\s*\d+[\.\)\:]?|પ્ર\.?\s*\d+[\.\)\:]?|પ્રશ્ન\s*\d+[\.\)\:]?|प्रश्न\s*\d+[\.\)\:]?|\d+[\.\)])\s*""",
        RegexOption.IGNORE_CASE
    )
    val optionRegex = Regex(
        """^(?:\(?([A-D])\)?[\.\)\:\-]|(?:\(?([અબકડકખગઘ])\)?[\.\)\:\-]))\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    val answerRegex = Regex(
        """^(?:ans|answer|correct|જવાબ|સાચો જવાબ|उत्तर)\s*[:\-]?\s*\(?([A-Dઅબકડ])\)?""",
        RegexOption.IGNORE_CASE
    )
    val yearInlineRegex = Regex("""\b(20\d{2}|19\d{2})\b""")

    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val blocks = mutableListOf<MutableList<String>>()

    val hasNumberedMarkers = lines.count { questionStartRegex.containsMatchIn(it) } >= 1
    if (hasNumberedMarkers) {
        var current = mutableListOf<String>()
        for (line in lines) {
            if (questionStartRegex.containsMatchIn(line) && current.isNotEmpty()) {
                blocks.add(current)
                current = mutableListOf()
            }
            current.add(line)
        }
        if (current.isNotEmpty()) blocks.add(current)
    } else {
        val rawParagraphs = trimmed.split(Regex("""\n\s*\n+"""))
            .map { p -> p.lines().map { it.trim() }.filter { it.isNotEmpty() } }
            .filter { it.isNotEmpty() }
        blocks.addAll(rawParagraphs.map { it.toMutableList() })
    }

    return blocks.mapNotNull { block ->
        val qParts = mutableListOf<String>()
        val opts = mutableListOf<String>()
        var correct = ""
        var detectedYear = safeYear
        val explanationParts = mutableListOf<String>()

        for (line in block) {
            val ansMatch = answerRegex.find(line)
            if (ansMatch != null) {
                correct = mapOptionLetter(ansMatch.groupValues[1])
                continue
            }
            val optMatch = optionRegex.find(line)
            if (optMatch != null && opts.size < 4) {
                opts.add(optMatch.groupValues[3].trim())
                continue
            }
            if (line.startsWith("સમજૂતી:") || line.startsWith("Explanation:", ignoreCase = true) || line.startsWith("व्याख्या:")) {
                explanationParts.add(line.substringAfter(":").trim())
                continue
            }
            val cleaned = line.replaceFirst(questionStartRegex, "").trim()
            if (cleaned.isNotBlank()) {
                if (qParts.isEmpty()) {
                    yearInlineRegex.find(cleaned)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { y ->
                        if (y in 1990..2035) detectedYear = y
                    }
                }
                qParts.add(cleaned)
            }
        }

        val finalQ = qParts.joinToString(" ").trim()
        if (finalQ.length < 5) return@mapNotNull null

        PyqRecord(
            examName = safeExam,
            year = detectedYear,
            subject = safeSubject,
            topic = safeTopic,
            questionText = finalQ,
            options = opts,
            correctOption = correct,
            explanation = explanationParts.joinToString(" ").trim(),
            difficulty = PyqDifficulty.MEDIUM,
            sourceType = PyqSourceType.BULK_TEXT
        )
    }.distinctBy { it.contentHash }
}

private fun mapOptionLetter(token: String): String = when (token.trim().uppercase()) {
    "A", "અ", "क" -> "A"
    "B", "બ", "ख" -> "B"
    "C", "ક", "ग" -> "C"
    "D", "ડ", "घ" -> "D"
    else -> ""
}

/**
 * Pure Kotlin local analytics computed strictly from the user's real imported PYQs.
 * Returns honest empty metrics ("---", 0, empty lists) when no PYQs match.
 */
fun computeLocalTrendAnalytics(
    records: List<PyqRecord>,
    topicQuery: String,
    language: AppLanguage
): PyqTrendAnalytics {
    val q = topicQuery.trim().lowercase()
    val filtered = if (q.isBlank()) {
        records
    } else {
        records.filter {
            it.topic.lowercase().contains(q) ||
                it.subject.lowercase().contains(q) ||
                it.questionText.lowercase().contains(q)
        }
    }

    if (filtered.isEmpty()) {
        return PyqTrendAnalytics(
            totalMatching = 0,
            trendLabel = "---",
            yearBreakdown = emptyList(),
            rankedTopics = emptyList(),
            keyInsights = emptyList(),
            isEmpty = true
        )
    }

    val yearCounts = filtered
        .groupingBy { it.year }
        .eachCount()
        .entries
        .sortedByDescending { it.key }
        .map { it.key to it.value }

    val trendLabel = when {
        yearCounts.size >= 2 -> {
            val newest = yearCounts[0]
            val prev = yearCounts[1]
            when {
                newest.second > prev.second -> when (language) {
                    AppLanguage.GU -> "↑ વધતો (${newest.first}: ${newest.second})"
                    AppLanguage.HI -> "↑ बढ़ता (${newest.first}: ${newest.second})"
                    AppLanguage.EN -> "↑ Rising (${newest.first}: ${newest.second})"
                }
                newest.second < prev.second -> when (language) {
                    AppLanguage.GU -> "↓ ઘટતો (${newest.first}: ${newest.second})"
                    AppLanguage.HI -> "↓ घटता (${newest.first}: ${newest.second})"
                    AppLanguage.EN -> "↓ Lower (${newest.first}: ${newest.second})"
                }
                else -> when (language) {
                    AppLanguage.GU -> "→ સ્થિર (${newest.first}: ${newest.second})"
                    AppLanguage.HI -> "→ स्थिर (${newest.first}: ${newest.second})"
                    AppLanguage.EN -> "→ Steady (${newest.first}: ${newest.second})"
                }
            }
        }
        yearCounts.size == 1 -> "${yearCounts[0].first}: ${yearCounts[0].second}"
        else -> "---"
    }

    val grouped = filtered.groupBy { it.subject.ifBlank { "General" } to it.topic.ifBlank { it.subject.ifBlank { "General" } } }
    val maxCount = grouped.values.maxOfOrNull { it.size } ?: 1
    val ranked = grouped.entries
        .sortedByDescending { it.value.size }
        .take(8)
        .mapIndexed { idx, (key, list) ->
            val count = list.size
            val pct = ((count * 100.0) / filtered.size).toInt().coerceIn(1, 100)
            val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)
            val priority = when {
                idx == 0 || pct >= 30 -> PyqPriorityTier.VERY_HIGH
                idx <= 2 || pct >= 15 -> PyqPriorityTier.HIGH
                else -> PyqPriorityTier.MEDIUM
            }
            PyqTopicWeight(
                subject = key.first,
                topic = key.second,
                count = count,
                percent = pct,
                fraction = fraction,
                priority = priority
            )
        }

    val topTopic = ranked.firstOrNull()
    val answeredCount = filtered.count { it.correctOption.isNotBlank() }
    val insights = buildList {
        if (topTopic != null) {
            add(
                when (language) {
                    AppLanguage.GU -> "સૌથી વધુ ભારાંક: \"${topTopic.topic}\" (${topTopic.count} પ્રશ્નો • ${topTopic.percent}%)."
                    AppLanguage.HI -> "सर्वाधिक भार: \"${topTopic.topic}\" (${topTopic.count} प्रश्न • ${topTopic.percent}%)."
                    AppLanguage.EN -> "Highest weightage: \"${topTopic.topic}\" (${topTopic.count} questions • ${topTopic.percent}%)."
                }
            )
        }
        if (yearCounts.isNotEmpty()) {
            val summary = yearCounts.take(3).joinToString(" • ") { "${it.first}: ${it.second}" }
            add(
                when (language) {
                    AppLanguage.GU -> "વર્ષવાર વિતરણ: $summary"
                    AppLanguage.HI -> "वर्षवार वितरण: $summary"
                    AppLanguage.EN -> "Year-wise split: $summary"
                }
            )
        }
        add(
            when (language) {
                AppLanguage.GU -> "વેરિફાઈડ જવાબ સાથે ઉપલબ્ધ: $answeredCount / ${filtered.size} પ્રશ્નો."
                AppLanguage.HI -> "सत्यापित उत्तर उपलब्ध: $answeredCount / ${filtered.size} प्रश्न।"
                AppLanguage.EN -> "Verified answers included: $answeredCount / ${filtered.size} questions."
            }
        )
    }

    return PyqTrendAnalytics(
        totalMatching = filtered.size,
        trendLabel = trendLabel,
        yearBreakdown = yearCounts,
        rankedTopics = ranked,
        keyInsights = insights,
        isEmpty = false
    )
}
