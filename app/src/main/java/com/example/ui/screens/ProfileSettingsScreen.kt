package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.firebase.GoogleSignInButton
import com.example.core.localization.AppLanguage
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.fontScaleLabel
import com.example.core.localization.themeModeLabel
import com.example.core.model.ExamTrack
import com.example.core.model.FontScaleOption
import com.example.core.model.GeminiModelOption
import com.example.core.model.NavinUiState
import com.example.core.model.ThemeMode
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.orchestrator.StudentMemoryDoc
import com.example.core.recall.ExamCountdownConfig
import com.example.core.recall.RecallScheduler
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.components.SecurityChecklistRow
import com.example.ui.components.StudentMemoryCard
import com.example.ui.recall.ExamCountdownSettingsDialog
import com.example.ui.recall.recallCopyFor
import com.example.ui.theme.NavinTheme
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.util.Locale

@Composable
fun ProfileSettingsScreen(
    state: NavinUiState,
    orchState: OrchestratorUiState,
    onAuthResult: (AuthResult) -> Unit,
    onSignOut: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectFontScale: (FontScaleOption) -> Unit,
    onSelectExamTrack: (ExamTrack) -> Unit,
    onSelectModel: (GeminiModelOption) -> Unit,
    onToggleOfflineCache: (Boolean) -> Unit,
    memoryRecords: List<StudentMemoryDoc> = emptyList(),
    onAddMemory: (memoryType: String, value: String) -> Unit = { _, _ -> },
    onDeleteMemory: (memoryId: String) -> Unit = {},
    recallConfig: ExamCountdownConfig = ExamCountdownConfig(),
    onUpdateRecallConfig: (ExamCountdownConfig) -> Unit = {}
) {
    val copy = appCopyFor(state.language)
    val recallCopy = recallCopyFor(state.language)
    val navinColors = NavinTheme.colors
    var showRecallConfigDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.profileSubtitle,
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // App Identity Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.25.dp, navinColors.goldAccent),
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(60.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_navin_logo),
                                    contentDescription = stringResource(R.string.cd_navin_crest),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.padding(3.dp).clip(RoundedCornerShape(11.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(copy.appName, style = MaterialTheme.typography.headlineSmall, color = navinColors.onNavyBanner)
                                Text(copy.subtitle, style = MaterialTheme.typography.bodySmall, color = navinColors.goldAccent)
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = navinColors.goldAccent.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = copy.phase1Badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = navinColors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Google Account & Cloud Sync Status (Phase 2)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Google Account & Sync",
                                style = MaterialTheme.typography.titleMedium
                            )
                            val signedUser = orchState.user
                            if (signedUser == null) {
                                orchState.signInPrompt?.let { promptMsg ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = navinColors.pendingBg,
                                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = promptMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = navinColors.pendingText,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Sign in with Google to save Chief Orchestrator sessions, task logs, and study memory securely.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                GoogleSignInButton(
                                    label = "Sign in with Google",
                                    isLoading = orchState.isAuthLoading,
                                    onResult = onAuthResult
                                )
                                orchState.authError?.let { err ->
                                    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                                    androidx.compose.foundation.text.selection.SelectionContainer {
                                        Text(
                                            err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (err.contains("SHA-1:")) {
                                        val sha1Line = err.lineSequence()
                                            .firstOrNull { it.startsWith("SHA-1:") }
                                            ?.removePrefix("SHA-1:")
                                            ?.trim()
                                            .orEmpty()
                                        val sha256Line = err.lineSequence()
                                            .firstOrNull { it.startsWith("SHA-256:") }
                                            ?.removePrefix("SHA-256:")
                                            ?.trim()
                                            .orEmpty()
                                        if (sha1Line.isNotBlank() || sha256Line.isNotBlank()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (sha1Line.isNotBlank()) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(sha1Line))
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(48.dp)
                                                    ) {
                                                        Text("Copy SHA-1", maxLines = 1)
                                                    }
                                                }
                                                if (sha256Line.isNotBlank()) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(sha256Line))
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(48.dp)
                                                    ) {
                                                        Text("Copy SHA-256", maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = signedUser.displayName?.takeIf { it.isNotBlank() } ?: "Student",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = signedUser.email ?: "Authenticated",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Sign out")
                                }
                            }
                        }
                    }
                }

                // Student Memory & Learning Records (Phase 4, signed-in only)
                if (orchState.user != null) {
                    item {
                        StudentMemoryCard(
                            records = memoryRecords,
                            onAddRecord = onAddMemory,
                            onDeleteRecord = onDeleteMemory
                        )
                    }
                }

                // API & Model Configuration (Firebase AI Logic + App Check — zero client keys!)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.apiConfigSectionTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Firebase AI Logic + App Check active (no client API key stored).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = navinColors.goldContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("AI Backend Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Firebase AI Logic", style = MaterialTheme.typography.labelLarge, color = navinColors.onGoldContainer)
                                }
                            }

                            Text(copy.apiModelLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GeminiModelOption.entries.forEach { model ->
                                    FilterChip(
                                        selected = model == state.selectedModel,
                                        onClick = { onSelectModel(model) },
                                        label = { Text(model.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        ),
                                        modifier = Modifier.testTag("settings_model_${model.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Offline Cache Toggle
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(copy.offlineCacheLabel, style = MaterialTheme.typography.titleSmall)
                                Text(copy.offlineCacheDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.offlineCacheEnabled,
                                onCheckedChange = onToggleOfflineCache,
                                colors = SwitchDefaults.colors(checkedTrackColor = navinColors.goldAccentStrong),
                                modifier = Modifier.testTag("settings_offline_toggle")
                            )
                        }
                    }
                }

                // Exam Countdown & Daily Revision Reminder Card
                item {
                    val badge = RecallScheduler.formatCountdownBadge(recallConfig.examDateEpochDay)
                    val timeLabel = String.format(Locale.ENGLISH, "%02d:%02d", recallConfig.reminderHour, recallConfig.reminderMinute)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(recallCopy.settingsDialogTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = navinColors.goldContainer
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = navinColors.onGoldContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${recallConfig.examTitle} • ${RecallScheduler.formatFullDate(recallConfig.examDateEpochDay)} • ${RecallScheduler.formatDurationMinutes(recallConfig.dailyGoalMinutes)}/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (recallConfig.reminderEnabled) "${recallCopy.reminderLabel}: $timeLabel" else "${recallCopy.reminderLabel}: Off",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showRecallConfigDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_configure_recall_reminder")
                            ) {
                                Text("Configure Countdown & Reminder")
                            }
                        }
                    }
                }

                // Language selector
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(copy.languageSectionTitle, style = MaterialTheme.typography.titleMedium)
                            AppLanguage.entries.forEach { lang ->
                                val selected = lang == state.language
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) navinColors.goldAccent else navinColors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("settings_lang_${lang.code}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lang.nativeLabel, style = MaterialTheme.typography.titleSmall)
                                            Text(lang.englishName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Theme mode selector
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(copy.themeSectionTitle, style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = mode == state.themeMode
                                    val icon = when (mode) {
                                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                    }
                                    Surface(
                                        onClick = { onSelectThemeMode(mode) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) navinColors.goldAccent else navinColors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_${mode.storageKey}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(icon, contentDescription = null, tint = if (selected) navinColors.onGoldContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(themeModeLabel(mode, copy), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Font scale selector
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(copy.fontSizeSectionTitle, style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FontScaleOption.entries.forEach { option ->
                                    FilterChip(
                                        selected = option == state.fontScale,
                                        onClick = { onSelectFontScale(option) },
                                        label = { Text(fontScaleLabel(option, copy)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        ),
                                        modifier = Modifier.testTag("settings_font_${option.storageKey}")
                                    )
                                }
                            }
                        }
                    }
                }

                // All 10 Gujarat + UPSC Exam Tracks
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(copy.examTrackSectionTitle, style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExamTrack.entries.forEach { track ->
                                    FilterChip(
                                        selected = track == state.examTrack,
                                        onClick = { onSelectExamTrack(track) },
                                        label = { Text(examTrackDisplayName(track, state.language)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Security Checklist
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(copy.architectureSectionTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            SecurityChecklistRow(copy.securityRuleNoFakeAi)
                            SecurityChecklistRow(copy.securityRuleNoExposedKeys)
                            SecurityChecklistRow(copy.securityRuleProtectedDb)
                            SecurityChecklistRow(copy.securityRuleModularUi)
                        }
                    }
                }

                item { Phase1HonestyBanner(copy = copy) }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }

    if (showRecallConfigDialog) {
        ExamCountdownSettingsDialog(
            current = recallConfig,
            copy = recallCopy,
            onDismiss = { showRecallConfigDialog = false },
            onSave = { updated ->
                onUpdateRecallConfig(updated)
                showRecallConfigDialog = false
            }
        )
    }
}
