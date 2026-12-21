package com.example.ui.todo

import android.Manifest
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallReminderScheduler
import com.example.core.recall.RecallScheduler
import com.example.core.todo.AiBreakdownDialogState
import com.example.core.todo.AiPlanDialogState
import com.example.core.todo.TodoEnergyLevel
import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoItemEntity
import com.example.core.todo.TodoPriority
import com.example.core.todo.TodoQuickMcqState
import com.example.core.todo.TodoRepeatRule
import com.example.core.todo.TodoSubTask
import com.example.core.todo.TodoTemplates
import com.example.core.todo.TodoTimeSlot
import com.example.ui.theme.NavinTheme
import java.util.Locale
import java.util.UUID

@Composable
fun AddEditTodoDialog(
    existing: TodoItemEntity?,
    defaultHorizon: TodoHorizon,
    defaultDueDay: Long,
    language: AppLanguage,
    copy: TodoCopy,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var horizon by remember { mutableStateOf(existing?.horizonEnum ?: defaultHorizon) }
    var timeSlot by remember { mutableStateOf(existing?.timeSlotEnum ?: TodoTimeSlot.MORNING) }
    var scheduledTime by remember { mutableStateOf(existing?.scheduledTime.orEmpty()) }
    var priority by remember { mutableStateOf(existing?.priorityEnum ?: TodoPriority.MEDIUM) }
    var energy by remember { mutableStateOf(existing?.energyEnum ?: TodoEnergyLevel.HIGH_FOCUS) }
    var subjectTag by remember { mutableStateOf(existing?.subjectTag ?: RecallScheduler.defaultSubjects.first()) }
    var category by remember { mutableStateOf(existing?.category ?: "Reading") }
    var estMinutesText by remember { mutableStateOf((existing?.estimatedMinutes ?: 30).toString()) }
    var reminderTime by remember { mutableStateOf(existing?.reminderTime.orEmpty()) }
    var repeatRule by remember { mutableStateOf(existing?.repeatEnum ?: TodoRepeatRule.NONE) }
    var isTopThree by remember { mutableStateOf(existing?.isTopThree ?: false) }
    var subTasks by remember { mutableStateOf(existing?.subTasks.orEmpty()) }
    var newSubTaskText by remember { mutableStateOf("") }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            TimePickerDialog(
                context,
                { _, h, m -> reminderTime = String.format(Locale.ENGLISH, "%02d:%02d", h, m) },
                7,
                0,
                false
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) copy.addTaskTitle else copy.editTaskTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing == null) {
                    Text(copy.templatesLabel, style = MaterialTheme.typography.labelLarge, color = navinColors.goldAccentStrong)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TodoTemplates.routines.forEach { tpl ->
                            val label = when (language) {
                                AppLanguage.GU -> tpl.titleGu
                                AppLanguage.HI -> tpl.titleHi
                                AppLanguage.EN -> tpl.titleEn
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    title = label
                                    subjectTag = tpl.subjectTag
                                    category = tpl.category
                                    timeSlot = tpl.timeSlot
                                    priority = tpl.priority
                                    energy = tpl.energyLevel
                                    estMinutesText = tpl.estimatedMinutes.toString()
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = navinColors.goldContainer.copy(alpha = 0.55f),
                                    labelColor = navinColors.onGoldContainer
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Horizon
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TodoHorizon.entries.forEach { h ->
                        FilterChip(
                            selected = horizon == h,
                            onClick = { horizon = h },
                            label = { Text(horizonLabel(h, copy)) }
                        )
                    }
                }

                // Time slot (for Daily)
                if (horizon == TodoHorizon.DAILY) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TodoTimeSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = timeSlot == slot,
                                onClick = { timeSlot = slot },
                                label = { Text(timeSlotLabel(slot, language), maxLines = 1) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(copy.topThreeTitle, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = isTopThree,
                            onCheckedChange = { isTopThree = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = navinColors.goldAccentStrong)
                        )
                    }
                }

                // Priority & Energy
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TodoPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(priorityLabel(p)) }
                        )
                    }
                    TodoEnergyLevel.entries.forEach { e ->
                        FilterChip(
                            selected = energy == e,
                            onClick = { energy = e },
                            label = { Text(energyLabel(e, copy)) }
                        )
                    }
                }

                // Subject chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallScheduler.defaultSubjects.forEach { s ->
                        FilterChip(
                            selected = subjectTag == s,
                            onClick = { subjectTag = s },
                            label = { Text(s, maxLines = 1) }
                        )
                    }
                }

                // Category chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TodoTemplates.categories.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c) }
                        )
                    }
                }

                // Est minutes + Repeat rule
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estMinutesText,
                        onValueChange = { estMinutesText = it.filter(Char::isDigit) },
                        label = { Text("Est. min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> scheduledTime = String.format(Locale.ENGLISH, "%02d:%02d", h, m) },
                                8,
                                0,
                                false
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(56.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (scheduledTime.isBlank()) "Slot time" else scheduledTime, maxLines = 1)
                    }
                }

                // Reminder time picker (with Android 13+ permission check)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RecallReminderScheduler.hasNotificationPermission(context)
                            ) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> reminderTime = String.format(Locale.ENGLISH, "%02d:%02d", h, m) },
                                    7,
                                    0,
                                    false
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (reminderTime.isBlank()) "Set Reminder" else "Reminder: $reminderTime")
                    }
                    if (reminderTime.isNotBlank()) {
                        IconButton(onClick = { reminderTime = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear reminder")
                        }
                    }
                }

                // Repeat rule
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TodoRepeatRule.entries.forEach { r ->
                        FilterChip(
                            selected = repeatRule == r,
                            onClick = { repeatRule = r },
                            label = { Text("↻ ${repeatLabel(r)}") }
                        )
                    }
                }

                // Sub-tasks builder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newSubTaskText,
                        onValueChange = { newSubTaskText = it },
                        label = { Text("Add sub-task") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val st = newSubTaskText.trim()
                            if (st.isNotEmpty()) {
                                subTasks = subTasks + TodoSubTask(
                                    id = "st_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                                    title = st
                                )
                                newSubTaskText = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add sub-task")
                    }
                }
                subTasks.forEach { st ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("• ${st.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { subTasks = subTasks.filterNot { it.id == st.id } }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val est = (estMinutesText.toIntOrNull() ?: 30).coerceIn(1, 600)
                    onSave(
                        existing?.id,
                        title,
                        notes,
                        horizon,
                        timeSlot,
                        scheduledTime,
                        priority,
                        energy,
                        subjectTag,
                        category,
                        est,
                        existing?.dueDateEpochDay ?: defaultDueDay,
                        reminderTime,
                        repeatRule,
                        subTasks,
                        isTopThree
                    )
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
fun AiAutoPlanDialog(
    state: AiPlanDialogState,
    copy: TodoCopy,
    onGenerate: (hours: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var hours by remember(state.hoursAvailable) { mutableIntStateOf(state.hoursAvailable) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = navinColors.goldAccentStrong)
                Text(copy.aiAutoPlanTitle)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 6, 8).forEach { h ->
                        FilterChip(
                            selected = hours == h,
                            onClick = { hours = h },
                            label = { Text("${h}h") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            )
                        )
                    }
                }
                if (state.loading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = navinColors.goldAccentStrong)
                        Text(copy.aiAutoPlanLoading, style = MaterialTheme.typography.bodySmall)
                    }
                } else if (state.errorMessage != null) {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else if (state.planText.isNotBlank()) {
                    Text(state.planText, style = MaterialTheme.typography.bodyMedium)
                    if (state.modelUsed.isNotBlank()) {
                        Text("Via ${state.modelUsed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(hours) },
                enabled = !state.loading,
                colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
            ) {
                Text(if (state.planText.isBlank()) "Generate (${hours}h)" else "Regenerate (${hours}h)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
        }
    )
}

@Composable
fun AiGoalBreakdownDialog(
    state: AiBreakdownDialogState,
    copy: TodoCopy,
    onApply: (goal: TodoItemEntity, steps: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.aiBreakdownTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.goalItem?.let {
                    Text(it.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                when {
                    state.loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = navinColors.goldAccentStrong)
                            Text("Breaking goal into daily steps...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    state.errorMessage != null -> Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                    state.suggestedSteps.isNotEmpty() -> {
                        state.suggestedSteps.forEach { s ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("• $s", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                    else -> Text(state.summaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            val goal = state.goalItem
            if (goal != null && state.suggestedSteps.isNotEmpty()) {
                Button(
                    onClick = { onApply(goal, state.suggestedSteps) },
                    colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)
                ) {
                    Text(copy.aiBreakdownApply)
                }
            } else {
                TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
            }
        },
        dismissButton = {
            if (state.suggestedSteps.isNotEmpty()) {
                TextButton(onClick = onDismiss) { Text(copy.closeLabel) }
            }
        }
    )
}

@Composable
fun TodoQuickMcqDialog(
    state: TodoQuickMcqState,
    copy: TodoCopy,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var picked by remember(state.mcqs) { mutableStateOf(mapOf<Int, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(state.item?.title ?: copy.quickMcqButton) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    state.loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = navinColors.goldAccentStrong)
                            Text("Generating 3 quick MCQs...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    state.errorMessage != null -> Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                    else -> {
                        state.mcqs.forEachIndexed { idx, mcq ->
                            val ans = picked[idx]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${idx + 1}. ${mcq.question}", style = MaterialTheme.typography.titleSmall)
                                    mcq.options.forEachIndexed { oIdx, opt ->
                                        val letter = listOf("A", "B", "C", "D").getOrElse(oIdx) { "" }
                                        val isCorrect = mcq.correctOption.equals(letter, ignoreCase = true)
                                        OutlinedButton(
                                            onClick = { picked = picked + (idx to letter) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                if (ans == letter) 1.5.dp else 1.dp,
                                                when {
                                                    ans != null && isCorrect -> navinColors.successText
                                                    ans == letter && !isCorrect -> MaterialTheme.colorScheme.error
                                                    else -> navinColors.cardBorder
                                                }
                                            ),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("$letter) $opt", style = MaterialTheme.typography.bodySmall, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    if (ans != null && mcq.explanation.isNotBlank()) {
                                        Text("✓ ${mcq.correctOption}: ${mcq.explanation}", style = MaterialTheme.typography.bodySmall, color = navinColors.successText)
                                    }
                                }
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
