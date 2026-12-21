package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.life.DailyWellnessEntity
import com.example.core.life.LifeLogic
import com.example.core.life.LifeUiState
import com.example.core.life.LifeViewModel
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallScheduler
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.life.LifeEmptyStateCard
import com.example.ui.life.lifeCopyFor
import com.example.ui.theme.NavinTheme
import java.util.Locale

@Composable
fun WellnessScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val haptics = LocalHapticFeedback.current
    val today = RecallScheduler.todayEpochDay()
    val wellness = lifeState.dailyWellness[today] ?: DailyWellnessEntity(epochDay = today)

    val completedHabitsToday = lifeState.habits.count { h ->
        lifeState.habitLogs.any { it.habitId == h.id && it.epochDay == today && it.completed }
    }
    val wellnessScore = LifeLogic.computeWellnessScore(completedHabitsToday, lifeState.habits.size, wellness)
    val last7Days = remember(today) { (6 downTo 0).map { today - it } }

    var showAddHabit by remember { mutableStateOf(false) }
    var newHabitTitle by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddHabit = true },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("wellness_fab_add_habit")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Habit")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.wellnessTitle,
                subtitle = "Score: $wellnessScore / 100",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Wellness Score Banner
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Wellness Score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = navinColors.onNavyBanner)
                                Text("$completedHabitsToday/${lifeState.habits.size} habits • ${wellness.waterGlasses} glasses • ${if (wellness.sleepHours > 0) String.format(Locale.ENGLISH, "%.1fh", wellness.sleepHours) else "---"} sleep", style = MaterialTheme.typography.bodySmall, color = navinColors.onNavyBanner.copy(alpha = 0.85f))
                            }
                            Surface(shape = CircleShape, color = navinColors.goldAccent) {
                                Text("$wellnessScore", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = navinColors.navyBanner, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                            }
                        }
                    }
                }

                // Water, Sleep, Detox Tracker Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = Color(0xFF0288D1))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Water Intake: ${wellness.waterGlasses} / 8 glasses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { lifeViewModel.addWaterGlass(today, -1) }, modifier = Modifier.height(48.dp)) { Text("-1") }
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            lifeViewModel.addWaterGlass(today, 1)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                                        modifier = Modifier.height(48.dp).testTag("wellness_water_plus")
                                    ) { Text("+1 glass") }
                                }
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sleep: ${if (wellness.sleepHours > 0) String.format(Locale.ENGLISH, "%.1f hrs", wellness.sleepHours) else "---"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = wellness.sleepHours.coerceIn(0f, 12f),
                                    onValueChange = { lifeViewModel.updateSleepHours(today, it) },
                                    valueRange = 0f..12f,
                                    steps = 23
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = wellness.digitalDetoxDone,
                                    onClick = { lifeViewModel.toggleDigitalDetox(today) },
                                    label = { Text("Digital Detox") }
                                )
                                FilterChip(
                                    selected = wellness.noJunkDone,
                                    onClick = { lifeViewModel.toggleNoJunk(today) },
                                    label = { Text("No Junk Food") }
                                )
                            }
                        }
                    }
                }

                // Daily Habits List with Streaks + 7-day dots
                item {
                    Text("Daily Habits & Streaks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (lifeState.habits.isEmpty()) {
                    item {
                        LifeEmptyStateCard("No habits yet", "Tap '+' to add your daily wellness habits.")
                    }
                } else {
                    items(lifeState.habits, key = { it.id }) { habit ->
                        val isDoneToday = lifeState.habitLogs.any { it.habitId == habit.id && it.epochDay == today && it.completed }
                        val streak = LifeLogic.computeHabitStreak(lifeState.habitLogs, habit.id, today)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (isDoneToday) navinColors.goldAccent else navinColors.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = isDoneToday,
                                        onCheckedChange = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            lifeViewModel.toggleHabitDone(habit.id, today)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = navinColors.successText)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(habit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("$streak day streak", style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong)
                                        }
                                    }
                                    if (!habit.isDefault) {
                                        IconButton(onClick = { lifeViewModel.deleteHabit(habit.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                // 7-day completion mini grid
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    last7Days.forEach { d ->
                                        val done = lifeState.habitLogs.any { it.habitId == habit.id && it.epochDay == d && it.completed }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (done) navinColors.successText else MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddHabit) {
        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            title = { Text("Add Daily Habit") },
            text = {
                OutlinedTextField(
                    value = newHabitTitle,
                    onValueChange = { newHabitTitle = it },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        lifeViewModel.addHabit(newHabitTitle)
                        newHabitTitle = ""
                        showAddHabit = false
                    },
                    enabled = newHabitTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
                ) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text(copy.cancel) } }
        )
    }
}
