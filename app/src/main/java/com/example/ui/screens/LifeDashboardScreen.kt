package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.life.AppMode
import com.example.core.life.FinanceTxType
import com.example.core.life.LifeLogic
import com.example.core.life.LifeUiState
import com.example.core.life.LifeViewModel
import com.example.core.life.MonthlySummaryInput
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallScheduler
import com.example.core.todo.TodoItemEntity
import com.example.ui.life.MonthlySummaryReportDialog
import com.example.ui.life.StudyLifeModeSwitcher
import com.example.ui.life.lifeCopyFor
import com.example.ui.theme.NavinTheme

/**
 * Unified "Smart Morning Brief & Life Hub" Dashboard for Navin App Life Mode.
 * Displays Top 3 Tasks, Active Habits Streak, Monthly Expense vs Budget bar,
 * Upcoming Date/Renewal, Quick Action chips, Ask My Data query bar,
 * 1-Click Monthly Summary Export, and direct cards for every Life OS module.
 */
@Composable
fun LifeDashboardScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    topThreeToday: List<TodoItemEntity>,
    tasksCompletedMonth: Int,
    tasksTotalMonth: Int,
    studyMinutesTotal: Int,
    onSwitchMode: (AppMode) -> Unit,
    onOpenTodo: () -> Unit,
    onOpenWellness: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenDutyLog: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenVoiceCapture: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val today = RecallScheduler.todayEpochDay()
    val (curY, curM) = RecallScheduler.epochDayYearMonth(today)
    val monthLabel = RecallScheduler.formatMonthYear(curY, curM)

    var askQuery by remember { mutableStateOf("") }
    var reportText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lifeState.statusMessage) {
        lifeState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            lifeViewModel.clearStatus()
        }
    }

    val monthTx = remember(lifeState.financeTx, curY, curM) {
        lifeState.financeTx.filter {
            val (y, m) = RecallScheduler.epochDayYearMonth(it.dateEpochDay)
            y == curY && m == curM
        }
    }
    val monthExpense = monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE }.sumOf { it.amount }
    val monthIncome = monthTx.filter { it.typeEnum == FinanceTxType.INCOME }.sumOf { it.amount }
    val budgetRatio = if (lifeState.monthlyBudget > 0) (monthExpense / lifeState.monthlyBudget).toFloat().coerceIn(0f, 1f) else 0f
    val bestHabitStreak = remember(lifeState.habits, lifeState.habitLogs, today) {
        LifeLogic.computeBestActiveHabitStreak(lifeState.habits, lifeState.habitLogs, today)
    }
    val avgMileage = remember(lifeState.fuelLogs) { LifeLogic.computeAverageMileage(lifeState.fuelLogs) }

    val nextUpcomingRenewal = remember(lifeState.vehicles, lifeState.lifeEvents, lifeState.bills, today) {
        val candidates = mutableListOf<Pair<Long, String>>()
        lifeState.vehicles.forEach { v ->
            if (v.insuranceDueEpochDay >= today) candidates.add(v.insuranceDueEpochDay to "${v.name} Insurance")
            if (v.pucDueEpochDay >= today) candidates.add(v.pucDueEpochDay to "${v.name} PUC")
        }
        lifeState.lifeEvents.filter { it.epochDay >= today }.forEach { e ->
            candidates.add(e.epochDay to e.title)
        }
        lifeState.bills.filter { !it.isPaid && it.dueEpochDay >= today }.forEach { b ->
            candidates.add(b.dueEpochDay to "${b.title} (${LifeLogic.formatRupee(b.amount)})")
        }
        candidates.minByOrNull { it.first }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenVoiceCapture()
                },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("life_fab_voice")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = copy.voiceCaptureTitle)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StudyLifeModeSwitcher(
                    currentMode = lifeState.appMode,
                    onModeChange = onSwitchMode
                )
            }

            // Smart Morning Brief Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                    border = BorderStroke(1.3.dp, navinColors.goldAccent.copy(alpha = 0.8f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("life_morning_brief_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = copy.morningBriefTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = navinColors.onNavyBanner
                                )
                                Text(
                                    text = RecallScheduler.formatFullDate(today),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = navinColors.goldAccent
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = navinColors.goldAccent.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, navinColors.goldAccent)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = navinColors.goldAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("$bestHabitStreak d", style = MaterialTheme.typography.labelLarge, color = navinColors.onNavyBanner, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Top 3 Tasks snapshot
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Top 3 Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = navinColors.goldAccent
                            )
                            if (topThreeToday.isEmpty()) {
                                Text("• ---", style = MaterialTheme.typography.bodySmall, color = navinColors.onNavyBanner.copy(alpha = 0.8f))
                            } else {
                                topThreeToday.take(3).forEach { t ->
                                    Text(
                                        text = "${if (t.isCompleted) "✓" else "•"} ${t.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = navinColors.onNavyBanner.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Monthly Expense vs Budget bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Monthly Expense", style = MaterialTheme.typography.labelSmall, color = navinColors.onNavyBanner.copy(alpha = 0.78f))
                                Text(
                                    text = "${if (monthExpense > 0) LifeLogic.formatRupee(monthExpense) else "---"} / ${LifeLogic.formatRupee(lifeState.monthlyBudget)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (monthExpense > lifeState.monthlyBudget) Color(0xFFFF8A80) else navinColors.goldAccent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { budgetRatio },
                                color = if (monthExpense > lifeState.monthlyBudget) Color(0xFFFF8A80) else navinColors.goldAccent,
                                trackColor = navinColors.onNavyBanner.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                        }

                        // Upcoming Renewal / Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Next Date / Renewal",
                                style = MaterialTheme.typography.labelSmall,
                                color = navinColors.onNavyBanner.copy(alpha = 0.75f)
                            )
                            Text(
                                text = nextUpcomingRenewal?.let { "${it.second} (${RecallScheduler.formatShortDate(it.first)})" } ?: "---",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = navinColors.onNavyBanner,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Action Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionChip(copy.quickExpense, Icons.Rounded.AccountBalanceWallet, onOpenFinance)
                    QuickActionChip(copy.quickTask, Icons.Rounded.TaskAlt, onOpenTodo)
                    QuickActionChip(copy.quickHabit, Icons.Rounded.Favorite, onOpenWellness)
                    QuickActionChip(copy.quickFocus, Icons.Rounded.PlayArrow, onOpenFocus)
                    QuickActionChip(copy.quickVoice, Icons.Rounded.Mic, onOpenVoiceCapture)
                }
            }

            // "Ask My Data" Bar
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = askQuery,
                                onValueChange = { askQuery = it },
                                placeholder = { Text(copy.askDataHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("life_ask_data_input")
                            )
                            IconButton(
                                onClick = {
                                    lifeViewModel.runAskMyData(askQuery, studyMinutesTotal)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                modifier = Modifier.testTag("life_ask_data_send")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask My Data", tint = navinColors.goldAccentStrong)
                            }
                        }
                        lifeState.askAnswer?.let { answer ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = navinColors.goldContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = navinColors.onGoldContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Life OS Modules Grid
            item {
                val clLeave = lifeState.leaveBalances.firstOrNull { it.leaveType == "CL" }?.remaining
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LifeModuleCard(copy.wellnessTitle, "Streak: ${bestHabitStreak}d", Icons.Rounded.Favorite, onOpenWellness, Modifier.weight(1f))
                        LifeModuleCard(copy.financeTitle, if (monthExpense > 0) LifeLogic.formatRupee(monthExpense) else "---", Icons.Rounded.AccountBalanceWallet, onOpenFinance, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LifeModuleCard(copy.vehicleTitle, avgMileage?.let { "$it km/L" } ?: "---", Icons.Rounded.DirectionsBike, onOpenVehicle, Modifier.weight(1f))
                        LifeModuleCard(copy.dutyTitle, "CL: ${clLeave ?: "---"}", Icons.Rounded.WorkOutline, onOpenDutyLog, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LifeModuleCard(copy.calendarTitle, "${lifeState.lifeEvents.size} events", Icons.Rounded.CalendarMonth, onOpenCalendar, Modifier.weight(1f))
                        LifeModuleCard(copy.vaultTitle, "${lifeState.books.size} books", Icons.Rounded.LockOpen, onOpenVault, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LifeModuleCard("To-Do & Timeline", "$tasksCompletedMonth/$tasksTotalMonth", Icons.Rounded.CheckCircle, onOpenTodo, Modifier.weight(1f))
                        LifeModuleCard(
                            title = copy.monthlyReportTitle,
                            metric = "1-Click Export",
                            icon = Icons.Rounded.Description,
                            onClick = {
                                val leaveSum = if (lifeState.leaveBalances.isEmpty()) "---" else lifeState.leaveBalances.joinToString(", ") { "${it.leaveType} ${it.remaining}/${it.totalAllowed}" }
                                reportText = LifeLogic.buildMonthlyReport(
                                    MonthlySummaryInput(
                                        monthLabel = monthLabel,
                                        studyMinutesTotal = studyMinutesTotal,
                                        tasksCompleted = tasksCompletedMonth,
                                        tasksTotal = tasksTotalMonth,
                                        habitStreakDays = bestHabitStreak,
                                        leaveSummary = leaveSum,
                                        incomeTotal = monthIncome,
                                        expenseTotal = monthExpense,
                                        avgMileageKmpl = avgMileage
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    reportText?.let { txt ->
        MonthlySummaryReportDialog(
            reportText = txt,
            copy = copy,
            onDismiss = { reportText = null }
        )
    }
}

@Composable
private fun QuickActionChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    val navinColors = NavinTheme.colors
    AssistChip(
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = navinColors.goldAccentStrong) },
        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
        modifier = Modifier.height(48.dp)
    )
}

@Composable
private fun LifeModuleCard(
    title: String,
    metric: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(navinColors.goldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = navinColors.onGoldContainer, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metric,
                style = MaterialTheme.typography.labelSmall,
                color = navinColors.goldAccentStrong,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
