package com.example.core.orchestrator

import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack

enum class OrchestratorIntent(val wireValue: String) {
    EXPLAIN_CONCEPT("explain_concept"),
    GENERATE_MCQS("generate_mcqs"),
    ANALYZE_PYQS("analyze_pyqs"),
    MOCK_EXAM("mock_exam"),
    PERFORMANCE_ANALYSIS("performance_analysis"),
    SUMMARIZE_PDF("summarize_pdf"),
    CURRENT_AFFAIRS("current_affairs"),
    SYLLABUS_MAPPING("syllabus_mapping"),
    STUDY_PLAN("study_plan"),
    UNKNOWN("unknown")
}

data class RoutingPlan(
    val intent: OrchestratorIntent,
    val selectedAgentIds: List<String>,
    val executionMode: ExecutionMode,
    val detectedExamTrack: ExamTrack,
    val detectedSubject: String,
    val requestedCount: Int?,
    val languageResolution: LanguageResolution,
    val reasoning: String,
    val needsClarification: Boolean = false
)

/**
 * Deterministic intent classification and specialist agent routing engine.
 * Guarantees we never invoke all 10 agents for a single request.
 */
object IntentClassifier {

    private val countRegex = Regex("""\b(\d{1,3})\b""")

    fun classify(
        query: String,
        currentExamTrack: ExamTrack,
        languagePreference: LanguagePreference = LanguagePreference.AUTO,
        appDefaultLanguage: AppLanguage = AppLanguage.GU
    ): RoutingPlan {
        val cleaned = query.trim()
        val lower = cleaned.lowercase()
        val langRes = LanguageDetector.resolve(cleaned, languagePreference, appDefaultLanguage)
        val detectedExam = detectExamTrack(lower) ?: currentExamTrack
        val subject = detectSubject(lower)
        val requestedCount = countRegex.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 100)

        if (cleaned.length < 3 || isGreetingOrAmbiguous(lower)) {
            return RoutingPlan(
                intent = OrchestratorIntent.UNKNOWN,
                selectedAgentIds = emptyList(),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Request is unclear or too brief to safely assign specialist agents.",
                needsClarification = true
            )
        }

        // 1. PDF Summarization -> Knowledge Agent
        if (containsAny(lower, "pdf", "upload", "document", "summarize my pdf", "પીડીએફ", "पीडीएफ", "દસ્તાવેજ", "दस्तावेज़")) {
            return RoutingPlan(
                intent = OrchestratorIntent.SUMMARIZE_PDF,
                selectedAgentIds = listOf(AgentRegistry.KNOWLEDGE_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Document summarization routes strictly to Knowledge Base Agent."
            )
        }

        // 2. Mock Examination -> Mock Test Agent
        if (containsAny(lower, "mock test", "mock exam", "conduct a mock", "full test", "મોક ટેસ્ટ", "मॉक टेस्ट", "મોક પરીક્ષા")) {
            return RoutingPlan(
                intent = OrchestratorIntent.MOCK_EXAM,
                selectedAgentIds = listOf(AgentRegistry.MOCK_TEST_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = requestedCount,
                languageResolution = langRes,
                reasoning = "Mock examination requests route strictly to Mock Test Agent."
            )
        }

        // 3. Performance Analysis -> Analytics Agent + Study Planner Agent
        if (containsAny(
                lower,
                "performance", "my score", "weak area", "accuracy", "analyze my exam",
                "કામગીરી", "प्रदर्शन", "નબળા વિષય", "कमजोर विषय"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.PERFORMANCE_ANALYSIS,
                selectedAgentIds = listOf(AgentRegistry.ANALYTICS_AGENT, AgentRegistry.STUDY_PLANNER_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Performance analysis runs sequentially: Analytics Agent first, then Study Planner Agent."
            )
        }

        // 4. PYQ Analysis -> PYQ Agent + Research Agent
        if (containsAny(
                lower,
                "pyq", "previous year", "past paper", "old paper", "last year question",
                "પાછલા વર્ષ", "पिछले वर्ष", "જૂના પ્રશ્ન", "पुराने प्रश्न"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.ANALYZE_PYQS,
                selectedAgentIds = listOf(AgentRegistry.PYQ_AGENT, AgentRegistry.RESEARCH_AGENT),
                executionMode = ExecutionMode.PARALLEL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = requestedCount,
                languageResolution = langRes,
                reasoning = "PYQ analysis coordinates PYQ Analysis Agent and Research Agent in parallel."
            )
        }

        // 5. Direct MCQ / Quiz Generation -> MCQ Generation Agent
        if (containsAny(
                lower,
                "mcq", "mcqs", "multiple choice", "quiz", "practice question", "generate questions",
                "questions", "એમસીક્યુ", "ક્વિઝ", "પ્રશ્નો બનાવો", "પ્રશ્ન બનાવો",
                "एमसीक्यू", "प्रश्न बनाएं", "બહુવિકલ્પી", "वस्तुनिष्ठ"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.GENERATE_MCQS,
                selectedAgentIds = listOf(AgentRegistry.MCQ_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = requestedCount ?: 5,
                languageResolution = langRes,
                reasoning = "Straightforward MCQ/quiz requests route directly to MCQ Generation Agent without blocking on Syllabus Agent."
            )
        }

        // 6. Current Affairs -> Current Affairs Agent + Research Agent
        if (containsAny(
                lower,
                "current affair", "today's news", "daily news", "latest news", "recent event",
                "કરંટ અફેર", "વર્તમાન પ્રવાહ", "करंट अफेयर", "समसामयिकी"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.CURRENT_AFFAIRS,
                selectedAgentIds = listOf(AgentRegistry.CURRENT_AFFAIRS_AGENT, AgentRegistry.RESEARCH_AGENT),
                executionMode = ExecutionMode.PARALLEL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Current affairs routes to Current Affairs Agent with Research Agent for static GK framing."
            )
        }

        // 7. Study Plan / Timetable -> Study Planner Agent
        if (containsAny(
                lower,
                "study plan", "timetable", "schedule", "roadmap", "strategy", "routine",
                "અભ્યાસ આયોજન", "ટાઈમ ટેબલ", "अध्ययन योजना", "समय सारणी"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.STUDY_PLAN,
                selectedAgentIds = listOf(AgentRegistry.STUDY_PLANNER_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Study schedule creation routes to Study Planner Agent."
            )
        }

        // 8. Syllabus Mapping -> Syllabus Agent
        if (containsAny(lower, "syllabus", "curriculum", "exam pattern", "weightage", "અભ્યાસક્રમ", "पाठ्यक्रम")) {
            return RoutingPlan(
                intent = OrchestratorIntent.SYLLABUS_MAPPING,
                selectedAgentIds = listOf(AgentRegistry.SYLLABUS_AGENT),
                executionMode = ExecutionMode.SEQUENTIAL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Syllabus queries route directly to Syllabus Agent."
            )
        }

        // 9. Concept Explanation / Research -> Tutor Agent + Research Agent
        if (containsAny(
                lower,
                "explain", "what is", "describe", "difference between", "overview", "note", "notes",
                "summary of", "teach", "constitution", "polity", "history", "geography", "economy",
                "science", "gujarat", "article", "amendment", "forest", "panchayat",
                "સમજાવો", "શું છે", "બંધારણ", "ઇતિહાસ", "ભૂગોળ", "નોંધ",
                "समझाएं", "क्या है", "संविधान", "इतिहास", "भूगोल", "नोट्स"
            )
        ) {
            return RoutingPlan(
                intent = OrchestratorIntent.EXPLAIN_CONCEPT,
                selectedAgentIds = listOf(AgentRegistry.TUTOR_AGENT, AgentRegistry.RESEARCH_AGENT),
                executionMode = ExecutionMode.PARALLEL,
                detectedExamTrack = detectedExam,
                detectedSubject = subject,
                requestedCount = null,
                languageResolution = langRes,
                reasoning = "Concept explanation coordinates Personal Tutor Agent and Research Agent in parallel."
            )
        }

        // Unknown / unsupported request -> ask for clarification (never call all agents)
        return RoutingPlan(
            intent = OrchestratorIntent.UNKNOWN,
            selectedAgentIds = emptyList(),
            executionMode = ExecutionMode.SEQUENTIAL,
            detectedExamTrack = detectedExam,
            detectedSubject = subject,
            requestedCount = null,
            languageResolution = langRes,
            reasoning = "Intent did not match a clear exam-preparation task. Requesting clarification instead of invoking unrelated agents.",
            needsClarification = true
        )
    }

    fun detectExamTrack(lower: String): ExamTrack? = when {
        containsAny(lower, "dyso", "deputy section officer") -> ExamTrack.DYSO
        containsAny(lower, "sti", "state tax inspector") -> ExamTrack.STI
        containsAny(lower, "psi", "police sub inspector") -> ExamTrack.PSI
        containsAny(lower, "cce") -> ExamTrack.CCE
        containsAny(lower, "gsssb") -> ExamTrack.GSSSB
        containsAny(lower, "vanpal", "forest guard", "forest") -> ExamTrack.FOREST_GUARD
        containsAny(lower, "talati") -> ExamTrack.TALATI
        containsAny(lower, "clerk", "binsachivalay") -> ExamTrack.CLERK
        containsAny(lower, "upsc", "ias", "cse") -> ExamTrack.UPSC_CSE
        containsAny(lower, "gpsc") -> ExamTrack.GPSC_1_2
        else -> null
    }

    fun detectSubject(lower: String): String = when {
        containsAny(lower, "constitution", "polity", "article", "amendment", "બંધારણ", "संविधान") -> "Indian Polity & Constitution"
        containsAny(lower, "history", "indus", "freedom", "ઇતિહાસ", "इतिहास") -> "History & Heritage"
        containsAny(lower, "geography", "river", "soil", "climate", "ભૂગોળ", "भूगोल") -> "Geography"
        containsAny(lower, "economy", "budget", "gdp", "inflation", "અર્થતંત્ર", "अर्थव्यवस्था") -> "Economy"
        containsAny(lower, "science", "physics", "biology", "chemistry", "વિજ્ઞાન", "विज्ञान") -> "Science & Technology"
        containsAny(lower, "environment", "ecology", "wildlife", "forest", "પર્યાવરણ", "पर्यावरण") -> "Environment & Ecology"
        containsAny(lower, "gujarat", "ગુજરાત", "गुजरात") -> "Gujarat General Knowledge"
        containsAny(lower, "current affair", "news", "કરંટ", "करंट") -> "Current Affairs"
        containsAny(lower, "maths", "reasoning", "aptitude", "ગણિત", "गणित") -> "Quantitative Aptitude & Reasoning"
        else -> "General Studies"
    }

    private fun isGreetingOrAmbiguous(lower: String): Boolean {
        val exactNoise = setOf("hi", "hello", "hey", "ok", "okay", "test", "help", "?", "હાય", "નમસ્તે", "नमस्ते")
        return lower in exactNoise
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
