package com.example.core.specialists

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import org.json.JSONArray
import org.json.JSONObject

data class PyqImportPreview(
    val drafts: List<PyqQuestionDoc>,
    val skippedDuplicates: Int,
    val rejectedRows: Int,
    val errors: List<String>
)

/**
 * Structured PYQ importer supporting JSON and CSV batches.
 * Validates exam tracks, years, exact 4 options, answer keys, originType,
 * and deduplicates against both the incoming batch and existing user PYQs.
 */
object PyqImportParser {

    fun parseStructuredInput(
        rawText: String,
        defaultExamTrack: ExamTrack,
        defaultYear: Int,
        defaultLanguage: AppLanguage,
        sourceId: String,
        existingHashes: Set<String> = emptySet()
    ): PyqImportPreview {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return PyqImportPreview(emptyList(), 0, 0, listOf("Input is empty."))
        }
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseJson(trimmed, defaultExamTrack, defaultYear, defaultLanguage, sourceId, existingHashes)
        } else {
            parseCsv(trimmed, defaultExamTrack, defaultYear, defaultLanguage, sourceId, existingHashes)
        }
    }

    fun parseJson(
        rawJson: String,
        defaultExamTrack: ExamTrack,
        defaultYear: Int,
        defaultLanguage: AppLanguage,
        sourceId: String,
        existingHashes: Set<String> = emptySet()
    ): PyqImportPreview {
        val errors = mutableListOf<String>()
        val drafts = mutableListOf<PyqQuestionDoc>()
        val seen = existingHashes.toMutableSet()
        var duplicates = 0
        var rejected = 0

        val array = try {
            if (rawJson.trimStart().startsWith("[")) {
                JSONArray(rawJson)
            } else {
                val root = JSONObject(rawJson)
                root.optJSONArray("questions") ?: throw IllegalArgumentException("JSON object must contain a 'questions' array.")
            }
        } catch (e: Exception) {
            return PyqImportPreview(emptyList(), 0, 1, listOf("Invalid JSON: ${e.message}"))
        }

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj == null) {
                rejected++
                errors.add("Row ${i + 1}: expected JSON object.")
                continue
            }
            val qText = obj.optString("questionText").ifBlank { obj.optString("question") }.trim()
            if (qText.length < 5) {
                rejected++
                errors.add("Row ${i + 1}: question text too short.")
                continue
            }
            val opts = extractOptionsFromJson(obj)
            if (opts.size != 4 || opts.any { it.isBlank() }) {
                rejected++
                errors.add("Row ${i + 1}: must supply exactly 4 non-empty options.")
                continue
            }
            val hash = DeduplicationHash.sha256(qText)
            if (!seen.add(hash)) {
                duplicates++
                continue
            }
            val trackId = normalizeExamTrack(obj.optString("examTrack"), defaultExamTrack)
            val year = obj.optInt("year", defaultYear).let { if (it in 1950..2035) it else defaultYear }
            val ans = obj.optString("correctOption").trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: ""
            val origin = obj.optString("originType").trim().lowercase()
                .takeIf { it in setOf("verified_pyq", "model_question") } ?: "verified_pyq"
            val lang = obj.optString("language").trim().lowercase()
                .takeIf { it in setOf("gu", "hi", "en") } ?: defaultLanguage.code

            drafts.add(
                PyqQuestionDoc(
                    id = "draft_${hash.take(16)}",
                    sourceId = sourceId,
                    examTrack = trackId,
                    year = year,
                    subject = obj.optString("subject", "General Studies").trim().ifBlank { "General Studies" }.take(100),
                    topic = obj.optString("topic", "").trim().take(120),
                    questionText = qText.take(2000),
                    options = opts.map { it.trim() },
                    correctOption = ans,
                    explanation = obj.optString("explanation", "").trim().take(2000),
                    originType = origin,
                    contentHash = hash,
                    language = lang
                )
            )
        }
        return PyqImportPreview(drafts, duplicates, rejected, errors.take(10))
    }

    fun parseCsv(
        rawCsv: String,
        defaultExamTrack: ExamTrack,
        defaultYear: Int,
        defaultLanguage: AppLanguage,
        sourceId: String,
        existingHashes: Set<String> = emptySet()
    ): PyqImportPreview {
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) {
            return PyqImportPreview(emptyList(), 0, 1, listOf("CSV requires a header row plus at least one question row."))
        }
        val headers = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        val idxMap = headers.withIndex().associate { it.value to it.index }

        fun getCol(cols: List<String>, vararg keys: String): String {
            for (k in keys) {
                val idx = idxMap[k.lowercase()]
                if (idx != null && idx < cols.size) return cols[idx].trim()
            }
            return ""
        }

        val drafts = mutableListOf<PyqQuestionDoc>()
        val errors = mutableListOf<String>()
        val seen = existingHashes.toMutableSet()
        var duplicates = 0
        var rejected = 0

        for (lineIdx in 1 until lines.size) {
            val cols = splitCsvLine(lines[lineIdx])
            val qText = getCol(cols, "question", "questiontext", "question_text")
            if (qText.length < 5) {
                rejected++
                errors.add("Line ${lineIdx + 1}: question text missing or too short.")
                continue
            }
            val opts = listOf(
                getCol(cols, "optiona", "option_a", "a"),
                getCol(cols, "optionb", "option_b", "b"),
                getCol(cols, "optionc", "option_c", "c"),
                getCol(cols, "optiond", "option_d", "d")
            )
            if (opts.any { it.isBlank() }) {
                rejected++
                errors.add("Line ${lineIdx + 1}: all 4 options (optionA..optionD) are required.")
                continue
            }
            val hash = DeduplicationHash.sha256(qText)
            if (!seen.add(hash)) {
                duplicates++
                continue
            }
            val trackId = normalizeExamTrack(getCol(cols, "examtrack", "exam_track", "exam"), defaultExamTrack)
            val year = getCol(cols, "year").toIntOrNull()?.takeIf { it in 1950..2035 } ?: defaultYear
            val ans = getCol(cols, "correctoption", "correct_option", "answer", "ans")
                .uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: ""
            val origin = getCol(cols, "origintype", "origin_type", "origin")
                .lowercase().takeIf { it in setOf("verified_pyq", "model_question") } ?: "verified_pyq"
            val lang = getCol(cols, "language", "lang")
                .lowercase().takeIf { it in setOf("gu", "hi", "en") } ?: defaultLanguage.code

            drafts.add(
                PyqQuestionDoc(
                    id = "draft_${hash.take(16)}",
                    sourceId = sourceId,
                    examTrack = trackId,
                    year = year,
                    subject = getCol(cols, "subject").ifBlank { "General Studies" }.take(100),
                    topic = getCol(cols, "topic").take(120),
                    questionText = qText.take(2000),
                    options = opts,
                    correctOption = ans,
                    explanation = getCol(cols, "explanation").take(2000),
                    originType = origin,
                    contentHash = hash,
                    language = lang
                )
            )
        }
        return PyqImportPreview(drafts, duplicates, rejected, errors.take(10))
    }

    private fun extractOptionsFromJson(obj: JSONObject): List<String> {
        val arr = obj.optJSONArray("options")
        if (arr != null) {
            return (0 until arr.length()).map { arr.optString(it).trim() }
        }
        return listOf(
            obj.optString("optionA").trim(),
            obj.optString("optionB").trim(),
            obj.optString("optionC").trim(),
            obj.optString("optionD").trim()
        ).filter { it.isNotEmpty() }
    }

    private fun normalizeExamTrack(raw: String, fallback: ExamTrack): String {
        val key = raw.trim().lowercase().replace(" ", "_").replace("-", "_")
        return ExamTrack.entries.firstOrNull { it.id == key || it.shortCode.lowercase().replace(" ", "_") == key }?.id
            ?: fallback.id
    }

    internal fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}
