package com.example.core.recall

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.data.SyllabusData
import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.OrchestratorEngine
import com.example.core.orchestrator.OrchestratorRepository
import com.example.core.specialists.GeminiSearchClient
import com.example.core.specialists.SpecialistsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

enum class RecallTab { TODAY, TOPICS, FOCUS, STATS }
enum class TodayFilter { TODAY, MISSED, UPCOMING }
enum class BreakdownMode { CATEGORY, SUBJECT }

data class ActiveTimerState(
    val preset: TimerPresetEntity,
    val subject: String,
    val topicId: String = "",
    val topicTitle: String = "",
    val isRunning: Boolean = false,
    val elapsedSeconds: Int = 0,
    val targetSeconds: Int = 0,
    val startedAtMs: Long = 0L
) {
    val remainingSeconds: Int
        get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0)
    val displaySeconds: Int
        get() = if (preset.isCountdown) remainingSeconds else elapsedSeconds
}

data class ActiveRecallQuizState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val item: RecallItemEntity? = null,
    val mcqs: List<GeneratedMcqItem> = emptyList(),
    val summary: String = "",
    val modelUsed: String = "",
    val errorMessage: String? = null
)

data class RecallUiState(
    val activeTab: RecallTab = RecallTab.TODAY,
    val todayFilter: TodayFilter = TodayFilter.TODAY,
    val selectedTodayEpochDay: Long = RecallScheduler.todayEpochDay(),
    val selectedStatsEpochDay: Long = RecallScheduler.todayEpochDay(),
    val heatmapYear: Int = RecallScheduler.epochDayYearMonth(RecallScheduler.todayEpochDay()).first,
    val heatmapMonthZeroBased: Int = RecallScheduler.epochDayYearMonth(RecallScheduler.todayEpochDay()).second,
    val topicSearchQuery: String = "",
    val selectedSubjectFilter: String = "",
    val breakdownMode: BreakdownMode = BreakdownMode.SUBJECT,
    val items: List<RecallItemEntity> = emptyList(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val presets: List<TimerPresetEntity> = emptyList(),
    val config: ExamCountdownConfig = ExamCountdownConfig(),
    val streakDays: Int = 0,
    val subjectMasteries: List<SubjectMasterySummary> = emptyList(),
    val activeTimer: ActiveTimerState? = null,
    val quizState: ActiveRecallQuizState = ActiveRecallQuizState(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
)

class RecallViewModel(
    private val appContext: Context,
    private val database: RecallDatabase = RecallDatabase.getInstance(appContext),
    private val prefs: RecallPreferences = RecallPreferences(appContext),
    private val firestoreSync: RecallFirestoreSync = RecallFirestoreSync(appContext),
    private val engine: OrchestratorEngine = OrchestratorEngine(
        aiGateway = GeminiOrchestratorClient(),
        persistence = OrchestratorRepository(appContext),
        specialistsRepo = SpecialistsRepository(appContext),
        searchGateway = GeminiSearchClient()
    )
) : ViewModel() {

    private val dao = database.recallDao()
    private val _uiState = MutableStateFlow(RecallUiState(config = prefs.loadConfig()))
    val uiState: StateFlow<RecallUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var currentUserId: String? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            RecallDatabase.ensureDefaultPresets(dao)
            RecallDatabase.ensureStarterTopics(dao)
        }
        viewModelScope.launch {
            dao.observeRecallItems().collect { items ->
                _uiState.update { state ->
                    state.copy(
                        items = items,
                        subjectMasteries = RecallScheduler.computeSubjectMastery(items, RecallScheduler.todayEpochDay()),
                        streakDays = computeCurrentStreak(items, state.sessions)
                    )
                }
            }
        }
        viewModelScope.launch {
            dao.observeFocusSessions().collect { sessions ->
                _uiState.update { state ->
                    state.copy(
                        sessions = sessions,
                        streakDays = computeCurrentStreak(state.items, sessions)
                    )
                }
            }
        }
        viewModelScope.launch {
            dao.observeTimerPresets().collect { presets ->
                _uiState.update { it.copy(presets = presets) }
            }
        }
    }

    private fun computeCurrentStreak(items: List<RecallItemEntity>, sessions: List<FocusSessionEntity>): Int {
        val activeDays = mutableSetOf<Long>()
        items.forEach { if (it.lastReviewedEpochDay > 0L) activeDays.add(it.lastReviewedEpochDay) }
        sessions.forEach { if (!it.isBreak && it.durationSeconds >= 60) activeDays.add(it.dateEpochDay) }
        return RecallScheduler.computeStreakDays(activeDays, RecallScheduler.todayEpochDay())
    }

    fun syncWithCloud(userId: String?) {
        currentUserId = userId
        if (userId.isNullOrBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val pulledConfig = withContext(Dispatchers.IO) {
                firestoreSync.pullAll(userId, dao, prefs)
            }
            _uiState.update { state ->
                state.copy(
                    config = pulledConfig ?: state.config,
                    isSyncing = false
                )
            }
            if (pulledConfig != null && pulledConfig.reminderEnabled && RecallReminderScheduler.hasNotificationPermission(appContext)) {
                RecallReminderScheduler.scheduleDailyReminder(appContext, pulledConfig.reminderHour, pulledConfig.reminderMinute)
            }
        }
    }

    // ---- Navigation & Filters ----
    fun selectTab(tab: RecallTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectTodayFilter(filter: TodayFilter) {
        _uiState.update { it.copy(todayFilter = filter) }
    }

    fun shiftTodayDate(deltaDays: Long) {
        _uiState.update { it.copy(selectedTodayEpochDay = it.selectedTodayEpochDay + deltaDays) }
    }

    fun setTodayDate(epochDay: Long) {
        _uiState.update { it.copy(selectedTodayEpochDay = epochDay) }
    }

    fun shiftStatsDate(deltaDays: Long) {
        _uiState.update { state ->
            val next = state.selectedStatsEpochDay + deltaDays
            val (y, m) = RecallScheduler.epochDayYearMonth(next)
            state.copy(selectedStatsEpochDay = next, heatmapYear = y, heatmapMonthZeroBased = m)
        }
    }

    fun setStatsDate(epochDay: Long) {
        val (y, m) = RecallScheduler.epochDayYearMonth(epochDay)
        _uiState.update { it.copy(selectedStatsEpochDay = epochDay, heatmapYear = y, heatmapMonthZeroBased = m) }
    }

    fun shiftHeatmapMonth(deltaMonths: Int) {
        _uiState.update { state ->
            val cal = Calendar.getInstance().apply {
                clear()
                set(state.heatmapYear, state.heatmapMonthZeroBased, 1)
                add(Calendar.MONTH, deltaMonths)
            }
            state.copy(
                heatmapYear = cal.get(Calendar.YEAR),
                heatmapMonthZeroBased = cal.get(Calendar.MONTH)
            )
        }
    }

    fun updateTopicSearch(query: String) {
        _uiState.update { it.copy(topicSearchQuery = query) }
    }

    fun selectSubjectFilter(subject: String) {
        _uiState.update { state ->
            state.copy(selectedSubjectFilter = if (state.selectedSubjectFilter == subject) "" else subject)
        }
    }

    fun setBreakdownMode(mode: BreakdownMode) {
        _uiState.update { it.copy(breakdownMode = mode) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // ---- Recall Items CRUD & Review ----
    fun addTopic(
        subject: String,
        title: String,
        pagesCount: Int,
        estimatedMinutes: Int,
        notes: String = "",
        sourceType: String = "manual",
        dueEpochDay: Long = _uiState.value.selectedTodayEpochDay
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanSubject = subject.trim().ifBlank { "General Studies" }
        val now = System.currentTimeMillis()
        val item = RecallItemEntity(
            id = "ri_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            subject = cleanSubject,
            title = cleanTitle.take(160),
            pagesCount = pagesCount.coerceIn(0, 5000),
            estimatedMinutes = estimatedMinutes.coerceIn(1, 600),
            revisionLevel = 1,
            nextDueEpochDay = dueEpochDay,
            lastReviewedEpochDay = 0L,
            lastRating = "",
            reviewCount = 0,
            sourceType = sourceType,
            notes = notes.trim().take(1000),
            createdAtMs = now,
            updatedAtMs = now,
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertRecallItem(item)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushRecallItem(uid, item)) {
                dao.markRecallItemSynced(item.id)
            }
        }
        _uiState.update { it.copy(statusMessage = "Added \"$cleanTitle\" to Smart Recall") }
    }

    fun addNoteToRecall(subject: String, title: String, notes: String = "") {
        val existing = _uiState.value.items.any {
            it.title.equals(title.trim(), ignoreCase = true) &&
                it.subject.equals(subject.trim(), ignoreCase = true)
        }
        if (existing) {
            _uiState.update { it.copy(statusMessage = "\"${title.trim()}\" is already in Smart Recall") }
            return
        }
        addTopic(
            subject = subject,
            title = title,
            pagesCount = 0,
            estimatedMinutes = 20,
            notes = notes,
            sourceType = "notes",
            dueEpochDay = RecallScheduler.todayEpochDay()
        )
    }

    fun importSyllabusTopic(subject: String, topicTitle: String) {
        val existing = _uiState.value.items.any {
            it.title.equals(topicTitle.trim(), ignoreCase = true) &&
                it.subject.equals(subject.trim(), ignoreCase = true)
        }
        if (existing) {
            _uiState.update { it.copy(statusMessage = "\"${topicTitle.trim()}\" is already in Smart Recall") }
            return
        }
        addTopic(
            subject = subject,
            title = topicTitle,
            pagesCount = 0,
            estimatedMinutes = 25,
            sourceType = "syllabus",
            dueEpochDay = RecallScheduler.todayEpochDay()
        )
    }

    fun importAllFromSyllabus(language: AppLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            val existingKeys = dao.getAllRecallItems()
                .map { "${it.subject.lowercase()}|${it.title.lowercase()}" }
                .toHashSet()
            val today = RecallScheduler.todayEpochDay()
            val now = System.currentTimeMillis()
            val toInsert = mutableListOf<RecallItemEntity>()
            var offsetDay = 0L
            SyllabusData.subjects.forEach { subj ->
                val subjLabel = subj.label(language)
                subj.topics.forEach { topic ->
                    topic.microTopics.forEach { micro ->
                        val titleLabel = micro.label(language)
                        val key = "${subjLabel.lowercase()}|${titleLabel.lowercase()}"
                        if (key !in existingKeys) {
                            existingKeys.add(key)
                            toInsert.add(
                                RecallItemEntity(
                                    id = "ri_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                                    subject = subjLabel.take(100),
                                    title = titleLabel.take(160),
                                    pagesCount = micro.nanoTopics.size * 2,
                                    estimatedMinutes = (micro.nanoTopics.size * 15).coerceIn(15, 60),
                                    revisionLevel = 1,
                                    nextDueEpochDay = today + (offsetDay % 4L),
                                    sourceType = "syllabus",
                                    createdAtMs = now,
                                    updatedAtMs = now,
                                    dirty = true
                                )
                            )
                            offsetDay++
                        }
                    }
                }
            }
            if (toInsert.isNotEmpty()) {
                dao.upsertRecallItems(toInsert)
                val uid = currentUserId
                if (!uid.isNullOrBlank()) {
                    toInsert.forEach { item ->
                        if (firestoreSync.pushRecallItem(uid, item)) dao.markRecallItemSynced(item.id)
                    }
                }
                _uiState.update { it.copy(statusMessage = "Imported ${toInsert.size} syllabus topics") }
            } else {
                _uiState.update { it.copy(statusMessage = "All syllabus topics are already added") }
            }
        }
    }

    fun reviewTopic(item: RecallItemEntity, rating: RecallRating) {
        val today = RecallScheduler.todayEpochDay()
        val (nextLevel, intervalDays) = RecallScheduler.nextSchedule(item.revisionLevel, rating)
        val updated = item.copy(
            revisionLevel = nextLevel,
            nextDueEpochDay = today + intervalDays,
            lastReviewedEpochDay = today,
            lastRating = rating.wireValue,
            reviewCount = item.reviewCount + 1,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertRecallItem(updated)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushRecallItem(uid, updated)) {
                dao.markRecallItemSynced(updated.id)
            }
        }
        _uiState.update {
            it.copy(statusMessage = "${item.title} → R$nextLevel (+${intervalDays}d)")
        }
    }

    fun deleteTopic(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteRecallItem(id)
            currentUserId?.takeIf { it.isNotBlank() }?.let { uid ->
                firestoreSync.deleteRecallItem(uid, id)
            }
        }
    }

    // ---- Timer Presets ----
    fun addTimerPreset(
        title: String,
        category: String,
        isCountdown: Boolean,
        durationMinutes: Int,
        isPinned: Boolean = false
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val nextOrder = (_uiState.value.presets.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val preset = TimerPresetEntity(
            id = "tp_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            title = cleanTitle.take(120),
            category = category.trim().ifBlank { "Focus" }.take(60),
            isCountdown = isCountdown,
            durationMinutes = durationMinutes.coerceIn(1, 300),
            isPinned = isPinned,
            isDefault = false,
            sortOrder = nextOrder,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTimerPreset(preset)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushTimerPreset(uid, preset)) {
                dao.markTimerPresetSynced(preset.id)
            }
        }
        _uiState.update { it.copy(statusMessage = "Timer \"$cleanTitle\" saved") }
    }

    fun togglePinPreset(preset: TimerPresetEntity) {
        val updated = preset.copy(
            isPinned = !preset.isPinned,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTimerPreset(updated)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushTimerPreset(uid, updated)) {
                dao.markTimerPresetSynced(updated.id)
            }
        }
    }

    fun deletePreset(preset: TimerPresetEntity) {
        if (preset.isDefault) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTimerPreset(preset.id)
            currentUserId?.takeIf { it.isNotBlank() }?.let { uid ->
                firestoreSync.deleteTimerPreset(uid, preset.id)
            }
        }
    }

    // ---- Focus Timer Engine ----
    fun startTimer(
        preset: TimerPresetEntity,
        subject: String = "General Studies",
        topicId: String = "",
        topicTitle: String = ""
    ) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        val target = if (preset.isCountdown) preset.durationMinutes.coerceAtLeast(1) * 60 else 0
        _uiState.update {
            it.copy(
                activeTimer = ActiveTimerState(
                    preset = preset,
                    subject = subject.ifBlank { "General Studies" },
                    topicId = topicId,
                    topicTitle = topicTitle,
                    isRunning = true,
                    elapsedSeconds = 0,
                    targetSeconds = target,
                    startedAtMs = now
                )
            )
        }
        startTicker()
    }

    fun startFocusForTask(
        todoId: String,
        title: String,
        subject: String,
        category: String,
        estimatedMinutes: Int
    ) {
        val presets = _uiState.value.presets
        val desiredId = when (category.trim().lowercase()) {
            "revision" -> "preset_revision"
            "mcq", "mock test", "practice" -> "preset_pyq_practice"
            else -> "preset_quick_focus"
        }
        val matched = presets.firstOrNull { it.id == desiredId }
            ?: presets.firstOrNull { !it.category.equals("Break", ignoreCase = true) }
            ?: TimerPresetEntity(
                id = "preset_todo_focus",
                title = category.ifBlank { "Focus" },
                category = category.ifBlank { "Focus" },
                isCountdown = true,
                durationMinutes = estimatedMinutes.coerceIn(5, 180),
                isPinned = false,
                isDefault = false,
                sortOrder = 99
            )
        val effectivePreset = if (estimatedMinutes > 0 && !matched.isCountdown) {
            matched.copy(
                title = "${matched.title} (${title.take(28)})",
                isCountdown = true,
                durationMinutes = estimatedMinutes.coerceIn(5, 180)
            )
        } else {
            matched
        }
        startTimer(
            preset = effectivePreset,
            subject = subject.ifBlank { "General Studies" },
            topicId = todoId,
            topicTitle = title.take(120)
        )
        selectTab(RecallTab.FOCUS)
    }

    fun pauseResumeTimer() {
        val current = _uiState.value.activeTimer ?: return
        val nextRunning = !current.isRunning
        _uiState.update { it.copy(activeTimer = current.copy(isRunning = nextRunning)) }
        if (nextRunning) {
            startTicker()
        } else {
            timerJob?.cancel()
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _uiState.update { it.copy(activeTimer = null) }
    }

    fun stopAndSaveTimer() {
        val active = _uiState.value.activeTimer ?: return
        timerJob?.cancel()
        val duration = active.elapsedSeconds
        _uiState.update { it.copy(activeTimer = null) }
        if (duration < 5) {
            _uiState.update { it.copy(statusMessage = "Session too short to log (<5s)") }
            return
        }
        saveFocusSession(active, duration)
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                var completed: ActiveTimerState? = null
                _uiState.update { state ->
                    val active = state.activeTimer ?: return@update state
                    if (!active.isRunning) return@update state
                    val nextElapsed = active.elapsedSeconds + 1
                    if (active.preset.isCountdown && nextElapsed >= active.targetSeconds) {
                        completed = active.copy(elapsedSeconds = active.targetSeconds, isRunning = false)
                        state.copy(activeTimer = null)
                    } else {
                        state.copy(activeTimer = active.copy(elapsedSeconds = nextElapsed))
                    }
                }
                completed?.let { finished ->
                    saveFocusSession(finished, finished.targetSeconds)
                    return@launch
                }
            }
        }
    }

    private fun saveFocusSession(active: ActiveTimerState, durationSeconds: Int) {
        val endMs = System.currentTimeMillis()
        val startMs = if (active.startedAtMs > 0L) active.startedAtMs else endMs - durationSeconds * 1000L
        val cal = Calendar.getInstance().apply { timeInMillis = startMs }
        val isBreak = active.preset.category.equals("Break", ignoreCase = true)
        val session = FocusSessionEntity(
            id = "fs_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            presetId = active.preset.id,
            presetTitle = active.preset.title,
            category = active.preset.category,
            subject = active.subject.ifBlank { "General Studies" },
            topicId = active.topicId,
            topicTitle = active.topicTitle,
            startedAtMs = startMs,
            endedAtMs = endMs,
            durationSeconds = durationSeconds.coerceIn(1, 86400),
            isBreak = isBreak,
            dateEpochDay = RecallScheduler.todayEpochDay(startMs),
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23),
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertFocusSession(session)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushFocusSession(uid, session)) {
                dao.markFocusSessionSynced(session.id)
            }
        }
        val formatted = RecallScheduler.formatDurationShort(durationSeconds)
        _uiState.update {
            it.copy(statusMessage = "Logged ${active.preset.title} ($formatted) to Stats")
        }
    }

    // ---- Exam Countdown & Reminder Settings ----
    fun updateConfig(newConfig: ExamCountdownConfig) {
        val sanitized = newConfig.copy(
            examTitle = newConfig.examTitle.trim().ifBlank { "GPSC Exam" }.take(80),
            dailyGoalMinutes = newConfig.dailyGoalMinutes.coerceIn(15, 720),
            reminderHour = newConfig.reminderHour.coerceIn(0, 23),
            reminderMinute = newConfig.reminderMinute.coerceIn(0, 59)
        )
        prefs.saveConfig(sanitized)
        _uiState.update { it.copy(config = sanitized) }

        if (sanitized.reminderEnabled) {
            if (RecallReminderScheduler.hasNotificationPermission(appContext)) {
                RecallReminderScheduler.scheduleDailyReminder(appContext, sanitized.reminderHour, sanitized.reminderMinute)
            }
        } else {
            RecallReminderScheduler.cancelDailyReminder(appContext)
        }

        viewModelScope.launch(Dispatchers.IO) {
            currentUserId?.takeIf { it.isNotBlank() }?.let { uid ->
                firestoreSync.pushSettings(uid, sanitized)
            }
        }
    }

    // ---- Live AI Active Recall Quiz (real MCQ Generation Agent) ----
    fun triggerActiveRecallQuiz(
        userId: String,
        item: RecallItemEntity,
        examTrack: ExamTrack,
        language: AppLanguage,
        preferredModelId: String
    ) {
        _uiState.update {
            it.copy(
                quizState = ActiveRecallQuizState(
                    visible = true,
                    loading = true,
                    item = item
                )
            )
        }
        viewModelScope.launch {
            try {
                val prompt = buildString {
                    append("Generate 3 high-yield active recall MCQs for ")
                    append(examTrack.name.replace('_', ' '))
                    append(" on subject '").append(item.subject).append("', topic '").append(item.title).append("'.")
                    if (item.notes.isNotBlank()) {
                        append(" Focus on: ").append(item.notes.take(300))
                    }
                }
                val result = engine.executeDirectAgent(
                    userId = userId,
                    agentId = AgentId.MCQ_GENERATION,
                    query = prompt,
                    examTrack = examTrack,
                    modeLabel = "Active Recall Quiz",
                    difficultyLabel = "Medium",
                    requestedCount = 3,
                    appDefaultLanguage = language,
                    preferredModelId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
                )
                if (result.success) {
                    _uiState.update {
                        it.copy(
                            quizState = ActiveRecallQuizState(
                                visible = true,
                                loading = false,
                                item = item,
                                mcqs = result.mcqs,
                                summary = result.body.ifBlank { result.summary },
                                modelUsed = result.modelUsed,
                                errorMessage = null
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            quizState = ActiveRecallQuizState(
                                visible = true,
                                loading = false,
                                item = item,
                                errorMessage = result.errorMessage ?: "Could not generate recall quiz."
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        quizState = ActiveRecallQuizState(
                            visible = true,
                            loading = false,
                            item = item,
                            errorMessage = t.message ?: "Unexpected error generating quiz."
                        )
                    )
                }
            }
        }
    }

    fun dismissQuiz() {
        _uiState.update { it.copy(quizState = ActiveRecallQuizState()) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecallViewModel(context.applicationContext) as T
        }
    }
}
