package com.example

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AiGatewayResponse
import com.example.core.orchestrator.IntentClassifier
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.OrchestratorEngine
import com.example.core.orchestrator.StructuredSchemaType
import com.example.core.orchestrator.TaskExecutionStatus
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
import com.example.core.specialists.MockTestAgent
import com.example.core.specialists.MockTestDoc
import com.example.core.specialists.PdfTextExtractor
import com.example.core.specialists.PerformanceAnalyticsAgent
import com.example.core.specialists.PyqAnalysisAgent
import com.example.core.specialists.PyqQuestionDoc
import com.example.core.specialists.TestAnswerDoc
import com.example.core.specialists.TestAttemptDoc
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3SpecialistsTest {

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
    fun registry_allTenAgentsOperationalInPhase3() {
        assertEquals(10, AgentRegistry.operationalIds().size)
        assertTrue(AgentRegistry.notConnectedIds().isEmpty())
    }

    // ---- 1. PYQ Analysis Agent ----

    @Test
    fun pyqAgent_emptyStateNeverFabricates() {
        val agent = PyqAnalysisAgent(FakeAiGateway { _, _, _ -> error("Should not call AI") })
        val report = agent.analyzeRecords(emptyList(), AppLanguage.EN)
        assertEquals(0, report.totalVerifiedQuestions)
        assertEquals(0, report.totalModelQuestions)
        assertEquals(0, report.repeatedQuestionCount)
        assertTrue(report.summaryText.contains("never fabricates", ignoreCase = true))
    }

    @Test
    fun pyqAgent_analyzesDuplicatesYearsSubjectsAndExtractsFromPdf() = runTest {
        val h1 = DeduplicationHash.sha256("Which Article guarantees equality before law?")
        val records = listOf(
            PyqQuestionDoc(id = "1", examTrack = "gpsc_1_2", year = 2023, subject = "Polity", topic = "Fundamental Rights", questionText = "Which Article guarantees equality before law?", originType = "verified_pyq", contentHash = h1),
            PyqQuestionDoc(id = "2", examTrack = "gpsc_1_2", year = 2022, subject = "Polity", topic = "Fundamental Rights", questionText = "Which Article guarantees equality before law?", originType = "verified_pyq", contentHash = h1),
            PyqQuestionDoc(id = "3", examTrack = "upsc_cse", year = 2024, subject = "History", topic = "Indus Valley", questionText = "Model Q?", originType = "model_question")
        )
        val gateway = FakeAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"questions":[{"question":"Which river flows through Ahmedabad?","options":["Sabarmati","Tapi","Narmada","Mahi"],"correctOption":"A","explanation":"Sabarmati flows through Ahmedabad.","subject":"Gujarat Geography","topic":"Rivers"}]}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val agent = PyqAnalysisAgent(gateway)
        val report = agent.analyzeRecords(records, AppLanguage.EN)
        assertEquals(2, report.totalVerifiedQuestions)
        assertEquals(1, report.totalModelQuestions)
        assertEquals(1, report.repeatedQuestionCount)
        assertEquals("Fundamental Rights", report.recurringTopics.first().first)
        assertEquals(2, report.recurringTopics.first().second)

        val extracted = agent.extractQuestionsFromPdfChunks(
            chunks = listOf(KnowledgeChunkDoc(documentId = "doc1", pageNumber = 2, text = "Q1. Which river flows through Ahmedabad? A) Sabarmati B) Tapi C) Narmada D) Mahi")),
            examTrack = ExamTrack.GPSC_1_2,
            year = 2023,
            sourceId = "doc1",
            language = AppLanguage.EN
        )
        assertEquals(1, extracted.size)
        assertEquals("verified_pyq", extracted.first().originType)
        assertEquals("A", extracted.first().correctOption)
    }

    // ---- 2. Current Affairs Agent ----

    @Test
    fun currentAffairsAgent_handlesGroundedUrlsZeroSourcesAndOutdatedFlag() = runTest {
        val searchWithSource = FakeSearchGateway {
            GroundedSearchResponse(
                text = "1. Gujarat Solar Policy update announced today.",
                webSearchQueries = listOf("Gujarat Solar Policy"),
                sources = listOf(GroundedSource("PIB India", "https://pib.gov.in/test-release")),
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val mcqGateway = FakeAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"questions":[{"question":"Which policy was updated in Gujarat?","options":["Solar Policy","Coal Policy","Rail Policy","Aviation Policy"],"correctOption":"A","explanation":"Per PIB release."}]}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val agent = CurrentAffairsAgent(searchWithSource, mcqGateway)
        val digest = agent.fetchDailyBriefing("Gujarat solar", "gujarat", ExamTrack.GPSC_1_2, AppLanguage.EN, todayIso = "2026-12-20")
        assertEquals(1, digest.verifiedSources.size)
        assertTrue(digest.items.first().verifiedGrounded)
        assertTrue(digest.summaryText.contains("https://pib.gov.in/test-release"))

        // Duplicate check
        val dupDigest = agent.fetchDailyBriefing("Gujarat solar", "gujarat", ExamTrack.GPSC_1_2, AppLanguage.EN, existingItems = digest.items, todayIso = "2026-12-20")
        assertEquals(1, dupDigest.duplicateCount)
        assertTrue(dupDigest.items.isEmpty())

        // Outdated detection (> 30 days)
        assertTrue(agent.detectOutdatedByDate("2026-10-01", "2026-12-20"))
        assertFalse(agent.detectOutdatedByDate("2026-12-10", "2026-12-20"))

        // MCQs strictly from verified news
        val mcqs = agent.generateMcqsFromVerifiedNews(digest.items, ExamTrack.GPSC_1_2, AppLanguage.EN, count = 1)
        assertEquals(1, mcqs.size)
        assertEquals("A", mcqs.first().correctOption)

        // Zero sources honest warning
        val emptySearch = CurrentAffairsAgent(
            FakeSearchGateway {
                GroundedSearchResponse("Summary text only.", emptyList(), emptyList(), "gemini-4-hydrogen", false)
            },
            mcqGateway
        )
        val unverified = emptySearch.fetchDailyBriefing("policy", "general", ExamTrack.UPSC_CSE, AppLanguage.EN, todayIso = "2026-12-20")
        assertFalse(unverified.items.first().verifiedGrounded)
        assertTrue(unverified.summaryText.contains("zero web citation links", ignoreCase = true))
    }

    // ---- 3. Mock Test Agent ----

    @Test
    fun mockTestAgent_batchesTo25AndScoresWithNegativeMarking() = runTest {
        val gateway = FakeAiGateway { callIdx, _, _ ->
            val questionsJson = (1..10).joinToString(",") { i ->
                val qNum = (callIdx - 1) * 10 + i
                """{"question":"Unique question number $qNum for GPSC polity?","options":["Opt A","Opt B","Opt C","Opt D"],"correctOption":"B","explanation":"Explanation $qNum"}"""
            }
            AiGatewayResponse(
                rawJson = """{"questions":[$questionsJson]}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val agent = MockTestAgent(gateway)
        val test = agent.generateMockTest(
            title = "GPSC 25-Q Test",
            examTrack = ExamTrack.GPSC_1_2,
            requestedCount = 25,
            difficulty = "medium",
            language = AppLanguage.EN
        )
        assertEquals(25, test.questionCount)
        assertEquals(1.0, test.positiveMarks, 0.001)
        assertEquals(0.30, test.negativeMarks, 0.001)
        assertEquals(3, gateway.calls) // 10 + 10 + 5

        // Verify UPSC marking scheme
        val upsc = agent.markingSchemeFor(ExamTrack.UPSC_CSE)
        assertEquals(2.0, upsc.positiveMarks, 0.001)
        assertEquals(0.66, upsc.negativeMarks, 0.001)

        // Deterministic scoring check (2 right, 1 wrong, 1 skipped)
        val sampleTest = MockTestDoc(
            id = "t1",
            title = "Score Check",
            examTrack = "gpsc_1_2",
            positiveMarks = 1.0,
            negativeMarks = 0.30,
            questions = listOf(
                MockQuestionItem(0, "Q0", listOf("a", "b", "c", "d"), "A", "e", "Polity").toJsonString(),
                MockQuestionItem(1, "Q1", listOf("a", "b", "c", "d"), "B", "e", "Polity").toJsonString(),
                MockQuestionItem(2, "Q2", listOf("a", "b", "c", "d"), "C", "e", "History").toJsonString(),
                MockQuestionItem(3, "Q3", listOf("a", "b", "c", "d"), "D", "e", "History").toJsonString()
            )
        )
        val scored = agent.scoreAttempt(
            test = sampleTest,
            selectedAnswers = mapOf(0 to "A", 1 to "B", 2 to "A"),
            timeSpentByQuestion = mapOf(0 to 20, 1 to 30, 2 to 25),
            markedForReview = setOf(2),
            startedAtMs = 1_000L,
            completedAtMs = 81_000L,
            attemptId = "att_1"
        )
        assertEquals(2, scored.attempt.correctCount)
        assertEquals(1, scored.attempt.wrongCount)
        assertEquals(1, scored.attempt.skippedCount)
        assertEquals(1.70, scored.attempt.rawScore, 0.001)
        assertEquals(66.67, scored.attempt.accuracyPercent, 0.01)
        assertEquals(80, scored.attempt.totalTimeSeconds)
        assertTrue(scored.answers.first { it.questionIndex == 2 }.markedForReview)
    }

    // ---- 4. Performance Analytics Agent ----

    @Test
    fun analyticsAgent_emptyStateAndRealComputation() {
        val empty = PerformanceAnalyticsAgent.computeReport(emptyList(), emptyList(), ExamTrack.GPSC_1_2, "overall")
        assertEquals(0, empty.report.attemptsAnalyzed)
        assertNull(empty.improvementDeltaPercent)
        assertTrue(empty.summaryText.contains("No submitted mock test attempts", ignoreCase = true))

        val now = 1_700_000_000_000L
        val attempts = listOf(
            TestAttemptDoc(id = "a1", status = "submitted", totalQuestions = 4, correctCount = 2, wrongCount = 2, accuracyPercent = 50.0, totalTimeSeconds = 120, completedAtMs = now - 20L * 86_400_000L),
            TestAttemptDoc(id = "a2", status = "submitted", totalQuestions = 4, correctCount = 3, wrongCount = 1, accuracyPercent = 75.0, totalTimeSeconds = 100, completedAtMs = now - 2L * 86_400_000L)
        )
        val answers = listOf(
            TestAnswerDoc(attemptId = "a1", subject = "Polity", resultStatus = "correct", timeSpentSeconds = 20),
            TestAnswerDoc(attemptId = "a1", subject = "History", resultStatus = "wrong", timeSpentSeconds = 30),
            TestAnswerDoc(attemptId = "a2", subject = "Polity", resultStatus = "correct", timeSpentSeconds = 25),
            TestAnswerDoc(attemptId = "a2", subject = "History", resultStatus = "wrong", timeSpentSeconds = 35)
        )
        val overall = PerformanceAnalyticsAgent.computeReport(attempts, answers, ExamTrack.GPSC_1_2, "overall", nowMs = now)
        assertEquals(2, overall.report.attemptsAnalyzed)
        assertEquals(62.5, overall.report.overallAccuracy, 0.01)
        assertNotNull(overall.improvementDeltaPercent)
        assertEquals(25.0, overall.improvementDeltaPercent!!, 0.01)
        assertTrue("Polity" in overall.report.strongTopics)
        assertTrue("History" in overall.report.weakTopics)

        val weekly = PerformanceAnalyticsAgent.computeReport(attempts, answers, ExamTrack.GPSC_1_2, "weekly", nowMs = now)
        assertEquals(1, weekly.report.attemptsAnalyzed)
    }

    // ---- 5. Knowledge Base Agent + PDF Chunker ----

    @Test
    fun knowledgeBaseAgent_unicodeChunkingAndGroundedCitations() = runTest {
        val longText = "ગુજરાતનું બંધારણ અને પંચાયતી રાજ સંસ્થાઓ. ".repeat(60)
        val chunks = PdfTextExtractor.chunkText(longText, pageNumber = 4, startingChunkIndex = 0)
        assertTrue(chunks.size >= 2)
        assertTrue(chunks.all { it.pageNumber == 4 })

        val doc = KnowledgeDocumentDoc(id = "d1", fileName = "gujarat_polity.pdf", processingStatus = "processed")
        val kbChunks = listOf(
            KnowledgeChunkDoc(id = "c1", documentId = "d1", pageNumber = 3, text = "પંચાયતી રાજ અને બંધારણીય સુધારો 73 ગુજરાતમાં મહત્વનો છે."),
            KnowledgeChunkDoc(id = "c2", documentId = "d1", pageNumber = 7, text = "Unrelated astronomy content about Mars orbits.")
        )
        val gateway = FakeAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"summary":"73rd Constitutional Amendment governs Panchayati Raj.","body":"As noted on page 3 of gujarat_polity.pdf.","keyPoints":["Page 3 reference"],"sourcesNote":"Grounded in uploaded PDF."}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val agent = KnowledgeBaseAgent(gateway)
        val ans = agent.answerFromDocuments("પંચાયતી રાજ", listOf(doc), kbChunks, AppLanguage.GU)
        assertTrue(ans.infoAvailable)
        assertEquals(listOf("gujarat_polity.pdf • p.3"), ans.citations)

        val unavailable = agent.answerFromDocuments("quantum computing", listOf(doc), kbChunks, AppLanguage.EN)
        assertFalse(unavailable.infoAvailable)
        assertTrue(unavailable.citations.isEmpty())
    }

    // ---- Multi-Agent Orchestrator Phase 3 Integration ----

    @Test
    fun orchestrator_routesCurrentAffairsAndHandlesSearchFailureGracefully() = runTest {
        val plan = IntentClassifier.classify("Latest Gujarat current affairs news today", ExamTrack.GPSC_1_2)
        assertEquals(AgentRegistry.CURRENT_AFFAIRS_AGENT, plan.selectedAgentIds.first())

        val failingSearch = FakeSearchGateway { throw RuntimeException("Search temporarily unreachable") }
        val ai = FakeAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"summary":"Static context note","body":"General study context.","keyPoints":[],"sourcesNote":"No web links."}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val engine = OrchestratorEngine(aiGateway = ai, persistence = null, specialistsRepo = null, searchGateway = failingSearch)
        val res = engine.execute(
            userId = null,
            sessionId = "s_ca_fail",
            query = "Latest Gujarat current affairs news today",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )
        assertEquals(TaskExecutionStatus.FAILED, res.taskSnapshots.first { it.agentId == AgentRegistry.CURRENT_AFFAIRS_AGENT }.status)
        assertTrue(res.errorMessage.orEmpty().contains("Search temporarily unreachable"))
    }
}
