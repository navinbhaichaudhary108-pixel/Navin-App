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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.localization.agentCategoryLabel
import com.example.core.localization.agentCopyFor
import com.example.core.localization.appCopyFor
import com.example.core.localization.examTrackDisplayName
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentDraft
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import com.example.core.model.NavinUiState
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AgentSessionDoc
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.orchestrator.SpecialistExecutionUiState
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.components.OrchestratorAssistantPanel
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.components.agentIcon
import com.example.ui.components.moduleIcon
import com.example.ui.theme.NavinTheme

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
    onNavigateToSignIn: (promptMessage: String) -> Unit
) {
    val copy = appCopyFor(state.language)
    val agentCopy = agentCopyFor(agentId, state.language)
    val linkedModuleCopy = moduleCopyFor(agentId.linkedModule, state.language)
    val draft = state.agentDrafts[agentId] ?: AgentDraft()
    val specialistUi = orchState.specialistStates[agentId] ?: SpecialistExecutionUiState()
    val isSignedIn = orchState.user != null
    val navinColors = NavinTheme.colors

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
                // Hero Agent Identity Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (agentId.isOrchestrator) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_orchestrator_hub_1797761438427),
                                    contentDescription = stringResource(R.string.cd_orchestrator_diagram),
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.28f,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                navinColors.navyBanner.copy(alpha = 0.72f),
                                                navinColors.navyBannerElevated.copy(alpha = 0.9f)
                                            )
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(navinColors.goldAccent.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = agentIcon(agentId),
                                            contentDescription = null,
                                            tint = navinColors.goldAccent,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = navinColors.goldAccent.copy(alpha = 0.2f),
                                            border = BorderStroke(0.8.dp, navinColors.goldAccent.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "${agentId.indexLabel} • ${agentCopy.roleTag}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = navinColors.goldAccent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = agentCopy.title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = navinColors.onNavyBanner
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = agentCopy.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = navinColors.onNavyBanner.copy(alpha = 0.88f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = navinColors.onNavyBanner.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = examTrackDisplayName(state.examTrack, state.language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = navinColors.onNavyBanner,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = navinColors.goldAccent.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = state.selectedModel.id,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = navinColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    val registrySpec = AgentRegistry.getByAppAgentId(agentId)
                                    val statusLabel = when {
                                        agentId.isOrchestrator -> "LIVE • 10/10 AGENTS"
                                        registrySpec?.operationalStatus?.isOperationalInPhase2 == true -> "OPERATIONAL"
                                        else -> "UNAVAILABLE"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (agentId.isOrchestrator || registrySpec?.operationalStatus?.isOperationalInPhase2 == true) {
                                            navinColors.goldAccent.copy(alpha = 0.28f)
                                        } else {
                                            navinColors.onNavyBanner.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = navinColors.onNavyBanner,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Chief Orchestrator AI Assistant Panel (Phase 2)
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

                    // Orchestrator quick routing grid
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
                                                    .testTag("orchestrator_node_${specialist.routeKey}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = specialist.indexLabel,
                                                        style = MaterialTheme.typography.labelSmall,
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

                // Structured Request Composer (shown for specialist agent workspaces)
                if (!agentId.isOrchestrator) item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = copy.inputLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = draft.prompt,
                                onValueChange = onPromptChange,
                                placeholder = {
                                    Text(
                                        text = if (agentId.isOrchestrator) copy.chatPlaceholderHint else agentCopy.inputHint,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("agent_prompt_input_${agentId.routeKey}")
                            )

                            Text(
                                text = copy.modeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                agentCopy.modes.forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = draft.selectedOptionIndex == idx,
                                        onClick = { onModeChange(idx) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        )
                                    )
                                }
                            }

                            Text(
                                text = copy.difficultyLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                copy.difficultyOptions.forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = draft.selectedDifficultyIndex == idx,
                                        onClick = { onDifficultyChange(idx) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }

                            if (agentId == AgentId.MCQ_GENERATION || agentId == AgentId.MOCK_TEST || agentId == AgentId.STUDY_PLANNER) {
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
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = draft.selectedCount.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                        IconButton(onClick = { onCountChange(draft.selectedCount + 5) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase count")
                                        }
                                    }
                                }
                            }

                            val selectedMode = agentCopy.modes.getOrElse(draft.selectedOptionIndex) { "" }
                            val selectedDifficulty = copy.difficultyOptions.getOrElse(draft.selectedDifficultyIndex) { "" }
                            val showCount = agentId == AgentId.MCQ_GENERATION || agentId == AgentId.MOCK_TEST || agentId == AgentId.STUDY_PLANNER
                            val targetCount = if (showCount) draft.selectedCount else null

                            if (!isSignedIn) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = navinColors.pendingBg,
                                    border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.5f)),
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
                                            text = copy.backendPendingBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = navinColors.pendingText
                                        )
                                    }
                                }
                            }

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
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("agent_validate_button_${agentId.routeKey}")
                            ) {
                                when {
                                    specialistUi.isLoading -> {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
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
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(copy.generateWithAiCta, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            specialistUi.errorMessage?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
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

                            specialistUi.result?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("agent_ai_result_${agentId.routeKey}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = copy.aiResponseTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            TextButton(
                                                onClick = onClearSpecialistResult,
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(copy.aiClearResponseLabel)
                                            }
                                        }
                                        if (res.modelUsed.isNotBlank()) {
                                            val modelBadge = buildString {
                                                append("${copy.aiModelUsedLabel}: ${res.modelUsed}")
                                                if (res.fallbackUsed) append(" (${copy.aiFallbackBadge})")
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = navinColors.goldContainer
                                            ) {
                                                Text(
                                                    text = modelBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = navinColors.onGoldContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        SelectionContainer {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (res.summary.isNotBlank()) {
                                                    Text(
                                                        text = res.summary,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                if (res.body.isNotBlank()) {
                                                    Text(
                                                        text = res.body,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                if (res.mcqs.isNotEmpty()) {
                                                    res.mcqs.forEachIndexed { idx, q ->
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.surface,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.padding(10.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = "Q${idx + 1}. ${q.question}",
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                q.options.forEachIndexed { optIdx, opt ->
                                                                    val letter = ('A' + optIdx)
                                                                    Text(
                                                                        text = "$letter) $opt",
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                                Text(
                                                                    text = "Ans: ${q.correctOption} — ${q.explanation}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (res.sources.isNotEmpty()) {
                                                    Text(
                                                        text = copy.aiSourcesLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = navinColors.goldAccentStrong
                                                    )
                                                    res.sources.forEach { src ->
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
                    }
                }

                // Responsibilities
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
                            Text(copy.responsibilitiesTitle, style = MaterialTheme.typography.titleMedium)
                            agentCopy.responsibilities.forEach { responsibility ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(responsibility, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Pipeline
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
                            Text(copy.pipelineTitle, style = MaterialTheme.typography.titleMedium)
                            agentCopy.pipelineSteps.forEachIndexed { idx, step ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(step, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Schema
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Code, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.outputSchemaTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("{", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    agentCopy.outputSchemaFields.forEachIndexed { idx, field ->
                                        val comma = if (idx < agentCopy.outputSchemaFields.lastIndex) "," else ""
                                        Text(
                                            text = "  \"$field\": \"<json_value>\"$comma",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                // Linked module shortcut
                item {
                    OutlinedButton(
                        onClick = { onOpenLinkedModule(agentId.linkedModule) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, navinColors.goldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("agent_linked_module_button")
                    ) {
                        Icon(moduleIcon(agentId.linkedModule), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${copy.linkedModuleLabel}: ${linkedModuleCopy.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                item { Phase1HonestyBanner(copy = copy) }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
