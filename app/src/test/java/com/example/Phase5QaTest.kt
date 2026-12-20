package com.example

import com.example.core.localization.AppLanguage
import com.example.core.localization.appCopyFor
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AiGatewayResponse
import com.example.core.orchestrator.ExecutionMode
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.IntentClassifier
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.OrchestratorEngine
import com.example.core.orchestrator.ResponseVerifier
import com.example.core.orchestrator.StructuredSchemaType
import com.example.core.orchestrator.TaskExecutionStatus
import com.example.core.specialists.CurrentAffairsAgent
import com.example.core.specialists.CurrentAffairsItemDoc
import com.example.core.specialists.GroundedSearchGateway
import com.example.core.specialists.GroundedSearchResponse
import com.example.core.specialists.GroundedSource
import com.example.core.specialists.KnowledgeBaseAgent
import com.example.core.specialists.KnowledgeChunkDoc
import com.example.core.specialists.KnowledgeDocumentDoc
import com.example.core.specialists.MockQuestionItem
import com.example.core.specialists.MockTestAgent
import com.example.core.specialists.MockTestDoc
import com.example.core.specialists.PdfExtractionResult
import com.example.core.specialists.PdfTextExtractor
import com.example.core.specialists.PyqImportParser
import com.example.core.specialists.SourceTrustTier
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5QaTest {

    @Before
    fun initPdfBox() {
        PDFBoxResourceLoader.init(RuntimeEnvironment.getApplication())
    }

    private fun buildTextPdfBytes(
        pages: List<String>,
        title: String = "GPSC Polity Notes",
        author: String = "Navin App QA",
        subject: String = "Indian Polity",
        password: String? = null
    ): ByteArray {
        val out = ByteArrayOutputStream()
        PDDocument().use { doc ->
            doc.documentInformation.title = title
            doc.documentInformation.author = author
            doc.documentInformation.subject = subject
            pages.forEach { text ->
                val page = PDPage()
                doc.addPage(page)
                if (text.isNotBlank()) {
                    PDPageContentStream(doc, page).use { cs ->
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 12f)
                        cs.newLineAtOffset(50f, 700f)
                        text.lines().forEachIndexed { idx, line ->
                            if (idx > 0) cs.newLineAtOffset(0f, -18f)
                            cs.showText(line)
                        }
                        cs.endText()
                    }
                }
            }
            if (!password.isNullOrBlank()) {
                val ap = AccessPermission()
                val spp = StandardProtectionPolicy(password, password, ap)
                spp.encryptionKeyLength = 128
                doc.protect(spp)
            }
            doc.save(out)
        }
        return out.toByteArray()
    }

    private fun fakeAiOk(summary: String = "Verified summary", body: String = "Detailed Indian Constitution notes covering Article 14 and Article 21 in clear English.") =
        object : OrchestratorAiGateway {
            override suspend fun generateStructuredJson(
                prompt: String,
                systemInstruction: String,
                responseSchemaType: StructuredSchemaType,
                preferredModelId: String,
                timeoutMs: Long
            ): AiGatewayResponse {
                val json = if (responseSchemaType == StructuredSchemaType.MCQ_BATCH) {
                    JSONObject()
                        .put("summary", summary)
                        .put(
                            "questions",
                            JSONArray().put(
                                JSONObject()
                                    .put("question", "Which Article guarantees equality before law?")
                                    .put("options", JSONArray(listOf("Article 14", "Article 19", "Article 21", "Article 32")))
                                    .put("correctOption", "A")
                                    .put("explanation", "Article 14 guarantees equality before law.")
                            )
                        )
                        .toString()
                } else {
                    JSONObject()
                        .put("summary", summary)
                        .put("body", body)
                        .put("keyPoints", JSONArray(listOf("Article 14", "Article 21")))
                        .toString()
                }
                return AiGatewayResponse(json, "gemini-4-hydrogen", fallbackUsed = false)
            }
        }

    // ==================== 1. ALL 10 AI AGENTS ROUTING & COORDINATION ====================

    @Test
    fun allTenSpecialistAgents_areRegisteredOperationalAndReachable() {
        val expectedIds = setOf(
            AgentRegistry.RESEARCH_AGENT,
            AgentRegistry.SYLLABUS_AGENT,
            AgentRegistry.PYQ_AGENT,
            AgentRegistry.MCQ_AGENT,
            AgentRegistry.CURRENT_AFFAIRS_AGENT,
            AgentRegistry.TUTOR_AGENT,
            AgentRegistry.MOCK_TEST_AGENT,
            AgentRegistry.ANALYTICS_AGENT,
            AgentRegistry.KNOWLEDGE_AGENT,
            AgentRegistry.STUDY_PLANNER_AGENT
        )
        assertEquals(10, AgentRegistry.allAgents.size)
        assertEquals(expectedIds, AgentRegistry.allAgents.map { it.id }.toSet())
        assertTrue(AgentRegistry.allAgents.all { it.operationalStatus.isOperationalInPhase2 })

        val routingQueries = mapOf(
            AgentRegistry.RESEARCH_AGENT to "Prepare detailed research notes on Panchayati Raj in Gujarat for GPSC",
            AgentRegistry.SYLLABUS_AGENT to "Map the GPSC Class 1-2 Prelims syllabus units and booklist",
            AgentRegistry.PYQ_AGENT to "Analyze repeated previous year questions (PYQ) for DySO",
            AgentRegistry.MCQ_AGENT to "Generate 5 MCQs on Fundamental Rights for GPSC",
            AgentRegistry.CURRENT_AFFAIRS_AGENT to "Latest Gujarat current affairs and government schemes news today",
            AgentRegistry.TUTOR_AGENT to "Explain Article 356 simply step by step for beginners",
            AgentRegistry.MOCK_TEST_AGENT to "Start a timed 50 question mock test for Talati exam",
            AgentRegistry.ANALYTICS_AGENT to "Show my weak subjects and test accuracy analytics",
            AgentRegistry.KNOWLEDGE_AGENT to "Search my uploaded PDF document for Article 368 procedure",
            AgentRegistry.STUDY_PLANNER_AGENT to "Create a 30 day study timetable plan for GPSC Prelims"
        )
        routingQueries.forEach { (agentId, prompt) ->
            val plan = IntentClassifier.classify(prompt, ExamTrack.GPSC_1_2, LanguagePreference.AUTO, AppLanguage.GU)
            assertTrue(
                "Expected '$agentId' in plan for query '$prompt', got ${plan.selectedAgentIds}",
                agentId in plan.selectedAgentIds
            )
        }
    }

    @Test
    fun orchestrator_multilingualAutoRouting_gujaratiAndHindi() {
        val guPlan = IntentClassifier.classify(
            "ગુજરાતીમાં GPSC માટે 5 MCQ બનાવો",
            ExamTrack.GPSC_1_2,
            LanguagePreference.AUTO,
            AppLanguage.GU
        )
        assertEquals(AppLanguage.GU, guPlan.languageResolution.responseLanguage)
        assertTrue(AgentRegistry.MCQ_AGENT in guPlan.selectedAgentIds)

        val hiPlan = IntentClassifier.classify(
            "भारत के संविधान पर हिंदी में नोट्स बनाइए",
            ExamTrack.UPSC_CSE,
            LanguagePreference.AUTO,
            AppLanguage.GU
        )
        assertEquals(AppLanguage.HI, hiPlan.languageResolution.responseLanguage)
        assertTrue(hiPlan.selectedAgentIds.isNotEmpty())
    }

    @Test
    fun orchestrator_quotaErrorFailsFastWithoutWastingRetries() = runBlocking {
        val callCount = AtomicInteger(0)
        val quotaFailingGateway = object : OrchestratorAiGateway {
            override suspend fun generateStructuredJson(
                prompt: String,
                systemInstruction: String,
                responseSchemaType: StructuredSchemaType,
                preferredModelId: String,
                timeoutMs: Long
            ): AiGatewayResponse {
                callCount.incrementAndGet()
                throw RuntimeException("HTTP 429 RESOURCE_EXHAUSTED: API quota exceeded")
            }
        }
        val engine = OrchestratorEngine(
            aiGateway = quotaFailingGateway,
            maxRetries = 2,
            retryBackoffMs = 0L
        )
        val result = engine.execute(
            userId = null,
            sessionId = "qa_quota",
            query = "Explain Indian Constitution Fundamental Rights",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )
        assertEquals("failed", result.status)
        assertEquals("Quota error must NOT trigger redundant retries", result.taskSnapshots.size, callCount.get())
        assertTrue(result.finalResponse.contains("quota", ignoreCase = true))
        assertTrue(result.taskSnapshots.all { it.status == TaskExecutionStatus.FAILED && it.retryCount == 0 })
    }

    @Test
    fun orchestrator_transientNetworkErrorRetriesAndRecovers() = runBlocking {
        val callCount = AtomicInteger(0)
        val flakyGateway = object : OrchestratorAiGateway {
            override suspend fun generateStructuredJson(
                prompt: String,
                systemInstruction: String,
                responseSchemaType: StructuredSchemaType,
                preferredModelId: String,
                timeoutMs: Long
            ): AiGatewayResponse {
                if (callCount.incrementAndGet() == 1) {
                    throw RuntimeException("Temporary socket reset while connecting")
                }
                return AiGatewayResponse(
                    JSONObject()
                        .put("summary", "Recovered cleanly")
                        .put("body", "Indian Constitution Article 21 protects life and personal liberty.")
                        .toString(),
                    "gemini-4-hydrogen",
                    fallbackUsed = false
                )
            }
        }
        val engine = OrchestratorEngine(
            aiGateway = flakyGateway,
            maxRetries = 2,
            retryBackoffMs = 0L
        )
        val result = engine.execute(
            userId = null,
            sessionId = "qa_retry_recover",
            query = "Explain Article 21 simply",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )
        assertEquals("success", result.status)
        assertEquals(result.taskSnapshots.size + 1, callCount.get())
        assertEquals(1, result.taskSnapshots.sumOf { it.retryCount })
    }

    @Test
    fun orchestrator_mockTestChatPreview_isHonestAbout25And50And100() = runBlocking {
        val mockGateway = object : OrchestratorAiGateway {
            private var seq = 0
            override suspend fun generateStructuredJson(
                prompt: String,
                systemInstruction: String,
                responseSchemaType: StructuredSchemaType,
                preferredModelId: String,
                timeoutMs: Long
            ): AiGatewayResponse {
                val arr = JSONArray()
                repeat(10) {
                    seq++
                    arr.put(
                        JSONObject()
                            .put("question", "Mock polity question number $seq about Constitution?")
                            .put("options", JSONArray(listOf("Option A $seq", "Option B $seq", "Option C $seq", "Option D $seq")))
                            .put("correctOption", "B")
                            .put("explanation", "Explanation for Q$seq")
                    )
                }
                return AiGatewayResponse(JSONObject().put("summary", "batch").put("questions", arr).toString(), "gemini-4-hydrogen", false)
            }
        }
        val engine = OrchestratorEngine(aiGateway = mockGateway, retryBackoffMs = 0L)
        val res = engine.execute(
            userId = null,
            sessionId = "qa_mock_100",
            query = "Create a 100 question mock test for GPSC",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )
        assertEquals("success", res.status)
        assertTrue(res.finalResponse.contains("25 questions"))
        assertTrue(res.finalResponse.contains("Requested 100 questions"))
        assertEquals(ExecutionMode.SEQUENTIAL, res.routingPlan.executionMode)
    }

    // ==================== 2. RESPONSE VERIFIER (FALSE POSITIVE & FABRICATION GUARD) ====================

    @Test
    fun responseVerifier_distinguishesVerifiedCitationsFromFabricatedLinks() {
        val withVerifiedSource = ResponseVerifier.verify(
            query = "Latest PIB notification",
            responseText = "According to PIB update https://pib.gov.in/PressReleasePage.aspx?PRID=123456 new scheme approved.",
            expectedLanguage = AppLanguage.EN,
            sourcesProvided = listOf("https://pib.gov.in/PressReleasePage.aspx?PRID=123456")
        )
        assertTrue(withVerifiedSource.passed)
        assertTrue(withVerifiedSource.hasVerifiedSources)
        assertFalse(withVerifiedSource.fabricatedClaimRisk)

        val withoutSource = ResponseVerifier.verify(
            query = "Latest PIB notification",
            responseText = "According to GPSC official paper 2024 https://fake-example.test/paper this question appeared.",
            expectedLanguage = AppLanguage.EN,
            sourcesProvided = emptyList()
        )
        assertFalse(withoutSource.passed)
        assertTrue(withoutSource.fabricatedClaimRisk)
    }

    // ==================== 3. REAL PDF PROCESSING TESTS (PDFBOX) ====================

    @Test
    fun pdfExtractor_normalMultiPagePdf_extractsTextPageNumbersAndChunks() {
        val pdfBytes = buildTextPdfBytes(
            pages = listOf(
                "Page one explains the Indian Constitution Preamble, Sovereignty, Socialism, Secularism, and Democratic Republic principles in detail for GPSC.",
                "Page two covers Fundamental Rights from Article 12 to Article 35 including Article 14 equality before law and Article 21 liberty."
            ),
            title = "Polity Handbook",
            author = "Navin Study Cell",
            subject = "Constitution"
        )
        assertTrue(PdfTextExtractor.isValidPdfHeader(pdfBytes))
        val res = PdfTextExtractor.extractFromStream(ByteArrayInputStream(pdfBytes), "polity.pdf", pdfBytes.size.toLong())
        assertTrue("Expected Success, got $res", res is PdfExtractionResult.Success)
        val ok = res as PdfExtractionResult.Success
        assertEquals(2, ok.pageCount)
        assertTrue(ok.chunks.any { it.pageNumber == 1 && it.text.contains("Preamble") })
        assertTrue(ok.chunks.any { it.pageNumber == 2 && it.text.contains("Article 21") })
        assertTrue(ok.unreadablePages.isEmpty())
    }

    @Test
    fun pdfExtractor_blankScannedPdf_returnsNoTextRequiresOcr() {
        val blankPdf = buildTextPdfBytes(pages = listOf("", ""))
        val res = PdfTextExtractor.extractFromStream(ByteArrayInputStream(blankPdf), "scanned.pdf", blankPdf.size.toLong())
        assertTrue("Blank/scanned PDF must NEVER report Success, got $res", res is PdfExtractionResult.NoTextRequiresOcr)
        val ocr = res as PdfExtractionResult.NoTextRequiresOcr
        assertEquals(2, ocr.pageCount)
    }

    @Test
    fun pdfExtractor_passwordProtectedEncryptedPdf_returnsClearFailure() {
        val encrypted = buildTextPdfBytes(
            pages = listOf("Confidential notes inside encrypted PDF document."),
            password = "secret-password"
        )
        val res = PdfTextExtractor.extractFromStream(ByteArrayInputStream(encrypted), "locked.pdf", encrypted.size.toLong())
        assertTrue("Encrypted PDF must return Failure, got $res", res is PdfExtractionResult.Failure)
        val err = (res as PdfExtractionResult.Failure).errorMessage.lowercase()
        assertTrue("Expected encrypted/password hint, got: $err", err.contains("password") || err.contains("encrypt"))
    }

    @Test
    fun pdfExtractor_corruptAndInvalidHeaderFiles_failHonestly() {
        val invalidHeader = "NOT A REAL PDF FILE CONTENT".toByteArray()
        assertFalse(PdfTextExtractor.isValidPdfHeader(invalidHeader))

        val corrupt = "%PDF-1.4\n%%%corrupt-garbage-bytes%%%".toByteArray()
        val res = PdfTextExtractor.extractFromStream(ByteArrayInputStream(corrupt), "broken.pdf", corrupt.size.toLong())
        assertTrue("Corrupt PDF must return Failure, got $res", res is PdfExtractionResult.Failure)
    }

    @Test
    fun knowledgeBaseAgent_unicodeGujaratiAndHindiRetrieval_plusNotFoundGuard() = runBlocking {
        val docs = listOf(
            KnowledgeDocumentDoc(
                id = "doc_gu",
                title = "Gujarat Polity",
                fileName = "gujarat_polity.pdf",
                subject = "Polity",
                processingStatus = "processed",
                pageCount = 2
            )
        )
        val chunks = listOf(
            KnowledgeChunkDoc(
                id = "c1",
                documentId = "doc_gu",
                pageNumber = 1,
                chunkIndex = 0,
                subject = "Polity",
                text = "ભારતીય બંધારણના અનુચ્છેદ 21 મુજબ જીવન અને વ્યક્તિગત સ્વાતંત્ર્યનો અધિકાર રક્ષિત છે."
            ),
            KnowledgeChunkDoc(
                id = "c2",
                documentId = "doc_gu",
                pageNumber = 2,
                chunkIndex = 1,
                subject = "Polity",
                text = "अनुच्छेद 14 कानून के समक्ष समानता की गारंटी देता है।"
            )
        )
        val kb = KnowledgeBaseAgent(fakeAiOk())
        val guMatches = kb.retrieveRelevantChunks("અનુચ્છેદ 21", chunks)
        assertEquals(1, guMatches.size)
        assertEquals(1, guMatches.first().pageNumber)

        val hiMatches = kb.retrieveRelevantChunks("अनुच्छेद 14 समानता", chunks)
        assertEquals(1, hiMatches.size)
        assertEquals(2, hiMatches.first().pageNumber)

        val notFound = kb.answerFromDocuments(
            query = "Quantum physics superconductivity formula",
            documents = docs,
            chunks = chunks,
            language = AppLanguage.EN,
            enableSemanticFallback = false
        )
        assertFalse(notFound.infoAvailable)
        assertTrue(notFound.citations.isEmpty())
    }

    // ==================== 4. PYQ IMPORT & DUPLICATE DETECTION ====================

    @Test
    fun pyqImportParser_validatesRowsDeduplicatesAndPreservesMetadata() {
        val csv = """
            questionText,optionA,optionB,optionC,optionD,correctOption,examTrack,year,subject,topic,originType
            "Who drafted the Constitution, Chairman?",Dr. B.R. Ambedkar,Dr. Rajendra Prasad,Nehru,Patel,A,gpsc_1_2,2022,Polity,Constituent Assembly,verified_pyq
            "Who drafted the Constitution, Chairman?",Dr. B.R. Ambedkar,Dr. Rajendra Prasad,Nehru,Patel,A,gpsc_1_2,2022,Polity,Constituent Assembly,verified_pyq
            "Hi",A,B,C,D,A,gpsc_1_2,2022,Polity,Test,verified_pyq
            "Missing option row",OnlyOne,OnlyTwo,,OnlyFour,B,gpsc_1_2,2022,Polity,Test,verified_pyq
            "Valid model question here?",Option1,Option2,Option3,Option4,C,dyso,2099,History,Modern,model_question
        """.trimIndent()
        val preview = PyqImportParser.parseStructuredInput(csv, ExamTrack.GPSC_1_2, 2023, AppLanguage.EN, "src_qa")
        assertEquals(2, preview.drafts.size)
        assertEquals(1, preview.skippedDuplicates)
        assertEquals(2, preview.rejectedRows)
        assertEquals(2022, preview.drafts[0].year)
        assertEquals("verified_pyq", preview.drafts[0].originType)
        // Invalid future year 2099 clamped/reverted to defaultYear 2023
        assertEquals(2023, preview.drafts[1].year)
        assertEquals("model_question", preview.drafts[1].originType)
    }

    // ==================== 5. CURRENT AFFAIRS TRUST & OUTDATED GUARD ====================

    @Test
    fun currentAffairsAgent_prioritizesOfficialSourcesAndFlagsUnverified() = runBlocking {
        val searchGateway = object : GroundedSearchGateway {
            override suspend fun searchAndSummarize(
                prompt: String,
                systemInstruction: String,
                timeoutMs: Long
            ): GroundedSearchResponse =
                GroundedSearchResponse(
                    text = "Gujarat renewable energy policy updated with solar park expansion.",
                    webSearchQueries = listOf("Gujarat solar park policy"),
                    sources = listOf(
                        GroundedSource("News Blog", "https://example-blog.in/gujarat-solar"),
                        GroundedSource("PIB Release", "https://pib.gov.in/PressReleasePage.aspx?PRID=99999")
                    ),
                    modelUsed = "gemini-4-hydrogen",
                    fallbackUsed = false
                )
        }
        val ca = CurrentAffairsAgent(searchGateway, fakeAiOk())
        assertEquals(SourceTrustTier.OFFICIAL_GOV, ca.classifySourceTrust("https://pib.gov.in/news"))
        assertEquals(SourceTrustTier.OFFICIAL_GOV, ca.classifySourceTrust("https://gujaratindia.gov.in/"))
        assertEquals(SourceTrustTier.WEB_SOURCE, ca.classifySourceTrust("https://example-blog.in/post"))

        val digest = ca.fetchDailyBriefing("Gujarat solar", "gujarat", ExamTrack.GPSC_1_2, AppLanguage.EN, todayIso = "2026-12-20")
        assertEquals(1, digest.officialSourceCount)
        assertEquals("https://pib.gov.in/PressReleasePage.aspx?PRID=99999", digest.verifiedSources.first().url)
        assertTrue(digest.items.first().verifiedGrounded)
        assertTrue(ca.detectOutdatedByDate("2026-10-01", "2026-12-20"))
        assertFalse(ca.detectOutdatedByDate("2026-12-15", "2026-12-20"))

        val emptySearch = object : GroundedSearchGateway {
            override suspend fun searchAndSummarize(
                prompt: String,
                systemInstruction: String,
                timeoutMs: Long
            ): GroundedSearchResponse =
                GroundedSearchResponse("No web results verified.", emptyList(), emptyList(), "gemini-4-hydrogen", false)
        }
        val unverifiedDigest = CurrentAffairsAgent(emptySearch, fakeAiOk())
            .fetchDailyBriefing("Obscure", "general", ExamTrack.GPSC_1_2, AppLanguage.EN, todayIso = "2026-12-20")
        assertFalse(unverifiedDigest.items.first().verifiedGrounded)
        assertTrue(unverifiedDigest.summaryText.contains("zero web citation links", ignoreCase = true))
    }

    // ==================== 6. MOCK TEST SCORING & NEGATIVE MARKING ====================

    @Test
    fun mockTestAgent_scoresAllExamSchemesWithAccurateNegativeMarkingAndRounding() {
        val agent = MockTestAgent(fakeAiOk())
        val schemes = mapOf(
            ExamTrack.UPSC_CSE to Pair(2.0, 0.66),
            ExamTrack.GPSC_1_2 to Pair(1.0, 0.30),
            ExamTrack.TALATI to Pair(1.0, 0.33),
            ExamTrack.PSI to Pair(1.0, 0.25)
        )
        schemes.forEach { (track, expected) ->
            val s = agent.markingSchemeFor(track)
            assertEquals("Positive marks mismatch for $track", expected.first, s.positiveMarks, 0.001)
            assertEquals("Negative marks mismatch for $track", expected.second, s.negativeMarks, 0.001)
        }

        // GPSC 4-question edge case: 1 right (+1.0), 2 wrong (-0.60), 1 skipped (0) => 0.40 / 4.0, 33.3% accuracy of attempted (1/3)
        val qs = (0 until 4).map { idx ->
            MockQuestionItem(idx, "Q$idx?", listOf("A", "B", "C", "D"), "A", "Exp", "Polity", "Rights").toJsonString()
        }
        val test = MockTestDoc(
            id = "mock_qa",
            title = "GPSC QA",
            examTrack = ExamTrack.GPSC_1_2.id,
            questionCount = 4,
            difficulty = "medium",
            durationMinutes = 10,
            positiveMarks = 1.0,
            negativeMarks = 0.30,
            language = "en",
            questions = qs
        )
        val result = agent.scoreAttempt(
            test = test,
            selectedAnswers = mapOf(0 to "A", 1 to "B", 2 to "C"),
            timeSpentByQuestion = mapOf(0 to 20, 1 to 30, 2 to 25),
            markedForReview = setOf(2, 3),
            startedAtMs = 1_000L,
            completedAtMs = 76_000L,
            attemptId = "att_qa"
        )
        assertEquals(1, result.attempt.correctCount)
        assertEquals(2, result.attempt.wrongCount)
        assertEquals(1, result.attempt.skippedCount)
        assertEquals(0.4, result.attempt.rawScore, 0.01)
        assertEquals(4.0, result.attempt.maxScore, 0.01)
        assertEquals(33.3, result.attempt.accuracyPercent, 0.2)
        assertTrue(result.answers[2].markedForReview)
        assertTrue(result.answers[3].markedForReview)

        // All wrong => negative raw score
        val allWrong = agent.scoreAttempt(
            test = test,
            selectedAnswers = mapOf(0 to "B", 1 to "B", 2 to "B", 3 to "B"),
            timeSpentByQuestion = emptyMap(),
            markedForReview = emptySet(),
            startedAtMs = 0L,
            completedAtMs = 10_000L,
            attemptId = "att_neg"
        )
        assertEquals(-1.2, allWrong.attempt.rawScore, 0.01)
        assertEquals(0.0, allWrong.attempt.accuracyPercent, 0.01)
    }

    // ==================== 7. MULTILINGUAL BRAND & NO STALE PHASE LABELS ====================

    @Test
    fun appStrings_guHiEn_haveExactNavinAppNameAndNoStalePhaseText() {
        AppLanguage.entries.forEach { lang ->
            val copy = appCopyFor(lang)
            assertEquals("Navin App", copy.appName)
            val allText = listOf(
                copy.phase1Badge,
                copy.apiNotConnectedBadge,
                copy.phase1NoticeTitle,
                copy.phase1NoticeBody,
                copy.backendPendingTitle,
                copy.backendPendingBody,
                copy.emptyWorkspaceTitle,
                copy.emptyWorkspaceBody,
                copy.pdfUploadCta,
                copy.chatEmptyHint
            ).joinToString(" | ")
            assertFalse("Stale Phase 1/2 text in $lang: $allText", allText.contains("Phase 1", true) || allText.contains("Phase 2", true) || allText.contains("ફેઝ ૧") || allText.contains("ફેઝ ૨") || allText.contains("फ़ेज़ 1") || allText.contains("फ़ेज़ 2"))
            assertFalse("Prohibited name in $lang", allText.contains("sarthi", true) || allText.contains("navin ai", true))
        }
    }
}
