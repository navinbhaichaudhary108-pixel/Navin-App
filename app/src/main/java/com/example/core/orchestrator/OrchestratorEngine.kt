package com.example.core.orchestrator

import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.specialists.CurrentAffairsAgent
import com.example.core.specialists.GroundedSearchGateway
import com.example.core.specialists.KnowledgeBaseAgent
import com.example.core.specialists.MockTestAgent
import com.example.core.specialists.PerformanceAnalyticsAgent
import com.example.core.specialists.PyqAnalysisAgent
import com.example.core.specialists.SpecialistsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

data class AgentTaskSnapshot(
    val taskId: String,
    val agentId: String,
    val agentName: String,
    val executionMode: ExecutionMode,
    val status: TaskExecutionStatus,
    val retryCount: Int = 0,
    val durationMs: Long = 0L,
    val outputPreview: String = "",
    val errorMessage: String = ""
)

data class OrchestratorExecutionResult(
    val sessionId: String,
    val routingPlan: RoutingPlan,
    val taskSnapshots: List<AgentTaskSnapshot>,
    val finalResponse: String,
    val mcqs: List<GeneratedMcqItem>,
    val verification: VerificationReport,
    val modelUsed: String,
    val fallbackUsed: Boolean,
    val totalDurationMs: Long,
    val status: String, // "success" | "partial" | "failed" | "needs_clarification"
    val errorMessage: String? = null
)

data class DirectAgentResult(
    val agentId: AgentId,
    val success: Boolean,
    val summary: String,
    val body: String,
    val mcqs: List<GeneratedMcqItem> = emptyList(),
    val sources: List<String> = emptyList(),
    val modelUsed: String = "",
    val fallbackUsed: Boolean = false,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Phase 2 Multi-Agent Execution Engine for Navin App's Chief Orchestrator.
 * Supports targeted selection, sequential and parallel execution, retry limits,
 * per-task timeouts, structured JSON validation, honest not_connected handling,
 * verification checks, and per-user Firestore persistence.
 */
class OrchestratorEngine(
    private val aiGateway: OrchestratorAiGateway,
    private val persistence: OrchestratorPersistence? = null,
    private val specialistsRepo: SpecialistsRepository? = null,
    private val searchGateway: GroundedSearchGateway? = null,
    private val maxRetries: Int = 1,
    private val taskTimeoutMs: Long = OrchestratorAiGateway.TASK_TIMEOUT_MS,
    private val retryBackoffMs: Long = 350L
) {
    private val pyqAgent = PyqAnalysisAgent(aiGateway)
    private val mockTestAgent = MockTestAgent(aiGateway)
    private val knowledgeAgent = KnowledgeBaseAgent(aiGateway)
    private val currentAffairsAgent = searchGateway?.let { CurrentAffairsAgent(it, aiGateway) }

    suspend fun execute(
        userId: String?,
        sessionId: String,
        query: String,
        examTrack: ExamTrack,
        languagePreference: LanguagePreference,
        appDefaultLanguage: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID,
        conversationHistory: List<ChatTurn> = emptyList(),
        onTaskUpdate: (List<AgentTaskSnapshot>) -> Unit = {}
    ): OrchestratorExecutionResult {
        val startedAt = System.currentTimeMillis()
        val plan = IntentClassifier.classify(
            query = query,
            currentExamTrack = examTrack,
            languagePreference = languagePreference,
            appDefaultLanguage = appDefaultLanguage
        )
        val responseLang = plan.languageResolution.responseLanguage

        // Handle unknown or ambiguous requests cleanly without calling any specialist
        if (plan.needsClarification || plan.selectedAgentIds.isEmpty()) {
            val clarification = localizedClarification(responseLang)
            val verification = VerificationReport(
                passed = true,
                warnings = listOf("Request was too broad; ask about a specific exam topic, syllabus unit, or MCQ request."),
                duplicateQuestionCount = 0,
                hasVerifiedSources = false,
                languageMatches = true,
                fabricatedClaimRisk = false
            )
            val duration = System.currentTimeMillis() - startedAt
            if (!userId.isNullOrBlank()) {
                persistence?.logExecution(
                    userId = userId,
                    sessionId = sessionId,
                    intent = plan.intent.wireValue,
                    selectedAgents = emptyList(),
                    detectedLanguage = plan.languageResolution.detectedLanguage.code,
                    responseLanguage = responseLang.code,
                    modelUsed = "router_only",
                    fallbackUsed = false,
                    verificationPassed = true,
                    verificationWarnings = verification.warnings,
                    totalDurationMs = duration,
                    status = "needs_clarification",
                    errorSummary = ""
                )
            }
            return OrchestratorExecutionResult(
                sessionId = sessionId,
                routingPlan = plan,
                taskSnapshots = emptyList(),
                finalResponse = clarification,
                mcqs = emptyList(),
                verification = verification,
                modelUsed = "router_only",
                fallbackUsed = false,
                totalDurationMs = duration,
                status = "needs_clarification"
            )
        }

        // Load persistent student memory for authenticated users only
        val memoryContext = if (!userId.isNullOrBlank()) {
            persistence?.loadRecentMemory(userId).orEmpty()
        } else {
            emptyList()
        }

        // Build initial task plan snapshots
        val mutableSnapshots = plan.selectedAgentIds.map { agentId ->
            val spec = AgentRegistry.get(agentId)
            val initialStatus = if (spec?.operationalStatus?.isOperationalInPhase2 == true) {
                TaskExecutionStatus.QUEUED
            } else {
                TaskExecutionStatus.NOT_CONNECTED
            }
            AgentTaskSnapshot(
                taskId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                agentId = agentId,
                agentName = spec?.name ?: agentId,
                executionMode = plan.executionMode,
                status = initialStatus,
                outputPreview = if (initialStatus == TaskExecutionStatus.NOT_CONNECTED) {
                    spec?.statusNote.orEmpty()
                } else ""
            )
        }.toMutableList()

        onTaskUpdate(mutableSnapshots.toList())

        // Persist initial task records when authenticated
        if (!userId.isNullOrBlank()) {
            mutableSnapshots.forEach { snap ->
                persistence?.createTask(
                    userId = userId,
                    taskId = snap.taskId,
                    sessionId = sessionId,
                    agentId = snap.agentId,
                    executionMode = snap.executionMode,
                    intent = plan.intent.wireValue,
                    inputSummary = query,
                    initialStatus = snap.status
                )
            }
        }

        val collectedOutputs = mutableMapOf<String, AgentCallOutcome>()
        val notConnectedAgents = mutableListOf<String>()

        fun updateSnapshot(index: Int, updated: AgentTaskSnapshot) {
            synchronized(mutableSnapshots) {
                mutableSnapshots[index] = updated
                onTaskUpdate(mutableSnapshots.toList())
            }
        }

        if (plan.executionMode == ExecutionMode.PARALLEL && mutableSnapshots.size > 1) {
            val outcomes = coroutineScope {
                mutableSnapshots.mapIndexed { idx, snap ->
                    async {
                        val spec = AgentRegistry.get(snap.agentId)
                        if (spec == null || !spec.operationalStatus.isOperationalInPhase2) {
                            idx to AgentCallOutcome.NotConnected(snap.agentId, spec?.statusNote ?: "Not connected yet.")
                        } else {
                            updateSnapshot(idx, snap.copy(status = TaskExecutionStatus.RUNNING))
                            val outcome = executeSingleAgentWithRetry(
                                userId = userId,
                                spec = spec,
                                query = query,
                                plan = plan,
                                priorContext = "",
                                memoryContext = memoryContext,
                                history = conversationHistory,
                                preferredModelId = preferredModelId
                            )
                            finalizeTaskSnapshot(userId, idx, snap, outcome, ::updateSnapshot)
                            idx to outcome
                        }
                    }
                }.awaitAll()
            }
            outcomes.forEach { (idx, outcome) ->
                val agentId = mutableSnapshots[idx].agentId
                if (outcome is AgentCallOutcome.NotConnected) {
                    notConnectedAgents.add(agentId)
                }
                collectedOutputs[agentId] = outcome
            }
        } else {
            var accumulatedPriorContext = ""
            for (idx in mutableSnapshots.indices) {
                val snap = mutableSnapshots[idx]
                val spec = AgentRegistry.get(snap.agentId)
                if (spec == null || !spec.operationalStatus.isOperationalInPhase2) {
                    notConnectedAgents.add(snap.agentId)
                    collectedOutputs[snap.agentId] = AgentCallOutcome.NotConnected(
                        snap.agentId,
                        spec?.statusNote ?: "Pending Phase 3 specialist integration."
                    )
                    continue
                }
                updateSnapshot(idx, snap.copy(status = TaskExecutionStatus.RUNNING))
                val outcome = executeSingleAgentWithRetry(
                    userId = userId,
                    spec = spec,
                    query = query,
                    plan = plan,
                    priorContext = accumulatedPriorContext,
                    memoryContext = memoryContext,
                    history = conversationHistory,
                    preferredModelId = preferredModelId
                )
                finalizeTaskSnapshot(userId, idx, snap, outcome, ::updateSnapshot)
                collectedOutputs[snap.agentId] = outcome
                if (outcome is AgentCallOutcome.Success) {
                    accumulatedPriorContext += "\n[${spec.name}]: ${outcome.summary}\n${outcome.body.take(1200)}"
                }
            }
        }

        // Synthesize final response from real agent outputs only (zero fabricated outputs!)
        val synthesis = synthesizeOutputs(
            plan = plan,
            outcomes = collectedOutputs,
            notConnectedAgents = notConnectedAgents,
            responseLang = responseLang
        )

        val verification = ResponseVerifier.verify(
            query = query,
            responseText = synthesis.text,
            expectedLanguage = responseLang,
            mcqs = synthesis.mcqs,
            sourcesProvided = synthesis.sources,
            involvedNotConnectedAgents = notConnectedAgents
        )

        val totalDuration = System.currentTimeMillis() - startedAt

        val overallStatus = when {
            synthesis.successCount == 0 && notConnectedAgents.isNotEmpty() -> "partial"
            synthesis.successCount == 0 -> "failed"
            synthesis.failedCount > 0 || notConnectedAgents.isNotEmpty() -> "partial"
            else -> "success"
        }

        val errorSummary = synthesis.errors.joinToString("; ").take(500)

        if (!userId.isNullOrBlank()) {
            persistence?.logExecution(
                userId = userId,
                sessionId = sessionId,
                intent = plan.intent.wireValue,
                selectedAgents = plan.selectedAgentIds,
                detectedLanguage = plan.languageResolution.detectedLanguage.code,
                responseLanguage = responseLang.code,
                modelUsed = synthesis.modelUsed,
                fallbackUsed = synthesis.fallbackUsed,
                verificationPassed = verification.passed,
                verificationWarnings = verification.warnings,
                totalDurationMs = totalDuration,
                status = overallStatus,
                errorSummary = errorSummary
            )
            if (synthesis.successCount > 0) {
                persistence?.saveMemory(
                    userId = userId,
                    memoryType = "recent_topic",
                    key = plan.detectedSubject.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(50),
                    value = query.take(200),
                    examTrackId = plan.detectedExamTrack.id,
                    languageCode = responseLang.code
                )
            }
        }

        return OrchestratorExecutionResult(
            sessionId = sessionId,
            routingPlan = plan,
            taskSnapshots = mutableSnapshots.toList(),
            finalResponse = synthesis.text,
            mcqs = synthesis.mcqs,
            verification = verification,
            modelUsed = synthesis.modelUsed,
            fallbackUsed = synthesis.fallbackUsed,
            totalDurationMs = totalDuration,
            status = overallStatus,
            errorMessage = errorSummary.ifBlank { null }
        )
    }

    /**
     * Executes a single specialist agent workspace directly using the real live
     * Firebase AI Logic / Google Search / Firestore domain engine.
     * Never returns simulated or mock responses.
     */
    suspend fun executeDirectAgent(
        userId: String,
        agentId: AgentId,
        query: String,
        examTrack: ExamTrack,
        modeLabel: String,
        difficultyLabel: String,
        requestedCount: Int?,
        appDefaultLanguage: AppLanguage,
        preferredModelId: String
    ): DirectAgentResult {
        val spec = AgentRegistry.getByAppAgentId(agentId)
            ?: return DirectAgentResult(
                agentId = agentId,
                success = false,
                summary = "",
                body = "",
                errorMessage = "Agent specification not found for ${agentId.name}."
            )
        val composedQuery = buildString {
            append(query.trim())
            if (modeLabel.isNotBlank()) append("\nMode: $modeLabel")
            if (difficultyLabel.isNotBlank()) append("\nDifficulty: $difficultyLabel")
            if (requestedCount != null && requestedCount > 0) append("\nTarget Count: $requestedCount")
        }
        val langResolution = LanguageDetector.resolve(
            text = query,
            manualPreference = LanguagePreference.AUTO,
            appDefaultLanguage = appDefaultLanguage
        )
        val classified = IntentClassifier.classify(
            query = query,
            currentExamTrack = examTrack,
            languagePreference = LanguagePreference.AUTO,
            appDefaultLanguage = appDefaultLanguage
        )
        val plan = RoutingPlan(
            intent = classified.intent,
            selectedAgentIds = listOf(spec.id),
            executionMode = ExecutionMode.SEQUENTIAL,
            detectedExamTrack = examTrack,
            detectedSubject = classified.detectedSubject,
            requestedCount = requestedCount,
            languageResolution = langResolution,
            reasoning = "Direct invocation from ${spec.name} workspace",
            needsClarification = false
        )
        val memoryContext = runCatching { persistence?.loadRecentMemory(userId).orEmpty() }.getOrDefault(emptyList())
        val outcome = executeSingleAgentWithRetry(
            userId = userId,
            spec = spec,
            query = composedQuery,
            plan = plan,
            priorContext = "",
            memoryContext = memoryContext,
            history = emptyList(),
            preferredModelId = preferredModelId
        )
        return when (outcome) {
            is AgentCallOutcome.Success -> DirectAgentResult(
                agentId = agentId,
                success = true,
                summary = outcome.summary,
                body = outcome.body,
                mcqs = outcome.mcqs,
                sources = outcome.sources,
                modelUsed = outcome.modelUsed,
                fallbackUsed = outcome.fallbackUsed,
                durationMs = outcome.durationMs
            )
            is AgentCallOutcome.Failure -> DirectAgentResult(
                agentId = agentId,
                success = false,
                summary = "",
                body = "",
                durationMs = outcome.durationMs,
                errorMessage = outcome.errorMessage
            )
            is AgentCallOutcome.NotConnected -> DirectAgentResult(
                agentId = agentId,
                success = false,
                summary = "",
                body = "",
                errorMessage = outcome.reason
            )
        }
    }

    private suspend fun finalizeTaskSnapshot(
        userId: String?,
        idx: Int,
        snap: AgentTaskSnapshot,
        outcome: AgentCallOutcome,
        updateSnapshot: (Int, AgentTaskSnapshot) -> Unit
    ) {
        val updated = when (outcome) {
            is AgentCallOutcome.Success -> snap.copy(
                status = TaskExecutionStatus.COMPLETED,
                retryCount = outcome.retriesUsed,
                durationMs = outcome.durationMs,
                outputPreview = outcome.summary.take(300)
            )
            is AgentCallOutcome.Failure -> snap.copy(
                status = TaskExecutionStatus.FAILED,
                retryCount = outcome.retriesUsed,
                durationMs = outcome.durationMs,
                errorMessage = outcome.errorMessage.take(300)
            )
            is AgentCallOutcome.NotConnected -> snap.copy(
                status = TaskExecutionStatus.NOT_CONNECTED,
                outputPreview = outcome.reason.take(300)
            )
        }
        updateSnapshot(idx, updated)
        if (!userId.isNullOrBlank() && updated.status != TaskExecutionStatus.NOT_CONNECTED) {
            persistence?.updateTask(
                userId = userId,
                taskId = updated.taskId,
                status = updated.status,
                outputSummary = updated.outputPreview,
                errorMessage = updated.errorMessage,
                retryCount = updated.retryCount,
                durationMs = updated.durationMs
            )
        }
    }

    private suspend fun executeSingleAgentWithRetry(
        userId: String?,
        spec: SpecialistAgentSpec,
        query: String,
        plan: RoutingPlan,
        priorContext: String,
        memoryContext: List<StudentMemoryDoc>,
        history: List<ChatTurn>,
        preferredModelId: String
    ): AgentCallOutcome {
        val startMs = System.currentTimeMillis()
        val responseLang = plan.languageResolution.responseLanguage

        // Route the 5 Phase 3 specialists to their real domain engines
        when (spec.id) {
            AgentRegistry.PYQ_AGENT -> {
                return runCatching {
                    val pyqs = if (!userId.isNullOrBlank()) {
                        specialistsRepo?.loadPyqQuestions(userId, plan.detectedExamTrack.id).orEmpty()
                    } else emptyList()
                    val report = pyqAgent.analyzeRecords(pyqs, responseLang)
                    AgentCallOutcome.Success(
                        agentId = spec.id,
                        summary = "${report.totalVerifiedQuestions} verified PYQs analyzed",
                        body = report.summaryText,
                        mcqs = emptyList(),
                        modelUsed = "pyq_analyzer",
                        fallbackUsed = false,
                        retriesUsed = 0,
                        durationMs = System.currentTimeMillis() - startMs
                    )
                }.getOrElse { e ->
                    AgentCallOutcome.Failure(spec.id, e.message ?: "PYQ analysis failed.", 0, System.currentTimeMillis() - startMs)
                }
            }
            AgentRegistry.ANALYTICS_AGENT -> {
                return runCatching {
                    val attempts = if (!userId.isNullOrBlank()) specialistsRepo?.loadTestAttempts(userId).orEmpty() else emptyList()
                    val answers = if (!userId.isNullOrBlank()) specialistsRepo?.loadTestAnswers(userId).orEmpty() else emptyList()
                    val comp = PerformanceAnalyticsAgent.computeReport(attempts, answers, plan.detectedExamTrack, "overall")
                    if (!userId.isNullOrBlank() && attempts.isNotEmpty()) {
                        specialistsRepo?.savePerformanceReport(userId, comp.report)
                    }
                    AgentCallOutcome.Success(
                        agentId = spec.id,
                        summary = "${comp.report.attemptsAnalyzed} attempt(s) analyzed (${comp.report.overallAccuracy}% accuracy)",
                        body = comp.summaryText,
                        mcqs = emptyList(),
                        modelUsed = "analytics_engine",
                        fallbackUsed = false,
                        retriesUsed = 0,
                        durationMs = System.currentTimeMillis() - startMs
                    )
                }.getOrElse { e ->
                    AgentCallOutcome.Failure(spec.id, e.message ?: "Analytics computation failed.", 0, System.currentTimeMillis() - startMs)
                }
            }
            AgentRegistry.KNOWLEDGE_AGENT -> {
                return try {
                    val docs = if (!userId.isNullOrBlank()) specialistsRepo?.loadKnowledgeDocuments(userId).orEmpty() else emptyList()
                    val chunks = if (!userId.isNullOrBlank()) specialistsRepo?.loadKnowledgeChunks(userId).orEmpty() else emptyList()
                    val ans = knowledgeAgent.answerFromDocuments(query, docs, chunks, responseLang)
                    if (!userId.isNullOrBlank()) {
                        specialistsRepo?.logKnowledgeQuery(
                            userId = userId,
                            documentId = ans.matchedChunks.firstOrNull()?.documentId.orEmpty(),
                            query = query,
                            answer = ans.answer,
                            citations = ans.citations,
                            infoAvailable = ans.infoAvailable,
                            languageCode = responseLang.code
                        )
                    }
                    AgentCallOutcome.Success(
                        agentId = spec.id,
                        summary = if (ans.infoAvailable) "Answered from ${ans.citations.size} cited passage(s)" else "No matching PDF passage",
                        body = ans.answer,
                        mcqs = emptyList(),
                        modelUsed = ans.modelUsed,
                        fallbackUsed = ans.fallbackUsed,
                        retriesUsed = 0,
                        durationMs = System.currentTimeMillis() - startMs,
                        sources = if (ans.infoAvailable) ans.citations else emptyList()
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AgentCallOutcome.Failure(spec.id, e.message ?: "Knowledge Base query failed.", 0, System.currentTimeMillis() - startMs)
                }
            }
            AgentRegistry.CURRENT_AFFAIRS_AGENT -> {
                val ca = currentAffairsAgent
                    ?: return AgentCallOutcome.NotConnected(spec.id, "Google Search grounding client is not attached.")
                return try {
                    val existing = if (!userId.isNullOrBlank()) specialistsRepo?.loadCurrentAffairs(userId).orEmpty() else emptyList()
                    val cat = if (query.lowercase().contains("gujarat") || query.contains("ગુજરાત")) "gujarat" else "general"
                    val digest = ca.fetchDailyBriefing(query, cat, plan.detectedExamTrack, responseLang, existing)
                    if (!userId.isNullOrBlank() && digest.items.isNotEmpty()) {
                        specialistsRepo?.saveCurrentAffairsItems(
                            userId = userId,
                            items = digest.items,
                            sources = digest.verifiedSources,
                            fetchDateIso = CurrentAffairsAgent.currentDateIso()
                        )
                    }
                    AgentCallOutcome.Success(
                        agentId = spec.id,
                        summary = "${digest.verifiedSources.size} verified web source(s) grounded",
                        body = digest.summaryText,
                        mcqs = emptyList(),
                        modelUsed = digest.modelUsed,
                        fallbackUsed = digest.fallbackUsed,
                        retriesUsed = 0,
                        durationMs = System.currentTimeMillis() - startMs,
                        sources = digest.verifiedSources.map { it.url }.filter { it.isNotBlank() }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AgentCallOutcome.Failure(spec.id, e.message ?: "Current Affairs search failed.", 0, System.currentTimeMillis() - startMs)
                }
            }
            AgentRegistry.MOCK_TEST_AGENT -> {
                return try {
                    val targetCount = when {
                        (plan.requestedCount ?: 0) >= 100 -> 100
                        (plan.requestedCount ?: 0) >= 50 -> 50
                        else -> 25
                    }
                    val existingPyqs = if (!userId.isNullOrBlank()) specialistsRepo?.loadPyqQuestions(userId, plan.detectedExamTrack.id).orEmpty() else emptyList()
                    // Chat creates a 25-Q quick paper fast; full 25/50/100 timed papers are available in Practice -> Mock Test
                    val previewTest = mockTestAgent.generateMockTest(
                        title = "${plan.detectedExamTrack.shortCode} Quick Mock (${query.take(30)})",
                        examTrack = plan.detectedExamTrack,
                        requestedCount = 25,
                        difficulty = "medium",
                        language = responseLang,
                        existingPyqs = existingPyqs
                    )
                    if (!userId.isNullOrBlank()) {
                        specialistsRepo?.saveMockTest(userId, previewTest)
                    }
                    val countNote = if (targetCount > 25) {
                        " Requested $targetCount questions; generated a fast 25-Q preview here (use Practice → Mock Test for full 50/100-Q exams)."
                    } else ""
                    AgentCallOutcome.Success(
                        agentId = spec.id,
                        summary = "${previewTest.questionCount}-Q mock test saved (+${previewTest.positiveMarks}/-${previewTest.negativeMarks})",
                        body = "Created '${previewTest.title}' (${previewTest.questionCount} questions, ${previewTest.durationMinutes} min, +${previewTest.positiveMarks} / -${previewTest.negativeMarks} marking). Open Practice → Mock Test to take it with the live timer and automatic scoring.$countNote",
                        mcqs = emptyList(),
                        modelUsed = OrchestratorAiGateway.PRIMARY_MODEL_ID,
                        fallbackUsed = false,
                        retriesUsed = 0,
                        durationMs = System.currentTimeMillis() - startMs
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AgentCallOutcome.Failure(spec.id, e.message ?: "Mock test generation failed.", 0, System.currentTimeMillis() - startMs)
                }
            }
        }

        val isMcqAgent = spec.id == AgentRegistry.MCQ_AGENT
        val schemaType = if (isMcqAgent) StructuredSchemaType.MCQ_BATCH else StructuredSchemaType.AGENT_OUTPUT
        val prompt = buildSpecialistPrompt(spec, query, plan, priorContext, memoryContext, history)

        var lastError = "Unknown execution error."
        val allowedAttempts = maxRetries.coerceIn(0, spec.maxRetries) + 1
        var attemptsUsed = 0

        for (attempt in 0 until allowedAttempts) {
            attemptsUsed = attempt
            if (attempt > 0 && retryBackoffMs > 0L) {
                delay(retryBackoffMs * (1L shl (attempt - 1)).coerceAtMost(4L))
            }
            try {
                val primaryAttemptTimeoutMs = OrchestratorAiGateway.PRIMARY_TIMEOUT_MS
                    .coerceAtMost(taskTimeoutMs.coerceAtLeast(1000L))
                val aiRes = withTimeout(taskTimeoutMs.coerceAtLeast(1000L)) {
                    aiGateway.generateStructuredJson(
                        prompt = prompt,
                        systemInstruction = GeminiOrchestratorClient.DEFAULT_SYSTEM_GUARDRAIL,
                        responseSchemaType = schemaType,
                        preferredModelId = preferredModelId,
                        timeoutMs = primaryAttemptTimeoutMs
                    )
                }
                val parsed = parseStructuredResponse(aiRes.rawJson, isMcqAgent)
                val duration = System.currentTimeMillis() - startMs
                return AgentCallOutcome.Success(
                    agentId = spec.id,
                    summary = parsed.summary,
                    body = parsed.body,
                    mcqs = parsed.mcqs,
                    modelUsed = aiRes.modelUsed,
                    fallbackUsed = aiRes.fallbackUsed,
                    retriesUsed = attempt,
                    durationMs = duration
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = "${spec.name} timed out after ${taskTimeoutMs}ms."
                } else {
                    throw e
                }
            } catch (e: Exception) {
                lastError = formatActionableError(spec.name, e)
                if (!isRetryableError(e)) {
                    break
                }
            }
        }

        return AgentCallOutcome.Failure(
            agentId = spec.id,
            errorMessage = lastError,
            retriesUsed = attemptsUsed,
            durationMs = System.currentTimeMillis() - startMs
        )
    }

    internal fun isRetryableError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase()
        val className = error.javaClass.simpleName.lowercase()
        // Fail fast on quota/rate-limit, auth/security, invalid input, or non-transient schema errors
        if (error is SecurityException || error is IllegalArgumentException || error is JSONException) return false
        if (className.contains("quota") || className.contains("auth") || className.contains("permission")) return false
        if (msg.contains("quota") || msg.contains("resource_exhausted") || msg.contains("429") ||
            msg.contains("unauthorized") || msg.contains("unauthenticated") || msg.contains("403") ||
            msg.contains("permission_denied") || msg.contains("invalid api") || msg.contains("app check")
        ) {
            return false
        }
        return true
    }

    private fun formatActionableError(agentName: String, error: Throwable): String {
        val msg = error.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("429") ->
                "$agentName paused: API quota limit reached. Please wait a minute and retry."
            lower.contains("app check") || lower.contains("unauthenticated") || lower.contains("403") ->
                "$agentName blocked: Authentication or App Check verification failed."
            error is JSONException ->
                "$agentName returned malformed structured output."
            else -> "$agentName error: ${msg.ifBlank { error.javaClass.simpleName }}"
        }
    }

    private fun buildSpecialistPrompt(
        spec: SpecialistAgentSpec,
        query: String,
        plan: RoutingPlan,
        priorContext: String,
        memoryContext: List<StudentMemoryDoc>,
        history: List<ChatTurn>
    ): String {
        val targetLangName = plan.languageResolution.responseLanguage.englishName
        val memoryBlock = if (memoryContext.isEmpty()) {
            "None recorded."
        } else {
            memoryContext.take(4).joinToString("\n") { "- ${it.memoryType}/${it.key}: ${it.value}" }
        }
        val historyBlock = if (history.isEmpty()) {
            "New session."
        } else {
            history.takeLast(4).joinToString("\n") { "${it.role}: ${it.text.take(240)}" }
        }
        val countHint = if (spec.id == AgentRegistry.MCQ_AGENT) {
            val capped = (plan.requestedCount ?: 5).coerceIn(1, 10)
            "Generate exactly $capped unique MCQs (maximum 10 per turn for reliability; note if the user requested more)."
        } else {
            ""
        }

        return buildString {
            appendLine("ACTIVE SPECIALIST ROLE: ${spec.name} (${spec.id})")
            appendLine("ROLE DESCRIPTION: ${spec.description}")
            appendLine("EXAM TRACK: ${plan.detectedExamTrack.shortCode}")
            appendLine("SUBJECT: ${plan.detectedSubject}")
            appendLine("REQUIRED OUTPUT LANGUAGE: $targetLangName (respond ENTIRELY in $targetLangName)")
            if (countHint.isNotBlank()) appendLine(countHint)
            appendLine("RECENT MEMORY:\n$memoryBlock")
            appendLine("RECENT HISTORY:\n$historyBlock")
            if (priorContext.isNotBlank()) {
                appendLine("PRIOR AGENT OUTPUT:\n$priorContext")
            }
            appendLine("USER REQUEST:\n$query")
        }
    }

    private fun parseStructuredResponse(rawJson: String, isMcqAgent: Boolean): ParsedAgentPayload {
        val json = JSONObject(rawJson)
        if (isMcqAgent) {
            val summary = json.optString("summary", "").trim()
            val arr = json.optJSONArray("questions") ?: JSONArray()
            val mcqs = mutableListOf<GeneratedMcqItem>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val optsArr = item.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }
                mcqs.add(
                    GeneratedMcqItem(
                        question = item.optString("question").trim(),
                        options = opts,
                        correctOption = item.optString("correctOption").trim().uppercase(),
                        explanation = item.optString("explanation").trim()
                    )
                )
            }
            if (mcqs.isEmpty()) {
                throw IllegalStateException("MCQ Agent returned zero valid questions.")
            }
            val body = mcqs.mapIndexed { idx, q ->
                val optsText = listOf("A", "B", "C", "D")
                    .zip(q.options)
                    .joinToString("\n") { (badge, text) -> "$badge) $text" }
                "${idx + 1}. ${q.question}\n$optsText\nAnswer: ${q.correctOption}\nExplanation: ${q.explanation}"
            }.joinToString("\n\n")
            return ParsedAgentPayload(summary = summary.ifBlank { "${mcqs.size} MCQs generated" }, body = body, mcqs = mcqs)
        } else {
            val summary = json.optString("summary", "").trim()
            val body = json.optString("body", "").trim()
            val pointsArr = json.optJSONArray("keyPoints")
            val points = if (pointsArr != null) {
                (0 until pointsArr.length()).map { pointsArr.optString(it).trim() }.filter { it.isNotEmpty() }
            } else emptyList()
            val sourcesNote = json.optString("sourcesNote", "").trim()

            if (summary.isBlank() && body.isBlank()) {
                throw IllegalStateException("Agent returned empty structured content.")
            }

            val combined = buildString {
                if (summary.isNotBlank()) appendLine(summary)
                if (body.isNotBlank()) {
                    appendLine()
                    appendLine(body)
                }
                if (points.isNotEmpty()) {
                    appendLine()
                    points.forEach { appendLine("• $it") }
                }
                if (sourcesNote.isNotBlank()) {
                    appendLine()
                    appendLine(sourcesNote)
                }
            }.trim()
            return ParsedAgentPayload(summary = summary.ifBlank { body.take(180) }, body = combined, mcqs = emptyList())
        }
    }

    private fun synthesizeOutputs(
        plan: RoutingPlan,
        outcomes: Map<String, AgentCallOutcome>,
        notConnectedAgents: List<String>,
        responseLang: AppLanguage
    ): SynthesizedResult {
        val successSections = mutableListOf<String>()
        val failureSections = mutableListOf<String>()
        val unavailableSections = mutableListOf<String>()
        val allMcqs = mutableListOf<GeneratedMcqItem>()
        val allSources = mutableListOf<String>()
        val errors = mutableListOf<String>()
        var modelUsed = "none"
        var fallbackUsed = false
        var successCount = 0
        var failedCount = 0

        plan.selectedAgentIds.forEach { agentId ->
            val specName = AgentRegistry.get(agentId)?.name ?: agentId
            when (val outcome = outcomes[agentId]) {
                is AgentCallOutcome.Success -> {
                    successCount++
                    modelUsed = outcome.modelUsed
                    fallbackUsed = fallbackUsed || outcome.fallbackUsed
                    successSections.add("### $specName\n${outcome.body}")
                    allMcqs.addAll(outcome.mcqs)
                    allSources.addAll(outcome.sources)
                }
                is AgentCallOutcome.Failure -> {
                    failedCount++
                    errors.add(outcome.errorMessage)
                    failureSections.add("### $specName\n[Failed] ${outcome.errorMessage}")
                }
                is AgentCallOutcome.NotConnected -> {
                    unavailableSections.add("### $specName\n[${localizedNotConnectedTitle(responseLang)}] ${outcome.reason}")
                }
                null -> Unit
            }
        }

        // If at least one primary agent succeeded, keep the main chat clean and omit
        // noisy [Failed] blocks (failure details remain preserved in the execution log).
        val sections = mutableListOf<String>().apply {
            addAll(successSections)
            if (successCount == 0) {
                addAll(failureSections)
                addAll(unavailableSections)
            }
        }

        if (plan.intent == OrchestratorIntent.GENERATE_MCQS && (plan.requestedCount ?: 0) > 10 && allMcqs.isNotEmpty()) {
            sections.add(localizedMcqBatchNote(responseLang, plan.requestedCount ?: 0, allMcqs.size))
        }

        val finalText = sections.joinToString("\n\n").ifBlank {
            localizedFailureFallback(responseLang, errors.firstOrNull())
        }

        return SynthesizedResult(
            text = finalText,
            mcqs = allMcqs,
            sources = allSources.distinct(),
            modelUsed = modelUsed,
            fallbackUsed = fallbackUsed,
            successCount = successCount,
            failedCount = failedCount,
            errors = errors
        )
    }

    private fun localizedClarification(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU ->
            "તમારી વિનંતી સ્પષ્ટ નથી. કૃપા કરીને વિષય, પરીક્ષા (જેમ કે GPSC, DySO, Talati, UPSC), અથવા કાર્ય જણાવો — ઉદાહરણ તરીકે:\n• ભારતીય બંધારણ સમજાવો\n• GPSC માટે 10 MCQs બનાવો\n• અભ્યાસ આયોજન બનાવો"
        AppLanguage.HI ->
            "आपका अनुरोध स्पष्ट नहीं है। कृपया विषय, परीक्षा (जैसे GPSC, DySO, UPSC), या कार्य लिखें — उदाहरण:\n• भारतीय संविधान समझाएं\n• GPSC के लिए 10 MCQs बनाएं\n• अध्ययन योजना बनाएं"
        AppLanguage.EN ->
            "Your request is unclear. Please specify an exam topic, track (GPSC, DySO, Talati, UPSC), or task — for example:\n• Explain Indian Constitution\n• Generate 10 GPSC MCQs\n• Create a study plan"
    }

    private fun localizedNotConnectedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> "હાલમાં ઉપલબ્ધ નથી"
        AppLanguage.HI -> "वर्तमान में उपलब्ध नहीं है"
        AppLanguage.EN -> "Unavailable"
    }

    private fun localizedMcqBatchNote(lang: AppLanguage, requested: Int, generated: Int): String = when (lang) {
        AppLanguage.GU -> "નોંધ: વિશ્વસનીયતા માટે એક સાથે $generated પ્રશ્નો બનાવ્યા છે (તમારી વિનંતી: $requested). બાકીના પ્રશ્નો માટે ફરી પૂછો."
        AppLanguage.HI -> "नोट: विश्वसनीयता के लिए एक बार में $generated प्रश्न बनाए गए हैं (अनुरोधित: $requested)। शेष प्रश्नों के लिए पुनः अनुरोध करें।"
        AppLanguage.EN -> "Note: Generated $generated verified MCQs in this batch (requested: $requested) to prevent truncation. Send another turn for the next batch."
    }

    private fun localizedFailureFallback(lang: AppLanguage, err: String?): String = when (lang) {
        AppLanguage.GU -> "માફ કરશો, AI પ્રતિસાદ મેળવી શકાયો નથી. ${err ?: ""}".trim()
        AppLanguage.HI -> "क्षमा करें, AI उत्तर प्राप्त नहीं हो सका। ${err ?: ""}".trim()
        AppLanguage.EN -> "Unable to complete the request. ${err ?: ""}".trim()
    }

    private data class ParsedAgentPayload(
        val summary: String,
        val body: String,
        val mcqs: List<GeneratedMcqItem>
    )

    private sealed interface AgentCallOutcome {
        data class Success(
            val agentId: String,
            val summary: String,
            val body: String,
            val mcqs: List<GeneratedMcqItem>,
            val modelUsed: String,
            val fallbackUsed: Boolean,
            val retriesUsed: Int,
            val durationMs: Long,
            val sources: List<String> = emptyList()
        ) : AgentCallOutcome

        data class Failure(
            val agentId: String,
            val errorMessage: String,
            val retriesUsed: Int,
            val durationMs: Long
        ) : AgentCallOutcome

        data class NotConnected(
            val agentId: String,
            val reason: String
        ) : AgentCallOutcome
    }

    private data class SynthesizedResult(
        val text: String,
        val mcqs: List<GeneratedMcqItem>,
        val sources: List<String>,
        val modelUsed: String,
        val fallbackUsed: Boolean,
        val successCount: Int,
        val failedCount: Int,
        val errors: List<String>
    )
}
