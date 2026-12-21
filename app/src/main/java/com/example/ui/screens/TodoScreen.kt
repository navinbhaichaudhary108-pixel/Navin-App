package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.recall.RecallScheduler
import com.example.core.todo.TodoDailyViewMode
import com.example.core.todo.TodoEnergyLevel
import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoItemEntity
import com.example.core.todo.TodoPriority
import com.example.core.todo.TodoTimeSlot
import com.example.core.todo.TodoUiState
import com.example.core.todo.TodoViewModel
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.theme.NavinTheme
import com.example.ui.todo.AddEditTodoDialog
import com.example.ui.todo.AiAutoPlanDialog
import com.example.ui.todo.AiGoalBreakdownDialog
import com.example.ui.todo.TodoQuickMcqDialog
import com.example.ui.todo.TodoSummaryBanner
import com.example.ui.todo.TodoTaskCard
import com.example.ui.todo.TodoTimelineBlockList
import com.example.ui.todo.horizonLabel
import com.example.ui.todo.priorityLabel
import com.example.ui.todo.timeSlotLabel
import com.example.ui.todo.todoCopyFor
import com.example.ui.todo.TopThreeHighlightCard

/**
 * Exam-ready "Smart To-Do List & Study Command Center" for Navin App.
 * Includes Daily/Weekly/Monthly/Yearly horizons, Top 3 highlight card,
 * List/Timeline toggle, AI Auto-Plan & Goal Breakdown, Reflection & Carry-Over,
 * and bridges directly to Smart Recall & Focus Timer.
 */
@Composable
fun TodoScreen(
    todoState: TodoUiState,
    todoViewModel: TodoViewModel,
    userId: String?,
    examTrack: ExamTrack,
    language: AppLanguage,
    preferredModelId: String,
    examCountdownBadge: String,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onNavigateToSignIn: (String) -> Unit,
    onStartFocusForTask: (TodoItemEntity) -> Unit,
    onAddToSmartRecall: (TodoItemEntity) -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = todoCopyFor(language)
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TodoItemEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TodoItemEntity?>(null) }
    var reflectionDraft by remember(todoState.selectedDateEpochDay, todoState.reflections) {
        mutableStateOf(todoState.reflections[todoState.selectedDateEpochDay]?.note.orEmpty())
    }

    LaunchedEffect(todoState.statusMessage) {
        todoState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            todoViewModel.clearStatus()
        }
    }

    val horizonItems = remember(
        todoState.items,
        todoState.activeHorizon,
        todoState.selectedDateEpochDay,
        todoState.subjectFilter,
        todoState.priorityFilter,
        todoState.energyFilter
    ) {
        todoState.items.filter { item ->
            val horizonMatch = item.horizonEnum == todoState.activeHorizon &&
                (todoState.activeHorizon != TodoHorizon.DAILY || item.dueDateEpochDay == todoState.selectedDateEpochDay)
            val subjectMatch = todoState.subjectFilter.isBlank() || item.subjectTag == todoState.subjectFilter
            val priorityMatch = todoState.priorityFilter == null || item.priorityEnum == todoState.priorityFilter
            val energyMatch = todoState.energyFilter == null || item.energyEnum == todoState.energyFilter
            horizonMatch && subjectMatch && priorityMatch && energyMatch
        }.sortedWith(
            compareBy<TodoItemEntity>(
                { it.isCompleted },
                { it.priorityEnum.sortOrder },
                { it.timeSlotEnum.sortOrder },
                { it.scheduledTime }
            )
        )
    }

    val allHorizonForSummary = remember(todoState.items, todoState.activeHorizon, todoState.selectedDateEpochDay) {
        todoState.items.filter { item ->
            item.horizonEnum == todoState.activeHorizon &&
                (todoState.activeHorizon != TodoHorizon.DAILY || item.dueDateEpochDay == todoState.selectedDateEpochDay)
        }
    }
    val completedCount = allHorizonForSummary.count { it.isCompleted }
    val totalCount = allHorizonForSummary.size
    val totalEstMinutes = allHorizonForSummary.filter { !it.isCompleted }.sumOf { it.estimatedMinutes }

    val topThreeItems = remember(allHorizonForSummary, todoState.activeHorizon) {
        if (todoState.activeHorizon == TodoHorizon.DAILY) {
            allHorizonForSummary.filter { it.isTopThree }
        } else {
            emptyList()
        }
    }

    val availableSubjects = remember(todoState.items) {
        (RecallScheduler.defaultSubjects + todoState.items.map { it.subjectTag }).distinct()
    }

    fun requireSignInOrRun(action: (String) -> Unit) {
        if (userId.isNullOrBlank()) {
            onNavigateToSignIn(copy.signInPrompt)
        } else {
            action(userId)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showAddDialog = true
                },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("todo_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = copy.addTaskTitle)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavinDetailTopBar(
                title = copy.screenTitle,
                subtitle = "$completedCount/$totalCount ${copy.completedSuffix}",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            // 4 Time-Horizon Tabs
            val tabSpecs = listOf(
                Triple(TodoHorizon.DAILY, copy.tabDaily, Icons.Rounded.Today),
                Triple(TodoHorizon.WEEKLY, copy.tabWeekly, Icons.Rounded.DateRange),
                Triple(TodoHorizon.MONTHLY, copy.tabMonthly, Icons.Rounded.CalendarMonth),
                Triple(TodoHorizon.YEARLY, copy.tabYearly, Icons.Rounded.TrendingUp)
            )
            TabRow(
                selectedTabIndex = todoState.activeHorizon.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = navinColors.goldAccentStrong,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[todoState.activeHorizon.ordinal]),
                        color = navinColors.goldAccentStrong
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                tabSpecs.forEach { (horizon, label, icon) ->
                    val selected = todoState.activeHorizon == horizon
                    Tab(
                        selected = selected,
                        onClick = { todoViewModel.selectHorizon(horizon) },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) },
                        selectedContentColor = navinColors.goldAccentStrong,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("todo_tab_${horizon.wireValue}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Summary Card
                item {
                    TodoSummaryBanner(
                        completedCount = completedCount,
                        totalCount = totalCount,
                        streakDays = todoState.streakDays,
                        estMinutes = totalEstMinutes,
                        countdownBadge = examCountdownBadge,
                        copy = copy
                    )
                }

                // Daily Date Switcher + List/Timeline Toggle + AI Auto-Plan button
                if (todoState.activeHorizon == TodoHorizon.DAILY) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, navinColors.cardBorder)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { todoViewModel.shiftDate(-1) },
                                            modifier = Modifier.testTag("todo_date_prev")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                                        }
                                        Text(
                                            text = RecallScheduler.formatShortDate(todoState.selectedDateEpochDay),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        IconButton(
                                            onClick = { todoViewModel.shiftDate(1) },
                                            modifier = Modifier.testTag("todo_date_next")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = todoState.dailyViewMode == TodoDailyViewMode.LIST,
                                        onClick = { todoViewModel.setDailyViewMode(TodoDailyViewMode.LIST) },
                                        label = { Text(copy.listViewLabel, maxLines = 1) },
                                        leadingIcon = { Icon(Icons.Rounded.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        ),
                                        modifier = Modifier.testTag("todo_view_list")
                                    )
                                    FilterChip(
                                        selected = todoState.dailyViewMode == TodoDailyViewMode.TIMELINE,
                                        onClick = { todoViewModel.setDailyViewMode(TodoDailyViewMode.TIMELINE) },
                                        label = { Text(copy.timelineViewLabel, maxLines = 1) },
                                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        ),
                                        modifier = Modifier.testTag("todo_view_timeline")
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    requireSignInOrRun { uid ->
                                        todoViewModel.runAiAutoPlan(
                                            userId = uid,
                                            hoursAvailable = todoState.aiPlanState.hoursAvailable,
                                            examTrack = examTrack,
                                            language = language,
                                            preferredModelId = preferredModelId
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = navinColors.navyBanner,
                                    contentColor = navinColors.goldAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("todo_ai_auto_plan_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = copy.aiAutoPlanButton,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Today's Top 3 highlight section
                    if (topThreeItems.isNotEmpty()) {
                        item {
                            TopThreeHighlightCard(
                                items = topThreeItems,
                                copy = copy,
                                onToggleComplete = todoViewModel::toggleComplete,
                                onUnpin = todoViewModel::toggleTopThree,
                                onStartFocus = onStartFocusForTask
                            )
                        }
                    }
                }

                // Filter Strip: Priority, Energy Level, and Subject
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TodoPriority.entries.forEach { p ->
                                FilterChip(
                                    selected = todoState.priorityFilter == p,
                                    onClick = { todoViewModel.setPriorityFilter(p) },
                                    label = { Text(priorityLabel(p)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = navinColors.goldContainer,
                                        selectedLabelColor = navinColors.onGoldContainer
                                    ),
                                    modifier = Modifier.testTag("todo_filter_priority_${p.wireValue}")
                                )
                            }
                            FilterChip(
                                selected = todoState.energyFilter == TodoEnergyLevel.HIGH_FOCUS,
                                onClick = { todoViewModel.setEnergyFilter(TodoEnergyLevel.HIGH_FOCUS) },
                                label = { Text("⚡ ${copy.highFocusLabel}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("todo_filter_energy_high")
                            )
                            FilterChip(
                                selected = todoState.energyFilter == TodoEnergyLevel.LIGHT,
                                onClick = { todoViewModel.setEnergyFilter(TodoEnergyLevel.LIGHT) },
                                label = { Text(copy.lightEnergyLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("todo_filter_energy_light")
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = todoState.subjectFilter.isBlank(),
                                onClick = {
                                    if (todoState.subjectFilter.isNotBlank()) {
                                        todoViewModel.setSubjectFilter(todoState.subjectFilter)
                                    }
                                },
                                label = { Text(copy.allFilter) }
                            )
                            availableSubjects.forEach { subj ->
                                FilterChip(
                                    selected = todoState.subjectFilter == subj,
                                    onClick = { todoViewModel.setSubjectFilter(subj) },
                                    label = { Text(subj, maxLines = 1) }
                                )
                            }
                        }
                    }
                }

                // Task List / Timeline / Empty State
                if (horizonItems.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("todo_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = navinColors.successText,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = copy.emptyTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = copy.emptyBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (todoState.activeHorizon == TodoHorizon.DAILY &&
                    todoState.dailyViewMode == TodoDailyViewMode.TIMELINE
                ) {
                    item {
                        TodoTimelineBlockList(
                            items = horizonItems,
                            copy = copy,
                            onToggleComplete = todoViewModel::toggleComplete,
                            onStartFocus = onStartFocusForTask
                        )
                    }
                } else if (todoState.activeHorizon == TodoHorizon.DAILY) {
                    val grouped = horizonItems.groupBy { it.timeSlotEnum }
                        .toSortedMap(compareBy { it.sortOrder })
                    grouped.forEach { (slot, slotItems) ->
                        item(key = "slot_header_${slot.wireValue}") {
                            Text(
                                text = "${timeSlotLabel(slot, language)} (${slotItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.goldAccentStrong,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )
                        }
                        items(slotItems, key = { it.id }) { item ->
                            TodoTaskCard(
                                item = item,
                                copy = copy,
                                onToggleComplete = { todoViewModel.toggleComplete(item) },
                                onToggleTopThree = { todoViewModel.toggleTopThree(item) },
                                onToggleSubTask = { subId -> todoViewModel.toggleSubTask(item, subId) },
                                onStartFocus = { onStartFocusForTask(item) },
                                onAiBreakdown = {
                                    requireSignInOrRun { uid ->
                                        todoViewModel.runAiGoalBreakdown(uid, item, examTrack, language, preferredModelId)
                                    }
                                },
                                onEdit = {
                                    editingItem = item
                                    showAddDialog = true
                                },
                                onDeleteRequest = { deleteCandidate = item }
                            )
                        }
                    }
                } else {
                    items(horizonItems, key = { it.id }) { item ->
                        TodoTaskCard(
                            item = item,
                            copy = copy,
                            onToggleComplete = { todoViewModel.toggleComplete(item) },
                            onToggleTopThree = { todoViewModel.toggleTopThree(item) },
                            onToggleSubTask = { subId -> todoViewModel.toggleSubTask(item, subId) },
                            onStartFocus = { onStartFocusForTask(item) },
                            onAiBreakdown = {
                                requireSignInOrRun { uid ->
                                    todoViewModel.runAiGoalBreakdown(uid, item, examTrack, language, preferredModelId)
                                }
                            },
                            onEdit = {
                                editingItem = item
                                showAddDialog = true
                            },
                            onDeleteRequest = { deleteCandidate = item }
                        )
                    }
                }

                // End-of-Day Reflection & Carry-Over Card (Daily Tab)
                if (todoState.activeHorizon == TodoHorizon.DAILY) {
                    val incompleteToday = allHorizonForSummary.count { !it.isCompleted }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("todo_reflection_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventNote,
                                        contentDescription = null,
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = copy.reflectionCardTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedTextField(
                                    value = reflectionDraft,
                                    onValueChange = { reflectionDraft = it },
                                    placeholder = { Text(copy.reflectionPromptHint) },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("todo_reflection_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            todoViewModel.saveDailyReflection(
                                                todoState.selectedDateEpochDay,
                                                reflectionDraft
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("todo_save_reflection")
                                    ) {
                                        Text(copy.saveReflectionButton, maxLines = 1)
                                    }
                                    if (incompleteToday > 0) {
                                        OutlinedButton(
                                            onClick = todoViewModel::carryOverIncompleteToTomorrow,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("todo_carry_over_button")
                                        ) {
                                            Text(
                                                text = "${copy.carryOverButton} ($incompleteToday)",
                                                color = navinColors.goldAccentStrong,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }

    // Add / Edit Task Dialog
    if (showAddDialog) {
        AddEditTodoDialog(
            existing = editingItem,
            defaultHorizon = todoState.activeHorizon,
            defaultDueDay = todoState.selectedDateEpochDay,
            language = language,
            copy = copy,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { id, title, notes, horizon, timeSlot, scheduledTime, priority, energy, subject, cat, est, due, reminder, repeat, subs, topThree ->
                todoViewModel.saveTodo(
                    existingId = id,
                    title = title,
                    notes = notes,
                    horizon = horizon,
                    timeSlot = timeSlot,
                    scheduledTime = scheduledTime,
                    priority = priority,
                    energyLevel = energy,
                    subjectTag = subject,
                    category = cat,
                    estimatedMinutes = est,
                    dueDateEpochDay = due,
                    reminderTime = reminder,
                    repeatRule = repeat,
                    subTasks = subs,
                    isTopThree = topThree
                )
                showAddDialog = false
                editingItem = null
            }
        )
    }

    // Delete Confirmation Dialog
    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(copy.deleteConfirmTitle) },
            text = { Text("${target.title}\n\n${copy.deleteConfirmBody}") },
            confirmButton = {
                Button(
                    onClick = {
                        todoViewModel.deleteTodo(target)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(copy.deleteLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(copy.cancelLabel) }
            }
        )
    }

    // Post-Completion Bridge Prompt (+ Smart Recall & Quick 3-MCQ Test)
    todoState.postCompletionPromptItem?.let { completedItem ->
        AlertDialog(
            onDismissRequest = todoViewModel::dismissPostCompletionPrompt,
            title = { Text(copy.postCompleteTitle) },
            text = {
                Text(
                    text = "${completedItem.title} (${completedItem.subjectTag})",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onAddToSmartRecall(completedItem)
                            todoViewModel.dismissPostCompletionPrompt()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(copy.addToRecallButton)
                    }
                    OutlinedButton(
                        onClick = {
                            requireSignInOrRun { uid ->
                                todoViewModel.runQuickMcqTest(
                                    userId = uid,
                                    item = completedItem,
                                    examTrack = examTrack,
                                    language = language,
                                    preferredModelId = preferredModelId
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(copy.quickMcqButton, color = navinColors.goldAccentStrong)
                    }
                    TextButton(
                        onClick = todoViewModel::dismissPostCompletionPrompt,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(copy.closeLabel)
                    }
                }
            }
        )
    }

    // AI Auto-Plan Dialog
    if (todoState.aiPlanState.visible) {
        AiAutoPlanDialog(
            state = todoState.aiPlanState,
            copy = copy,
            onGenerate = { hours ->
                requireSignInOrRun { uid ->
                    todoViewModel.runAiAutoPlan(
                        userId = uid,
                        hoursAvailable = hours,
                        examTrack = examTrack,
                        language = language,
                        preferredModelId = preferredModelId
                    )
                }
            },
            onDismiss = todoViewModel::dismissAiPlan
        )
    }

    // AI Goal Breakdown Dialog
    if (todoState.aiBreakdownState.visible) {
        AiGoalBreakdownDialog(
            state = todoState.aiBreakdownState,
            copy = copy,
            onApply = { goal, steps ->
                todoViewModel.applyBreakdownAsDailyTasks(goal, steps)
            },
            onDismiss = todoViewModel::dismissAiBreakdown
        )
    }

    // Quick 3-MCQ Test Dialog
    if (todoState.quickMcqState.visible) {
        TodoQuickMcqDialog(
            state = todoState.quickMcqState,
            copy = copy,
            onDismiss = todoViewModel::dismissQuickMcq
        )
    }
}
