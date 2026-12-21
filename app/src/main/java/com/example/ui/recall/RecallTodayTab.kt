package com.example.ui.recall

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallItemEntity
import com.example.core.recall.RecallRating
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallUiState
import com.example.core.recall.TodayFilter
import com.example.ui.theme.NavinTheme

@Composable
fun RecallTodayTab(
    state: RecallUiState,
    language: AppLanguage,
    copy: RecallCopy,
    onShiftDate: (Long) -> Unit,
    onOpenCountdownSettings: () -> Unit,
    onSelectFilter: (TodayFilter) -> Unit,
    onOpenPlan: () -> Unit,
    onRateItem: (RecallItemEntity, RecallRating) -> Unit,
    onTriggerAiQuiz: (RecallItemEntity) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    val navinColors = NavinTheme.colors
    val today = RecallScheduler.todayEpochDay()
    val selectedDay = state.selectedTodayEpochDay

    val todayItems = remember(state.items, selectedDay) {
        state.items.filter { it.nextDueEpochDay == selectedDay }
    }
    val missedItems = remember(state.items, today) {
        state.items.filter { it.nextDueEpochDay < today }
    }
    val upcomingItems = remember(state.items, selectedDay) {
        state.items.filter { it.nextDueEpochDay > selectedDay }
    }
    val completedTodayCount = remember(state.items, today) {
        state.items.count { it.lastReviewedEpochDay == today }
    }

    val visibleItems = when (state.todayFilter) {
        TodayFilter.TODAY -> todayItems
        TodayFilter.MISSED -> missedItems
        TodayFilter.UPCOMING -> upcomingItems
    }

    val totalPlanned = if (state.todayFilter == TodayFilter.TODAY) {
        todayItems.size + completedTodayCount
    } else {
        visibleItems.size
    }
    val totalDone = if (state.todayFilter == TodayFilter.TODAY) completedTodayCount else 0
    val totalEstMinutes = visibleItems.sumOf { it.estimatedMinutes }

    val grouped = remember(visibleItems) {
        visibleItems.groupBy { it.subject.ifBlank { "General Studies" } }.toSortedMap()
    }
    val expandedSubjects = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Streak + Date Selector + Exam Countdown Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Daily Study Streak
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = navinColors.goldAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Study streak",
                                tint = navinColors.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.streakDays}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.onNavyBanner
                            )
                        }
                    }

                    // Date selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onShiftDate(-1L) },
                            modifier = Modifier.testTag("recall_date_prev")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = navinColors.onNavyBanner
                            )
                        }
                        Text(
                            text = RecallScheduler.formatShortDate(selectedDay),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = navinColors.onNavyBanner
                        )
                        IconButton(
                            onClick = { onShiftDate(1L) },
                            modifier = Modifier.testTag("recall_date_next")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = navinColors.onNavyBanner
                            )
                        }
                    }

                    // Exam Countdown Badge (tappable to configure in Settings)
                    Surface(
                        onClick = onOpenCountdownSettings,
                        shape = RoundedCornerShape(12.dp),
                        color = navinColors.goldAccent,
                        modifier = Modifier.testTag("recall_countdown_badge")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = RecallScheduler.formatCountdownBadge(state.config.examDateEpochDay, today),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.navyBanner
                            )
                        }
                    }
                }
            }
        }

        // Filter Pills + Plan button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecallFilterPill(
                    label = copy.filterToday,
                    badgeCount = todayItems.size,
                    selected = state.todayFilter == TodayFilter.TODAY,
                    onClick = { onSelectFilter(TodayFilter.TODAY) },
                    testTag = "recall_filter_today"
                )
                RecallFilterPill(
                    label = copy.filterMissed,
                    badgeCount = missedItems.size,
                    selected = state.todayFilter == TodayFilter.MISSED,
                    isAlert = missedItems.isNotEmpty(),
                    onClick = { onSelectFilter(TodayFilter.MISSED) },
                    testTag = "recall_filter_missed"
                )
                RecallFilterPill(
                    label = copy.filterUpcoming,
                    badgeCount = upcomingItems.size,
                    selected = state.todayFilter == TodayFilter.UPCOMING,
                    onClick = { onSelectFilter(TodayFilter.UPCOMING) },
                    testTag = "recall_filter_upcoming"
                )
                OutlinedButton(
                    onClick = onOpenPlan,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("recall_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = navinColors.goldAccentStrong
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(copy.planButton, color = navinColors.goldAccentStrong, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Summary row: completed/total and est study time
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$totalDone/$totalPlanned",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = navinColors.goldAccentStrong
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = RecallScheduler.formatDurationMinutes(totalEstMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = copy.allCaughtUpTitle,
                            tint = navinColors.successText,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = copy.allCaughtUpTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = copy.allCaughtUpBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(grouped.entries.toList(), key = { it.key }) { (subject, subjectItems) ->
                val isExpanded = expandedSubjects[subject] ?: true
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedSubjects[subject] = !isExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = navinColors.goldContainer
                            ) {
                                Text(
                                    text = "${subjectItems.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = navinColors.onGoldContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                subjectItems.forEachIndexed { idx, item ->
                                    if (idx > 0) HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))
                                    RecallItemCardRow(
                                        item = item,
                                        todayEpochDay = today,
                                        language = language,
                                        copy = copy,
                                        onRate = { rating -> onRateItem(item, rating) },
                                        onAiQuiz = { onTriggerAiQuiz(item) },
                                        onDelete = { onDeleteItem(item.id) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecallFilterPill(
    label: String,
    badgeCount: Int,
    selected: Boolean,
    isAlert: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val navinColors = NavinTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = when {
            selected -> navinColors.navyBanner
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) navinColors.goldAccent else navinColors.cardBorder
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) navinColors.onNavyBanner else MaterialTheme.colorScheme.onSurface
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                selected -> navinColors.goldAccent
                                isAlert -> MaterialTheme.colorScheme.errorContainer
                                else -> navinColors.goldContainer
                            }
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            selected -> navinColors.navyBanner
                            isAlert -> MaterialTheme.colorScheme.onErrorContainer
                            else -> navinColors.onGoldContainer
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecallItemCardRow(
    item: RecallItemEntity,
    todayEpochDay: Long,
    language: AppLanguage,
    copy: RecallCopy,
    onRate: (RecallRating) -> Unit,
    onAiQuiz: () -> Unit,
    onDelete: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val isOverdue = item.nextDueEpochDay < todayEpochDay
    val pagesText = if (item.pagesCount > 0) "${item.pagesCount} ${copy.pagesSuffix}" else copy.noPages
    val dueText = RecallScheduler.formatRelativeDue(item.nextDueEpochDay, todayEpochDay, language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Revision level badge R1..R5
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = navinColors.goldContainer,
                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "R${item.revisionLevel.coerceIn(1, 5)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onGoldContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$pagesText • ${item.estimatedMinutes} ${copy.minSuffix} • $dueText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // AI Sparkle instant 2-3 MCQ active recall quiz button
            IconButton(
                onClick = onAiQuiz,
                modifier = Modifier.testTag("recall_ai_sparkle_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = copy.aiQuizButton,
                    tint = navinColors.goldAccentStrong,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("recall_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = copy.deleteLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Rating buttons: Hard (+1d), Medium, Easy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onRate(RecallRating.HARD) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("recall_rate_hard_${item.id}")
            ) {
                Text(
                    text = copy.rateHard,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
            }
            FilledTonalButton(
                onClick = { onRate(RecallRating.MEDIUM) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = navinColors.goldContainer,
                    contentColor = navinColors.onGoldContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("recall_rate_medium_${item.id}")
            ) {
                Text(
                    text = copy.rateMedium,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
            FilledTonalButton(
                onClick = { onRate(RecallRating.EASY) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = navinColors.successBg,
                    contentColor = navinColors.successText
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("recall_rate_easy_${item.id}")
            ) {
                Text(
                    text = copy.rateEasy,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}
