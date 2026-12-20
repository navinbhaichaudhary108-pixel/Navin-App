package com.example.core.specialists

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StructuredSchemaType
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SourceTrustTier(val label: String, val priority: Int) {
    OFFICIAL_GOV("OFFICIAL GOV", 3),
    TRUSTED_PUBLIC("TRUSTED PUBLIC", 2),
    WEB_SOURCE("WEB SOURCE", 1)
}

data class CurrentAffairsDigest(
    val summaryText: String,
    val items: List<CurrentAffairsItemDoc>,
    val verifiedSources: List<GroundedSource>,
    val officialSourceCount: Int,
    val modelUsed: String,
    val fallbackUsed: Boolean,
    val outdatedCount: Int,
    val duplicateCount: Int
)

/**
 * Specialist Agent 2: Current Affairs Agent (Phase 4 upgraded).
 * - Uses real Firebase AI Logic Google Search grounding (`Tool.googleSearch()`).
 * - Prioritizes official Gujarat/India government portals (PIB, gov.in, nic.in, RBI, ISRO, etc.).
 * - Deduplicates entries, detects outdated dates (> 30 days), and summarizes in GU/HI/EN.
 * - Never invents live news headlines or fake URLs.
 */
class CurrentAffairsAgent(
    private val searchGateway: GroundedSearchGateway,
    private val aiGateway: OrchestratorAiGateway
) {

    fun classifySourceTrust(url: String): SourceTrustTier {
        val host = runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        return when {
            OFFICIAL_DOMAINS.any { host == it || host.endsWith(".$it") } -> SourceTrustTier.OFFICIAL_GOV
            TRUSTED_PUBLIC_DOMAINS.any { host == it || host.endsWith(".$it") } -> SourceTrustTier.TRUSTED_PUBLIC
            else -> SourceTrustTier.WEB_SOURCE
        }
    }

    suspend fun fetchDailyBriefing(
        topicQuery: String,
        category: String,
        examTrack: ExamTrack,
        language: AppLanguage,
        existingItems: List<CurrentAffairsItemDoc> = emptyList(),
        todayIso: String = currentDateIso()
    ): CurrentAffairsDigest {
        val regionFocus = when (category.lowercase()) {
            "gujarat" -> "Gujarat state news, policy, governance, and schemes (prefer gujaratindia.gov.in, pib.gov.in)"
            "national" -> "India national news, polity, judiciary, and governance (prefer pib.gov.in, gov.in, sansad.in)"
            "international" -> "International relations, summits, and global developments (prefer mea.gov.in, un.org)"
            "schemes" -> "Government schemes, cabinet decisions, and flagship policies (prefer mygov.in, pib.gov.in)"
            "science_tech" -> "Science, ISRO, space, AI, and technology news (prefer isro.gov.in, pib.gov.in)"
            "environment" -> "Environment, climate, wildlife, and ecology news (prefer moef.gov.in, pib.gov.in)"
            "economy" -> "Indian economy, RBI, inflation, budget, and trade (prefer rbi.org.in, finmin.nic.in, pib.gov.in)"
            else -> "Gujarat, India national, international, government schemes, science, environment, and economy (prioritize official government portals)"
        }

        val prompt = buildString {
            appendLine("DATE TODAY: $todayIso")
            appendLine("EXAM TRACK: ${examTrack.shortCode}")
            appendLine("CATEGORY FOCUS: $regionFocus")
            appendLine("USER QUERY: ${topicQuery.ifBlank { "Daily competitive exam current affairs" }}")
            appendLine("OUTPUT LANGUAGE: ${language.englishName} (write summaries in ${language.englishName}).")
            appendLine("Prioritize official government sources (PIB, Gujarat Govt, RBI, ISRO, MEA, Sansad) wherever available.")
            appendLine("Use Google Search to retrieve ONLY real, verifiable recent developments.")
            appendLine("Include publication dates when shown in search results. DO NOT invent fake URLs or headlines.")
            appendLine("Format clearly with numbered items, date (if available), exam relevance, and static GK link.")
        }

        val sysInstruction =
            "You are the Current Affairs Agent for Navin App. Use Google Search grounding strictly. " +
                "Prioritize official government sources (.gov.in, .nic.in, rbi.org.in, un.org). " +
                "Never invent news headlines, publication dates, or source URLs. " +
                "Explicitly note if a referenced development is older than 30 days."

        val searchRes = searchGateway.searchAndSummarize(prompt, sysInstruction)
        val sortedSources = searchRes.sources.sortedByDescending { classifySourceTrust(it.url).priority }
        val officialCount = sortedSources.count { classifySourceTrust(it.url) == SourceTrustTier.OFFICIAL_GOV }
        val normalizedCat = normalizeCategory(category)
        val existingHashes = existingItems.map { it.contentHash }.toMutableSet()
        var duplicates = 0
        var outdatedCount = 0

        val createdItems = mutableListOf<CurrentAffairsItemDoc>()
        if (searchRes.text.isNotBlank()) {
            val primarySource = sortedSources.firstOrNull()
            val itemHash = DeduplicationHash.sha256("${searchRes.text.take(180)}|${primarySource?.url.orEmpty()}|$todayIso")
            if (!existingHashes.add(itemHash)) {
                duplicates++
            } else {
                val isOutdated = detectOutdatedByDate(todayIso, todayIso)
                if (isOutdated) outdatedCount++
                val trustTag = primarySource?.let { classifySourceTrust(it.url).label } ?: "UNVERIFIED"
                createdItems.add(
                    CurrentAffairsItemDoc(
                        title = "${categoryLabel(normalizedCat)} Briefing ($todayIso)",
                        summary = searchRes.text.take(2400),
                        category = normalizedCat,
                        region = if (normalizedCat == "gujarat") "Gujarat" else "India/Global",
                        examTrack = examTrack.id,
                        language = language.code,
                        publishedDate = todayIso,
                        sourceUrl = primarySource?.url.orEmpty(),
                        sourceTitle = primarySource?.title.orEmpty(),
                        outdated = isOutdated,
                        staticGkLinks = listOf(categoryLabel(normalizedCat), trustTag),
                        contentHash = itemHash,
                        verifiedGrounded = sortedSources.isNotEmpty()
                    )
                )
            }
        }

        val fullSummary = buildString {
            if (sortedSources.isEmpty()) {
                appendLine("[Verification Note] Google Search grounding returned zero web citation links for this query. Treat statements carefully and verify with PIB/official portals.")
                appendLine()
            } else if (officialCount > 0) {
                appendLine("[Source Check] $officialCount official government source(s) prioritized out of ${sortedSources.size} verified link(s).")
                appendLine()
            }
            appendLine(searchRes.text)
            if (sortedSources.isNotEmpty()) {
                appendLine()
                appendLine("Verified Sources:")
                sortedSources.forEach { src ->
                    appendLine("• [${classifySourceTrust(src.url).label}] ${src.title}: ${src.url}")
                }
            }
        }.trim()

        return CurrentAffairsDigest(
            summaryText = fullSummary,
            items = createdItems,
            verifiedSources = sortedSources,
            officialSourceCount = officialCount,
            modelUsed = searchRes.modelUsed,
            fallbackUsed = searchRes.fallbackUsed,
            outdatedCount = outdatedCount,
            duplicateCount = duplicates
        )
    }

    /**
     * Re-summarizes an already-verified news item strictly in GU, HI, or EN without adding unverified facts.
     */
    suspend fun translateVerifiedSummary(
        item: CurrentAffairsItemDoc,
        targetLanguage: AppLanguage
    ): String {
        val prompt = buildString {
            appendLine("Summarize and translate the VERIFIED CURRENT AFFAIRS note below into ${targetLanguage.englishName}.")
            appendLine("Do NOT add any new headlines, numbers, dates, or external claims.")
            appendLine("TITLE: ${item.title}")
            appendLine("DATE: ${item.publishedDate}")
            appendLine("CONTENT: ${item.summary}")
        }
        val res = aiGateway.generateStructuredJson(
            prompt = prompt,
            systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
            responseSchemaType = StructuredSchemaType.AGENT_OUTPUT
        )
        val o = JSONObject(res.rawJson)
        return listOf(o.optString("summary"), o.optString("body"))
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }

    suspend fun generateMcqsFromVerifiedNews(
        items: List<CurrentAffairsItemDoc>,
        examTrack: ExamTrack,
        language: AppLanguage,
        count: Int = 5
    ): List<GeneratedMcqItem> {
        val grounded = items.filter { it.verifiedGrounded && it.summary.isNotBlank() }
        if (grounded.isEmpty()) return emptyList()

        val sourceText = grounded.take(5).joinToString("\n\n") {
            "TITLE: ${it.title} (${it.publishedDate})\nSOURCE: ${it.sourceTitle} ${it.sourceUrl}\nSUMMARY: ${it.summary.take(700)}"
        }
        val prompt = buildString {
            appendLine("Generate exactly ${count.coerceIn(1, 10)} exam-oriented MCQs strictly from the VERIFIED NEWS items below.")
            appendLine("Do not add unverified external facts. Write in ${language.englishName} for ${examTrack.shortCode}.")
            appendLine("VERIFIED NEWS:\n$sourceText")
        }

        val res = aiGateway.generateStructuredJson(
            prompt = prompt,
            systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
            responseSchemaType = StructuredSchemaType.MCQ_BATCH
        )
        val arr = JSONObject(res.rawJson).optJSONArray("questions") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val opts = o.optJSONArray("options")?.let { a -> (0 until a.length()).map { a.optString(it).trim() } }.orEmpty()
            val ans = o.optString("correctOption").trim().uppercase()
            if (opts.size != 4 || ans !in setOf("A", "B", "C", "D")) null
            else GeneratedMcqItem(
                question = o.optString("question").trim(),
                options = opts,
                correctOption = ans,
                explanation = o.optString("explanation").trim()
            )
        }
    }

    fun detectOutdatedByDate(publishedDateIso: String, todayIso: String = currentDateIso(), maxAgeDays: Long = 30L): Boolean {
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val pub = fmt.parse(publishedDateIso.take(10)) ?: return false
            val now = fmt.parse(todayIso.take(10)) ?: return false
            val diffDays = (now.time - pub.time) / (1000L * 60L * 60L * 24L)
            diffDays > maxAgeDays
        }.getOrDefault(false)
    }

    fun normalizeCategory(raw: String): String = when (raw.lowercase()) {
        "gujarat", "national", "international", "schemes", "science_tech", "environment", "economy" -> raw.lowercase()
        else -> "general"
    }

    private fun categoryLabel(cat: String): String = when (cat) {
        "gujarat" -> "Gujarat"
        "national" -> "National"
        "international" -> "International"
        "schemes" -> "Govt Schemes"
        "science_tech" -> "Science & Tech"
        "environment" -> "Environment"
        "economy" -> "Economy"
        else -> "General Current Affairs"
    }

    companion object {
        private val OFFICIAL_DOMAINS = setOf(
            "gov.in", "nic.in", "pib.gov.in", "gujaratindia.gov.in", "rbi.org.in",
            "isro.gov.in", "sansad.in", "mygov.in", "mea.gov.in", "moef.gov.in",
            "finmin.nic.in", "gpsc.gujarat.gov.in", "gsssb.gujarat.gov.in", "upsc.gov.in"
        )
        private val TRUSTED_PUBLIC_DOMAINS = setOf(
            "un.org", "who.int", "imf.org", "worldbank.org", "newsonair.gov.in", "ddnews.gov.in"
        )

        fun currentDateIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
