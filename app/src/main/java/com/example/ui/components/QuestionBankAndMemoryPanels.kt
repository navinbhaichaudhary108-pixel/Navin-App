package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.StudentMemoryDoc
import com.example.core.specialists.QuestionBankAssembler
import com.example.core.specialists.QuestionBankFilterState
import com.example.core.specialists.QuestionBankItem
import com.example.core.specialists.SpecialistsUiState
import com.example.ui.theme.NavinTheme

@Composable
fun QuestionBankLivePanel(
    state: SpecialistsUiState,
    defaultBookmarksOnly: Boolean = false,
    onUpdateFilter: ((QuestionBankFilterState) -> QuestionBankFilterState) -> Unit,
    onToggleBookmark: (QuestionBankItem) -> Unit,
    onToggleRevised: (QuestionBankItem) -> Unit,
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors

    LaunchedEffect(defaultBookmarksOnly) {
        onUpdateFilter { it.copy(bookmarksOnly = defaultBookmarksOnly) }
    }

    val allItems = remember(
        state.pyqQuestions,
        state.mockTests,
        state.currentAffairsMcqs,
        state.memoryRecords
    ) {
        QuestionBankAssembler.assemble(
            pyqs = state.pyqQuestions,
            mockTests = state.mockTests,
            newsMcqs = state.currentAffairsMcqs,
            bookmarkedIds = state.bookmarkedQuestionIds,
            revisedIds = state.revisedQuestionIds
        )
    }

    val filtered = remember(allItems, state.questionBankFilter) {
        QuestionBankAssembler.applyFilter(allItems, state.questionBankFilter)
    }

    val availableExams = remember(allItems) { allItems.map { it.examTrack }.distinct().sorted() }
    val availableTopics = remember(allItems) {
        allItems.map { it.topic.ifBlank { it.subject } }.filter { it.isNotBlank() }.distinct().sorted().take(12)
    }
    var showAnswerIds by remember { mutableStateOf(emptySet<String>()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        // Filter & Search Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (defaultBookmarksOnly) "Saved & Revision Bank" else "Structured Question Bank",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "${filtered.size}/${allItems.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = navinColors.goldAccentStrong
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Total", allItems.size.toString(), Modifier.weight(1f))
                    StatMiniTile("Bookmarked", allItems.count { it.bookmarked }.toString(), Modifier.weight(1f))
                    StatMiniTile("Revised", allItems.count { it.revised }.toString(), Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = state.questionBankFilter.searchQuery,
                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search question, subject, or topic...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("qb_search_input")
                )

                // Quick status chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.questionBankFilter.bookmarksOnly,
                        onClick = { onUpdateFilter { it.copy(bookmarksOnly = !it.bookmarksOnly) } },
                        label = { Text("Bookmarked") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        ),
                        modifier = Modifier.testTag("qb_filter_bookmarks")
                    )
                    FilterChip(
                        selected = state.questionBankFilter.verifiedOnly,
                        onClick = { onUpdateFilter { it.copy(verifiedOnly = !it.verifiedOnly) } },
                        label = { Text("Verified Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        ),
                        modifier = Modifier.testTag("qb_filter_verified")
                    )
                    listOf("easy", "medium", "hard").forEach { diff ->
                        FilterChip(
                            selected = state.questionBankFilter.difficultyFilter == diff,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(difficultyFilter = if (it.difficultyFilter == diff) null else diff)
                                }
                            },
                            label = { Text(diff.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.testTag("qb_filter_diff_$diff")
                        )
                    }
                }

                if (availableExams.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.questionBankFilter.examTrackFilter == null,
                            onClick = { onUpdateFilter { it.copy(examTrackFilter = null) } },
                            label = { Text("All Exams") }
                        )
                        availableExams.forEach { examId ->
                            val label = ExamTrack.entries.find { it.id == examId }?.shortCode ?: examId.uppercase()
                            FilterChip(
                                selected = state.questionBankFilter.examTrackFilter == examId,
                                onClick = {
                                    onUpdateFilter {
                                        it.copy(examTrackFilter = if (it.examTrackFilter == examId) null else examId)
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (availableTopics.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTopics.forEach { top ->
                            FilterChip(
                                selected = state.questionBankFilter.topicFilter.equals(top, ignoreCase = true),
                                onClick = {
                                    onUpdateFilter {
                                        it.copy(topicFilter = if (it.topicFilter.equals(top, ignoreCase = true)) null else top)
                                    }
                                },
                                label = { Text(top, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        // Question Cards
        if (filtered.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder)
            ) {
                Text(
                    text = if (state.questionBankFilter.bookmarksOnly) {
                        "--- No bookmarked questions match this filter yet. Bookmark questions from the Question Bank to revise them here."
                    } else {
                        "--- No questions match your filters yet. Import PYQs, generate a Mock Test, or fetch Current Affairs MCQs."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.take(40).forEach { item ->
                val revealed = item.id in showAnswerIds
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (item.bookmarked) 1.3.dp else 1.dp,
                        color = if (item.bookmarked) navinColors.goldAccent.copy(alpha = 0.75f) else navinColors.cardBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = when (item.originType) {
                                        "verified_pyq" -> navinColors.goldContainer
                                        "verified_news" -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.secondaryContainer
                                    }
                                ) {
                                    Text(
                                        text = when (item.originType) {
                                            "verified_pyq" -> "PYQ"
                                            "verified_news" -> "NEWS"
                                            else -> "MODEL"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (item.answerVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Answer verified",
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${item.subject} • ${item.difficulty.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onToggleRevised(item) },
                                    modifier = Modifier.testTag("qb_revise_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (item.revised) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                        contentDescription = if (item.revised) "Mark unrevised" else "Mark revised",
                                        tint = if (item.revised) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(item) },
                                    modifier = Modifier.testTag("qb_bookmark_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (item.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (item.bookmarked) "Remove bookmark" else "Bookmark question",
                                        tint = if (item.bookmarked) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.questionText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        item.options.forEachIndexed { idx, opt ->
                            val letter = listOf("A", "B", "C", "D").getOrElse(idx) { "?" }
                            val highlight = revealed && item.correctOption.equals(letter, ignoreCase = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OptionBadge(letter = letter, highlighted = highlight)
                                Text(text = opt, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Source: ${item.sourceRef.ifBlank { "---" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    showAnswerIds = if (revealed) showAnswerIds - item.id else showAnswerIds + item.id
                                },
                                modifier = Modifier.testTag("qb_toggle_ans_${item.id}")
                            ) {
                                Text(if (revealed) "Hide Answer" else "Show Answer")
                            }
                        }

                        if (revealed) {
                            HorizontalDivider(color = navinColors.cardBorder)
                            Text(
                                text = "Answer: ${item.correctOption.ifBlank { "---" }} • Verified: ${if (item.answerVerified) "Yes" else "Pending"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.explanation.ifBlank { "--- No explanation recorded yet." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentMemoryCard(
    records: List<StudentMemoryDoc>,
    onAddRecord: (memoryType: String, value: String) -> Unit,
    onDeleteRecord: (memoryId: String) -> Unit
) {
    val navinColors = NavinTheme.colors
    var selectedType by remember { mutableStateOf("preference") }
    var draftValue by remember { mutableStateOf("") }

    val typeOptions = listOf(
        "preference" to "Preference",
        "goal" to "Completed / Goal",
        "weak_topic" to "Weak Subject",
        "strong_topic" to "Revised / Strong",
        "recent_topic" to "Revision Log",
        "note" to "Bookmark Note"
    )

    val visibleRecords = remember(records) { records.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L } }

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
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Student Memory & Records", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "${visibleRecords.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Private per-user learning preferences, completed topics, weak subjects, and revision history. Review or delete anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                typeOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedType == key,
                        onClick = { selectedType = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        ),
                        modifier = Modifier.testTag("memory_type_$key")
                    )
                }
            }

            OutlinedTextField(
                value = draftValue,
                onValueChange = { draftValue = it },
                placeholder = { Text("Add learning preference, completed topic, or weak subject...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("memory_value_input")
            )

            Button(
                onClick = {
                    val v = draftValue.trim()
                    if (v.isNotEmpty()) {
                        onAddRecord(selectedType, v)
                        draftValue = ""
                    }
                },
                enabled = draftValue.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("memory_save_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Memory Record")
            }

            if (visibleRecords.isEmpty()) {
                Text(
                    text = "--- No saved learning records yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider(color = navinColors.cardBorder)
                visibleRecords.take(30).forEach { rec ->
                    val typeLabel = typeOptions.firstOrNull { it.first == rec.memoryType }?.second ?: rec.memoryType
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = typeLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = navinColors.goldAccentStrong,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = rec.value.ifBlank { "---" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRecord(rec.id) },
                                modifier = Modifier.testTag("memory_delete_${rec.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete memory record",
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
