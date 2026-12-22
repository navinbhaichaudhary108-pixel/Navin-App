package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.life.AppMode
import com.example.core.localization.AppLanguage
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import com.example.core.model.ExamTrack
import com.example.core.model.NavinUiState
import com.example.core.model.ThemeMode
import com.example.ui.components.NavinEmptyState
import com.example.ui.components.moduleIcon
import com.example.ui.life.StudyLifeModeSwitcher
import com.example.ui.theme.NavinTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DAILY_FOCUS_GOAL_MINUTES = 120
private const val GRID_COLUMN_COUNT = 3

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
    onOpenNavinAi: () -> Unit = { onOpenAgent(AgentId.CHIEF_ORCHESTRATOR) },
    onOpenSmartRecall: () -> Unit = { onOpenModule(DashboardModuleId.STUDY_PLANNER) },
    onOpenFocusTimer: () -> Unit = onOpenSmartRecall,
    focusMinutesToday: Int = 0,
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
    var showExamPicker by remember { mutableStateOf(false) }

    val activeStreak = maxOf(recallStreakDays, todoStreakDays)
    val formattedDate = remember {
        SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date())
    }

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

    val greetingText = when (state.language) {
        AppLanguage.GU -> "નમસ્તે, નવીનભાઈ"
        AppLanguage.HI -> "नमस्ते, नवीनभाई"
        AppLanguage.EN -> "Namaste, Navinbhai"
    }
    val heroExamsSubtitle = "GPSC • DySO • PSI • CCE • UPSC"
    val aiBtnSubtitle = when (state.language) {
        AppLanguage.GU -> "AI માર્ગદર્શક"
        AppLanguage.HI -> "AI मार्गदर्शक"
        AppLanguage.EN -> "AI Mentor"
    }
    val recallBtnSubtitle = when (state.language) {
        AppLanguage.GU -> if (recallDueCount > 0) "રિવિઝન હબ • $recallDueCount" else "રિવિઝન હબ"
        AppLanguage.HI -> if (recallDueCount > 0) "रिवीज़न हब • $recallDueCount" else "रिवीज़न हब"
        AppLanguage.EN -> if (recallDueCount > 0) "Revision • $recallDueCount due" else "Revision Hub"
    }
    val doneSuffix = when (state.language) {
        AppLanguage.GU -> "$todoCompletedToday/$todoTotalToday પૂર્ણ"
        AppLanguage.HI -> "$todoCompletedToday/$todoTotalToday पूर्ण"
        AppLanguage.EN -> "$todoCompletedToday/$todoTotalToday done"
    }
    val streakTitle = when (state.language) {
        AppLanguage.GU -> "સ્ટ્રીક (Streak)"
        AppLanguage.HI -> "स्ट्रीक (Streak)"
        AppLanguage.EN -> "Study Streak"
    }
    val streakValue = when (state.language) {
        AppLanguage.GU -> "$activeStreak દિવસ"
        AppLanguage.HI -> "$activeStreak दिन"
        AppLanguage.EN -> if (activeStreak == 1) "1 day" else "$activeStreak days"
    }
    val targetTitle = when (state.language) {
        AppLanguage.GU -> "પરીક્ષા (Target)"
        AppLanguage.HI -> "परीक्षा (Target)"
        AppLanguage.EN -> "Target Exam"
    }
    val orchestratorBannerBody = when (state.language) {
        AppLanguage.GU -> "૧૦/૧૦ નિષ્ણાત એજન્ટ્સ સક્રિય — એક જ ચેટમાંથી તમામ કામ"
        AppLanguage.HI -> "10/10 विशेषज्ञ एजेंट सक्रिय — एक ही चैट से सभी कार्य"
        AppLanguage.EN -> "10/10 specialist agents active — handle tasks from one chat"
    }
    val focusValue = formatFocusProgress(focusMinutesToday, DAILY_FOCUS_GOAL_MINUTES)
    val targetValue = "${state.examTrack.shortCode} • $recallCountdownBadge"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Mode Switcher (Study Mode | Life Mode)
            item {
                StudyLifeModeSwitcher(
                    currentMode = currentMode,
                    onModeChange = onSwitchMode
                )
            }

            // 2. Navy Hero Banner Card
            item {
                DashboardHeroBanner(
                    language = state.language,
                    themeMode = state.themeMode,
                    greeting = greetingText,
                    dateLabel = formattedDate,
                    countdownBadge = recallCountdownBadge,
                    subtitle = heroExamsSubtitle,
                    onOpenLanguageSheet = onOpenLanguageSheet,
                    onCycleTheme = onCycleTheme,
                    onOpenMenu = onOpenMenu
                )
            }

            // 3. Search Bar
            item {
                OutlinedTextField(
                    value = state.moduleSearchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            text = copy.searchModulesHint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (state.moduleSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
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

            // 4. Two Prominent Side-by-Side Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryActionTile(
                        title = "Navin AI",
                        subtitle = aiBtnSubtitle,
                        icon = Icons.Rounded.Psychology,
                        containerColor = navinColors.navyBanner,
                        contentColor = Color.White,
                        iconBgColor = navinColors.goldAccent.copy(alpha = 0.22f),
                        iconTint = navinColors.goldAccent,
                        borderColor = navinColors.goldAccent.copy(alpha = 0.55f),
                        onClick = onOpenNavinAi,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_open_orchestrator_button")
                    )
                    PrimaryActionTile(
                        title = "Smart Recall",
                        subtitle = recallBtnSubtitle,
                        icon = Icons.Rounded.AutoAwesome,
                        containerColor = navinColors.goldAccent,
                        contentColor = navinColors.navyBanner,
                        iconBgColor = navinColors.navyBanner.copy(alpha = 0.14f),
                        iconTint = navinColors.navyBanner,
                        borderColor = navinColors.goldAccentStrong.copy(alpha = 0.35f),
                        onClick = onOpenSmartRecall,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_smart_recall_card")
                    )
                }
            }

            // 5. 2x2 Compact Summary / Quick Stat Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickStatTile(
                            title = "To-Do & Planner",
                            value = doneSuffix,
                            icon = Icons.Rounded.TaskAlt,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = onOpenTodo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_todo_planner_card")
                        )
                        QuickStatTile(
                            title = "Focus Timer",
                            value = focusValue,
                            icon = Icons.Rounded.Timer,
                            iconBg = navinColors.goldContainer,
                            iconTint = navinColors.onGoldContainer,
                            onClick = onOpenFocusTimer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_focus_timer_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickStatTile(
                            title = streakTitle,
                            value = streakValue,
                            icon = Icons.Rounded.LocalFireDepartment,
                            iconBg = navinColors.pendingBg,
                            iconTint = navinColors.goldAccentStrong,
                            onClick = onOpenSmartRecall,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_streak_card")
                        )
                        QuickStatTile(
                            title = targetTitle,
                            value = targetValue,
                            icon = Icons.Rounded.Flag,
                            iconBg = navinColors.successBg,
                            iconTint = navinColors.successText,
                            onClick = { showExamPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_target_exam_card")
                        )
                    }
                }
            }

            // 6. Single Highlight Banner (Soft Gold tint)
            item {
                Card(
                    onClick = { onOpenAgent(AgentId.CHIEF_ORCHESTRATOR) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = navinColors.goldContainer),
                    border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_orchestrator_spotlight")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(navinColors.navyBanner),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = navinColors.goldAccent,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.orchestratorSpotlightTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.onGoldContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = orchestratorBannerBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = navinColors.onGoldContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = copy.openOrchestratorCta,
                            tint = navinColors.onGoldContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 7. Section header for 3-Column Services Grid
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.dashboardSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = navinColors.goldContainer
                    ) {
                        Text(
                            text = "${filteredModules.size}/${DashboardModuleId.entries.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onGoldContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Symmetrical 3-column grid (4 x 3 for all 12 modules)
            if (filteredModules.isEmpty()) {
                item {
                    NavinEmptyState(
                        icon = Icons.Rounded.Search,
                        title = copy.noResultsTitle,
                        body = copy.noResultsBody
                    )
                }
            } else {
                val rows = filteredModules.chunked(GRID_COLUMN_COUNT)
                items(rows.size) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { moduleId ->
                            CompactModuleGridTile(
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
                        repeat(GRID_COLUMN_COUNT - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showExamPicker) {
        ExamTrackPickerSheet(
            currentTrack = state.examTrack,
            language = state.language,
            title = copy.examTrackSectionTitle,
            doneLabel = copy.doneLabel,
            onSelect = { track ->
                onSelectExamTrack(track)
                showExamPicker = false
            },
            onDismiss = { showExamPicker = false }
        )
    }
}

@Composable
private fun DashboardHeroBanner(
    language: AppLanguage,
    themeMode: ThemeMode,
    greeting: String,
    dateLabel: String,
    countdownBadge: String,
    subtitle: String,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val langChipText = when (language) {
        AppLanguage.GU -> "ગુ/EN"
        AppLanguage.HI -> "हि/EN"
        AppLanguage.EN -> "EN/ગુ"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner_1797761438834),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to navinColors.navyBanner.copy(alpha = 0.90f),
                                0.55f to navinColors.navyBanner.copy(alpha = 0.86f),
                                1.0f to navinColors.navyBanner.copy(alpha = 0.95f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 14.dp)
            ) {
                // Top row: Logo + App name | Language + Dark Mode + Menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, navinColors.goldAccent),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_navin_logo),
                            contentDescription = stringResource(R.string.cd_navin_crest),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(2.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Navin App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onOpenLanguageSheet,
                        shape = RoundedCornerShape(50),
                        color = navinColors.goldAccent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_language_button")
                    ) {
                        Text(
                            text = langChipText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.goldAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onCycleTheme,
                        modifier = Modifier.testTag("top_theme_toggle")
                    ) {
                        Icon(
                            imageVector = when (themeMode) {
                                ThemeMode.LIGHT -> Icons.Rounded.DarkMode
                                ThemeMode.DARK -> Icons.Rounded.LightMode
                                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                            },
                            contentDescription = stringResource(R.string.cd_theme_toggle),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("top_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open navigation menu",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Greeting + Date + D-Day badge + Exam Subtitle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = navinColors.goldAccent
                        ) {
                            Text(
                                text = countdownBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.navyBanner,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBgColor: Color,
    iconTint: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.heightIn(min = 66.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.height(78.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactModuleGridTile(
    moduleId: DashboardModuleId,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    val moduleCopy = moduleCopyFor(moduleId, language)
    val useGoldTint = moduleId == DashboardModuleId.STUDY_ASSISTANT ||
        moduleId == DashboardModuleId.STUDY_PLANNER ||
        moduleId == DashboardModuleId.SAVED_QUESTIONS

    val circleBg = if (useGoldTint) navinColors.goldContainer else MaterialTheme.colorScheme.primaryContainer
    val circleTint = if (useGoldTint) navinColors.onGoldContainer else MaterialTheme.colorScheme.primary

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .height(104.dp)
            .testTag("module_card_${moduleId.routeKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(circleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = moduleIcon(moduleId),
                    contentDescription = moduleCopy.shortTitle,
                    tint = circleTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = moduleCopy.shortTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamTrackPickerSheet(
    currentTrack: ExamTrack,
    language: AppLanguage,
    title: String,
    doneLabel: String,
    onSelect: (ExamTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            ExamTrack.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { track ->
                        val selected = track == currentTrack
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) navinColors.goldAccent else navinColors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(track) }
                                .testTag("exam_chip_${track.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = examTrackDisplayName(track, language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) navinColors.onGoldContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(doneLabel)
            }
        }
    }
}

private fun formatFocusProgress(minutesToday: Int, goalMinutes: Int): String {
    val goalHours = goalMinutes / 60
    if (minutesToday <= 0) return "0h / ${goalHours}h"
    if (minutesToday < 60) return "${minutesToday}m / ${goalHours}h"
    val hours = minutesToday / 60.0
    val formatted = if (hours % 1.0 == 0.0) {
        hours.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", hours)
    }
    return "${formatted}h / ${goalHours}h"
}
