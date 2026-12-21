package com.example.core.model

import com.example.core.localization.AppLanguage

enum class ThemeMode(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: LIGHT
    }
}

enum class FontScaleOption(val storageKey: String, val multiplier: Float) {
    COMPACT("compact", 0.92f),
    STANDARD("standard", 1.0f),
    LARGE("large", 1.12f),
    XLARGE("xlarge", 1.24f);

    companion object {
        fun fromKey(key: String?): FontScaleOption =
            entries.firstOrNull { it.storageKey == key } ?: STANDARD
    }
}

enum class ExamTrack(val id: String, val shortCode: String) {
    GPSC_1_2("gpsc_1_2", "GPSC 1-2"),
    DYSO("dyso", "DySO"),
    STI("sti", "STI"),
    PSI("psi", "PSI"),
    CCE("cce", "CCE"),
    GSSSB("gsssb", "GSSSB"),
    FOREST_GUARD("forest_guard", "Vanpal"),
    TALATI("talati", "Talati"),
    CLERK("clerk", "Clerk"),
    UPSC_CSE("upsc_cse", "UPSC");

    companion object {
        fun fromId(id: String?): ExamTrack =
            entries.firstOrNull { it.id == id } ?: GPSC_1_2
    }
}

enum class GeminiModelOption(val id: String, val label: String) {
    HYDROGEN_4("gemini-4-hydrogen", "Gemini 4 Hydrogen"),
    FLASH_38("gemini-3.8-flash", "Gemini 3.8 Flash"),
    FLASH_LITE_35("gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite");

    companion object {
        fun fromId(id: String?): GeminiModelOption =
            entries.firstOrNull { it.id == id } ?: HYDROGEN_4
    }
}

enum class AppTab {
    HOME,
    AI_HUB,
    PRACTICE,
    SYLLABUS,
    PROFILE
}

enum class ModuleCategory {
    ASSISTANT,
    LEARNING,
    PRACTICE,
    PLANNING,
    SYSTEM
}

enum class DashboardModuleId(
    val order: Int,
    val routeKey: String,
    val category: ModuleCategory
) {
    STUDY_ASSISTANT(1, "study_assistant", ModuleCategory.ASSISTANT),
    STUDY_NOTES(2, "study_notes", ModuleCategory.LEARNING),
    MCQ_PRACTICE(3, "mcq_practice", ModuleCategory.PRACTICE),
    PYQ(4, "pyq", ModuleCategory.PRACTICE),
    MOCK_TEST(5, "mock_test", ModuleCategory.PRACTICE),
    CURRENT_AFFAIRS(6, "current_affairs", ModuleCategory.LEARNING),
    SYLLABUS(7, "syllabus", ModuleCategory.LEARNING),
    PDF_KNOWLEDGE_BASE(8, "pdf_knowledge_base", ModuleCategory.LEARNING),
    STUDY_PLANNER(9, "study_planner", ModuleCategory.PLANNING),
    PERFORMANCE_ANALYTICS(10, "performance_analytics", ModuleCategory.PLANNING),
    SAVED_QUESTIONS(11, "saved_questions", ModuleCategory.PRACTICE),
    PROFILE_SETTINGS(12, "profile_settings", ModuleCategory.SYSTEM);

    // Computed property avoids circular enum <clinit> ordering where AgentId or DashboardModuleId can be null.
    val linkedAgent: AgentId?
        get() = when (this) {
            STUDY_ASSISTANT -> AgentId.CHIEF_ORCHESTRATOR
            STUDY_NOTES -> AgentId.RESEARCH
            MCQ_PRACTICE -> AgentId.MCQ_GENERATION
            PYQ -> AgentId.PYQ_ANALYSIS
            MOCK_TEST -> AgentId.MOCK_TEST
            CURRENT_AFFAIRS -> AgentId.CURRENT_AFFAIRS
            SYLLABUS -> AgentId.SYLLABUS
            PDF_KNOWLEDGE_BASE -> AgentId.KNOWLEDGE_BASE
            STUDY_PLANNER -> AgentId.STUDY_PLANNER
            PERFORMANCE_ANALYTICS -> AgentId.PERFORMANCE_ANALYTICS
            SAVED_QUESTIONS -> AgentId.PERSONAL_TUTOR
            PROFILE_SETTINGS -> null
        }

    companion object {
        fun fromRouteKey(key: String?): DashboardModuleId? =
            entries.firstOrNull { it.routeKey == key }
    }
}

enum class AgentCategory {
    ORCHESTRATION,
    CONTENT,
    ASSESSMENT,
    COACHING
}

enum class AgentId(
    val indexLabel: String,
    val routeKey: String,
    val category: AgentCategory,
    val isOrchestrator: Boolean
) {
    CHIEF_ORCHESTRATOR("CORE", "chief_orchestrator", AgentCategory.ORCHESTRATION, true),
    RESEARCH("01", "research", AgentCategory.CONTENT, false),
    SYLLABUS("02", "syllabus", AgentCategory.CONTENT, false),
    PYQ_ANALYSIS("03", "pyq_analysis", AgentCategory.ASSESSMENT, false),
    MCQ_GENERATION("04", "mcq_generation", AgentCategory.ASSESSMENT, false),
    CURRENT_AFFAIRS("05", "current_affairs", AgentCategory.CONTENT, false),
    PERSONAL_TUTOR("06", "personal_tutor", AgentCategory.COACHING, false),
    MOCK_TEST("07", "mock_test", AgentCategory.ASSESSMENT, false),
    PERFORMANCE_ANALYTICS("08", "performance_analytics", AgentCategory.COACHING, false),
    KNOWLEDGE_BASE("09", "knowledge_base", AgentCategory.CONTENT, false),
    STUDY_PLANNER("10", "study_planner", AgentCategory.COACHING, false);

    // Computed property avoids circular enum <clinit> ordering where linkedModule became null at runtime.
    val linkedModule: DashboardModuleId
        get() = when (this) {
            CHIEF_ORCHESTRATOR -> DashboardModuleId.STUDY_ASSISTANT
            RESEARCH -> DashboardModuleId.STUDY_NOTES
            SYLLABUS -> DashboardModuleId.SYLLABUS
            PYQ_ANALYSIS -> DashboardModuleId.PYQ
            MCQ_GENERATION -> DashboardModuleId.MCQ_PRACTICE
            CURRENT_AFFAIRS -> DashboardModuleId.CURRENT_AFFAIRS
            PERSONAL_TUTOR -> DashboardModuleId.STUDY_ASSISTANT
            MOCK_TEST -> DashboardModuleId.MOCK_TEST
            PERFORMANCE_ANALYTICS -> DashboardModuleId.PERFORMANCE_ANALYTICS
            KNOWLEDGE_BASE -> DashboardModuleId.PDF_KNOWLEDGE_BASE
            STUDY_PLANNER -> DashboardModuleId.STUDY_PLANNER
        }

    companion object {
        val specialists: List<AgentId> = entries.filter { !it.isOrchestrator }
        fun fromRouteKey(key: String?): AgentId? =
            entries.firstOrNull { it.routeKey == key }
    }
}

data class AgentDraft(
    val prompt: String = "",
    val selectedOptionIndex: Int = 0,
    val selectedDifficultyIndex: Int = 1,
    val selectedCount: Int = 10,
    val submittedQueries: List<String> = emptyList(),
    val lastValidatedAt: String? = null
)

data class NavinUiState(
    val language: AppLanguage = AppLanguage.GU,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val fontScale: FontScaleOption = FontScaleOption.STANDARD,
    val examTrack: ExamTrack = ExamTrack.GPSC_1_2,
    val selectedModel: GeminiModelOption = GeminiModelOption.HYDROGEN_4,
    val offlineCacheEnabled: Boolean = true,
    val completedNanoTopics: Set<String> = emptySet(),
    val moduleSearchQuery: String = "",
    val selectedAgentCategory: AgentCategory? = null,
    val agentDrafts: Map<AgentId, AgentDraft> = emptyMap(),
    val showLanguageSheet: Boolean = false,
    val showThemeSheet: Boolean = false,
    val showNotificationSheet: Boolean = false
)
