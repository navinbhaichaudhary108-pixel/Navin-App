package com.example.core.orchestrator

import com.example.core.model.AgentId

enum class OperationalStatus(val wireValue: String, val isOperationalInPhase2: Boolean) {
    OPERATIONAL("operational", true),
    NOT_CONNECTED("not_connected", false)
}

enum class TaskExecutionStatus(val wireValue: String) {
    QUEUED("queued"),
    RUNNING("running"),
    COMPLETED("completed"),
    FAILED("failed"),
    NOT_CONNECTED("not_connected")
}

enum class ExecutionMode(val wireValue: String) {
    SEQUENTIAL("sequential"),
    PARALLEL("parallel")
}

data class AgentSchemaSpec(
    val fields: List<String>,
    val description: String
)

data class SpecialistAgentSpec(
    val id: String,
    val appAgentId: AgentId,
    val name: String,
    val description: String,
    val responsibilities: List<String>,
    val inputSchema: AgentSchemaSpec,
    val outputSchema: AgentSchemaSpec,
    val operationalStatus: OperationalStatus,
    val statusNote: String,
    val maxRetries: Int = 2,
    val timeoutMs: Long = 25_000L,
    val errorHandlingPolicy: String
)

/**
 * Authoritative registry of all 10 specialist agents coordinated by the Chief Orchestrator.
 */
object AgentRegistry {

    const val RESEARCH_AGENT = "research_agent"
    const val SYLLABUS_AGENT = "syllabus_agent"
    const val PYQ_AGENT = "pyq_agent"
    const val MCQ_AGENT = "mcq_agent"
    const val CURRENT_AFFAIRS_AGENT = "current_affairs_agent"
    const val TUTOR_AGENT = "tutor_agent"
    const val MOCK_TEST_AGENT = "mock_test_agent"
    const val ANALYTICS_AGENT = "analytics_agent"
    const val KNOWLEDGE_AGENT = "knowledge_agent"
    const val STUDY_PLANNER_AGENT = "study_planner_agent"

    val allAgents: List<SpecialistAgentSpec> = listOf(
        SpecialistAgentSpec(
            id = RESEARCH_AGENT,
            appAgentId = AgentId.RESEARCH,
            name = "Research Agent",
            description = "Synthesizes structured study notes, constitutional facts, and Gujarat/India static GK context.",
            responsibilities = listOf(
                "Gather factual structured study points",
                "Highlight source availability and uncertainty",
                "Avoid fabricating citations or unverified data"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("query", "examTrack", "subject", "language"),
                description = "User concept query scoped to exam track and target language"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("summary", "keyPoints", "sourcesAvailable", "verificationNotes"),
                description = "Structured factual brief with source availability status"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live via Chief Orchestrator (Gemini structured synthesis; external web search not attached).",
            errorHandlingPolicy = "Retry transient errors up to 2 times; report honest failure without fabricated facts."
        ),
        SpecialistAgentSpec(
            id = SYLLABUS_AGENT,
            appAgentId = AgentId.SYLLABUS,
            name = "Syllabus Agent",
            description = "Maps questions and topics to Gujarat Govt Exam & UPSC syllabus hierarchies.",
            responsibilities = listOf(
                "Map exam track to relevant subject and unit",
                "Identify high-weightage syllabus micro-topics",
                "Frame scope before MCQ generation"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("query", "examTrack", "subject", "language"),
                description = "Target exam track and topic string"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("examTrack", "subject", "mappedUnits", "focusAreas"),
                description = "Structured syllabus alignment for downstream agents"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live via Chief Orchestrator with built-in syllabus framing.",
            errorHandlingPolicy = "Fallback to general track framing on timeout; never invent official gazette codes."
        ),
        SpecialistAgentSpec(
            id = PYQ_AGENT,
            appAgentId = AgentId.PYQ_ANALYSIS,
            name = "PYQ Analysis Agent",
            description = "Analyzes verified Previous Year Questions for exam trends and topic frequency.",
            responsibilities = listOf(
                "Analyze verified historical exam questions",
                "Identify recurring concepts and patterns",
                "Never fabricate PYQs, years, or paper codes"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("examTrack", "subject", "yearRange", "language"),
                description = "PYQ filter criteria"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("patterns", "verifiedPyqCount", "sourcesAvailable"),
                description = "Trend analysis backed only by verified PYQ records"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live: Analyzes real imported PYQs from uploaded PDFs or JSON/CSV. Refuses to fabricate PYQs.",
            errorHandlingPolicy = "Return honest empty-state notice when no verified papers are imported."
        ),
        SpecialistAgentSpec(
            id = MCQ_AGENT,
            appAgentId = AgentId.MCQ_GENERATION,
            name = "MCQ Generation Agent",
            description = "Generates standard and statement-based MCQs with clean A/B/C/D options.",
            responsibilities = listOf(
                "Generate exam-aligned MCQs",
                "Ensure exactly 4 options (A, B, C, D) without bullet clutter",
                "Avoid duplicate questions and supply clear explanations"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("topic", "examTrack", "count", "difficulty", "language", "syllabusUnits"),
                description = "MCQ generation request enriched by Syllabus Agent"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("questions", "answerKey", "explanations", "duplicateCount"),
                description = "Validated MCQ list checked for duplicates"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live via Chief Orchestrator (generates up to 10-15 MCQs per call to prevent truncation).",
            errorHandlingPolicy = "Validate JSON schema and deduplicate; retry once on malformed output."
        ),
        SpecialistAgentSpec(
            id = CURRENT_AFFAIRS_AGENT,
            appAgentId = AgentId.CURRENT_AFFAIRS,
            name = "Current Affairs Agent",
            description = "Links verified daily Gujarat, National, and International news with static GK.",
            responsibilities = listOf(
                "Summarize verified current events",
                "Map events to static GK syllabus links",
                "Flag absence of live real-time news feed"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("dateRange", "examTrack", "region", "language"),
                description = "Current affairs query"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("briefings", "staticGkLinks", "sourcesAvailable"),
                description = "Current affairs items with verification metadata"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live: Grounded via Firebase AI Logic Google Search with real source URLs, official priority, and deduplication.",
            errorHandlingPolicy = "Flag missing grounding citations explicitly; never invent recent headlines or URLs."
        ),
        SpecialistAgentSpec(
            id = TUTOR_AGENT,
            appAgentId = AgentId.PERSONAL_TUTOR,
            name = "Personal Tutor Agent",
            description = "Explains complex concepts clearly in Gujarati, Hindi, or English for exam retention.",
            responsibilities = listOf(
                "Break down concepts step-by-step",
                "Adapt explanations to student language and level",
                "Provide memory hooks and exam tips"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("topic", "examTrack", "language", "studentContext"),
                description = "Tutor request with optional memory context"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("explanation", "keyTakeaways", "followUpSuggestions"),
                description = "Structured multilingual tutoring response"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live via Chief Orchestrator.",
            errorHandlingPolicy = "Retry on transient timeout; return clear localized error if unreachable."
        ),
        SpecialistAgentSpec(
            id = MOCK_TEST_AGENT,
            appAgentId = AgentId.MOCK_TEST,
            name = "Mock Test Agent",
            description = "Conducts full timed mock examinations with negative marking and OMR palettes.",
            responsibilities = listOf(
                "Assemble balanced full-length mock papers",
                "Manage exam timer and scoring rules",
                "Persist attempt history for analytics"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("examTrack", "durationMinutes", "questionCount", "language"),
                description = "Mock test blueprint"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("testBlueprint", "status", "attemptId"),
                description = "Timed examination session state"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live: Generates 25/50/100-question tests with timer, negative marking, and Firestore attempt saving.",
            errorHandlingPolicy = "Batch generation in chunks of 10 with deduplication; report partial errors honestly."
        ),
        SpecialistAgentSpec(
            id = ANALYTICS_AGENT,
            appAgentId = AgentId.PERFORMANCE_ANALYTICS,
            name = "Performance Analytics Agent",
            description = "Evaluates persisted test accuracy, speed, and subject-wise weak areas.",
            responsibilities = listOf(
                "Read verified student attempt metrics",
                "Detect weak and strong syllabus areas",
                "Feed evidence-based gaps to Study Planner Agent"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("userId", "examTrack", "recentAttempts"),
                description = "Persisted exam performance metrics"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("accuracySummary", "weakTopics", "strongTopics"),
                description = "Verified performance breakdown"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live: Computes real accuracy, timing, weak/strong subjects, and trends from submitted attempts.",
            errorHandlingPolicy = "Report empty state honestly when no attempts exist; never fabricate student scores."
        ),
        SpecialistAgentSpec(
            id = KNOWLEDGE_AGENT,
            appAgentId = AgentId.KNOWLEDGE_BASE,
            name = "Knowledge Base Agent",
            description = "Parses, indexes, and summarizes student-uploaded PDF documents and notes.",
            responsibilities = listOf(
                "Extract text from uploaded PDFs",
                "Chunk and ground answers strictly in user documents",
                "Cite page/section references when available"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("documentId", "query", "language"),
                description = "Uploaded PDF summarization/Q&A query"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("summary", "keyPoints", "pageCitations"),
                description = "Grounded document summary"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live: Extracts embedded PDF text on-device, runs GU/HI/EN OCR when needed, chunks by page, and answers with citations.",
            errorHandlingPolicy = "Mark scanned/image PDFs as requiring OCR; never claim unextracted PDFs are processed."
        ),
        SpecialistAgentSpec(
            id = STUDY_PLANNER_AGENT,
            appAgentId = AgentId.STUDY_PLANNER,
            name = "Study Planner Agent",
            description = "Builds structured daily/weekly study timetables tailored to exam track and goals.",
            responsibilities = listOf(
                "Draft realistic revision plans",
                "Prioritize weak areas when provided",
                "Balance prelims, mains, and current affairs slots"
            ),
            inputSchema = AgentSchemaSpec(
                fields = listOf("examTrack", "language", "availableHours", "weakTopics"),
                description = "Planning constraints and student memory"
            ),
            outputSchema = AgentSchemaSpec(
                fields = listOf("planSummary", "dailyBlocks", "revisionTips"),
                description = "Actionable study timetable"
            ),
            operationalStatus = OperationalStatus.OPERATIONAL,
            statusNote = "Live via Chief Orchestrator (uses saved student memory when available).",
            errorHandlingPolicy = "Retry transient failures up to 2 times; report clear error if Gemini is unreachable."
        )
    )

    private val byId: Map<String, SpecialistAgentSpec> = allAgents.associateBy { it.id }

    fun get(agentId: String): SpecialistAgentSpec? = byId[agentId]

    fun getByAppAgentId(appAgentId: AgentId): SpecialistAgentSpec? =
        allAgents.firstOrNull { it.appAgentId == appAgentId }

    fun operationalIds(): Set<String> =
        allAgents.filter { it.operationalStatus.isOperationalInPhase2 }.map { it.id }.toSet()

    fun notConnectedIds(): Set<String> =
        allAgents.filter { !it.operationalStatus.isOperationalInPhase2 }.map { it.id }.toSet()
}
