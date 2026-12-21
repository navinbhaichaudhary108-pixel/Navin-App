package com.example.ui.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.recall.RecallScheduler
import com.example.core.todo.TodoEnergyLevel
import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoItemEntity
import com.example.core.todo.TodoLogic
import com.example.core.todo.TodoPriority
import com.example.core.todo.TodoRepeatRule
import com.example.ui.theme.NavinTheme
import java.util.Locale

@Composable
fun TodoSummaryBanner(
    completedCount: Int,
    totalCount: Int,
    streakDays: Int,
    estMinutes: Int,
    countdownBadge: String,
    copy: TodoCopy
) {
    val navinColors = NavinTheme.colors
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val pct = (progress * 100).toInt()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$completedCount/$totalCount ${copy.completedSuffix} • $pct%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = navinColors.onNavyBanner
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = navinColors.goldAccent
                ) {
                    Text(
                        text = countdownBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = navinColors.navyBanner,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = navinColors.goldAccent,
                trackColor = navinColors.onNavyBanner.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = navinColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$streakDays streak",
                        style = MaterialTheme.typography.labelLarge,
                        color = navinColors.onNavyBanner.copy(alpha = 0.9f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Estimated time",
                        tint = navinColors.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = RecallScheduler.formatDurationMinutes(estMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = navinColors.onNavyBanner.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
fun TopThreeHighlightCard(
    items: List<TodoItemEntity>,
    copy: TodoCopy,
    onToggleComplete: (TodoItemEntity) -> Unit,
    onUnpin: (TodoItemEntity) -> Unit,
    onStartFocus: (TodoItemEntity) -> Unit
) {
    val navinColors = NavinTheme.colors
    if (items.isEmpty()) return

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = navinColors.goldContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.8.dp, navinColors.goldAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("todo_top_three_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = navinColors.goldAccentStrong,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.topThreeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = navinColors.onGoldContainer
                    )
                    Text(
                        text = copy.topThreeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = navinColors.onGoldContainer.copy(alpha = 0.8f)
                    )
                }
            }
            items.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = navinColors.goldAccent.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isCompleted,
                        onCheckedChange = { onToggleComplete(item) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = navinColors.navyBanner,
                            checkmarkColor = navinColors.goldAccent
                        )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.subjectTag} • ${item.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onStartFocus(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = copy.focusButton,
                            tint = navinColors.navyBanner
                        )
                    }
                    IconButton(onClick = { onUnpin(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Unpin Top 3",
                            tint = navinColors.goldAccentStrong
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodoTaskCard(
    item: TodoItemEntity,
    copy: TodoCopy,
    onToggleComplete: () -> Unit,
    onToggleTopThree: () -> Unit,
    onToggleSubTask: (String) -> Unit,
    onStartFocus: () -> Unit,
    onAiBreakdown: () -> Unit,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onToggleComplete()
                false // Reset cleanly after toggling complete state
            } else {
                false
            }
        }
    )

    val priorityColor = when (item.priorityEnum) {
        TodoPriority.HIGH -> Color(0xFFC62828)
        TodoPriority.MEDIUM -> navinColors.goldAccentStrong
        TodoPriority.LOW -> Color(0xFF1565C0)
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(navinColors.successBg)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Complete task",
                    tint = navinColors.successText
                )
            }
        }
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (item.isCompleted) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            border = BorderStroke(
                width = if (item.isTopThree) 1.5.dp else 1.dp,
                color = if (item.isTopThree) navinColors.goldAccent else navinColors.cardBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("todo_card_${item.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = item.isCompleted,
                        onCheckedChange = { onToggleComplete() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = navinColors.successText,
                            checkmarkColor = Color.White
                        )
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.notes.isNotBlank()) {
                            Text(
                                text = item.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MiniBadge(priorityLabel(item.priorityEnum), priorityColor.copy(alpha = 0.14f), priorityColor)
                            MiniBadge(
                                text = item.subjectTag,
                                bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                fg = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            MiniBadge(
                                text = item.category,
                                bg = navinColors.goldContainer,
                                fg = navinColors.onGoldContainer
                            )
                            MiniBadge(
                                text = if (item.energyEnum == TodoEnergyLevel.HIGH_FOCUS) "⚡ ${copy.highFocusLabel}" else copy.lightEnergyLabel,
                                bg = MaterialTheme.colorScheme.surfaceVariant,
                                fg = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.scheduledTime.isNotBlank()) {
                                MiniBadge(item.scheduledTime, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (item.reminderTime.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(6.dp), color = navinColors.goldContainer.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(11.dp), tint = navinColors.onGoldContainer)
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(item.reminderTime, style = MaterialTheme.typography.labelSmall, color = navinColors.onGoldContainer)
                                    }
                                }
                            }
                            if (item.repeatEnum != TodoRepeatRule.NONE) {
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(repeatLabel(item.repeatEnum), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (item.linkedRecallId.isNotBlank()) {
                                MiniBadge("Recall ✓", navinColors.successBg, navinColors.successText)
                            }
                        }
                    }
                    if (item.horizonEnum == TodoHorizon.DAILY) {
                        IconButton(onClick = onToggleTopThree) {
                            Icon(
                                imageVector = if (item.isTopThree) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Pin to Top 3",
                                tint = if (item.isTopThree) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Checkable sub-tasks
                val subs = item.subTasks
                AnimatedVisibility(visible = subs.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        subs.forEach { st ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleSubTask(st.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = st.isDone,
                                    onCheckedChange = { onToggleSubTask(st.id) }
                                )
                                Text(
                                    text = st.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (st.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Action Row: Focus Timer bridge, AI Breakdown (for Weekly/Monthly/Yearly), Edit, Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onStartFocus,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = navinColors.navyBanner,
                            contentColor = navinColors.onNavyBanner
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("todo_focus_${item.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${copy.focusButton} • ${item.estimatedMinutes}m", style = MaterialTheme.typography.labelMedium)
                    }

                    if (item.horizonEnum != TodoHorizon.DAILY) {
                        OutlinedButton(
                            onClick = onAiBreakdown,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("todo_ai_breakdown_${item.id}")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = navinColors.goldAccentStrong)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(copy.aiBreakdownButton, style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = copy.deleteLabel,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TodoTimelineBlockList(
    items: List<TodoItemEntity>,
    copy: TodoCopy,
    onToggleComplete: (TodoItemEntity) -> Unit,
    onStartFocus: (TodoItemEntity) -> Unit
) {
    val navinColors = NavinTheme.colors
    val byHour = items.groupBy { TodoLogic.scheduledHour(it.scheduledTime, it.timeSlotEnum) }.toSortedMap()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (6..22).forEach { hour ->
            val hourItems = byHour[hour].orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = String.format(Locale.ENGLISH, "%02d:00", hour),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hourItems.isNotEmpty()) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .width(56.dp)
                        .padding(top = 8.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hourItems.isEmpty()) {
                        HorizontalDivider(
                            color = navinColors.cardBorder.copy(alpha = 0.55f),
                            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                        )
                    } else {
                        hourItems.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (t.isTopThree) navinColors.goldContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (t.isTopThree) navinColors.goldAccent else navinColors.cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = t.isCompleted,
                                        onCheckedChange = { onToggleComplete(t) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = t.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${t.subjectTag} • ${t.estimatedMinutes}m • ${t.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onStartFocus(t) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = copy.focusButton, tint = navinColors.navyBanner)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
