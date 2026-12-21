package com.example.ui.recall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.recall.BreakdownMode
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallUiState
import com.example.ui.theme.NavinTheme

@Composable
fun RecallStatsTab(
    state: RecallUiState,
    copy: RecallCopy,
    onShiftDate: (Long) -> Unit,
    onOpenDatePicker: () -> Unit,
    onOpenTimeline: () -> Unit,
    onShiftHeatmapMonth: (Int) -> Unit,
    onSetBreakdownMode: (BreakdownMode) -> Unit,
    onViewMoreMastery: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val selectedDay = state.selectedStatsEpochDay

    val daySessions = remember(state.sessions, selectedDay) {
        state.sessions.filter { it.dateEpochDay == selectedDay }
    }
    val studySessions = remember(daySessions) { daySessions.filter { !it.isBreak } }
    val breakSeconds = remember(daySessions) { daySessions.filter { it.isBreak }.sumOf { it.durationSeconds } }
    val focusSeconds = remember(studySessions) { studySessions.sumOf { it.durationSeconds } }
    val totalSeconds = focusSeconds + breakSeconds
    val longestSessionSec = remember(studySessions) { studySessions.maxOfOrNull { it.durationSeconds } ?: 0 }

    val hourlyMinutes = remember(studySessions) {
        val bins = IntArray(24)
        studySessions.forEach { s ->
            val h = s.hourOfDay.coerceIn(0, 23)
            bins[h] += (s.durationSeconds / 60).coerceAtLeast(if (s.durationSeconds > 0) 1 else 0)
        }
        bins
    }
    val peakHourMin = hourlyMinutes.maxOrNull() ?: 0
    val activeHours = hourlyMinutes.count { it > 0 }.coerceAtLeast(1)
    val avgHourMin = if (hourlyMinutes.any { it > 0 }) hourlyMinutes.sum() / activeHours else 0

    val heatmapBuckets = remember(state.heatmapYear, state.heatmapMonthZeroBased, state.sessions) {
        RecallScheduler.buildMonthlyHeatmap(state.heatmapYear, state.heatmapMonthZeroBased, state.sessions)
    }
    val monthlyTotalMinutes = remember(heatmapBuckets) { heatmapBuckets.sumOf { it.focusMinutes } }
    val leadingBlanks = remember(state.heatmapYear, state.heatmapMonthZeroBased) {
        RecallScheduler.monthFirstDayOfWeekMonZero(state.heatmapYear, state.heatmapMonthZeroBased)
    }

    val breakdownEntries = remember(studySessions, state.breakdownMode) {
        val grouped = when (state.breakdownMode) {
            BreakdownMode.CATEGORY -> studySessions.groupBy { it.category.ifBlank { "Focus" } }
            BreakdownMode.SUBJECT -> studySessions.groupBy { it.subject.ifBlank { "General Studies" } }
        }
        grouped.mapValues { (_, list) -> list.sumOf { it.durationSeconds } }
            .entries
            .sortedByDescending { it.value }
    }
    val breakdownTotal = breakdownEntries.sumOf { it.value }.coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Navigator + Calendar Picker button
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onShiftDate(-1L) },
                        modifier = Modifier.testTag("recall_stats_prev_day")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous date")
                    }
                    Text(
                        text = RecallScheduler.formatFullDate(selectedDay),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onShiftDate(1L) },
                            modifier = Modifier.testTag("recall_stats_next_day")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next date")
                        }
                        IconButton(
                            onClick = onOpenDatePicker,
                            modifier = Modifier.testTag("recall_stats_date_picker")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Pick date",
                                tint = navinColors.goldAccentStrong
                            )
                        }
                    }
                }
            }
        }

        // Focus Summary Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.focusSummaryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onNavyBanner
                        )
                        TextButton(
                            onClick = onOpenTimeline,
                            modifier = Modifier.testTag("recall_timeline_button")
                        ) {
                            Text(copy.timelineButton, color = navinColors.goldAccent)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMetric(copy.totalTimeLabel, RecallScheduler.formatDurationShort(focusSeconds), navinColors.goldAccent, navinColors.onNavyBanner)
                        SummaryMetric(copy.sessionsLabel, "${studySessions.size}", navinColors.onNavyBanner, navinColors.onNavyBanner)
                        SummaryMetric(copy.totalDurationLabel, RecallScheduler.formatDurationShort(totalSeconds), navinColors.onNavyBanner, navinColors.onNavyBanner)
                        SummaryMetric(copy.breaksLabel, RecallScheduler.formatDurationShort(breakSeconds), navinColors.onNavyBanner, navinColors.onNavyBanner)
                    }
                }
            }
        }

        // Hourly Activity Chart (0..24 hrs)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = copy.hourlyActivityTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val barColor = navinColors.goldAccentStrong
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val maxVal = hourlyMinutes.maxOrNull()?.coerceAtLeast(10) ?: 10
                        val count = 24
                        val gap = 4.dp.toPx()
                        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                        for (h in 0 until count) {
                            val x = h * (barWidth + gap)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            val v = hourlyMinutes[h]
                            if (v > 0) {
                                val bh = ((v.toFloat() / maxVal.toFloat()) * size.height).coerceAtLeast(6f)
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - bh),
                                    size = Size(barWidth, bh),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("6", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("12", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("18", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("24", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${copy.peakLabel}: ${peakHourMin}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${copy.avgLabel}: ${avgHourMin}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${copy.longestLabel}: ${RecallScheduler.formatDurationShort(longestSessionSec)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Monthly Activity Heatmap (Mon-Sun)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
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
                        Column {
                            Text(
                                text = copy.monthlyHeatmapTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${copy.monthlyTotalLabel}: ${RecallScheduler.formatDurationMinutes(monthlyTotalMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onShiftHeatmapMonth(-1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = RecallScheduler.formatMonthYear(state.heatmapYear, state.heatmapMonthZeroBased),
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(onClick = { onShiftHeatmapMonth(1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                    }

                    // Weekday headers
                    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayNames.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Grid rows
                    val totalCells = leadingBlanks + heatmapBuckets.size
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIdx = r * 7 + c - leadingBlanks
                                if (cellIdx in heatmapBuckets.indices) {
                                    val bucket = heatmapBuckets[cellIdx]
                                    val color = heatmapColorForMinutes(bucket.focusMinutes, navinColors.isDark)
                                    val textColor = if (bucket.focusMinutes >= 120) Color.White else MaterialTheme.colorScheme.onSurface
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${bucket.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }

                    // Color legend: 0m, 1-60m, 60-120m, 120-240m, 240m+
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeatmapLegendChip("0m", heatmapColorForMinutes(0, navinColors.isDark))
                        HeatmapLegendChip("1-60", heatmapColorForMinutes(30, navinColors.isDark))
                        HeatmapLegendChip("60-120", heatmapColorForMinutes(90, navinColors.isDark))
                        HeatmapLegendChip("120-240", heatmapColorForMinutes(180, navinColors.isDark))
                        HeatmapLegendChip("240+", heatmapColorForMinutes(260, navinColors.isDark))
                    }
                }
            }
        }

        // Focus Breakdown Card (Category / Subject toggle)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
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
                            text = copy.breakdownTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = state.breakdownMode == BreakdownMode.CATEGORY,
                                onClick = { onSetBreakdownMode(BreakdownMode.CATEGORY) },
                                label = { Text(copy.categoryToggle) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("recall_breakdown_category")
                            )
                            FilterChip(
                                selected = state.breakdownMode == BreakdownMode.SUBJECT,
                                onClick = { onSetBreakdownMode(BreakdownMode.SUBJECT) },
                                label = { Text(copy.subjectToggle) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("recall_breakdown_subject")
                            )
                        }
                    }

                    if (breakdownEntries.isEmpty()) {
                        Text(
                            text = copy.noSessionsYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        breakdownEntries.forEach { (label, seconds) ->
                            val frac = seconds.toFloat() / breakdownTotal.toFloat()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${RecallScheduler.formatDurationShort(seconds)} (${(frac * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac.coerceIn(0f, 1f) },
                                    color = navinColors.goldAccentStrong,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subject Mastery Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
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
                            text = copy.subjectMasteryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onViewMoreMastery,
                            modifier = Modifier.testTag("recall_mastery_view_more")
                        ) {
                            Text(copy.viewMoreLabel, color = navinColors.goldAccentStrong)
                        }
                    }

                    if (state.subjectMasteries.isEmpty()) {
                        Text(
                            text = copy.noTopicsFound,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.subjectMasteries.take(5).forEach { m ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${m.subject} — ${m.strengthPercent}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = "${m.strongTopics}/${m.totalTopics} ${copy.strongTopicsSuffix} • ${m.overdueCount} ${copy.overdueSuffix}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (m.overdueCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { m.strengthPercent / 100f },
                                    color = if (m.strengthPercent >= 70) navinColors.successText else navinColors.goldAccentStrong,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, valueColor: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor.copy(alpha = 0.78f)
        )
    }
}

@Composable
private fun HeatmapLegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun heatmapColorForMinutes(minutes: Int, isDark: Boolean): Color = when {
    minutes <= 0 -> if (isDark) Color(0xFF1A2942) else Color(0xFFEDF2F7)
    minutes < 60 -> Color(0xFFF6E4A7)
    minutes < 120 -> Color(0xFFEAB308)
    minutes < 240 -> Color(0xFF1A3158)
    else -> Color(0xFF0A192F)
}
