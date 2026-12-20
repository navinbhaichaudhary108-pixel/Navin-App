package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppCopy
import com.example.ui.theme.NavinTheme
import kotlinx.coroutines.delay

@Composable
fun McqLayoutPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
    var statementMode by remember { mutableStateOf(false) }
    var selectedOption by remember { mutableIntStateOf(-1) }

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
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !statementMode,
                    onClick = { statementMode = false },
                    label = { Text(copy.mcqStandardLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = navinColors.goldContainer,
                        selectedLabelColor = navinColors.onGoldContainer
                    )
                )
                FilterChip(
                    selected = statementMode,
                    onClick = { statementMode = true },
                    label = { Text(copy.mcqStatementLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = navinColors.goldContainer,
                        selectedLabelColor = navinColors.onGoldContainer
                    )
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (statementMode) "1. ${copy.missingValue}\n2. ${copy.missingValue}" else "Q. ${copy.missingValue}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Clean A, B, C, D badges — NO redundant bullets!
            listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                McqOptionRow(
                    letter = letter,
                    text = copy.missingValue,
                    selected = selectedOption == idx,
                    onClick = { selectedOption = idx },
                    modifier = Modifier.testTag("mcq_option_$letter")
                )
            }

            HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${copy.mcqExplanationLabel}: ${copy.missingValue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = navinColors.goldAccentStrong,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MockTestLayoutPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var currentQuestion by remember { mutableIntStateOf(1) }
    val markedSet = remember { mutableStateListOf<Int>() }

    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            seconds += 1
        }
    }

    val mins = (seconds / 60).toString().padStart(2, '0')
    val secs = (seconds % 60).toString().padStart(2, '0')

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = navinColors.goldAccentStrong)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copy.mockTimerLabel, style = MaterialTheme.typography.titleSmall)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = navinColors.navyBanner
                ) {
                    Text(
                        text = "$mins:$secs",
                        style = MaterialTheme.typography.titleMedium,
                        color = navinColors.goldAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Symmetric action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { running = !running },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mock_timer_toggle")
                ) {
                    Icon(
                        imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (running) copy.mockPauseLabel else copy.mockStartLabel)
                }
                OutlinedButton(
                    onClick = {
                        running = false
                        seconds = 0
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mock_timer_reset")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(copy.mockResetLabel)
                }
            }

            Text(
                text = "${copy.mockPaletteLabel} (#$currentQuestion)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 4x5 question palette grid (1..20)
            (1..20).chunked(5).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { num ->
                        val isCurrent = num == currentQuestion
                        val isMarked = num in markedSet
                        Surface(
                            onClick = { currentQuestion = num },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isCurrent -> navinColors.navyBanner
                                isMarked -> navinColors.goldContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isCurrent || isMarked) navinColors.goldAccent else navinColors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = num.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) navinColors.goldAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Symmetric navigation controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { if (currentQuestion > 1) currentQuestion -= 1 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(copy.mockPrevLabel, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (currentQuestion in markedSet) markedSet.remove(currentQuestion)
                        else markedSet.add(currentQuestion)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, navinColors.goldAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(copy.mockMarkLabel, maxLines = 1)
                }
                Button(
                    onClick = { if (currentQuestion < 20) currentQuestion += 1 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(copy.mockNextLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun AnalyticsCanvasPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
    val gridColor = navinColors.cardBorder
    val accentColor = navinColors.goldAccent

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsStatTile(copy.analyticsAccuracyLabel, copy.missingValue, Modifier.weight(1f))
            AnalyticsStatTile(copy.analyticsSpeedLabel, copy.missingValue, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsStatTile(copy.analyticsWeakAreasLabel, copy.missingValue, Modifier.weight(1f))
            AnalyticsStatTile(copy.analyticsStreakLabel, copy.missingValue, Modifier.weight(1f))
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "${copy.analyticsAccuracyLabel} • ${copy.missingValue}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        for (i in 0..4) {
                            val y = (size.height / 4f) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.5f,
                                pathEffect = dash
                            )
                        }
                        // Baseline indicator only (no fake data points)
                        drawLine(
                            color = accentColor.copy(alpha = 0.65f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 3f
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = navinColors.pendingBg,
                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = copy.missingValue,
                            style = MaterialTheme.typography.titleMedium,
                            color = navinColors.pendingText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StudyPlannerPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
    var weekly by remember { mutableStateOf(false) }
    val slots = if (weekly) listOf("MON", "TUE", "WED", "THU", "FRI", "SAT") else listOf("06:00", "09:00", "14:00", "19:00")

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = !weekly, onClick = { weekly = false }, label = { Text(copy.plannerDailyLabel) })
                FilterChip(selected = weekly, onClick = { weekly = true }, label = { Text(copy.plannerWeeklyLabel) })
            }
            slots.forEach { slot ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(slot, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(copy.missingValue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun PdfLibraryPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = navinColors.goldAccentStrong)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copy.pdfCountLabel, style = MaterialTheme.typography.titleSmall)
                }
                Text(copy.missingValue, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            OutlinedButton(
                onClick = {},
                enabled = false,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(copy.pdfUploadCta)
            }
        }
    }
}

@Composable
fun PrintableNotesPreview(copy: AppCopy) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = navinColors.goldAccentStrong)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copy.notesPrintLayoutLabel, style = MaterialTheme.typography.titleSmall)
                }
                Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = navinColors.cardBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(copy.missingValue, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(copy.missingValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
