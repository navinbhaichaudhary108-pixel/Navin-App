package com.example.core.syllabus

import com.example.core.data.SyllabusMicroTopic
import com.example.core.data.SyllabusNanoTopic
import com.example.core.data.SyllabusSubject
import com.example.core.data.SyllabusTopic
import com.example.core.localization.AppLanguage
import com.example.core.localization.examTrackDisplayName
import com.example.core.model.ExamTrack
import com.example.core.recall.RecallScheduler
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SyllabusExamProfile(
    val id: String,
    val name: String,
    val targetEpochDay: Long = 0L,
    val description: String = "",
    val isCustom: Boolean = false
) {
    fun countdownBadge(todayEpochDay: Long = RecallScheduler.todayEpochDay()): String? {
        if (targetEpochDay <= 0L) return null
        return RecallScheduler.formatCountdownBadge(targetEpochDay, todayEpochDay)
    }
}

enum class SyllabusNodeLevel {
    SUBJECT,
    TOPIC,
    MICRO,
    NANO
}

data class SyllabusNodeEditorTarget(
    val isEdit: Boolean,
    val level: SyllabusNodeLevel,
    val subjectId: String? = null,
    val topicId: String? = null,
    val microId: String? = null,
    val nanoId: String? = null,
    val initialText: String = "",
    val parentLabel: String = ""
)

data class SyllabusDeleteTarget(
    val level: SyllabusNodeLevel,
    val subjectId: String,
    val topicId: String? = null,
    val microId: String? = null,
    val nanoId: String? = null,
    val label: String
)

object SyllabusHierarchyCodec {

    fun builtInExams(language: AppLanguage): List<SyllabusExamProfile> {
        val preferredOrder = listOf(
            ExamTrack.PSI,
            ExamTrack.GPSC_1_2,
            ExamTrack.CCE,
            ExamTrack.FOREST_GUARD,
            ExamTrack.UPSC_CSE,
            ExamTrack.DYSO,
            ExamTrack.STI,
            ExamTrack.GSSSB,
            ExamTrack.TALATI,
            ExamTrack.CLERK
        )
        return preferredOrder.map { track ->
            SyllabusExamProfile(
                id = track.id,
                name = examTrackDisplayName(track, language),
                targetEpochDay = 0L,
                description = "",
                isCustom = false
            )
        }
    }

    fun newId(prefix: String): String {
        val raw = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        return raw.replace(Regex("[^A-Za-z0-9_-]"), "_")
    }

    fun makeUniformNano(title: String, prefix: String = "n"): SyllabusNanoTopic {
        val clean = title.trim()
        return SyllabusNanoTopic(id = newId(prefix), gu = clean, hi = clean, en = clean)
    }

    fun makeUniformMicro(title: String, nanos: List<SyllabusNanoTopic> = emptyList(), prefix: String = "m"): SyllabusMicroTopic {
        val clean = title.trim()
        return SyllabusMicroTopic(id = newId(prefix), gu = clean, hi = clean, en = clean, nanoTopics = nanos)
    }

    fun makeUniformTopic(title: String, micros: List<SyllabusMicroTopic> = emptyList(), prefix: String = "t"): SyllabusTopic {
        val clean = title.trim()
        return SyllabusTopic(id = newId(prefix), gu = clean, hi = clean, en = clean, microTopics = micros)
    }

    fun makeUniformSubject(title: String, topics: List<SyllabusTopic> = emptyList(), prefix: String = "s"): SyllabusSubject {
        val clean = title.trim()
        return SyllabusSubject(id = newId(prefix), gu = clean, hi = clean, en = clean, topics = topics)
    }

    fun encodeTopicsJson(topics: List<SyllabusTopic>): String {
        val arr = JSONArray()
        topics.forEach { t ->
            val tObj = JSONObject()
                .put("id", t.id)
                .put("gu", t.gu)
                .put("hi", t.hi)
                .put("en", t.en)
            val mArr = JSONArray()
            t.microTopics.forEach { m ->
                val mObj = JSONObject()
                    .put("id", m.id)
                    .put("gu", m.gu)
                    .put("hi", m.hi)
                    .put("en", m.en)
                val nArr = JSONArray()
                m.nanoTopics.forEach { n ->
                    nArr.put(
                        JSONObject()
                            .put("id", n.id)
                            .put("gu", n.gu)
                            .put("hi", n.hi)
                            .put("en", n.en)
                    )
                }
                mObj.put("nanoTopics", nArr)
                mArr.put(mObj)
            }
            tObj.put("microTopics", mArr)
            arr.put(tObj)
        }
        return arr.toString()
    }

    fun decodeTopicsJson(json: String): List<SyllabusTopic> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val tObj = arr.optJSONObject(i) ?: continue
                    val mArr = tObj.optJSONArray("microTopics") ?: JSONArray()
                    val micros = buildList {
                        for (j in 0 until mArr.length()) {
                            val mObj = mArr.optJSONObject(j) ?: continue
                            val nArr = mObj.optJSONArray("nanoTopics") ?: JSONArray()
                            val nanos = buildList {
                                for (k in 0 until nArr.length()) {
                                    val nObj = nArr.optJSONObject(k) ?: continue
                                    val gu = nObj.optString("gu").ifBlank { nObj.optString("en") }
                                    if (gu.isBlank()) continue
                                    add(
                                        SyllabusNanoTopic(
                                            id = nObj.optString("id").ifBlank { newId("n") },
                                            gu = gu,
                                            hi = nObj.optString("hi").ifBlank { gu },
                                            en = nObj.optString("en").ifBlank { gu }
                                        )
                                    )
                                }
                            }
                            val mGu = mObj.optString("gu").ifBlank { mObj.optString("en") }
                            if (mGu.isBlank()) continue
                            add(
                                SyllabusMicroTopic(
                                    id = mObj.optString("id").ifBlank { newId("m") },
                                    gu = mGu,
                                    hi = mObj.optString("hi").ifBlank { mGu },
                                    en = mObj.optString("en").ifBlank { mGu },
                                    nanoTopics = nanos
                                )
                            )
                        }
                    }
                    val tGu = tObj.optString("gu").ifBlank { tObj.optString("en") }
                    if (tGu.isBlank()) continue
                    add(
                        SyllabusTopic(
                            id = tObj.optString("id").ifBlank { newId("t") },
                            gu = tGu,
                            hi = tObj.optString("hi").ifBlank { tGu },
                            en = tObj.optString("en").ifBlank { tGu },
                            microTopics = micros
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeIdSet(ids: Set<String>): String {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeIdSet(json: String): Set<String> {
        if (json.isBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(json)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    /**
     * Parses pasted bullet/numbered/indented text into a structured Subject -> Topic -> Micro -> Nano tree.
     * Supports pure offline splitting with Gujarati/Hindi/English text.
     */
    fun parseBulkText(subjectName: String, rawText: String): List<SyllabusSubject> {
        val lines = rawText.lines()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val defaultSubject = subjectName.trim().ifBlank { "નવો વિષય" }
        val bulletPrefixRegex = Regex("^\\s*(?:[-*•▪►✓]|\\d+[.)]|[A-Za-z][.)]|\\([a-zA-Z0-9]+\\))\\s*")

        val subjectBuilders = mutableListOf<SubjectBuilder>()
        var currentSubject: SubjectBuilder? = null
        var currentTopic: TopicBuilder? = null
        var currentMicro: MicroBuilder? = null

        fun ensureSubject(name: String): SubjectBuilder {
            val existing = currentSubject
            if (existing != null) return existing
            return SubjectBuilder(name).also {
                subjectBuilders.add(it)
                currentSubject = it
            }
        }

        fun ensureTopic(name: String): TopicBuilder {
            val existing = currentTopic
            if (existing != null) return existing
            val subj = ensureSubject(defaultSubject)
            return TopicBuilder(name).also {
                subj.topics.add(it)
                currentTopic = it
            }
        }

        fun ensureMicro(name: String): MicroBuilder {
            val existing = currentMicro
            if (existing != null) return existing
            val topic = ensureTopic("મુખ્ય મુદ્દાઓ")
            return MicroBuilder(name).also {
                topic.micros.add(it)
                currentMicro = it
            }
        }

        for (rawLine in lines) {
            val leadingSpaces = rawLine.takeWhile { it == ' ' || it == '\t' }
                .sumOf { if (it == '\t') 4 else 1.toInt() }
            val trimmed = rawLine.trim()
            val hasBullet = bulletPrefixRegex.containsMatchIn(rawLine)
            val cleaned = trimmed.replace(bulletPrefixRegex, "").trim()
            if (cleaned.isBlank()) continue

            val isHeading = cleaned.startsWith("#") || cleaned.endsWith(":") || cleaned.startsWith("વિષય:") || cleaned.startsWith("Subject:")
            val headingTitle = cleaned.removePrefix("#").removePrefix("#").removePrefix("વિષય:").removePrefix("Subject:").trimEnd(':').trim()

            when {
                isHeading && leadingSpaces <= 1 && !hasBullet && headingTitle.isNotBlank() -> {
                    val isExplicitSubject = cleaned.startsWith("વિષય:") || cleaned.startsWith("Subject:") ||
                        (cleaned.startsWith("#") && !cleaned.startsWith("##")) ||
                        (subjectName.isBlank() && currentSubject == null)
                    if (isExplicitSubject) {
                        currentSubject = SubjectBuilder(headingTitle).also { subjectBuilders.add(it) }
                        currentTopic = null
                        currentMicro = null
                    } else {
                        val subj = ensureSubject(defaultSubject)
                        currentTopic = TopicBuilder(headingTitle).also { subj.topics.add(it) }
                        currentMicro = null
                    }
                }
                leadingSpaces >= 4 -> {
                    ensureMicro("પેટા-વિભાગ").nanos.add(cleaned)
                }
                leadingSpaces >= 2 -> {
                    val topic = ensureTopic("મુખ્ય મુદ્દાઓ")
                    currentMicro = MicroBuilder(cleaned).also { topic.micros.add(it) }
                }
                hasBullet -> {
                    // Split comma/semicolon lists only when single line is clearly concise list items
                    val parts = if (cleaned.contains(";")) cleaned.split(";").map { it.trim() }.filter { it.isNotBlank() }
                    else listOf(cleaned)
                    val micro = ensureMicro(ensureTopic("મુખ્ય મુદ્દાઓ").name)
                    parts.forEach { micro.nanos.add(it) }
                }
                else -> {
                    // Plain line: create topic/micro cleanly
                    if (subjectBuilders.isEmpty()) {
                        ensureSubject(defaultSubject)
                    }
                    val topic = ensureTopic(defaultSubject)
                    val micro = MicroBuilder(cleaned)
                    micro.nanos.add(cleaned)
                    topic.micros.add(micro)
                    currentMicro = micro
                }
            }
        }

        return subjectBuilders.mapNotNull { sb ->
            val topics = sb.topics.mapNotNull { tb ->
                val micros = tb.micros.mapNotNull { mb ->
                    val nanos = if (mb.nanos.isEmpty()) listOf(makeUniformNano(mb.name))
                    else mb.nanos.map { makeUniformNano(it) }
                    makeUniformMicro(mb.name, nanos)
                }
                if (micros.isEmpty()) {
                    val fallbackMicro = makeUniformMicro(tb.name, listOf(makeUniformNano(tb.name)))
                    makeUniformTopic(tb.name, listOf(fallbackMicro))
                } else {
                    makeUniformTopic(tb.name, micros)
                }
            }
            if (topics.isEmpty()) null else makeUniformSubject(sb.name, topics)
        }
    }

    private class SubjectBuilder(val name: String, val topics: MutableList<TopicBuilder> = mutableListOf())
    private class TopicBuilder(val name: String, val micros: MutableList<MicroBuilder> = mutableListOf())
    private class MicroBuilder(val name: String, val nanos: MutableList<String> = mutableListOf())

    fun countNodes(subjects: List<SyllabusSubject>): Triple<Int, Int, Int> {
        val topicCount = subjects.sumOf { it.topics.size }
        val microCount = subjects.sumOf { s -> s.topics.sumOf { it.microTopics.size } }
        val nanoCount = subjects.sumOf { it.allNanoIds().size }
        return Triple(topicCount, microCount, nanoCount)
    }
}
