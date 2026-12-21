package com.example.ui.recall

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.recall.ActiveRecallQuizState
import com.example.core.recall.ExamCountdownConfig
import com.example.core.recall.FocusSessionEntity
import com.example.core.recall.RecallItemEntity
import com.example.core.recall.RecallReminderScheduler
import com.example.core.recall.RecallScheduler
import com.example.ui.theme.NavinTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun AddRecallTopicDialog(
    copy: RecallCopy,
    onDismiss: () -> Unit,
    onSave: (subject: String, title: String, pages: Int, estMinutes: Int, notes: String) -> Unit
) {
    val navinColors = NavinTheme.colors
    var subject by remember { mutableStateOf(RecallScheduler.defaultSubjects.first()) }
    var title by remember { mutableStateOf("") }
    var pagesText by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("25") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.addTopicAction) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallScheduler.defaultSubjects.forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(s, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Topic Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pagesText,
                        onValueChange = { pagesText = it.filter(Char::isDigit) },
                        label = { Text("Pages") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit) },
                        label = { Text("Est. min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pages = pagesText.toIntOrNull() ?: 0
                    val est = (minutesText.toIntOrNull() ?: 25).coerceIn(1, 600)
                    onSave(subject, title, pages, est, notes)
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
            ) {
                Text(copy.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.cancelLabel) }
        }
    )
}

@Composable
fun NewTimerPresetDialog(
    copy: RecallCopy,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, isCountdown: Boolean, durationMinutes: Int, isPinned: Boolean) -> Unit
) {
    val navinColors = NavinTheme.colors
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Focus") }
    var isCountdown by remember { mutableStateOf(false) }
    var durationText by remember { mutableStateOf("25") }
    var isPinned by remember { mutableStateOf(false) }

    val categories = listOf("Focus", "Revision", "Theory", "Practice", "Break")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.addTimerAction) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Timer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isCountdown,
                        onClick = { isCountdown = false },
                        label = { Text(copy.stopwatchLabel) }
                    )
                    FilterChip(
                        selected = isCountdown,
                        onClick = { isCountdown = true },
                        label = { Text(copy.countdownLabel) }
                    )
                }
                if (isCountdown) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (minutes)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(copy.pinnedLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = navinColors.goldAccentStrong)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = (durationText.toIntOrNull() ?: 25).coerceIn(1, 300)
                    onSave(title, category, isCountdown, mins, isPinned)
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
            ) {
                Text(copy.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.cancelLabel) }
        }
    )
}

@Composable
fun ExamCountdownSettingsDialog(
    current: ExamCountdownConfig,
    copy: RecallCopy,
    onDismiss: () -> Unit,
    onSave: (ExamCountdownConfig) -> Unit
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors
    var examTitle by remember { mutableStateOf(current.examTitle) }
    var examDay by remember { mutableLongStateOf(current.examDateEpochDay) }
    var goalMinutesText by remember { mutableStateOf(current.dailyGoalMinutes.toString()) }
    var reminderEnabled by remember { mutableStateOf(current.reminderEnabled) }
    var reminderHour by remember { mutableIntStateOf(current.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(current.reminderMinute) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.settingsDialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text(copy.examTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = RecallScheduler.epochDayToMillis(examDay) }
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> examDay = RecallScheduler.calendarToEpochDay(y, m, d) },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${copy.examDateLabel}: ${RecallScheduler.formatFullDate(examDay)}")
                }
                OutlinedTextField(
                    value = goalMinutesText,
                    onValueChange = { goalMinutesText = it.filter(Char::isDigit) },
                    label = { Text(copy.dailyGoalLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(copy.reminderLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RecallReminderScheduler.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                reminderEnabled = enable
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = navinColors.goldAccentStrong)
                    )
                }
                if (reminderEnabled) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    reminderHour = h
                                    reminderMinute = min
                                },
                                reminderHour,
                                reminderMinute,
                                false
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(String.format(Locale.ENGLISH, "%s: %02d:%02d", copy.reminderTimeLabel, reminderHour, reminderMinute))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val goal = (goalMinutesText.toIntOrNull() ?: 120).coerceIn(15, 720)
                    onSave(
                        ExamCountdownConfig(
                            examTitle = examTitle.trim().ifBlank { "GPSC Exam" },
                            examDateEpochDay = examDay,
                            dailyGoalMinutes = goal,
                            reminderEnabled = reminderEnabled,
                            reminderHour = reminderHour,
                            reminderMinute = reminderMinute
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
            ) {
                Text(copy.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.cancelLabel) }
        }
    )
}

@Composable
fun RecallPlanDialog(
    items: List<RecallItemEntity>,
    copy: RecallCopy,
    onDismiss: () -> Unit
) {
    val today = RecallScheduler.todayEpochDay()
    val byDay = remember(items, today) {
        items.filter { it.nextDueEpochDay >= today }
            .groupBy { it.nextDueEpochDay }
            .toSortedMap()
            .entries
            .take(7)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${copy.planButton} • Next 7 Days") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (byDay.isEmpty()) {
                    Text(copy.allCaughtUpTitle, style = MaterialTheme.typography.bodyMedium)
                } else {
                    byDay.forEach { (day, list) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(RecallScheduler.formatShortDate(day), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${list.size} topics • ${RecallScheduler.formatDurationMinutes(list.sumOf { it.estimatedMinutes })}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
        }
    )
}

@Composable
fun FocusTimelineDialog(
    sessions: List<FocusSessionEntity>,
    epochDay: Long,
    copy: RecallCopy,
    onDismiss: () -> Unit
) {
    val daySessions = remember(sessions, epochDay) {
        sessions.filter { it.dateEpochDay == epochDay }.sortedBy { it.startedAtMs }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Timeline • ${RecallScheduler.formatShortDate(epochDay)}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (daySessions.isEmpty()) {
                    Text(copy.noSessionsYet, style = MaterialTheme.typography.bodySmall)
                } else {
                    daySessions.forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.presetTitle.ifBlank { s.category }, style = MaterialTheme.typography.titleSmall)
                                    Text(RecallScheduler.formatDurationShort(s.durationSeconds), style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    "${s.subject}${if (s.topicTitle.isNotBlank()) " • ${s.topicTitle}" else ""} • ${s.hourOfDay}:00",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
        }
    )
}

@Composable
fun ActiveRecallQuizDialog(
    quizState: ActiveRecallQuizState,
    copy: RecallCopy,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var selectedAnswers by remember(quizState.mcqs) { mutableStateOf(mapOf<Int, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = navinColors.goldAccentStrong)
                Text(quizState.item?.title ?: copy.aiQuizTitle, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    quizState.loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 20.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = navinColors.goldAccentStrong)
                            Text(copy.aiQuizLoading, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    quizState.errorMessage != null -> {
                        Text(
                            text = quizState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    quizState.mcqs.isNotEmpty() -> {
                        quizState.mcqs.forEachIndexed { idx, mcq ->
                            val picked = selectedAnswers[idx]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${mcq.question}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    mcq.options.forEachIndexed { oIdx, opt ->
                                        val letter = listOf("A", "B", "C", "D").getOrElse(oIdx) { "" }
                                        val isPicked = picked == letter
                                        val isCorrect = mcq.correctOption.equals(letter, ignoreCase = true)
                                        OutlinedButton(
                                            onClick = { selectedAnswers = selectedAnswers + (idx to letter) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                width = if (isPicked) 1.5.dp else 1.dp,
                                                color = when {
                                                    picked != null && isCorrect -> navinColors.successText
                                                    isPicked && !isCorrect -> MaterialTheme.colorScheme.error
                                                    else -> navinColors.cardBorder
                                                }
                                            ),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text(
                                                text = "$letter) $opt",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (picked != null && mcq.explanation.isNotBlank()) {
                                        Text(
                                            text = "✓ ${mcq.correctOption}: ${mcq.explanation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = navinColors.successText
                                        )
                                    }
                                }
                            }
                        }
                        if (quizState.modelUsed.isNotBlank()) {
                            Text(
                                text = "Generated via ${quizState.modelUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        Text(quizState.summary.ifBlank { "No questions returned." }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
        }
    )
}
