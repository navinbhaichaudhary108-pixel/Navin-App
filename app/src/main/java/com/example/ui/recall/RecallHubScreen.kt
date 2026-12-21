package com.example.ui.recall

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.recall.RecallItemEntity
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallTab
import com.example.core.recall.RecallUiState
import com.example.core.recall.RecallViewModel
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.theme.NavinTheme
import java.util.Calendar

@Composable
fun RecallHubScreen(
    recallState: RecallUiState,
    recallViewModel: RecallViewModel,
    userId: String?,
    examTrack: ExamTrack,
    language: AppLanguage,
    preferredModelId: String,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onNavigateToSignIn: (String) -> Unit
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors
    val copy = recallCopyFor(language)
    val snackbarHostState = remember { SnackbarHostState() }

    var showFabMenu by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var showNewTimerDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var showTimelineDialog by remember { mutableStateOf(false) }

    LaunchedEffect(recallState.statusMessage) {
        recallState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            recallViewModel.clearStatusMessage()
        }
    }

    fun handleAiQuizClick(item: RecallItemEntity) {
        if (userId.isNullOrBlank()) {
            onNavigateToSignIn(copy.signInForAiPrompt)
        } else {
            recallViewModel.triggerActiveRecallQuiz(
                userId = userId,
                item = item,
                examTrack = examTrack,
                language = language,
                preferredModelId = preferredModelId
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { showFabMenu = true },
                    containerColor = navinColors.goldAccent,
                    contentColor = navinColors.navyBanner,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("recall_fab_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = copy.addTopicAction)
                }
                DropdownMenu(
                    expanded = showFabMenu,
                    onDismissRequest = { showFabMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(copy.addTopicAction) },
                        leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                        onClick = {
                            showFabMenu = false
                            showAddTopicDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(copy.addTimerAction) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                        onClick = {
                            showFabMenu = false
                            showNewTimerDialog = true
                        }
                    )
                }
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
                title = copy.hubTitle,
                subtitle = recallState.config.examTitle,
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            // 4 sub-tabs: Today, Topics, Focus, Stats + Settings icon
            val tabItems = listOf(
                Triple(RecallTab.TODAY, copy.tabToday, Icons.Rounded.Today),
                Triple(RecallTab.TOPICS, copy.tabTopics, Icons.Rounded.MenuBook),
                Triple(RecallTab.FOCUS, copy.tabFocus, Icons.Rounded.Timer),
                Triple(RecallTab.STATS, copy.tabStats, Icons.Rounded.Assessment)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabRow(
                    selectedTabIndex = recallState.activeTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = navinColors.goldAccentStrong,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[recallState.activeTab.ordinal]),
                            color = navinColors.goldAccentStrong
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    tabItems.forEach { (tab, label, icon) ->
                        val selected = recallState.activeTab == tab
                        Tab(
                            selected = selected,
                            onClick = { recallViewModel.selectTab(tab) },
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
                            modifier = Modifier.testTag("recall_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                IconButton(
                    onClick = { showCountdownDialog = true },
                    modifier = Modifier.testTag("recall_open_settings")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = copy.settingsDialogTitle,
                        tint = navinColors.goldAccentStrong
                    )
                }
            }

            // Tab body
            when (recallState.activeTab) {
                RecallTab.TODAY -> RecallTodayTab(
                    state = recallState,
                    language = language,
                    copy = copy,
                    onShiftDate = recallViewModel::shiftTodayDate,
                    onOpenCountdownSettings = { showCountdownDialog = true },
                    onSelectFilter = recallViewModel::selectTodayFilter,
                    onOpenPlan = { showPlanDialog = true },
                    onRateItem = recallViewModel::reviewTopic,
                    onTriggerAiQuiz = ::handleAiQuizClick,
                    onDeleteItem = recallViewModel::deleteTopic
                )
                RecallTab.TOPICS -> RecallTopicsTab(
                    state = recallState,
                    language = language,
                    copy = copy,
                    onSearchChange = recallViewModel::updateTopicSearch,
                    onSelectSubject = recallViewModel::selectSubjectFilter,
                    onImportSyllabus = { recallViewModel.importAllFromSyllabus(language) },
                    onTriggerAiQuiz = ::handleAiQuizClick,
                    onDeleteItem = recallViewModel::deleteTopic
                )
                RecallTab.FOCUS -> RecallFocusTab(
                    state = recallState,
                    copy = copy,
                    onStartTimer = recallViewModel::startTimer,
                    onPauseResume = recallViewModel::pauseResumeTimer,
                    onStopAndSave = recallViewModel::stopAndSaveTimer,
                    onResetTimer = recallViewModel::resetTimer,
                    onTogglePinPreset = recallViewModel::togglePinPreset,
                    onDeletePreset = recallViewModel::deletePreset,
                    onOpenNewTimerDialog = { showNewTimerDialog = true }
                )
                RecallTab.STATS -> RecallStatsTab(
                    state = recallState,
                    copy = copy,
                    onShiftDate = recallViewModel::shiftStatsDate,
                    onOpenDatePicker = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = RecallScheduler.epochDayToMillis(recallState.selectedStatsEpochDay)
                        }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                recallViewModel.setStatsDate(RecallScheduler.calendarToEpochDay(y, m, d))
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    onOpenTimeline = { showTimelineDialog = true },
                    onShiftHeatmapMonth = recallViewModel::shiftHeatmapMonth,
                    onSetBreakdownMode = recallViewModel::setBreakdownMode,
                    onViewMoreMastery = { recallViewModel.selectTab(RecallTab.TOPICS) }
                )
            }
        }
    }

    if (showAddTopicDialog) {
        AddRecallTopicDialog(
            copy = copy,
            onDismiss = { showAddTopicDialog = false },
            onSave = { subj, title, pages, est, notes ->
                recallViewModel.addTopic(subj, title, pages, est, notes)
                showAddTopicDialog = false
            }
        )
    }

    if (showNewTimerDialog) {
        NewTimerPresetDialog(
            copy = copy,
            onDismiss = { showNewTimerDialog = false },
            onSave = { title, cat, isCd, mins, pinned ->
                recallViewModel.addTimerPreset(title, cat, isCd, mins, pinned)
                showNewTimerDialog = false
            }
        )
    }

    if (showCountdownDialog) {
        ExamCountdownSettingsDialog(
            current = recallState.config,
            copy = copy,
            onDismiss = { showCountdownDialog = false },
            onSave = { newCfg ->
                recallViewModel.updateConfig(newCfg)
                showCountdownDialog = false
            }
        )
    }

    if (showPlanDialog) {
        RecallPlanDialog(
            items = recallState.items,
            copy = copy,
            onDismiss = { showPlanDialog = false }
        )
    }

    if (showTimelineDialog) {
        FocusTimelineDialog(
            sessions = recallState.sessions,
            epochDay = recallState.selectedStatsEpochDay,
            copy = copy,
            onDismiss = { showTimelineDialog = false }
        )
    }

    if (recallState.quizState.visible) {
        ActiveRecallQuizDialog(
            quizState = recallState.quizState,
            copy = copy,
            onDismiss = recallViewModel::dismissQuiz
        )
    }
}
