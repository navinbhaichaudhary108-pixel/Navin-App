package com.example.ui.screens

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.localization.appCopyFor
import com.example.core.model.DashboardModuleId
import com.example.core.model.NavinUiState
import com.example.ui.components.DashboardModuleCard
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.Phase1HonestyBanner

@Composable
fun StudyHubScreen(
    state: NavinUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenModule: (DashboardModuleId) -> Unit
) {
    val copy = appCopyFor(state.language)

    val learningModules = listOf(
        DashboardModuleId.STUDY_ASSISTANT,
        DashboardModuleId.STUDY_NOTES,
        DashboardModuleId.CURRENT_AFFAIRS,
        DashboardModuleId.SYLLABUS,
        DashboardModuleId.PDF_KNOWLEDGE_BASE
    )
    val practiceModules = listOf(
        DashboardModuleId.MCQ_PRACTICE,
        DashboardModuleId.PYQ,
        DashboardModuleId.MOCK_TEST,
        DashboardModuleId.SAVED_QUESTIONS
    )
    val planningModules = listOf(
        DashboardModuleId.STUDY_PLANNER,
        DashboardModuleId.PERFORMANCE_ANALYTICS
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.studyHubSubtitle,
            onLanguageClick = onOpenLanguageSheet,
            onThemeToggleClick = onCycleTheme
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
                        text = copy.studyHubTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item {
                    GroupedModuleSection(
                        title = copy.groupLearning,
                        modules = learningModules,
                        state = state,
                        onOpenModule = onOpenModule
                    )
                }

                item {
                    GroupedModuleSection(
                        title = copy.groupPractice,
                        modules = practiceModules,
                        state = state,
                        onOpenModule = onOpenModule
                    )
                }

                item {
                    GroupedModuleSection(
                        title = copy.groupPlanning,
                        modules = planningModules,
                        state = state,
                        onOpenModule = onOpenModule
                    )
                }

                item { Phase1HonestyBanner(copy = copy) }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun GroupedModuleSection(
    title: String,
    modules: List<DashboardModuleId>,
    state: NavinUiState,
    onOpenModule: (DashboardModuleId) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        modules.chunked(2).forEach { row ->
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
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
