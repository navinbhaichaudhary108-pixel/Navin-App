package com.example

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AiGatewayResponse
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StructuredSchemaType
import com.example.core.specialists.CurrentAffairsAgent
import com.example.core.specialists.CurrentAffairsItemDoc
import com.example.core.specialists.DeduplicationHash
import com.example.core.specialists.GroundedSearchGateway
import com.example.core.specialists.GroundedSearchResponse
import com.example.core.specialists.GroundedSource
import com.example.core.specialists.KnowledgeBaseAgent
import com.example.core.specialists.KnowledgeChunkDoc
import com.example.core.specialists.KnowledgeDocumentDoc
import com.example.core.specialists.MockQuestionItem
import com.example.core.specialists.MockTestDoc
import com.example.core.specialists.PdfExtractionResult
import com.example.core.specialists.PdfTextExtractor
import com.example.core.specialists.PyqImportParser
import com.example.core.specialists.PyqQuestionDoc
import com.example.core.specialists.QuestionBankAssembler
import com.example.core.specialists.QuestionBankFilterState
import com.example.core.specialists.SourceTrustTier
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4PipelineTest {

    private class FakeAiGateway(
        private val handler: suspend (callIndex: Int, prompt: String, schemaType: StructuredSchemaType) -> AiGatewayResponse
    ) : OrchestratorAiGateway {
        var calls = 0
        override suspend fun generateStructuredJson(
            prompt: String,
            systemInstruction: String,
            responseSchemaType: StructuredSchemaType,
            preferredModelId: String,
            timeoutMs: Long
        ): AiGatewayResponse {
            calls++
            return handler(calls, prompt, responseSchemaType)
        }
    }

    private class FakeSearchGateway(
        private val handler: suspend (String) -> GroundedSearchResponse
    ) : GroundedSearchGateway {
        override suspend fun searchAndSummarize(
            prompt: String,
            systemInstruction: String,
            timeoutMs: Long
        ): GroundedSearchResponse = handler(prompt)
    }

    @Test
    fun regression_allTenAgentsRemainOperational() {
        assertEquals(10, AgentRegistry.allAgents.size)
        assertEquals(10, AgentRegistry.operationalIds().size)
        assertTrue(AgentRegistry.notConnectedIds().isEmpty())
    }

    // ---- 1. Advanced PDF Validation & Failure Honesty ----

    @Test
    fun pdfExtractor_validatesMagicHeaderAndRejectsCorruptStream() {
        assertTrue(PdfTextExtractor.isValidPdfHeader("%PDF-1.7\n".toByteArray()))
        assertFalse(PdfTextExtractor.isValidPdfHeader("not a pdf".toByteArray()))
        assertFalse(PdfTextExtractor.isValidPdfHeader(byteArrayOf(0x25, 0x50)))
        assertFalse(PdfTextExtractor.isValidPdfHeader(ByteArray(0)))

        val badStream = ByteArrayInputStream("invalid pdf bytes".toByteArray())
        val res = PdfTextExtractor.extractFromStream(badStream, "corrupt.pdf", 17L)
        assertTrue(res is PdfExtractionResult.Failure)
    }

    // ---- 2. PYQ Structured Import (JSON & CSV) ----

    @Test
    fun pyqImportParser_handlesJsonArrayObjectDuplicatesAndInvalidRows() {
        val existingHash = DeduplicationHash.sha256("Already stored question?")
        val jsonArray = """
            [
              {
                "questionText": "Which Article abolishes untouchability in India?",
                "options": ["Article 15", "Article 16", "Article 17", "Article 18"],
                "correctOption": "C",
                "subject": "Polity",
                "topic": "Fundamental Rights",
                "year": 2023,
                "examTrack": "gpsc_1_2",
                "originType": "verified_pyq"
              },
              {
                "questionText": "Which Article abolishes untouchability in India?",
                "options": ["Article 15", "Article 16", "Article 17", "Article 18"],
                "correctOption": "C"
              },
              {
                "questionText": "Already stored question?",
                "options": ["A1", "B1", "C1", "D1"],
                "correctOption": "A"
              },
              {
                "questionText": "Bad options row?",
                "options": ["Only one", "Two"],
                "correctOption": "A"
              }
            ]
        """.trimIndent()

        val preview = PyqImportParser.parseStructuredInput(
            rawText = jsonArray,
            defaultExamTrack = ExamTrack.GPSC_1_2,
            defaultYear = 2024,
            defaultLanguage = AppLanguage.EN,
            sourceId = "src_json",
            existingHashes = setOf(existingHash)
        )
        assertEquals(1, preview.drafts.size)
        assertEquals(2, preview.skippedDuplicates)
        assertEquals(1, preview.rejectedRows)
        assertEquals("verified_pyq", preview.drafts.first().originType)
        assertEquals("C", preview.drafts.first().correctOption)

        val jsonObject = """
            {"questions":[{"question":"Where is Gir National Park located?","optionA":"Junagadh","optionB":"Kutch","optionC":"Surat","optionD":"Dang","correctOption":"a","originType":"model_question"}]}
        """.trimIndent()
        val objPreview = PyqImportParser.parseStructuredInput(
            rawText = jsonObject,
            defaultExamTrack = ExamTrack.FOREST_GUARD,
            defaultYear = 2024,
            defaultLanguage = AppLanguage.EN,
            sourceId = "src_obj"
        )
        assertEquals(1, objPreview.drafts.size)
        assertEquals("model_question", objPreview.drafts.first().originType)
        assertEquals("A", objPreview.drafts.first().correctOption)
    }

    @Test
    fun pyqImportParser_handlesRfc4180CsvWithQuotedCommas() {
        val csv = """
            question,optionA,optionB,optionC,optionD,correctOption,subject,topic,year,originType
            "In Gujarat, which river flows west?",Sabarmati,"Tapi, Narmada",Godavari,Krishna,B,Geography,"Rivers, Gujarat",2022,verified_pyq
            "Short?",,,,A,Polity,Test,2022,model_question
        """.trimIndent()

        val preview = PyqImportParser.parseCsv(
            rawCsv = csv,
            defaultExamTrack = ExamTrack.GPSC_1_2,
            defaultYear = 2023,
            defaultLanguage = AppLanguage.EN,
            sourceId = "src_csv"
        )
        assertEquals(1, preview.drafts.size)
        assertEquals(1, preview.rejectedRows)
        assertEquals("Tapi, Narmada", preview.drafts.first().options[1])
        assertEquals("Rivers, Gujarat", preview.drafts.first().topic)
        assertEquals(2022, preview.drafts.first().year)
    }

    // ---- 3. Knowledge Retrieval (Semantic Fallback & Unsupported Guard) ----

    @Test
    fun knowledgeBaseAgent_semanticFallbackCrossLingualAndNotInDocGuard() = runTest {
        val doc = KnowledgeDocumentDoc(id = "doc_gu", fileName = "gujarat_notes.pdf", processingStatus = "processed")
        val chunks = listOf(
            KnowledgeChunkDoc(id = "c1", documentId = "doc_gu", pageNumber = 2, text = "લોથલ હડપ્પા સભ્યતાનું પ્રાચીન બંદર હતું."),
            KnowledgeChunkDoc(id = "c2", documentId = "doc_gu", pageNumber = 5, text = "બંધારણની કલમ 32 બંધારણીય ઉપચારનો અધિકાર આપે છે.")
        )

        // Call 1 = semanticSelectChunks returns index "0"; Call 2 = grounded answer
        val semanticGateway = FakeAiGateway { callIdx, _, _ ->
            if (callIdx == 1) {
                AiGatewayResponse("""{"summary":"0","body":"","keyPoints":[],"sourcesNote":""}""", "gemini-4-hydrogen", false)
            } else {
                AiGatewayResponse("""{"summary":"Lothal was an ancient Indus Valley port.","body":"Mentioned on page 2.","keyPoints":["Page 2"],"sourcesNote":"PDF"}""", "gemini-4-hydrogen", false)
            }
        }
        val agent = KnowledgeBaseAgent(semanticGateway)
        val crossLingual = agent.answerFromDocuments(
            query = "ancient harappan port in Gujarat",
            documents = listOf(doc),
            chunks = chunks,
            language = AppLanguage.EN,
            enableSemanticFallback = true
        )
        assertTrue(crossLingual.infoAvailable)
        assertEquals("hybrid_semantic", crossLingual.retrievalMode)
        assertEquals(listOf("gujarat_notes.pdf • p.2"), crossLingual.citations)

        // Unsupported answer guard via [NOT_IN_DOCUMENT]
        val guardGateway = FakeAiGateway { _, _, _ ->
            AiGatewayResponse("""{"summary":"[NOT_IN_DOCUMENT] Not stated in excerpts.","body":"","keyPoints":[],"sourcesNote":""}""", "gemini-4-hydrogen", false)
        }
        val guardAgent = KnowledgeBaseAgent(guardGateway)
        val rejected = guardAgent.answerFromDocuments(
            query = "Article 32",
            documents = listOf(doc),
            chunks = chunks,
            language = AppLanguage.EN
        )
        assertFalse(rejected.infoAvailable)
        assertTrue(rejected.citations.isEmpty())
    }

    // ---- 4. Current Affairs Trust Prioritization & Translation ----

    @Test
    fun currentAffairsAgent_prioritizesOfficialGovSourcesAndTranslatesSummary() = runTest {
        val searchGateway = FakeSearchGateway {
            GroundedSearchResponse(
                text = "Gujarat launches renewable energy grid corridor.",
                webSearchQueries = listOf("Gujarat renewable corridor"),
                sources = listOf(
                    GroundedSource("Example Blog", "https://randomnewsblog.example/post"),
                    GroundedSource("WHO", "https://www.who.int/update"),
                    GroundedSource("PIB India", "https://pib.gov.in/release/12345"),
                    GroundedSource("Gujarat Portal", "https://gujaratindia.gov.in/policy")
                ),
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val aiGateway = FakeAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"summary":"ગુજરાતે નવીનીકરણીય ઊર્જા ગ્રીડ કોરિડોર શરૂ કર્યો.","body":"સ્રોત: PIB","keyPoints":[],"sourcesNote":""}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val agent = CurrentAffairsAgent(searchGateway, aiGateway)
        assertEquals(SourceTrustTier.OFFICIAL_GOV, agent.classifySourceTrust("https://pib.gov.in/test"))
        assertEquals(SourceTrustTier.TRUSTED_PUBLIC, agent.classifySourceTrust("https://www.who.int/news"))
        assertEquals(SourceTrustTier.WEB_SOURCE, agent.classifySourceTrust("https://randomnewsblog.example/a"))

        val digest = agent.fetchDailyBriefing("energy", "gujarat", ExamTrack.GPSC_1_2, AppLanguage.EN, todayIso = "2026-12-20")
        assertEquals(2, digest.officialSourceCount)
        assertEquals(SourceTrustTier.OFFICIAL_GOV, agent.classifySourceTrust(digest.verifiedSources.first().url))
        assertTrue(digest.items.first().staticGkLinks.contains("OFFICIAL GOV"))

        val translated = agent.translateVerifiedSummary(digest.items.first(), AppLanguage.GU)
        assertTrue(translated.contains("ગુજરાતે"))
    }

    // ---- 5. Question Bank Assembly, Deduplication & Filtering ----

    @Test
    fun questionBankAssembler_deduplicatesAndFiltersAccurately() {
        val sharedText = "Which city is the capital of Gujarat?"
        val sharedHash = DeduplicationHash.sha256(sharedText)

        val pyqs = listOf(
            PyqQuestionDoc(
                id = "p1",
                examTrack = "gpsc_1_2",
                year = 2023,
                subject = "Geography",
                topic = "Capitals",
                questionText = sharedText,
                options = listOf("Gandhinagar", "Surat", "Rajkot", "Vadodara"),
                correctOption = "A",
                originType = "verified_pyq",
                contentHash = sharedHash
            )
        )
        val mocks = listOf(
            MockTestDoc(
                id = "m1",
                title = "Mock A",
                examTrack = "upsc_cse",
                difficulty = "hard",
                questions = listOf(
                    MockQuestionItem(0, sharedText, listOf("A", "B", "C", "D"), "A", "Dup", "Geography").toJsonString(),
                    MockQuestionItem(1, "Who chaired the Drafting Committee?", listOf("Nehru", "Ambedkar", "Patel", "Prasad"), "B", "Dr. B.R. Ambedkar", "Polity", "Constitution").toJsonString()
                )
            )
        )
        val newsMcqs = listOf(
            GeneratedMcqItem("Which portal publishes official Govt press releases?", listOf("PIB", "Blog", "Forum", "Wiki"), "A", "PIB India")
        )

        val assembled = QuestionBankAssembler.assemble(
            pyqs = pyqs,
            mockTests = mocks,
            newsMcqs = newsMcqs,
            bookmarkedIds = setOf("p1"),
            revisedIds = emptySet()
        )
        // Duplicate question across PYQ & MockTest must be deduplicated -> 3 unique items total
        assertEquals(3, assembled.size)
        assertEquals(1, assembled.count { it.bookmarked })

        val verifiedOnly = QuestionBankAssembler.applyFilter(assembled, QuestionBankFilterState(verifiedOnly = true))
        assertEquals(2, verifiedOnly.size)

        val bookmarksOnly = QuestionBankAssembler.applyFilter(assembled, QuestionBankFilterState(bookmarksOnly = true))
        assertEquals(1, bookmarksOnly.size)
        assertEquals("Geography", bookmarksOnly.first().subject)

        val hardUpsc = QuestionBankAssembler.applyFilter(assembled, QuestionBankFilterState(examTrackFilter = "upsc_cse", difficultyFilter = "hard"))
        assertEquals(1, hardUpsc.size)
        assertEquals("Polity", hardUpsc.first().subject)

        val searchPib = QuestionBankAssembler.applyFilter(assembled, QuestionBankFilterState(searchQuery = "press releases"))
        assertEquals(1, searchPib.size)
        assertEquals("verified_news", searchPib.first().originType)
    }
}
