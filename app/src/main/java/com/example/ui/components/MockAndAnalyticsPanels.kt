package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ExamTrack
import com.example.core.specialists.MockTestAgent
import com.example.core.specialists.MockTestDoc
import com.example.core.specialists.SpecialistsUiState
import com.example.ui.theme.NavinTheme
import java.util.Locale

@Composable
fun MockTestLivePanel(
    state: SpecialistsUiState,
    examTrack: ExamTrack,
    onGenerateAndStart: (Int, String) -> Unit,
    onStartSaved: (MockTestDoc) -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onToggleMark: (Int) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExitRunner: () -> Unit,
    onClearReview: () -> Unit,
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var selectedCount by remember { mutableIntStateOf(25) }
    var selectedDifficulty by remember { mutableStateOf("medium") }
    val scheme = remember(examTrack) {
        when (examTrack) {
            ExamTrack.UPSC_CSE -> "+2.0 / -0.66"
            ExamTrack.GPSC_1_2, ExamTrack.DYSO, ExamTrack.STI -> "+1.0 / -0.30"
            ExamTrack.TALATI, ExamTrack.CLERK, ExamTrack.GSSSB, ExamTrack.CCE -> "+1.0 / -0.33"
            ExamTrack.PSI, ExamTrack.FOREST_GUARD -> "+1.0 / -0.25"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        val activeTest = state.activeMockTest
        if (activeTest != null) {
            // LIVE EXAM RUNNER
            val questions = remember(activeTest) { activeTest.parsedQuestions() }
            val qIdx = state.activeMockQuestionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
            val currentQ = questions.getOrNull(qIdx)
            val totalSeconds = activeTest.durationMinutes * 60
            val remainingSec = (totalSeconds - state.mockSecondsElapsed).coerceAtLeast(0)
            val formattedTime = String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeTest.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Q ${qIdx + 1}/${questions.size} • +${activeTest.positiveMarks} / -${activeTest.negativeMarks}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = navinColors.navyBanner) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = navinColors.goldAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(formattedTime, style = MaterialTheme.typography.labelMedium, color = navinColors.onNavyBanner)
                            }
                        }
                    }

                    // Question palette strip
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        questions.forEachIndexed { idx, _ ->
                            val answered = state.activeMockAnswers.containsKey(idx)
                            val marked = idx in state.activeMockMarked
                            val isCurrent = idx == qIdx
                            val bg = when {
                                isCurrent -> navinColors.navyBanner
                                marked -> navinColors.goldContainer
                                answered -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val fg = if (isCurrent) navinColors.onNavyBanner else MaterialTheme.colorScheme.onSurface
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable { onGoToQuestion(idx) }
                                    .testTag("mock_palette_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = fg)
                            }
                        }
                    }

                    if (currentQ != null) {
                        Text(
                            text = "${currentQ.subject} • ${currentQ.question}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        val selectedLetter = state.activeMockAnswers[qIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentQ.options.forEachIndexed { oIdx, opt ->
                                val letter = listOf("A", "B", "C", "D").getOrElse(oIdx) { "?" }
                                val isSel = selectedLetter == letter
                                Surface(
                                    onClick = { onSelectAnswer(qIdx, letter) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) navinColors.goldAccent else navinColors.cardBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("mock_opt_$letter")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OptionBadge(letter = letter, highlighted = isSel)
                                        Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onGoToQuestion(qIdx - 1) },
                                enabled = qIdx > 0,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Prev") }

                            IconButton(
                                onClick = { onToggleMark(qIdx) },
                                modifier = Modifier.size(48.dp).testTag("mock_mark_button")
                            ) {
                                Icon(
                                    imageVector = if (qIdx in state.activeMockMarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Mark for review",
                                    tint = navinColors.goldAccentStrong
                                )
                            }

                            OutlinedButton(
                                onClick = { onGoToQuestion(qIdx + 1) },
                                enabled = qIdx < questions.lastIndex,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Next") }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onExitRunner,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Exit") }
                        Button(
                            onClick = onSubmit,
                            enabled = !state.isSubmittingMock,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner, contentColor = navinColors.onNavyBanner),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mock_submit_button")
                        ) {
                            if (state.isSubmittingMock) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = navinColors.onNavyBanner, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Submit Test")
                            }
                        }
                    }
                }
            }
            return
        }

        // POST-TEST REVIEW CARD
        val review = state.lastScoredResult
        if (review != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, navinColors.goldAccent)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Scored Result • ${review.attempt.testTitle}", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMiniTile("Score", "${review.attempt.rawScore}/${review.attempt.maxScore}", Modifier.weight(1f))
                        StatMiniTile("Accuracy", "${review.attempt.accuracyPercent}%", Modifier.weight(1f))
                        StatMiniTile("Right", "${review.attempt.correctCount}", Modifier.weight(1f))
                        StatMiniTile("Wrong", "${review.attempt.wrongCount}", Modifier.weight(1f))
                    }
                    Text(
                        text = "Skipped: ${review.attempt.skippedCount} • Total time: ${review.attempt.totalTimeSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = navinColors.cardBorder)
                    var reviewFilter by remember(review.attempt.id) { mutableStateOf("all") }
                    val filteredAnswers = remember(review.answers, reviewFilter) {
                        when (reviewFilter) {
                            "wrong" -> review.answers.filter { it.resultStatus == "wrong" }
                            "skipped" -> review.answers.filter { it.resultStatus == "skipped" }
                            "marked" -> review.answers.filter { it.markedForReview }
                            else -> review.answers
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "All (${review.answers.size})",
                            "wrong" to "Wrong (${review.answers.count { it.resultStatus == "wrong" }})",
                            "skipped" to "Skipped (${review.answers.count { it.resultStatus == "skipped" }})",
                            "marked" to "Marked (${review.answers.count { it.markedForReview }})"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = reviewFilter == key,
                                onClick = { reviewFilter = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("mock_review_filter_$key")
                            )
                        }
                    }
                    val matchingTest = state.mockTests.find { it.id == review.attempt.testId }
                    val qMap = matchingTest?.parsedQuestions()?.associateBy { it.index }.orEmpty()
                    if (filteredAnswers.isEmpty()) {
                        Text(
                            text = "No questions match this filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredAnswers.forEach { ans ->
                            val q = qMap[ans.questionIndex]
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Q${ans.questionIndex + 1} [${ans.resultStatus.uppercase()}] (${ans.timeSpentSeconds}s) • Selected: ${ans.selectedOption.ifBlank { "---" }} | Correct: ${ans.correctOption}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (ans.resultStatus) {
                                        "correct" -> MaterialTheme.colorScheme.primary
                                        "wrong" -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (q != null) {
                                    Text(q.question, style = MaterialTheme.typography.bodySmall)
                                    if (q.explanation.isNotBlank()) {
                                        Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onClearReview,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Back to Mock Test Setup") }
                }
            }
        }

        // SETUP CARD
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Mock Test (${examTrack.shortCode})", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Marking scheme: $scheme • Generates unique batches of 10 with no truncation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(25, 50, 100).forEach { count ->
                        FilterChip(
                            selected = selectedCount == count,
                            onClick = { selectedCount = count },
                            label = { Text("$count Qs") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            ),
                            modifier = Modifier.testTag("mock_count_$count")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("easy", "medium", "hard").forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text(diff.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.testTag("mock_diff_$diff")
                        )
                    }
                }
                if (state.isGeneratingMock) {
                    val progress = if (state.mockGenTarget > 0) {
                        state.mockGenGenerated.toFloat() / state.mockGenTarget.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "Generated ${state.mockGenGenerated} / ${state.mockGenTarget} questions...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onGenerateAndStart(selectedCount, selectedDifficulty) },
                    enabled = !state.isGeneratingMock,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mock_generate_button")
                ) {
                    if (state.isGeneratingMock) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating Mock Paper...")
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate & Start $selectedCount-Q Test")
                    }
                }
            }
        }

        // SAVED TESTS LIST
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saved Mock Tests (${state.mockTests.size})", style = MaterialTheme.typography.titleMedium)
                if (state.mockTests.isEmpty()) {
                    Text("--- No saved mock tests yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.mockTests.forEach { t ->
                        Surface(
                            onClick = { onStartSaved(t) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${t.questionCount} Qs • ${t.durationMinutes} min • +${t.positiveMarks}/-${t.negativeMarks} • ${t.difficulty}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Start test", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsLivePanel(
    state: SpecialistsUiState,
    onSelectPeriod: (String) -> Unit,
    onSaveReport: () -> Unit,
    onRefresh: () -> Unit,
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val comp = state.analyticsComputation
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = navinColors.goldAccentStrong
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Performance Analytics", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("analytics_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh analytics")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("overall" to "Overall", "weekly" to "7 Days", "monthly" to "30 Days").forEach { (key, label) ->
                        FilterChip(
                            selected = state.analyticsPeriod == key,
                            onClick = { onSelectPeriod(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            ),
                            modifier = Modifier.testTag("analytics_period_$key")
                        )
                    }
                }

                val hasData = (comp?.report?.attemptsAnalyzed ?: 0) > 0
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Attempts", if (hasData) "${comp!!.report.attemptsAnalyzed}" else "---", Modifier.weight(1f))
                    StatMiniTile("Accuracy", if (hasData) "${comp!!.report.overallAccuracy}%" else "---", Modifier.weight(1f))
                    StatMiniTile("Avg s/Q", if (hasData) "${comp!!.report.avgSecondsPerQuestion}" else "---", Modifier.weight(1f))
                    StatMiniTile(
                        "Trend",
                        comp?.improvementDeltaPercent?.let { "${if (it >= 0) "+" else ""}$it%" } ?: "---",
                        Modifier.weight(1f)
                    )
                }

                if (!hasData) {
                    Text(
                        text = comp?.summaryText ?: "--- Complete a mock test to view real performance metrics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val stats = comp!!.subjectStats
                    Text("Subject Accuracy Breakdown", style = MaterialTheme.typography.labelLarge)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        val barCount = stats.size.coerceAtLeast(1)
                        val gap = 16f
                        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(16f)
                        stats.forEachIndexed { idx, stat ->
                            val x = idx * (barWidth + gap)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            val frac = (stat.accuracyPercent / 100.0).coerceIn(0.0, 1.0).toFloat()
                            val barH = size.height * frac
                            drawRoundRect(
                                color = if (stat.accuracyPercent >= 75.0) primaryColor else goldColor,
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stats.forEach { stat ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                                Text(
                                    text = "${stat.subject}: ${stat.accuracyPercent}% (${stat.correct}/${stat.attempted})",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (comp.report.weakTopics.isNotEmpty()) {
                        Text("Weak Areas (< 60%)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            comp.report.weakTopics.forEach { topic ->
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                                    Text(topic, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }

                    if (comp.report.strongTopics.isNotEmpty()) {
                        Text("Strong Areas (>= 75%)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            comp.report.strongTopics.forEach { topic ->
                                Surface(shape = RoundedCornerShape(50), color = navinColors.goldContainer) {
                                    Text(topic, style = MaterialTheme.typography.labelSmall, color = navinColors.onGoldContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }

                    comp.report.recommendedRevision.forEach { rec ->
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                            Text(rec, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    OutlinedButton(
                        onClick = onSaveReport,
                        enabled = !state.isSavingReport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analytics_save_report_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.isSavingReport) "Saving Report..." else "Save Snapshot Report to Firestore")
                    }
                }
            }
        }
    }
}
