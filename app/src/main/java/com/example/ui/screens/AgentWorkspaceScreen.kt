package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.localization.AppLanguage
import com.example.core.localization.agentCategoryLabel
import com.example.core.localization.agentCopyFor
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentDraft
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import com.example.core.model.NavinUiState
import com.example.core.orchestrator.AgentSessionDoc
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.orchestrator.DirectAgentResult
import com.example.core.orchestrator.SpecialistExecutionUiState
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.components.OrchestratorAssistantPanel
import com.example.ui.components.agentIcon
import com.example.ui.theme.NavinTheme

/**
 * Clean, uniform, zero-clutter Specialist Agent workspace used across Agents 01–10.
 * Removes raw JSON schemas, internal model IDs, verbose responsibilities/pipelines,
 * redundant bottom link cards, and repeated disclaimer banners.
 */
@Composable
fun AgentWorkspaceScreen(
    agentId: AgentId,
    state: NavinUiState,
    orchState: OrchestratorUiState,
    onAuthResult: (AuthResult) -> Unit,
    onSignOut: () -> Unit,
    onLanguagePrefChange: (LanguagePreference) -> Unit,
    onOrchDraftChange: (String) -> Unit,
    onOrchSend: () -> Unit,
    onOrchNewSession: () -> Unit,
    onOrchOpenHistory: () -> Unit,
    onOrchDismissHistory: () -> Unit,
    onOrchSelectSession: (AgentSessionDoc) -> Unit,
    onOrchDeleteSession: (String) -> Unit,
    onOrchVoiceStatus: (Boolean, String?) -> Unit,
    onOrchVoiceTranscript: (String) -> Unit,
    onOrchClearError: () -> Unit,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onOpenLinkedModule: (DashboardModuleId) -> Unit,
    onSelectAgent: (AgentId) -> Unit,
    onPromptChange: (String) -> Unit,
    onModeChange: (Int) -> Unit,
    onDifficultyChange: (Int) -> Unit,
    onCountChange: (Int) -> Unit,
    onRunSpecialistAgent: (modeLabel: String, difficultyLabel: String, requestedCount: Int?) -> Unit,
    onClearSpecialistResult: () -> Unit,
    onNavigateToSignIn: (promptMessage: String) -> Unit,
    onSaveToNotes: (title: String, body: String) -> Unit = { _, _ -> },
    onAddToSmartRecall: (subject: String, title: String, notes: String) -> Unit = { _, _, _ -> }
) {
    val copy = appCopyFor(state.language)
    val agentCopy = agentCopyFor(agentId, state.language)
    val linkedModuleCopy = moduleCopyFor(agentId.linkedModule, state.language)
    val draft = state.agentDrafts[agentId] ?: AgentDraft()
    val specialistUi = orchState.specialistStates[agentId] ?: SpecialistExecutionUiState()
    val isSignedIn = orchState.user != null
    val navinColors = NavinTheme.colors

    val showCount = agentId == AgentId.MCQ_GENERATION ||
        agentId == AgentId.MOCK_TEST ||
        agentId == AgentId.STUDY_PLANNER
    val showAttachmentBar = !agentId.isOrchestrator && agentId in setOf(
        AgentId.RESEARCH,
        AgentId.SYLLABUS,
        AgentId.MCQ_GENERATION,
        AgentId.PERSONAL_TUTOR,
        AgentId.MOCK_TEST,
        AgentId.KNOWLEDGE_BASE,
        AgentId.STUDY_PLANNER
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinDetailTopBar(
            title = agentCopy.title,
            subtitle = "${agentId.indexLabel} • ${agentCategoryLabel(agentId.category, state.language)}",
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
                // 1. Compact Navy Blue Hero Card (clean pills + optional 1-tap linked module shortcut)
                item {
                    AgentHeroCard(
                        agentId = agentId,
                        title = agentCopy.title,
                        summary = agentCopy.summary,
                        examLabel = examTrackDisplayName(state.examTrack, state.language),
                        linkedModuleTitle = linkedModuleCopy.title,
                        language = state.language,
                        onOpenLinkedModule = { onOpenLinkedModule(agentId.linkedModule) }
                    )
                }

                // Live Chief Orchestrator AI Assistant Panel
                if (agentId.isOrchestrator) {
                    item {
                        OrchestratorAssistantPanel(
                            orchState = orchState,
                            appLanguage = state.language,
                            examTrack = state.examTrack,
                            selectedModel = state.selectedModel,
                            onAuthResult = onAuthResult,
                            onSignOut = onSignOut,
                            onLanguagePrefChange = onLanguagePrefChange,
                            onDraftChange = onOrchDraftChange,
                            onSend = onOrchSend,
                            onNewSession = onOrchNewSession,
                            onOpenHistory = onOrchOpenHistory,
                            onDismissHistory = onOrchDismissHistory,
                            onSelectSession = onOrchSelectSession,
                            onDeleteSession = onOrchDeleteSession,
                            onVoiceStatus = onOrchVoiceStatus,
                            onVoiceTranscript = onOrchVoiceTranscript,
                            onClearError = onOrchClearError
                        )
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, navinColors.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = copy.specialistsSectionTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                AgentId.specialists.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { specialist ->
                                            val spCopy = agentCopyFor(specialist, state.language)
                                            Surface(
                                                onClick = { onSelectAgent(specialist) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("orchestrator_node_${specialist.routeKey}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = specialist.indexLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = navinColors.goldAccentStrong
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = spCopy.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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

                // 2. Simple White Input Card (for all specialist agents)
                if (!agentId.isOrchestrator) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, navinColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = draft.prompt,
                                    onValueChange = onPromptChange,
                                    placeholder = {
                                        Text(
                                            text = agentCopy.inputHint,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    minLines = 2,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = navinColors.navyBanner,
                                        unfocusedBorderColor = navinColors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("agent_prompt_input_${agentId.routeKey}")
                                )

                                // Compact mode pills (single horizontal row)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    agentCopy.modes.forEachIndexed { idx, label ->
                                        FilterChip(
                                            selected = draft.selectedOptionIndex == idx,
                                            onClick = { onModeChange(idx) },
                                            label = { Text(label, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = navinColors.navyBanner,
                                                selectedLabelColor = navinColors.onNavyBanner
                                            )
                                        )
                                    }
                                }

                                // Compact difficulty pills + optional count stepper
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    copy.difficultyOptions.forEachIndexed { idx, label ->
                                        FilterChip(
                                            selected = draft.selectedDifficultyIndex == idx,
                                            onClick = { onDifficultyChange(idx) },
                                            label = { Text(label, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = navinColors.goldContainer,
                                                selectedLabelColor = navinColors.onGoldContainer
                                            )
                                        )
                                    }
                                }

                                if (showCount) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = copy.countLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onCountChange(draft.selectedCount - 5) }) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease count")
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = navinColors.subtleSurface,
                                                border = BorderStroke(1.dp, navinColors.cardBorder)
                                            ) {
                                                Text(
                                                    text = draft.selectedCount.toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                )
                                            }
                                            IconButton(onClick = { onCountChange(draft.selectedCount + 5) }) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase count")
                                            }
                                        }
                                    }
                                }

                                // Direct attachment shortcuts where relevant (100 MB PDF / 25 MB Photo)
                                if (showAttachmentBar) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AttachmentShortcutPill(
                                            icon = Icons.Rounded.PictureAsPdf,
                                            label = when (state.language) {
                                                AppLanguage.GU -> "PDF (100 MB)"
                                                AppLanguage.HI -> "PDF (100 MB)"
                                                AppLanguage.EN -> "PDF (100 MB)"
                                            },
                                            onClick = { onOpenLinkedModule(DashboardModuleId.PDF_KNOWLEDGE_BASE) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        AttachmentShortcutPill(
                                            icon = Icons.Rounded.CameraAlt,
                                            label = when (state.language) {
                                                AppLanguage.GU -> "ફોટો (25 MB)"
                                                AppLanguage.HI -> "फ़ोटो (25 MB)"
                                                AppLanguage.EN -> "Photo (25 MB)"
                                            },
                                            onClick = {
                                                val dest = if (agentId == AgentId.SYLLABUS) {
                                                    DashboardModuleId.SYLLABUS
                                                } else {
                                                    DashboardModuleId.PDF_KNOWLEDGE_BASE
                                                }
                                                onOpenLinkedModule(dest)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                if (!isSignedIn) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = navinColors.pendingBg,
                                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Security,
                                                contentDescription = null,
                                                tint = navinColors.pendingText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = when (state.language) {
                                                    AppLanguage.GU -> "AI સુવિધા વાપરવા Google થી સાઈન-ઈન કરો."
                                                    AppLanguage.HI -> "AI सुविधा के लिए Google से साइन-इन करें।"
                                                    AppLanguage.EN -> "Sign in with Google to run AI requests."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = navinColors.pendingText
                                            )
                                        }
                                    }
                                }

                                val selectedMode = agentCopy.modes.getOrElse(draft.selectedOptionIndex) { "" }
                                val selectedDifficulty = copy.difficultyOptions.getOrElse(draft.selectedDifficultyIndex) { "" }
                                val targetCount = if (showCount) draft.selectedCount else null

                                Button(
                                    onClick = {
                                        if (!isSignedIn) {
                                            onNavigateToSignIn(copy.backendPendingBody)
                                        } else if (!specialistUi.isLoading) {
                                            onRunSpecialistAgent(selectedMode, selectedDifficulty, targetCount)
                                        }
                                    },
                                    enabled = !specialistUi.isLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = navinColors.navyBanner,
                                        contentColor = navinColors.onNavyBanner
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("agent_validate_button_${agentId.routeKey}")
                                ) {
                                    when {
                                        specialistUi.isLoading -> {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = navinColors.goldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(copy.generatingWithAiLabel, style = MaterialTheme.typography.labelLarge)
                                        }
                                        !isSignedIn -> {
                                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(copy.signInToUseAiCta, style = MaterialTheme.typography.labelLarge)
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = navinColors.goldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = specialistCtaLabel(agentId, state.language),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                specialistUi.errorMessage?.let { err ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            SelectionContainer {
                                                Text(
                                                    text = err,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Structured, Visual Output Card OR 4. Single Friendly Empty State
                    item {
                        val result = specialistUi.result
                        if (result != null) {
                            StructuredAgentOutputCard(
                                agentId = agentId,
                                agentTitle = agentCopy.title,
                                examLabel = examTrackDisplayName(state.examTrack, state.language),
                                result = result,
                                language = state.language,
                                sourcesLabel = copy.aiSourcesLabel,
                                onSaveToNotes = onSaveToNotes,
                                onAddToSmartRecall = onAddToSmartRecall,
                                onClear = onClearSpecialistResult
                            )
                        } else if (!specialistUi.isLoading) {
                            AgentFriendlyEmptyState(
                                agentId = agentId,
                                language = state.language,
                                samplePrompt = agentSamplePrompt(agentId, state.language),
                                linkedModuleTitle = linkedModuleCopy.title,
                                onUseSample = { onPromptChange(agentSamplePrompt(agentId, state.language)) },
                                onUploadPdf = { onOpenLinkedModule(DashboardModuleId.PDF_KNOWLEDGE_BASE) },
                                onOpenModule = { onOpenLinkedModule(agentId.linkedModule) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun AgentHeroCard(
    agentId: AgentId,
    title: String,
    summary: String,
    examLabel: String,
    linkedModuleTitle: String,
    language: AppLanguage,
    onOpenLinkedModule: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (agentId.isOrchestrator) {
                Image(
                    painter = painterResource(id = R.drawable.img_orchestrator_hub_1797761438427),
                    contentDescription = stringResource(R.string.cd_orchestrator_diagram),
                    contentScale = ContentScale.Crop,
                    alpha = 0.25f,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                navinColors.navyBanner.copy(alpha = 0.8f),
                                navinColors.navyBannerElevated.copy(alpha = 0.94f)
                            )
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(navinColors.goldAccent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = agentIcon(agentId),
                            contentDescription = null,
                            tint = navinColors.goldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${agentId.indexLabel} • $title",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onNavyBanner,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = navinColors.onNavyBanner.copy(alpha = 0.84f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Clean user-facing status/context pills + optional 1-tap linked module shortcut
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroPill(text = examLabel, isGold = false)
                    HeroPill(text = "Gemini AI", isGold = false)
                    HeroPill(
                        text = when (language) {
                            AppLanguage.GU -> "● સક્રિય"
                            AppLanguage.HI -> "● सक्रिय"
                            AppLanguage.EN -> "● Active"
                        },
                        isGold = true
                    )
                    if (!agentId.isOrchestrator) {
                        Surface(
                            onClick = onOpenLinkedModule,
                            shape = RoundedCornerShape(50),
                            color = navinColors.goldAccent.copy(alpha = 0.22f),
                            border = BorderStroke(0.9.dp, navinColors.goldAccent.copy(alpha = 0.75f)),
                            modifier = Modifier.testTag("agent_hero_module_shortcut")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = linkedModuleTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = navinColors.goldAccent,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = navinColors.goldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPill(text: String, isGold: Boolean) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = navinColors.onNavyBanner.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isGold) navinColors.goldAccent else navinColors.onNavyBanner,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun AttachmentShortcutPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = navinColors.subtleSurface,
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = navinColors.navyBanner,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StructuredAgentOutputCard(
    agentId: AgentId,
    agentTitle: String,
    examLabel: String,
    result: DirectAgentResult,
    language: AppLanguage,
    sourcesLabel: String,
    onSaveToNotes: (title: String, body: String) -> Unit,
    onAddToSmartRecall: (subject: String, title: String, notes: String) -> Unit,
    onClear: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val clipboard = LocalClipboardManager.current
    var copiedFeedback by remember(result) { mutableStateOf(false) }
    var savedNoteFeedback by remember(result) { mutableStateOf(false) }
    var recallFeedback by remember(result) { mutableStateOf(false) }

    val plainExportText = remember(result) {
        buildString {
            if (result.summary.isNotBlank()) appendLine(result.summary).appendLine()
            if (result.body.isNotBlank()) appendLine(result.body).appendLine()
            result.mcqs.forEachIndexed { idx, q ->
                appendLine("Q${idx + 1}. ${q.question}")
                q.options.forEachIndexed { optIdx, opt ->
                    appendLine("  ${'A' + optIdx}) $opt")
                }
                appendLine("Ans: ${q.correctOption} — ${q.explanation}").appendLine()
            }
            if (result.sources.isNotEmpty()) {
                appendLine(sourcesLabel)
                result.sources.forEach { appendLine("• $it") }
            }
        }.trim()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_ai_result_${agentId.routeKey}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + compact KPI count pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = navinColors.goldContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = navinColors.onGoldContainer,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "AI પરિણામ"
                            AppLanguage.HI -> "AI परिणाम"
                            AppLanguage.EN -> "AI Output"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (result.mcqs.isNotEmpty()) {
                        OutputStatPill("${result.mcqs.size} MCQs")
                    }
                    if (result.sources.isNotEmpty()) {
                        OutputStatPill("${result.sources.size} Sources")
                    }
                }
            }

            // Quick Action Row: Copy | Save to Notes | Smart Recall | Clear
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = navinColors.subtleSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutputQuickAction(
                        icon = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        label = if (copiedFeedback) "✓" else when (language) {
                            AppLanguage.GU -> "કૉપિ"
                            AppLanguage.HI -> "कॉपी"
                            AppLanguage.EN -> "Copy"
                        },
                        tint = if (copiedFeedback) navinColors.successText else navinColors.navyBanner,
                        onClick = {
                            clipboard.setText(AnnotatedString(plainExportText))
                            copiedFeedback = true
                        }
                    )
                    OutputQuickAction(
                        icon = if (savedNoteFeedback) Icons.Rounded.Check else Icons.Rounded.NoteAdd,
                        label = if (savedNoteFeedback) "✓" else when (language) {
                            AppLanguage.GU -> "નોટ્સ"
                            AppLanguage.HI -> "नोट्स"
                            AppLanguage.EN -> "Notes"
                        },
                        tint = if (savedNoteFeedback) navinColors.successText else navinColors.navyBanner,
                        onClick = {
                            onSaveToNotes(result.summary.ifBlank { agentTitle }, plainExportText)
                            savedNoteFeedback = true
                        }
                    )
                    OutputQuickAction(
                        icon = if (recallFeedback) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
                        label = if (recallFeedback) "✓" else when (language) {
                            AppLanguage.GU -> "રિકૉલ"
                            AppLanguage.HI -> "रिकॉल"
                            AppLanguage.EN -> "Recall"
                        },
                        tint = if (recallFeedback) navinColors.successText else navinColors.goldAccentStrong,
                        onClick = {
                            onAddToSmartRecall(
                                examLabel,
                                result.summary.ifBlank { agentTitle }.take(120),
                                plainExportText.take(600)
                            )
                            recallFeedback = true
                        }
                    )
                    OutputQuickAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = when (language) {
                            AppLanguage.GU -> "સાફ"
                            AppLanguage.HI -> "साफ़"
                            AppLanguage.EN -> "Clear"
                        },
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onClear
                    )
                }
            }

            HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))

            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (result.summary.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = navinColors.goldContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = result.summary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = navinColors.onGoldContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (result.body.isNotBlank()) {
                        FormattedStructuredBody(body = result.body)
                    }

                    if (result.mcqs.isNotEmpty()) {
                        result.mcqs.forEachIndexed { idx, q ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = navinColors.subtleSurface,
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Q${idx + 1}. ${q.question}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    q.options.forEachIndexed { optIdx, opt ->
                                        val letter = ('A' + optIdx).toString()
                                        val isCorrect = q.correctOption.equals(letter, ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCorrect) navinColors.successBg else MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "$letter) $opt",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isCorrect) navinColors.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (q.explanation.isNotBlank()) {
                                        Text(
                                            text = "✓ ${q.correctOption}: ${q.explanation}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = navinColors.navyBanner
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (result.sources.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = sourcesLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.goldAccentStrong
                            )
                            result.sources.forEach { src ->
                                Text(
                                    text = "• $src",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormattedStructuredBody(body: String) {
    val navinColors = NavinTheme.colors
    val lines = remember(body) { body.lines().map { it.trim() }.filter { it.isNotEmpty() } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { line ->
            when {
                line.startsWith("### ") || line.startsWith("## ") || line.startsWith("# ") -> {
                    Text(
                        text = line.trimStart('#', ' '),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(navinColors.goldAccentStrong)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = line.drop(2).replace("**", "").trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                else -> {
                    Text(
                        text = line.replace("**", ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun OutputStatPill(label: String) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = navinColors.subtleSurface,
        border = BorderStroke(1.dp, navinColors.cardBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun OutputQuickAction(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AgentFriendlyEmptyState(
    agentId: AgentId,
    language: AppLanguage,
    samplePrompt: String,
    linkedModuleTitle: String,
    onUseSample: () -> Unit,
    onUploadPdf: () -> Unit,
    onOpenModule: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = navinColors.goldContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = agentIcon(agentId),
                        contentDescription = null,
                        tint = navinColors.onGoldContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = when (language) {
                    AppLanguage.GU -> "શરૂ કરવા માટે પ્રશ્ન અથવા ટોપિક લખો"
                    AppLanguage.HI -> "शुरू करने के लिए प्रश्न या टॉपिक लिखें"
                    AppLanguage.EN -> "Enter a topic or question to get started"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUseSample,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "ઉદાહરણ"
                            AppLanguage.HI -> "उदाहरण"
                            AppLanguage.EN -> "Try Sample"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = if (agentId == AgentId.KNOWLEDGE_BASE) onUploadPdf else onOpenModule,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (agentId == AgentId.KNOWLEDGE_BASE) {
                            when (language) {
                                AppLanguage.GU -> "PDF અપલોડ"
                                AppLanguage.HI -> "PDF अपलोड"
                                AppLanguage.EN -> "Upload PDF"
                            }
                        } else linkedModuleTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun specialistCtaLabel(agentId: AgentId, language: AppLanguage): String = when (agentId) {
    AgentId.PYQ_ANALYSIS, AgentId.PERFORMANCE_ANALYTICS -> when (language) {
        AppLanguage.GU -> "✨ વિશ્લેષણ કરો"
        AppLanguage.HI -> "✨ विश्लेषण करें"
        AppLanguage.EN -> "✨ Analyze Now"
    }
    AgentId.MCQ_GENERATION, AgentId.MOCK_TEST, AgentId.STUDY_PLANNER -> when (language) {
        AppLanguage.GU -> "✨ બનાવો"
        AppLanguage.HI -> "✨ बनाएं"
        AppLanguage.EN -> "✨ Generate"
    }
    else -> when (language) {
        AppLanguage.GU -> "✨ AI જવાબ મેળવો"
        AppLanguage.HI -> "✨ AI उत्तर पाएं"
        AppLanguage.EN -> "✨ Ask AI"
    }
}

private fun agentSamplePrompt(agentId: AgentId, language: AppLanguage): String = when (agentId) {
    AgentId.RESEARCH -> when (language) {
        AppLanguage.GU -> "ભારતીય બંધારણમાં આમુખનું મહત્વ અને સુધારાઓ સમજાવો"
        AppLanguage.HI -> "भारतीय संविधान में प्रस्तावना का महत्व और संशोधन समझाएं"
        AppLanguage.EN -> "Explain the significance and amendments of the Indian Preamble"
    }
    AgentId.SYLLABUS -> when (language) {
        AppLanguage.GU -> "ભારતીય રાજવ્યવસ્થાના મુખ્ય નેનો-ટોપિક્સની યાદી આપો"
        AppLanguage.HI -> "भारतीय राजव्यवस्था के मुख्य नैनो-टॉपिक सूचीबद्ध करें"
        AppLanguage.EN -> "Break down Indian Polity into key nano-topics"
    }
    AgentId.MCQ_GENERATION -> when (language) {
        AppLanguage.GU -> "મૂળભૂત અધિકારો (કલમ 12 થી 35) પર MCQ બનાવો"
        AppLanguage.HI -> "मौलिक अधिकारों (अनुच्छेद 12-35) पर MCQ बनाएं"
        AppLanguage.EN -> "Generate MCQs on Fundamental Rights (Articles 12–35)"
    }
    AgentId.CURRENT_AFFAIRS -> when (language) {
        AppLanguage.GU -> "તાજેતરની મહત્વની ગુજરાત અને રાષ્ટ્રીય સરકારી યોજનાઓ"
        AppLanguage.HI -> "हाल की प्रमुख गुजरात और राष्ट्रीय सरकारी योजनाएं"
        AppLanguage.EN -> "Recent key Gujarat and National government schemes"
    }
    AgentId.PERSONAL_TUTOR -> when (language) {
        AppLanguage.GU -> "42મો અને 44મો બંધારણીય સુધારો સરળ રીતે સમજાવો"
        AppLanguage.HI -> "42वां और 44वां संविधान संशोधन सरल भाषा में समझाएं"
        AppLanguage.EN -> "Explain the 42nd vs 44th Constitutional Amendment simply"
    }
    AgentId.MOCK_TEST -> when (language) {
        AppLanguage.GU -> "ગુજરાતનો ઇતિહાસ અને બંધારણ મિશ્ર મોક ટેસ્ટ"
        AppLanguage.HI -> "गुजरात का इतिहास और संविधान मिश्रित मॉक टेस्ट"
        AppLanguage.EN -> "Mixed mock test on Gujarat History and Indian Polity"
    }
    AgentId.PERFORMANCE_ANALYTICS -> when (language) {
        AppLanguage.GU -> "મારા નબળા વિષયો સુધારવા માટેની રણનીતિ આપો"
        AppLanguage.HI -> "मेरे कमजोर विषयों को सुधारने की रणनीति दें"
        AppLanguage.EN -> "Strategy to improve accuracy on my weak exam topics"
    }
    AgentId.KNOWLEDGE_BASE -> when (language) {
        AppLanguage.GU -> "મારી અપલોડ કરેલી PDF નો મુખ્ય સારાંશ આપો"
        AppLanguage.HI -> "मेरी अपलोड की गई PDF का मुख्य सारांश दें"
        AppLanguage.EN -> "Summarize key exam facts from my uploaded PDF"
    }
    AgentId.STUDY_PLANNER -> when (language) {
        AppLanguage.GU -> "PSI માટે 30 દિવસનું દૈનિક રિવિઝન ટાઈમટેબલ બનાવો"
        AppLanguage.HI -> "PSI के लिए 30 दिन का दैनिक रिवीजन टाइमटेबल बनाएं"
        AppLanguage.EN -> "Create a 30-day daily revision timetable for PSI"
    }
    else -> "Indian Polity — Preamble & Fundamental Rights"
}
