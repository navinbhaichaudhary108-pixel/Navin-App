package com.example.core.todo

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.OrchestratorEngine
import com.example.core.orchestrator.OrchestratorRepository
import com.example.core.recall.RecallScheduler
import com.example.core.specialists.GeminiSearchClient
import com.example.core.specialists.SpecialistsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class TodoDailyViewMode { LIST, TIMELINE }

data class AiPlanDialogState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val hoursAvailable: Int = 4,
    val planText: String = "",
    val modelUsed: String = "",
    val errorMessage: String? = null
)

data class AiBreakdownDialogState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val goalItem: TodoItemEntity? = null,
    val suggestedSteps: List<String> = emptyList(),
    val summaryText: String = "",
    val modelUsed: String = "",
    val errorMessage: String? = null
)

data class TodoQuickMcqState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val item: TodoItemEntity? = null,
    val mcqs: List<GeneratedMcqItem> = emptyList(),
    val modelUsed: String = "",
    val errorMessage: String? = null
)

data class TodoUiState(
    val activeHorizon: TodoHorizon = TodoHorizon.DAILY,
    val dailyViewMode: TodoDailyViewMode = TodoDailyViewMode.LIST,
    val selectedDateEpochDay: Long = RecallScheduler.todayEpochDay(),
    val subjectFilter: String = "",
    val priorityFilter: TodoPriority? = null,
    val energyFilter: TodoEnergyLevel? = null,
    val items: List<TodoItemEntity> = emptyList(),
    val reflections: Map<Long, DailyReflectionEntity> = emptyMap(),
    val streakDays: Int = 0,
    val postCompletionPromptItem: TodoItemEntity? = null,
    val aiPlanState: AiPlanDialogState = AiPlanDialogState(),
    val aiBreakdownState: AiBreakdownDialogState = AiBreakdownDialogState(),
    val quickMcqState: TodoQuickMcqState = TodoQuickMcqState(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
)

class TodoViewModel(
    private val appContext: Context,
    private val database: TodoDatabase = TodoDatabase.getInstance(appContext),
    private val firestoreSync: TodoFirestoreSync = TodoFirestoreSync(appContext),
    private val engine: OrchestratorEngine = OrchestratorEngine(
        aiGateway = GeminiOrchestratorClient(),
        persistence = OrchestratorRepository(appContext),
        specialistsRepo = SpecialistsRepository(appContext),
        searchGateway = GeminiSearchClient()
    )
) : ViewModel() {

    private val dao = database.todoDao()
    private val _uiState = MutableStateFlow(TodoUiState())
    val uiState: StateFlow<TodoUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null

    init {
        viewModelScope.launch {
            dao.observeAllTodos().collect { list ->
                _uiState.update { state ->
                    state.copy(
                        items = list,
                        streakDays = computeStreak(list)
                    )
                }
            }
        }
        viewModelScope.launch {
            dao.observeReflections().collect { refs ->
                _uiState.update { it.copy(reflections = refs.associateBy { r -> r.epochDay }) }
            }
        }
    }

    private fun computeStreak(items: List<TodoItemEntity>): Int {
        val activeDays = items
            .filter { it.isCompleted && it.completedAtMs > 0L }
            .map { RecallScheduler.todayEpochDay(it.completedAtMs) }
            .toSet()
        return RecallScheduler.computeStreakDays(activeDays, RecallScheduler.todayEpochDay())
    }

    fun syncWithCloud(userId: String?) {
        currentUserId = userId
        if (userId.isNullOrBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            withContext(Dispatchers.IO) {
                firestoreSync.pullAll(userId, dao)
            }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun selectHorizon(horizon: TodoHorizon) {
        _uiState.update { it.copy(activeHorizon = horizon) }
    }

    fun setDailyViewMode(mode: TodoDailyViewMode) {
        _uiState.update { it.copy(dailyViewMode = mode) }
    }

    fun shiftDate(deltaDays: Long) {
        _uiState.update { it.copy(selectedDateEpochDay = it.selectedDateEpochDay + deltaDays) }
    }

    fun setSubjectFilter(subject: String) {
        _uiState.update { state ->
            state.copy(subjectFilter = if (state.subjectFilter == subject) "" else subject)
        }
    }

    fun setPriorityFilter(priority: TodoPriority?) {
        _uiState.update { state ->
            state.copy(priorityFilter = if (state.priorityFilter == priority) null else priority)
        }
    }

    fun setEnergyFilter(energy: TodoEnergyLevel?) {
        _uiState.update { state ->
            state.copy(energyFilter = if (state.energyFilter == energy) null else energy)
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun dismissPostCompletionPrompt() {
        _uiState.update { it.copy(postCompletionPromptItem = null) }
    }

    fun saveTodo(
        existingId: String?,
        title: String,
        notes: String,
        horizon: TodoHorizon,
        timeSlot: TodoTimeSlot,
        scheduledTime: String,
        priority: TodoPriority,
        energyLevel: TodoEnergyLevel,
        subjectTag: String,
        category: String,
        estimatedMinutes: Int,
        dueDateEpochDay: Long,
        reminderTime: String,
        repeatRule: TodoRepeatRule,
        subTasks: List<TodoSubTask>,
        isTopThree: Boolean
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val wantTopThree = if (isTopThree && horizon == TodoHorizon.DAILY) {
            val allowed = TodoLogic.canPinTopThree(_uiState.value.items, dueDateEpochDay, existingId)
            if (!allowed) {
                _uiState.update { it.copy(statusMessage = "Top 3 limit reached — unpin one target first") }
            }
            allowed
        } else {
            false
        }

        val now = System.currentTimeMillis()
        val id = existingId ?: "td_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val previous = existingId?.let { eid -> _uiState.value.items.firstOrNull { it.id == eid } }

        val entity = TodoItemEntity(
            id = id,
            title = cleanTitle.take(180),
            notes = notes.trim().take(1200),
            horizon = horizon.wireValue,
            timeSlot = timeSlot.wireValue,
            scheduledTime = scheduledTime.trim().take(16),
            priority = priority.wireValue,
            energyLevel = energyLevel.wireValue,
            subjectTag = subjectTag.trim().ifBlank { "General Studies" }.take(100),
            category = category.trim().ifBlank { "Reading" }.take(40),
            estimatedMinutes = estimatedMinutes.coerceIn(1, 600),
            dueDateEpochDay = dueDateEpochDay,
            reminderTime = reminderTime.trim().take(16),
            repeatRule = repeatRule.wireValue,
            subTasksJson = TodoSubTaskCodec.encode(subTasks),
            isTopThree = wantTopThree,
            isCompleted = previous?.isCompleted ?: false,
            completedAtMs = previous?.completedAtMs ?: 0L,
            reflectionNote = previous?.reflectionNote.orEmpty(),
            linkedRecallId = previous?.linkedRecallId.orEmpty(),
            createdAtMs = previous?.createdAtMs ?: now,
            updatedAtMs = now,
            dirty = true
        )
        persistAndSync(entity)
        TodoReminderScheduler.schedule(appContext, entity)
        _uiState.update {
            it.copy(
                statusMessage = if (existingId == null) "Added \"$cleanTitle\"" else "Updated \"$cleanTitle\""
            )
        }
    }

    fun toggleTopThree(item: TodoItemEntity) {
        if (!item.isTopThree && !TodoLogic.canPinTopThree(_uiState.value.items, item.dueDateEpochDay, item.id)) {
            _uiState.update { it.copy(statusMessage = "Top 3 limit reached — unpin one target first") }
            return
        }
        val updated = item.copy(
            isTopThree = !item.isTopThree,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        persistAndSync(updated)
    }

    fun toggleComplete(item: TodoItemEntity) {
        val now = System.currentTimeMillis()
        val nowDone = !item.isCompleted
        val updated = item.copy(
            isCompleted = nowDone,
            completedAtMs = if (nowDone) now else 0L,
            updatedAtMs = now,
            dirty = true
        )
        persistAndSync(updated)
        if (nowDone) {
            TodoReminderScheduler.cancel(appContext, item.id)
            // Schedule next recurring occurrence automatically
            val nextDay = TodoLogic.nextRepeatEpochDay(item.dueDateEpochDay, item.repeatEnum)
            if (nextDay != null && item.horizonEnum != TodoHorizon.YEARLY) {
                val recurring = item.copy(
                    id = "td_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                    dueDateEpochDay = nextDay,
                    isCompleted = false,
                    completedAtMs = 0L,
                    isTopThree = false,
                    subTasksJson = TodoSubTaskCodec.encode(item.subTasks.map { it.copy(isDone = false) }),
                    createdAtMs = now,
                    updatedAtMs = now,
                    dirty = true
                )
                persistAndSync(recurring)
            }
            if (TodoLogic.shouldPromptRecallBridge(item.category)) {
                _uiState.update { it.copy(postCompletionPromptItem = updated) }
            }
        } else {
            TodoReminderScheduler.schedule(appContext, updated)
        }
    }

    fun toggleSubTask(item: TodoItemEntity, subTaskId: String) {
        val updatedSubs = item.subTasks.map { st ->
            if (st.id == subTaskId) st.copy(isDone = !st.isDone) else st
        }
        val updated = item.copy(
            subTasksJson = TodoSubTaskCodec.encode(updatedSubs),
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        persistAndSync(updated)
    }

    fun markLinkedRecall(todoId: String, recallId: String) {
        val item = _uiState.value.items.firstOrNull { it.id == todoId } ?: return
        val updated = item.copy(
            linkedRecallId = recallId,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        persistAndSync(updated)
    }

    fun deleteTodo(item: TodoItemEntity) {
        TodoReminderScheduler.cancel(appContext, item.id)
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTodo(item.id)
            currentUserId?.takeIf { it.isNotBlank() }?.let { uid ->
                firestoreSync.deleteTodo(uid, item.id)
            }
        }
        _uiState.update { it.copy(statusMessage = "Deleted \"${item.title}\"") }
    }

    fun carryOverIncompleteToTomorrow() {
        val selectedDay = _uiState.value.selectedDateEpochDay
        val tomorrow = selectedDay + 1L
        val pending = _uiState.value.items.filter {
            !it.isCompleted &&
                it.horizonEnum == TodoHorizon.DAILY &&
                it.dueDateEpochDay == selectedDay
        }
        if (pending.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No pending tasks to move") }
            return
        }
        val now = System.currentTimeMillis()
        pending.forEach { item ->
            val moved = item.copy(
                dueDateEpochDay = tomorrow,
                isTopThree = false,
                updatedAtMs = now,
                dirty = true
            )
            persistAndSync(moved)
            TodoReminderScheduler.schedule(appContext, moved)
        }
        _uiState.update {
            it.copy(statusMessage = "${pending.size} task(s) moved to tomorrow")
        }
    }

    fun saveDailyReflection(epochDay: Long, note: String) {
        val clean = note.trim().take(1200)
        val reflection = DailyReflectionEntity(
            epochDay = epochDay,
            note = clean,
            updatedAtMs = System.currentTimeMillis(),
            dirty = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertReflection(reflection)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushReflection(uid, reflection)) {
                dao.markReflectionSynced(epochDay)
            }
        }
        _uiState.update { it.copy(statusMessage = "Reflection saved") }
    }

    // ---- Real AI: Auto-Plan My Day (Study Planner Agent) ----
    fun runAiAutoPlan(
        userId: String,
        hoursAvailable: Int,
        examTrack: ExamTrack,
        language: AppLanguage,
        preferredModelId: String
    ) {
        val today = _uiState.value.selectedDateEpochDay
        val pending = _uiState.value.items.filter {
            !it.isCompleted && it.horizonEnum == TodoHorizon.DAILY && it.dueDateEpochDay <= today
        }
        _uiState.update {
            it.copy(
                aiPlanState = AiPlanDialogState(
                    visible = true,
                    loading = true,
                    hoursAvailable = hoursAvailable
                )
            )
        }
        viewModelScope.launch {
            try {
                val taskSummary = if (pending.isEmpty()) {
                    "No existing tasks yet — propose a realistic $hoursAvailable-hour study schedule for ${examTrack.name.replace('_', ' ')}."
                } else {
                    pending.joinToString("\n") { t ->
                        "- ${t.title} [${t.subjectTag}, ${t.category}, ${t.priorityEnum.wireValue} priority, ${t.energyEnum.wireValue}, ${t.estimatedMinutes}m]"
                    }
                }
                val prompt = buildString {
                    append("Create a realistic ${hoursAvailable}-hour daily study schedule using Morning/Afternoon/Evening/Night slots.\n")
                    append("Prioritize high-priority & high-focus tasks first and include short breaks.\n")
                    append("Tasks:\n$taskSummary")
                }
                val result = engine.executeDirectAgent(
                    userId = userId,
                    agentId = AgentId.STUDY_PLANNER,
                    query = prompt,
                    examTrack = examTrack,
                    modeLabel = "Daily Auto-Plan (${hoursAvailable}h)",
                    difficultyLabel = "Balanced",
                    requestedCount = pending.size.coerceAtLeast(3),
                    appDefaultLanguage = language,
                    preferredModelId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
                )
                if (result.success) {
                    _uiState.update {
                        it.copy(
                            aiPlanState = AiPlanDialogState(
                                visible = true,
                                loading = false,
                                hoursAvailable = hoursAvailable,
                                planText = result.body.ifBlank { result.summary },
                                modelUsed = result.modelUsed
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            aiPlanState = AiPlanDialogState(
                                visible = true,
                                loading = false,
                                hoursAvailable = hoursAvailable,
                                errorMessage = result.errorMessage ?: "Could not generate daily plan."
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        aiPlanState = AiPlanDialogState(
                            visible = true,
                            loading = false,
                            hoursAvailable = hoursAvailable,
                            errorMessage = t.message ?: "Unexpected error generating plan."
                        )
                    )
                }
            }
        }
    }

    fun dismissAiPlan() {
        _uiState.update { it.copy(aiPlanState = AiPlanDialogState()) }
    }

    // ---- Real AI: Goal Breakdown (Weekly/Monthly/Yearly -> Daily Sub-Tasks) ----
    fun runAiGoalBreakdown(
        userId: String,
        goal: TodoItemEntity,
        examTrack: ExamTrack,
        language: AppLanguage,
        preferredModelId: String
    ) {
        _uiState.update {
            it.copy(
                aiBreakdownState = AiBreakdownDialogState(
                    visible = true,
                    loading = true,
                    goalItem = goal
                )
            )
        }
        viewModelScope.launch {
            try {
                val prompt = buildString {
                    append("Break this ${goal.horizonEnum.wireValue} study goal into 4 to 6 concrete, actionable daily sub-tasks as bullet lines.\n")
                    append("Goal: ${goal.title}\nSubject: ${goal.subjectTag}\nCategory: ${goal.category}")
                    if (goal.notes.isNotBlank()) append("\nNotes: ${goal.notes.take(300)}")
                }
                val result = engine.executeDirectAgent(
                    userId = userId,
                    agentId = AgentId.STUDY_PLANNER,
                    query = prompt,
                    examTrack = examTrack,
                    modeLabel = "Goal Breakdown",
                    difficultyLabel = "Actionable",
                    requestedCount = 5,
                    appDefaultLanguage = language,
                    preferredModelId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
                )
                if (result.success) {
                    val steps = TodoLogic.parseAiLinesToTasks(result.body)
                    _uiState.update {
                        it.copy(
                            aiBreakdownState = AiBreakdownDialogState(
                                visible = true,
                                loading = false,
                                goalItem = goal,
                                suggestedSteps = steps,
                                summaryText = result.body,
                                modelUsed = result.modelUsed
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            aiBreakdownState = AiBreakdownDialogState(
                                visible = true,
                                loading = false,
                                goalItem = goal,
                                errorMessage = result.errorMessage ?: "Could not break down goal."
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        aiBreakdownState = AiBreakdownDialogState(
                            visible = true,
                            loading = false,
                            goalItem = goal,
                            errorMessage = t.message ?: "Unexpected error."
                        )
                    )
                }
            }
        }
    }

    fun applyBreakdownAsDailyTasks(goal: TodoItemEntity, steps: List<String>) {
        if (steps.isEmpty()) return
        val today = RecallScheduler.todayEpochDay()
        val now = System.currentTimeMillis()
        // Save as sub-tasks on the goal AND create actionable Daily tasks
        val newSubTasks = goal.subTasks + steps.map { s ->
            TodoSubTask(id = "st_${UUID.randomUUID().toString().replace("-", "").take(10)}", title = s, isDone = false)
        }
        persistAndSync(goal.copy(subTasksJson = TodoSubTaskCodec.encode(newSubTasks), updatedAtMs = now, dirty = true))

        steps.forEachIndexed { idx, step ->
            val daily = TodoItemEntity(
                id = "td_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                title = step.take(180),
                notes = "From goal: ${goal.title}",
                horizon = TodoHorizon.DAILY.wireValue,
                timeSlot = TodoTimeSlot.ANYTIME.wireValue,
                priority = goal.priority,
                energyLevel = goal.energyLevel,
                subjectTag = goal.subjectTag,
                category = goal.category,
                estimatedMinutes = 25,
                dueDateEpochDay = today + (idx / 2L),
                createdAtMs = now,
                updatedAtMs = now,
                dirty = true
            )
            persistAndSync(daily)
        }
        _uiState.update {
            it.copy(
                aiBreakdownState = AiBreakdownDialogState(),
                statusMessage = "Created ${steps.size} daily tasks from goal"
            )
        }
    }

    fun dismissAiBreakdown() {
        _uiState.update { it.copy(aiBreakdownState = AiBreakdownDialogState()) }
    }

    // ---- Real AI: Post-Completion Quick 3-MCQ Test (MCQ Generation Agent) ----
    fun runQuickMcqTest(
        userId: String,
        item: TodoItemEntity,
        examTrack: ExamTrack,
        language: AppLanguage,
        preferredModelId: String
    ) {
        _uiState.update {
            it.copy(
                postCompletionPromptItem = null,
                quickMcqState = TodoQuickMcqState(visible = true, loading = true, item = item)
            )
        }
        viewModelScope.launch {
            try {
                val prompt = "Generate 3 active recall MCQs for ${examTrack.name.replace('_', ' ')} on subject '${item.subjectTag}', topic '${item.title}'."
                val result = engine.executeDirectAgent(
                    userId = userId,
                    agentId = AgentId.MCQ_GENERATION,
                    query = prompt,
                    examTrack = examTrack,
                    modeLabel = "Quick 3-MCQ Check",
                    difficultyLabel = "Medium",
                    requestedCount = 3,
                    appDefaultLanguage = language,
                    preferredModelId = preferredModelId.ifBlank { OrchestratorAiGateway.PRIMARY_MODEL_ID }
                )
                if (result.success) {
                    _uiState.update {
                        it.copy(
                            quickMcqState = TodoQuickMcqState(
                                visible = true,
                                loading = false,
                                item = item,
                                mcqs = result.mcqs,
                                modelUsed = result.modelUsed
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            quickMcqState = TodoQuickMcqState(
                                visible = true,
                                loading = false,
                                item = item,
                                errorMessage = result.errorMessage ?: "Could not generate MCQs."
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        quickMcqState = TodoQuickMcqState(
                            visible = true,
                            loading = false,
                            item = item,
                            errorMessage = t.message ?: "Unexpected error."
                        )
                    )
                }
            }
        }
    }

    fun dismissQuickMcq() {
        _uiState.update { it.copy(quickMcqState = TodoQuickMcqState()) }
    }

    private fun persistAndSync(entity: TodoItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertTodo(entity)
            val uid = currentUserId
            if (!uid.isNullOrBlank() && firestoreSync.pushTodo(uid, entity)) {
                dao.markTodoSynced(entity.id)
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TodoViewModel(context.applicationContext) as T
        }
    }
}
