package com.example.ui.recall

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.recall.RecallScheduler
import com.example.core.recall.RecallUiState
import com.example.ui.theme.NavinTheme

@Composable
fun RecallTopicsTab(
    state: RecallUiState,
    language: AppLanguage,
    copy: RecallCopy,
    onSearchChange: (String) -> Unit,
    onSelectSubject: (String) -> Unit,
    onImportSyllabus: () -> Unit,
    onTriggerAiQuiz: (RecallItemEntity) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    val navinColors = NavinTheme.colors
    val today = RecallScheduler.todayEpochDay()

    val subjectChips = remember(state.items) {
        (RecallScheduler.defaultSubjects + state.items.map { it.subject }).distinct()
    }

    val filtered = remember(state.items, state.topicSearchQuery, state.selectedSubjectFilter) {
        val q = state.topicSearchQuery.trim()
        state.items.filter { item ->
            val matchesSubject = state.selectedSubjectFilter.isBlank() ||
                item.subject.equals(state.selectedSubjectFilter, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subject.contains(q, ignoreCase = true) ||
                item.notes.contains(q, ignoreCase = true) ||
                item.pagesCount.toString().contains(q)
            matchesSubject && matchesQuery
        }.sortedWith(compareBy({ it.subject }, { it.title }))
    }

    val expandedTopics = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with total topics count & Import Syllabus button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.items.size} ${copy.topicsCountSuffix}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = onImportSyllabus,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("recall_import_syllabus_btn")
                ) {
                    Text(
                        text = copy.importSyllabus,
                        style = MaterialTheme.typography.labelMedium,
                        color = navinColors.goldAccentStrong
                    )
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = state.topicSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(copy.searchTopicsHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recall_topics_search")
            )
        }

        // Horizontal subject filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedSubjectFilter.isBlank(),
                    onClick = { onSelectSubject("") },
                    label = { Text(copy.allSubjects) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = navinColors.goldContainer,
                        selectedLabelColor = navinColors.onGoldContainer
                    ),
                    modifier = Modifier.testTag("recall_chip_all")
                )
                subjectChips.forEach { subj ->
                    val selected = state.selectedSubjectFilter == subj
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSubject(subj) },
                        label = { Text(subj, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = navinColors.goldAccentStrong,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = copy.noTopicsFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val isExpanded = expandedTopics[item.id] == true
                val mastery = RecallScheduler.masteryPercentForLevel(item.revisionLevel)
                val pagesText = if (item.pagesCount > 0) "${item.pagesCount} ${copy.pagesSuffix}" else copy.noPages

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recall_topic_card_${item.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedTopics[item.id] = !isExpanded }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${item.title} — $mastery%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.subject} • $pagesText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = navinColors.goldContainer
                            ) {
                                Text(
                                    text = "R${item.revisionLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = navinColors.onGoldContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { mastery / 100f },
                            color = if (mastery >= 80) navinColors.successText else navinColors.goldAccentStrong,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Due: ${RecallScheduler.formatRelativeDue(item.nextDueEpochDay, today, language)} • ${item.estimatedMinutes} ${copy.minSuffix} • Reviews: ${item.reviewCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.notes.isNotBlank()) {
                                    Text(
                                        text = item.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onTriggerAiQuiz(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = navinColors.goldAccentStrong,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(copy.aiQuizButton, color = navinColors.goldAccentStrong)
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = copy.deleteLabel,
                                            tint = MaterialTheme.colorScheme.error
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
