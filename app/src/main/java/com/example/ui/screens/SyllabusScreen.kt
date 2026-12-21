package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.SyllabusData
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.model.NavinUiState
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.theme.NavinTheme

@Composable
fun SyllabusScreen(
    state: NavinUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onToggleNanoTopic: (String) -> Unit,
    onAddTopicToRecall: (subject: String, topic: String) -> Unit = { _, _ -> }
) {
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    val expandedSubjects = remember { mutableStateMapOf<String, Boolean>("polity" to true) }
    val expandedTopics = remember { mutableStateMapOf<String, Boolean>("polity_const" to true) }
    val expandedMicros = remember { mutableStateMapOf<String, Boolean>("polity_fr" to true) }

    val totalNano = SyllabusData.totalNanoTopics
    val completedCount = state.completedNanoTopics.size
    val overallProgress = if (totalNano > 0) completedCount.toFloat() / totalNano.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.syllabusScreenSubtitle,
            onLanguageClick = onOpenLanguageSheet,
            onThemeToggleClick = onCycleTheme,
            onNotificationClick = onOpenNotifications,
            onMenuClick = onOpenMenu
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Overall Progress Banner
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = copy.syllabusScreenTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = navinColors.onNavyBanner
                                    )
                                    Text(
                                        text = examTrackDisplayName(state.examTrack, state.language),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = navinColors.goldAccent
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = navinColors.goldAccent.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = if (completedCount == 0) copy.missingValue else "${(overallProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = navinColors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { overallProgress },
                                color = navinColors.goldAccent,
                                trackColor = navinColors.onNavyBanner.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${copy.syllabusCompletedLabel}: $completedCount / $totalNano",
                                style = MaterialTheme.typography.labelSmall,
                                color = navinColors.onNavyBanner.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // 4-Level Expandable Hierarchy: Subject -> Topic -> Micro -> Nano
                items(SyllabusData.subjects, key = { it.id }) { subject ->
                    val subjectNanoIds = remember(subject) { subject.allNanoIds() }
                    val subjectDone = subjectNanoIds.count { it in state.completedNanoTopics }
                    val subjectProgress = if (subjectNanoIds.isNotEmpty()) subjectDone.toFloat() / subjectNanoIds.size else 0f
                    val isSubjectExpanded = expandedSubjects[subject.id] == true

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("syllabus_subject_${subject.id}")
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedSubjects[subject.id] = !isSubjectExpanded }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subject.label(state.language),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { subjectProgress },
                                        color = navinColors.goldAccent,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "$subjectDone/${subjectNanoIds.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (isSubjectExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = isSubjectExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                    subject.topics.forEach { topic ->
                                        val isTopicExpanded = expandedTopics[topic.id] == true
                                        HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandedTopics[topic.id] = !isTopicExpanded }
                                                .padding(vertical = 10.dp, horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = topic.label(state.language),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (isTopicExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        AnimatedVisibility(visible = isTopicExpanded) {
                                            Column(modifier = Modifier.padding(start = 10.dp, bottom = 8.dp)) {
                                                topic.microTopics.forEach { micro ->
                                                    val isMicroExpanded = expandedMicros[micro.id] == true
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 3.dp)
                                                    ) {
                                                        Column {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable { expandedMicros[micro.id] = !isMicroExpanded }
                                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = micro.label(state.language),
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                IconButton(
                                                                    onClick = {
                                                                        onAddTopicToRecall(
                                                                            subject.label(state.language),
                                                                            micro.label(state.language)
                                                                        )
                                                                    },
                                                                    modifier = Modifier.testTag("syllabus_add_recall_${micro.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.PlaylistAdd,
                                                                        contentDescription = "Add to Recall",
                                                                        tint = navinColors.goldAccentStrong,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                                Icon(
                                                                    imageVector = if (isMicroExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            AnimatedVisibility(visible = isMicroExpanded) {
                                                                Column(modifier = Modifier.padding(start = 4.dp, end = 6.dp, bottom = 6.dp)) {
                                                                    micro.nanoTopics.forEach { nano ->
                                                                        val checked = nano.id in state.completedNanoTopics
                                                                        Row(
                                                                            modifier = Modifier
                                                                                .fillMaxWidth()
                                                                                .clip(RoundedCornerShape(8.dp))
                                                                                .clickable { onToggleNanoTopic(nano.id) }
                                                                                .padding(vertical = 2.dp),
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            Checkbox(
                                                                                checked = checked,
                                                                                onCheckedChange = { onToggleNanoTopic(nano.id) },
                                                                                colors = CheckboxDefaults.colors(
                                                                                    checkedColor = navinColors.goldAccentStrong,
                                                                                    checkmarkColor = MaterialTheme.colorScheme.surface
                                                                                )
                                                                            )
                                                                            Text(
                                                                                text = nano.label(state.language),
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                color = MaterialTheme.colorScheme.onSurface
                                                                            )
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
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }

                item { Phase1HonestyBanner(copy = copy) }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}
