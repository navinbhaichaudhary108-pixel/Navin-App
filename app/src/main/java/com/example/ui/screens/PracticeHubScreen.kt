package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.localization.appCopyFor
import com.example.core.model.DashboardModuleId
import com.example.core.model.NavinUiState
import com.example.ui.components.DashboardModuleCard
import com.example.ui.components.McqLayoutPreview
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.theme.NavinTheme

@Composable
fun PracticeHubScreen(
    state: NavinUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenModule: (DashboardModuleId) -> Unit
) {
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    val practiceModules = listOf(
        DashboardModuleId.MCQ_PRACTICE,
        DashboardModuleId.PYQ,
        DashboardModuleId.MOCK_TEST,
        DashboardModuleId.SAVED_QUESTIONS
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.practiceHubSubtitle,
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = copy.practiceHubTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Clean "---" summary stats
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PracticeMetricCard(copy.analyticsAccuracyLabel, copy.missingValue, Modifier.weight(1f))
                        PracticeMetricCard(copy.analyticsSpeedLabel, copy.missingValue, Modifier.weight(1f))
                        PracticeMetricCard(copy.analyticsStreakLabel, copy.missingValue, Modifier.weight(1f))
                    }
                }

                // 4 core practice module cards
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        practiceModules.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { moduleId ->
                                    DashboardModuleCard(
                                        moduleId = moduleId,
                                        language = state.language,
                                        onClick = { onOpenModule(moduleId) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean A/B/C/D MCQ Layout Preview (NO bullet symbols!)
                item {
                    McqLayoutPreview(copy = copy)
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Phase1HonestyBanner(copy = copy, modifier = Modifier.padding(4.dp))
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun PracticeMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
