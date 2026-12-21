package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.life.AppMode
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import com.example.core.model.ExamTrack
import com.example.core.model.NavinUiState
import com.example.ui.components.DashboardModuleCard
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.NavinEmptyState
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.life.StudyLifeModeSwitcher
import com.example.ui.theme.NavinTheme

@Composable
fun DashboardScreen(
    state: NavinUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onSelectExamTrack: (ExamTrack) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenModule: (DashboardModuleId) -> Unit,
    onOpenAgent: (AgentId) -> Unit,
    onOpenSettingsTab: () -> Unit,
    onOpenSmartRecall: () -> Unit = { onOpenModule(DashboardModuleId.STUDY_PLANNER) },
    recallDueCount: Int = 0,
    recallStreakDays: Int = 0,
    recallCountdownBadge: String = "D-30",
    onOpenTodo: () -> Unit = {},
    todoCompletedToday: Int = 0,
    todoTotalToday: Int = 0,
    todoTopThreeCount: Int = 0,
    todoStreakDays: Int = 0,
    currentMode: AppMode = AppMode.STUDY,
    onSwitchMode: (AppMode) -> Unit = {}
) {
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    val filteredModules = remember(state.moduleSearchQuery, state.language) {
        val q = state.moduleSearchQuery.trim().lowercase()
        if (q.isEmpty()) {
            DashboardModuleId.entries
        } else {
            DashboardModuleId.entries.filter { id ->
                val mc = moduleCopyFor(id, state.language)
                mc.title.lowercase().contains(q) ||
                    mc.subtitle.lowercase().contains(q) ||
                    mc.shortTitle.lowercase().contains(q) ||
                    id.routeKey.contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.subtitle,
            onLanguageClick = onOpenLanguageSheet,
            onThemeToggleClick = onCycleTheme,
            onNotificationClick = onOpenNotifications,
            onMenuClick = onOpenMenu
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val columnCount = if (maxWidth >= 680.dp) 3 else 2

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top-level Study Mode | Life Mode switcher
                item {
                    StudyLifeModeSwitcher(
                        currentMode = currentMode,
                        onModeChange = onSwitchMode
                    )
                }

                // Hero editorial banner
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_banner_1797761438834),
                                contentDescription = stringResource(R.string.cd_hero_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to navinColors.navyBanner.copy(alpha = 0.94f),
                                                0.58f to navinColors.navyBanner.copy(alpha = 0.80f),
                                                1.0f to navinColors.navyBanner.copy(alpha = 0.30f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 20.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = navinColors.goldAccent.copy(alpha = 0.22f),
                                    border = BorderStroke(0.9.dp, navinColors.goldAccent.copy(alpha = 0.8f))
                                ) {
                                    Text(
                                        text = copy.phase1Badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = navinColors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = copy.heroTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = copy.heroSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.86f),
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onOpenAgent(AgentId.CHIEF_ORCHESTRATOR) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = navinColors.goldAccent,
                                            contentColor = navinColors.navyBanner
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("hero_open_orchestrator_button")
                                    ) {
                                        Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = copy.openOrchestratorCta,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                                    ) {
                                        Text(
                                            text = state.examTrack.shortCode,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Prominent one-tap Smart Recall (રિવિઝન હબ) card
                item {
                    Card(
                        onClick = onOpenSmartRecall,
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, navinColors.goldAccent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_smart_recall_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(navinColors.navyBanner),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Smart Recall",
                                    tint = navinColors.goldAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Smart Recall (રિવિઝન હબ)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = navinColors.goldContainer
                                    ) {
                                        Text(
                                            text = recallCountdownBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.onGoldContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = navinColors.goldAccentStrong,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "$recallStreakDays",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (recallDueCount > 0) "$recallDueCount બાકી" else "Today • Focus • Stats",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Smart Recall",
                                tint = navinColors.goldAccentStrong
                            )
                        }
                    }
                }

                // Prominent one-tap To-Do & Study Planner (ટાસ્ક અને ટાર્ગેટ) card
                item {
                    Card(
                        onClick = onOpenTodo,
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, navinColors.goldAccent.copy(alpha = 0.85f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_todo_planner_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(navinColors.goldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = "To-Do & Study Planner",
                                    tint = navinColors.onGoldContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "To-Do & Study Planner (ટાસ્ક અને ટાર્ગેટ)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = navinColors.navyBanner
                                    ) {
                                        Text(
                                            text = "$todoCompletedToday/$todoTotalToday પૂર્ણ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = navinColors.goldContainer
                                    ) {
                                        Text(
                                            text = "Top $todoTopThreeCount/3",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.onGoldContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (todoStreakDays > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                                    contentDescription = null,
                                                    tint = navinColors.goldAccentStrong,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = "$todoStreakDays",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Daily • Weekly • Monthly",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open To-Do & Study Planner",
                                tint = navinColors.goldAccentStrong
                            )
                        }
                    }
                }

                // Quick architecture stats row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMiniCard(value = "12", label = copy.quickStatsModules, modifier = Modifier.weight(1f))
                        StatMiniCard(value = "11", label = copy.quickStatsAgents, modifier = Modifier.weight(1f))
                        StatMiniCard(value = "3", label = copy.quickStatsLanguages, modifier = Modifier.weight(1f))
                        StatMiniCard(value = "P1", label = copy.quickStatsMode, highlight = true, modifier = Modifier.weight(1f))
                    }
                }

                // Exam track horizontal switcher
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExamTrack.entries.forEach { track ->
                            val selected = track == state.examTrack
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectExamTrack(track) },
                                label = { Text(examTrackDisplayName(track, state.language)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("exam_chip_${track.id}")
                            )
                        }
                    }
                }

                // Search bar for modules
                item {
                    OutlinedTextField(
                        value = state.moduleSearchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text(copy.searchModulesHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.moduleSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_search_clear)
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = navinColors.goldAccent,
                            unfocusedBorderColor = navinColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_search_input")
                    )
                }

                // Section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.dashboardSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = copy.dashboardSectionHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = navinColors.goldAccentStrong
                        )
                    }
                }

                // Responsive module grid (all 12 modules)
                if (filteredModules.isEmpty()) {
                    item {
                        NavinEmptyState(
                            icon = Icons.Rounded.Search,
                            title = copy.noResultsTitle,
                            body = copy.noResultsBody
                        )
                    }
                } else {
                    val rows = filteredModules.chunked(columnCount)
                    items(rows.size) { rowIndex ->
                        val rowItems = rows[rowIndex]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { moduleId ->
                                DashboardModuleCard(
                                    moduleId = moduleId,
                                    language = state.language,
                                    onClick = {
                                        if (moduleId == DashboardModuleId.PROFILE_SETTINGS) {
                                            onOpenSettingsTab()
                                        } else {
                                            onOpenModule(moduleId)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columnCount - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Chief Orchestrator spotlight
                item {
                    Card(
                        onClick = { onOpenAgent(AgentId.CHIEF_ORCHESTRATOR) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.25.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_orchestrator_spotlight")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(navinColors.navyBanner),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Hub,
                                    contentDescription = null,
                                    tint = navinColors.goldAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.orchestratorSpotlightTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = copy.orchestratorSpotlightBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = copy.openOrchestratorCta,
                                tint = navinColors.goldAccentStrong
                            )
                        }
                    }
                }

                // Phase 1 honesty banner
                item {
                    Phase1HonestyBanner(copy = copy)
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    value: String,
    label: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) navinColors.goldContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) navinColors.goldAccent.copy(alpha = 0.65f) else navinColors.cardBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlight) navinColors.onGoldContainer else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) navinColors.onGoldContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
