package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.core.firebase.AuthResult
import com.example.core.localization.agentCopyFor
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import com.example.core.model.NavinUiState
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.specialists.KnowledgeDocumentDoc
import com.example.core.specialists.MockTestDoc
import com.example.core.specialists.SpecialistsUiState
import com.example.core.specialists.SpecialistsViewModel
import com.example.ui.components.AnalyticsCanvasPreview
import com.example.ui.components.AnalyticsLivePanel
import com.example.ui.components.CurrentAffairsLivePanel
import com.example.ui.components.KnowledgeBaseLivePanel
import com.example.ui.components.McqLayoutPreview
import com.example.ui.components.MockTestLayoutPreview
import com.example.ui.components.MockTestLivePanel
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.components.NavinEmptyState
import com.example.ui.components.PdfLibraryPreview
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.components.PrintableNotesPreview
import com.example.ui.components.PyqLivePanel
import com.example.ui.components.QuestionBankLivePanel
import com.example.ui.components.SpecialistAuthGateCard
import com.example.ui.components.StudyPlannerPreview
import com.example.ui.components.agentIcon
import com.example.ui.components.moduleIcon
import com.example.ui.theme.NavinTheme

@Composable
fun ModuleDetailScreen(
    moduleId: DashboardModuleId,
    state: NavinUiState,
    orchState: OrchestratorUiState,
    specState: SpecialistsUiState,
    specViewModel: SpecialistsViewModel,
    onAuthResult: (AuthResult) -> Unit,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onOpenAgent: (AgentId) -> Unit,
    onOpenModule: (DashboardModuleId) -> Unit,
    onAddNoteToRecall: (subject: String, title: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val copy = appCopyFor(state.language)
    val moduleCopy = moduleCopyFor(moduleId, state.language)
    val navinColors = NavinTheme.colors
    var selectedTab by remember(moduleId) { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinDetailTopBar(
            title = moduleCopy.title,
            subtitle = "${moduleId.order.toString().padStart(2, '0')} • ${examTrackDisplayName(state.examTrack, state.language)}",
            language = state.language,
            onBack = onBack,
            onLanguageClick = onOpenLanguageSheet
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
                // Header card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(navinColors.goldAccent.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = moduleIcon(moduleId),
                                        contentDescription = null,
                                        tint = navinColors.goldAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = moduleCopy.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = navinColors.onNavyBanner
                                    )
                                    Text(
                                        text = moduleCopy.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = navinColors.goldAccent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = moduleCopy.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = navinColors.onNavyBanner.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Filter tabs preview
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moduleCopy.filterTabs.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("module_filter_tab_$idx")
                            )
                        }
                    }
                }

                // Module-specific interactive UI (Phase 3 live panels when signed in)
                item {
                    val isLiveModule = moduleId in setOf(
                        DashboardModuleId.PDF_KNOWLEDGE_BASE,
                        DashboardModuleId.PYQ,
                        DashboardModuleId.CURRENT_AFFAIRS,
                        DashboardModuleId.MOCK_TEST,
                        DashboardModuleId.PERFORMANCE_ANALYTICS,
                        DashboardModuleId.MCQ_PRACTICE,
                        DashboardModuleId.SAVED_QUESTIONS
                    )
                    if (isLiveModule && orchState.user == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SpecialistAuthGateCard(
                                moduleTitle = moduleCopy.title,
                                isAuthLoading = orchState.isAuthLoading,
                                authError = orchState.authError,
                                onAuthResult = onAuthResult
                            )
                            when (moduleId) {
                                DashboardModuleId.PYQ, DashboardModuleId.MCQ_PRACTICE -> McqLayoutPreview(copy = copy)
                                DashboardModuleId.MOCK_TEST -> MockTestLayoutPreview(copy = copy)
                                DashboardModuleId.PERFORMANCE_ANALYTICS -> AnalyticsCanvasPreview(copy = copy)
                                DashboardModuleId.PDF_KNOWLEDGE_BASE -> PdfLibraryPreview(copy = copy)
                                else -> Unit
                            }
                        }
                    } else {
                        when (moduleId) {
                            DashboardModuleId.PDF_KNOWLEDGE_BASE -> KnowledgeBaseLivePanel(
                                state = specState,
                                examTrack = state.examTrack,
                                language = state.language,
                                onToggleOcr = specViewModel::setPdfOcrEnabled,
                                onUploadPdf = { uri, subj, top ->
                                    specViewModel.uploadAndProcessPdf(context, uri, subj, top, state.language)
                                },
                                onQueryDraftChange = specViewModel::updateKbQueryDraft,
                                onAsk = { specViewModel.askKnowledgeBase(state.language) },
                                onExtractPyqs = { doc: KnowledgeDocumentDoc, yr: Int ->
                                    specViewModel.extractPyqsFromDocument(doc, state.examTrack, yr, state.language)
                                },
                                onOpenPyqReview = { onOpenModule(DashboardModuleId.PYQ) },
                                onRefresh = {
                                    orchState.user?.uid?.let { uid ->
                                        specViewModel.refreshAll(uid, state.examTrack, state.language)
                                    }
                                },
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.PYQ -> PyqLivePanel(
                                state = specState,
                                examTrack = state.examTrack,
                                onSelectExamFilter = specViewModel::setPyqExamFilter,
                                onOpenKnowledgeBase = { onOpenModule(DashboardModuleId.PDF_KNOWLEDGE_BASE) },
                                onStageStructuredImport = { raw, title, yr ->
                                    specViewModel.stageStructuredPyqImport(raw, title, state.examTrack, yr, state.language)
                                },
                                onUpdateDraft = specViewModel::updatePyqDraft,
                                onRemoveDraft = specViewModel::removePyqDraft,
                                onClearDrafts = specViewModel::clearPyqDrafts,
                                onPublishDrafts = { yr ->
                                    specViewModel.publishPyqDrafts(state.examTrack, yr, state.language)
                                },
                                onUpdatePublishedPyq = { id, subj, top, ans, expl ->
                                    specViewModel.updatePublishedPyq(id, subj, top, ans, expl, state.language)
                                },
                                onRefresh = {
                                    orchState.user?.uid?.let { uid ->
                                        specViewModel.refreshAll(uid, state.examTrack, state.language)
                                    }
                                },
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.CURRENT_AFFAIRS -> CurrentAffairsLivePanel(
                                state = specState,
                                examTrack = state.examTrack,
                                language = state.language,
                                onSelectCategory = specViewModel::setCurrentAffairsCategory,
                                onFetchBriefing = { q ->
                                    specViewModel.fetchCurrentAffairs(q, state.examTrack, state.language)
                                },
                                onGenerateMcqs = {
                                    specViewModel.generateCurrentAffairsMcqs(state.examTrack, state.language)
                                },
                                onTranslateItem = specViewModel::translateAffairsItem,
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.MOCK_TEST -> MockTestLivePanel(
                                state = specState,
                                examTrack = state.examTrack,
                                onGenerateAndStart = { cnt, diff ->
                                    specViewModel.generateAndStartMockTest(state.examTrack, cnt, diff, state.language)
                                },
                                onStartSaved = { t: MockTestDoc -> specViewModel.startMockTest(t) },
                                onSelectAnswer = specViewModel::selectMockAnswer,
                                onToggleMark = specViewModel::toggleMarkForReview,
                                onGoToQuestion = specViewModel::goToMockQuestion,
                                onSubmit = { specViewModel.submitActiveMockTest(state.examTrack) },
                                onExitRunner = specViewModel::exitActiveMockTest,
                                onClearReview = specViewModel::clearMockReview,
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.PERFORMANCE_ANALYTICS -> AnalyticsLivePanel(
                                state = specState,
                                onSelectPeriod = { p -> specViewModel.setAnalyticsPeriod(p, state.examTrack) },
                                onSaveReport = { specViewModel.saveCurrentAnalyticsReport(state.examTrack) },
                                onRefresh = {
                                    orchState.user?.uid?.let { uid ->
                                        specViewModel.refreshAll(uid, state.examTrack, state.language)
                                    }
                                },
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.MCQ_PRACTICE -> QuestionBankLivePanel(
                                state = specState,
                                defaultBookmarksOnly = false,
                                onUpdateFilter = specViewModel::updateQuestionBankFilter,
                                onToggleBookmark = { item -> specViewModel.toggleQuestionBookmark(item, state.examTrack, state.language) },
                                onToggleRevised = { item -> specViewModel.toggleQuestionRevised(item, state.examTrack, state.language) },
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.SAVED_QUESTIONS -> QuestionBankLivePanel(
                                state = specState,
                                defaultBookmarksOnly = true,
                                onUpdateFilter = specViewModel::updateQuestionBankFilter,
                                onToggleBookmark = { item -> specViewModel.toggleQuestionBookmark(item, state.examTrack, state.language) },
                                onToggleRevised = { item -> specViewModel.toggleQuestionRevised(item, state.examTrack, state.language) },
                                onClearBanners = specViewModel::clearBanners
                            )
                            DashboardModuleId.STUDY_PLANNER -> StudyPlannerPreview(copy = copy)
                            DashboardModuleId.STUDY_NOTES -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrintableNotesPreview(copy = copy)
                                Button(
                                    onClick = {
                                        onAddNoteToRecall(
                                            examTrackDisplayName(state.examTrack, state.language),
                                            moduleCopy.title
                                        )
                                        onOpenModule(DashboardModuleId.STUDY_PLANNER)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = navinColors.goldContainer,
                                        contentColor = navinColors.onGoldContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("notes_add_to_recall_button")
                                ) {
                                    Text("+ Add to Recall")
                                }
                            }
                            else -> {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, navinColors.cardBorder)
                                ) {
                                    NavinEmptyState(
                                        icon = moduleIcon(moduleId),
                                        title = "${moduleCopy.filterTabs.getOrNull(selectedTab).orEmpty()} • ${copy.missingValue}",
                                        body = copy.emptyWorkspaceBody
                                    )
                                }
                            }
                        }
                    }
                }

                // Planned capabilities checklist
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
                                text = copy.setupChecklistTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            moduleCopy.plannedFeatures.forEach { feat ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = feat,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Connected specialist agent card
                moduleId.linkedAgent?.let { linkedAgent ->
                    val agentCopy = agentCopyFor(linkedAgent, state.language)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = navinColors.goldContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = copy.connectedAgentLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = navinColors.onGoldContainer
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = agentIcon(linkedAgent),
                                        contentDescription = null,
                                        tint = navinColors.onGoldContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = agentCopy.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = agentCopy.roleTag,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onOpenAgent(linkedAgent) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = navinColors.navyBanner,
                                        contentColor = navinColors.onNavyBanner
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("module_open_agent_button")
                                ) {
                                    Text(moduleCopy.actionLabel)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Phase1HonestyBanner(copy = copy) }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
