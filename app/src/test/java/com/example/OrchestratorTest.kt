package com.example

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AiGatewayResponse
import com.example.core.orchestrator.ChatTurn
import com.example.core.orchestrator.ExecutionMode
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.IntentClassifier
import com.example.core.orchestrator.LanguageDetector
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.OrchestratorEngine
import com.example.core.orchestrator.OrchestratorIntent
import com.example.core.orchestrator.OrchestratorPersistence
import com.example.core.orchestrator.ResponseVerifier
import com.example.core.orchestrator.StructuredSchemaType
import com.example.core.orchestrator.StudentMemoryDoc
import com.example.core.orchestrator.TaskExecutionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrchestratorTest {

    private class FakePersistence : OrchestratorPersistence {
        val loggedUserIds = mutableListOf<String>()
        val createdTasks = mutableListOf<Pair<String, String>>() // userId to agentId
        val updatedStatuses = mutableListOf<TaskExecutionStatus>()
        val memoryByUser = mutableMapOf<String, MutableList<StudentMemoryDoc>>()

        override suspend fun saveSession(
            userId: String,
            sessionId: String,
            title: String,
            examTrackId: String,
            preferredLanguage: String,
            turns: List<ChatTurn>
        ): Result<Unit> = Result.success(Unit)

        override suspend fun createTask(
            userId: String,
            taskId: String,
            sessionId: String,
            agentId: String,
            executionMode: ExecutionMode,
            intent: String,
            inputSummary: String,
            initialStatus: TaskExecutionStatus
        ): Result<Unit> {
            createdTasks.add(userId to agentId)
            return Result.success(Unit)
        }

        override suspend fun updateTask(
            userId: String,
            taskId: String,
            status: TaskExecutionStatus,
            outputSummary: String,
            errorMessage: String,
            retryCount: Int,
            durationMs: Long
        ): Result<Unit> {
            updatedStatuses.add(status)
            return Result.success(Unit)
        }

        override suspend fun saveMemory(
            userId: String,
            memoryType: String,
            key: String,
            value: String,
            examTrackId: String,
            languageCode: String
        ): Result<Unit> {
            val list = memoryByUser.getOrPut(userId) { mutableListOf() }
            list.add(
                StudentMemoryDoc(
                    id = key,
                    userId = userId,
                    memoryType = memoryType,
                    key = key,
                    value = value,
                    examTrack = examTrackId,
                    language = languageCode
                )
            )
            return Result.success(Unit)
        }

        override suspend fun loadRecentMemory(userId: String, limit: Int): List<StudentMemoryDoc> =
            memoryByUser[userId].orEmpty().take(limit)

        override suspend fun logExecution(
            userId: String,
            sessionId: String,
            intent: String,
            selectedAgents: List<String>,
            detectedLanguage: String,
            responseLanguage: String,
            modelUsed: String,
            fallbackUsed: Boolean,
            verificationPassed: Boolean,
            verificationWarnings: List<String>,
            totalDurationMs: Long,
            status: String,
            errorSummary: String
        ): Result<Unit> {
            loggedUserIds.add(userId)
            return Result.success(Unit)
        }
    }

    private class ScriptedAiGateway(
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

    @Test
    fun registryContainsAllTenExactSpecialistIds() {
        val ids = AgentRegistry.allAgents.map { it.id }.toSet()
        assertEquals(
            setOf(
                "research_agent",
                "syllabus_agent",
                "pyq_agent",
                "mcq_agent",
                "current_affairs_agent",
                "tutor_agent",
                "mock_test_agent",
                "analytics_agent",
                "knowledge_agent",
                "study_planner_agent"
            ),
            ids
        )
    }

    @Test
    fun singleAgentRouting_mockExamAndPdf() {
        val mockPlan = IntentClassifier.classify("Conduct a mock examination.", ExamTrack.GPSC_1_2)
        assertEquals(OrchestratorIntent.MOCK_EXAM, mockPlan.intent)
        assertEquals(listOf(AgentRegistry.MOCK_TEST_AGENT), mockPlan.selectedAgentIds)

        val pdfPlan = IntentClassifier.classify("Summarize my uploaded PDF.", ExamTrack.GPSC_1_2)
        assertEquals(OrchestratorIntent.SUMMARIZE_PDF, pdfPlan.intent)
        assertEquals(listOf(AgentRegistry.KNOWLEDGE_AGENT), pdfPlan.selectedAgentIds)
    }

    @Test
    fun multiAgentRouting_matchesAllPromptExamples() {
        val explain = IntentClassifier.classify("Explain Indian Constitution.", ExamTrack.GPSC_1_2)
        assertEquals(listOf(AgentRegistry.TUTOR_AGENT, AgentRegistry.RESEARCH_AGENT), explain.selectedAgentIds)
        assertEquals(ExecutionMode.PARALLEL, explain.executionMode)

        val mcq = IntentClassifier.classify("Generate 50 GPSC MCQs.", ExamTrack.DYSO)
        assertEquals(listOf(AgentRegistry.MCQ_AGENT), mcq.selectedAgentIds)
        assertEquals(ExamTrack.GPSC_1_2, mcq.detectedExamTrack)
        assertEquals(50, mcq.requestedCount)

        val guMcq = IntentClassifier.classify("GPSC માટે 5 MCQs બનાવો", ExamTrack.GPSC_1_2)
        assertEquals(OrchestratorIntent.GENERATE_MCQS, guMcq.intent)
        assertEquals(listOf(AgentRegistry.MCQ_AGENT), guMcq.selectedAgentIds)
        assertEquals(5, guMcq.requestedCount)

        val pyq = IntentClassifier.classify("Analyze previous year questions.", ExamTrack.UPSC_CSE)
        assertEquals(listOf(AgentRegistry.PYQ_AGENT, AgentRegistry.RESEARCH_AGENT), pyq.selectedAgentIds)

        val perf = IntentClassifier.classify("Analyze my examination performance.", ExamTrack.STI)
        assertEquals(listOf(AgentRegistry.ANALYTICS_AGENT, AgentRegistry.STUDY_PLANNER_AGENT), perf.selectedAgentIds)
    }

    @Test
    fun unknownRequest_doesNotInvokeAllAgents() {
        val plan = IntentClassifier.classify("banana rocket purple", ExamTrack.GPSC_1_2)
        assertEquals(OrchestratorIntent.UNKNOWN, plan.intent)
        assertTrue(plan.needsClarification)
        assertTrue(plan.selectedAgentIds.isEmpty())
    }

    @Test
    fun languageDetection_gujaratiHindiEnglishAndOverride() {
        val gu = LanguageDetector.resolve("ભારતીય બંધારણ સમજાવો", LanguagePreference.AUTO)
        assertEquals(AppLanguage.GU, gu.detectedLanguage)
        assertEquals(AppLanguage.GU, gu.responseLanguage)

        val hi = LanguageDetector.resolve("भारतीय संविधान समझाएं", LanguagePreference.AUTO)
        assertEquals(AppLanguage.HI, hi.detectedLanguage)
        assertEquals(AppLanguage.HI, hi.responseLanguage)

        val en = LanguageDetector.resolve("Explain Indian Constitution", LanguagePreference.AUTO)
        assertEquals(AppLanguage.EN, en.detectedLanguage)
        assertEquals(AppLanguage.EN, en.responseLanguage)

        val override = LanguageDetector.resolve("Explain Indian Constitution", LanguagePreference.GU)
        assertEquals(AppLanguage.EN, override.detectedLanguage)
        assertEquals(AppLanguage.GU, override.responseLanguage)
        assertTrue(override.wasManualOverride)
    }

    @Test
    fun engine_retriesTransientFailureAndSucceeds() = runTest {
        val persistence = FakePersistence()
        val gateway = ScriptedAiGateway { idx, _, _ ->
            if (idx == 1) {
                throw RuntimeException("Temporary HTTP 503")
            }
            AiGatewayResponse(
                rawJson = """{"summary":"Study plan ready","body":"Daily 4-hour GPSC revision schedule covering Polity, History, and Current Affairs.","keyPoints":["Morning Polity","Evening MCQ practice"],"sourcesNote":"General guidance without external citations."}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val engine = OrchestratorEngine(gateway, persistence, maxRetries = 2, taskTimeoutMs = 5_000L)

        val result = engine.execute(
            userId = "user_alice",
            sessionId = "sess_retry",
            query = "Create a study plan for GPSC",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )

        assertEquals("success", result.status)
        assertEquals(1, result.taskSnapshots.first().retryCount)
        assertEquals(TaskExecutionStatus.COMPLETED, result.taskSnapshots.first().status)
        assertEquals(listOf("user_alice"), persistence.loggedUserIds)
    }

    @Test
    fun engine_handlesInvalidJsonAndTimeoutGracefully() = runTest {
        val invalidJsonGateway = ScriptedAiGateway { _, _, _ ->
            AiGatewayResponse(rawJson = "{broken json", modelUsed = "gemini-4-hydrogen", fallbackUsed = false)
        }
        val invalidEngine = OrchestratorEngine(invalidJsonGateway, persistence = null, maxRetries = 1, taskTimeoutMs = 2_000L)
        val invalidRes = invalidEngine.execute(
            userId = null,
            sessionId = "sess_bad_json",
            query = "Create a study plan",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.EN
        )
        assertEquals("failed", invalidRes.status)
        assertEquals(TaskExecutionStatus.FAILED, invalidRes.taskSnapshots.first().status)

        val timeoutGateway = ScriptedAiGateway { _, _, _ ->
            delay(3_000L)
            AiGatewayResponse(rawJson = "{}", modelUsed = "gemini-4-hydrogen", fallbackUsed = false)
        }
        val timeoutEngine = OrchestratorEngine(timeoutGateway, persistence = null, maxRetries = 0, taskTimeoutMs = 1_000L)
        val timeoutRes = timeoutEngine.execute(
            userId = null,
            sessionId = "sess_timeout",
            query = "Create a study plan",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.EN
        )
        assertEquals("failed", timeoutRes.status)
        assertTrue(timeoutRes.errorMessage.orEmpty().contains("timed out", ignoreCase = true))
    }

    @Test
    fun engine_pdfAgentHonestlyReportsNoProcessedDocumentsWithoutFaking() = runTest {
        var aiCalled = false
        val gateway = ScriptedAiGateway { _, _, _ ->
            aiCalled = true
            AiGatewayResponse(rawJson = "{}", modelUsed = "none", fallbackUsed = false)
        }
        val engine = OrchestratorEngine(gateway, persistence = FakePersistence())
        val result = engine.execute(
            userId = "user_bob",
            sessionId = "sess_pdf",
            query = "Summarize my uploaded PDF.",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )

        assertFalse("AI must not fabricate a summary for unattached PDF", aiCalled)
        assertEquals("success", result.status)
        assertEquals(TaskExecutionStatus.COMPLETED, result.taskSnapshots.first().status)
        assertTrue(result.finalResponse.contains("No processed PDF", ignoreCase = true))
    }

    @Test
    fun verifier_detectsDuplicateMcqsAndFabricatedClaims() {
        val dupMcqs = listOf(
            GeneratedMcqItem(
                question = "Which Article deals with Right to Equality?",
                options = listOf("Article 12", "Article 14", "Article 19", "Article 21"),
                correctOption = "B",
                explanation = "Article 14 guarantees equality before law."
            ),
            GeneratedMcqItem(
                question = "Which Article deals with Right to Equality?",
                options = listOf("Article 12", "Article 14", "Article 19", "Article 21"),
                correctOption = "B",
                explanation = "Duplicate stem."
            )
        )
        val report = ResponseVerifier.verify(
            query = "Generate MCQs",
            responseText = "According to GPSC official paper 2023 check https://fake.example.com",
            expectedLanguage = AppLanguage.EN,
            mcqs = dupMcqs,
            sourcesProvided = emptyList()
        )
        assertEquals(1, report.duplicateQuestionCount)
        assertTrue(report.fabricatedClaimRisk)
        assertFalse(report.passed)
    }

    @Test
    fun persistence_isolatesMemoryByUserId() = runTest {
        val persistence = FakePersistence()
        val gateway = ScriptedAiGateway { _, _, _ ->
            AiGatewayResponse(
                rawJson = """{"summary":"Done","body":"Detailed English study plan for GPSC preparation covering all units.","keyPoints":["Read Laxmikanth"],"sourcesNote":"No external links."}""",
                modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                fallbackUsed = false
            )
        }
        val engine = OrchestratorEngine(gateway, persistence)

        engine.execute(
            userId = "alice_uid",
            sessionId = "s_alice",
            query = "Create a study plan for Constitution",
            examTrack = ExamTrack.GPSC_1_2,
            languagePreference = LanguagePreference.EN,
            appDefaultLanguage = AppLanguage.GU
        )

        assertTrue(persistence.loadRecentMemory("alice_uid").isNotEmpty())
        assertTrue(persistence.loadRecentMemory("bob_uid").isEmpty())
    }
}
