package com.example.ui.recall

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallUiState
import com.example.core.recall.TimerPresetEntity
import com.example.ui.theme.NavinTheme

@Composable
fun RecallFocusTab(
    state: RecallUiState,
    copy: RecallCopy,
    onStartTimer: (preset: TimerPresetEntity, subject: String, topicId: String, topicTitle: String) -> Unit,
    onPauseResume: () -> Unit,
    onStopAndSave: () -> Unit,
    onResetTimer: () -> Unit,
    onTogglePinPreset: (TimerPresetEntity) -> Unit,
    onDeletePreset: (TimerPresetEntity) -> Unit,
    onOpenNewTimerDialog: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val today = RecallScheduler.todayEpochDay()

    val todayFocusedSeconds = remember(state.sessions, today) {
        state.sessions
            .filter { !it.isBreak && it.dateEpochDay == today }
            .sumOf { it.durationSeconds }
    }
    val goalSeconds = (state.config.dailyGoalMinutes.coerceAtLeast(15) * 60)
    val goalProgress = (todayFocusedSeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)
    val motivation = when {
        todayFocusedSeconds <= 0 -> copy.dailyGoalMotivationZero
        goalProgress >= 1f -> copy.dailyGoalMotivationDone
        else -> copy.dailyGoalMotivationActive
    }

    val subjectOptions = remember(state.items) {
        (state.items.map { it.subject } + RecallScheduler.defaultSubjects).distinct()
    }
    var selectedSubject by remember(subjectOptions) {
        mutableStateOf(subjectOptions.firstOrNull().orEmpty().ifBlank { "General Studies" })
    }
    val matchingTopics = remember(state.items, selectedSubject) {
        state.items.filter { it.subject == selectedSubject }.take(8)
    }
    var selectedTopicId by remember(selectedSubject) { mutableStateOf("") }
    var selectedTopicTitle by remember(selectedSubject) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily Goal Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = RecallScheduler.formatDurationShort(todayFocusedSeconds),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.goldAccent
                            )
                            Text(
                                text = "${RecallScheduler.formatDurationShort(todayFocusedSeconds)} / ${RecallScheduler.formatDurationMinutes(state.config.dailyGoalMinutes)} ${copy.todayLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = navinColors.onNavyBanner.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = navinColors.goldAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.goldAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { goalProgress },
                        color = navinColors.goldAccent,
                        trackColor = navinColors.onNavyBanner.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Text(
                        text = motivation,
                        style = MaterialTheme.typography.bodySmall,
                        color = navinColors.onNavyBanner.copy(alpha = 0.82f)
                    )
                }
            }
        }

        // Active Running Timer Hero Card
        state.activeTimer?.let { active ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = navinColors.goldContainer),
                    border = BorderStroke(1.5.dp, navinColors.goldAccentStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recall_active_timer_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${active.preset.title} • ${active.subject}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onGoldContainer
                        )
                        if (active.topicTitle.isNotBlank()) {
                            Text(
                                text = active.topicTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = navinColors.onGoldContainer.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = RecallScheduler.formatTimerClock(active.displaySeconds),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPauseResume,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = navinColors.navyBanner,
                                    contentColor = navinColors.onNavyBanner
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("recall_timer_pause_resume")
                            ) {
                                Icon(
                                    imageVector = if (active.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (active.isRunning) copy.pauseLabel else copy.resumeLabel)
                            }
                            Button(
                                onClick = onStopAndSave,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = navinColors.successText,
                                    contentColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("recall_timer_stop_save")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy.stopAndLogLabel, maxLines = 1)
                            }
                            IconButton(
                                onClick = onResetTimer,
                                modifier = Modifier.testTag("recall_timer_reset")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = copy.resetLabel,
                                    tint = navinColors.onGoldContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subject & Optional Topic link chips for next timer session
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = copy.selectSubjectLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectOptions.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            )
                        )
                    }
                }
                if (matchingTopics.isNotEmpty()) {
                    Text(
                        text = copy.selectTopicOptional,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        matchingTopics.forEach { item ->
                            val selected = selectedTopicId == item.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) {
                                        selectedTopicId = ""
                                        selectedTopicTitle = ""
                                    } else {
                                        selectedTopicId = item.id
                                        selectedTopicTitle = item.title
                                    }
                                },
                                label = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        // 2-column Timer Preset Grid (built with Rows inside LazyColumn to avoid nested scrolling)
        val gridCardsCount = state.presets.size + 1 // +1 for "+ New Timer"
        val rowCount = (gridCardsCount + 1) / 2
        items(rowCount) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (col in 0..1) {
                    val idx = rowIndex * 2 + col
                    if (idx < state.presets.size) {
                        val preset = state.presets[idx]
                        TimerPresetCard(
                            preset = preset,
                            copy = copy,
                            modifier = Modifier.weight(1f),
                            onStart = {
                                onStartTimer(preset, selectedSubject, selectedTopicId, selectedTopicTitle)
                            },
                            onTogglePin = { onTogglePinPreset(preset) },
                            onDelete = { onDeletePreset(preset) }
                        )
                    } else if (idx == state.presets.size) {
                        NewTimerCard(
                            label = copy.newTimerTitle,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenNewTimerDialog
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerPresetCard(
    preset: TimerPresetEntity,
    copy: RecallCopy,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val typeLabel = if (preset.isCountdown) {
        "${preset.durationMinutes}m • ${copy.countdownLabel}"
    } else {
        copy.stopwatchLabel
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (preset.isPinned) 1.4.dp else 1.dp,
            color = if (preset.isPinned) navinColors.goldAccent else navinColors.cardBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (preset.category.equals("Break", ignoreCase = true)) {
                        navinColors.successBg
                    } else {
                        navinColors.goldContainer
                    }
                ) {
                    Text(
                        text = preset.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (preset.category.equals("Break", ignoreCase = true)) {
                            navinColors.successText
                        } else {
                            navinColors.onGoldContainer
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("recall_pin_${preset.id}")
                ) {
                    Icon(
                        imageVector = if (preset.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = copy.pinnedLabel,
                        tint = if (preset.isPinned) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(40.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = navinColors.navyBanner,
                        contentColor = navinColors.onNavyBanner
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("recall_start_preset_${preset.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copy.startLabel, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                if (!preset.isDefault) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = copy.deleteLabel,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewTimerCard(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val navinColors = NavinTheme.colors
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, navinColors.goldAccentStrong),
        modifier = modifier
            .height(178.dp)
            .testTag("recall_new_timer_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = label,
                tint = navinColors.goldAccentStrong,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = navinColors.goldAccentStrong
            )
        }
    }
}
