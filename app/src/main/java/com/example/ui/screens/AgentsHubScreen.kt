package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.localization.AppLanguage
import com.example.core.localization.agentCategoryLabel
import com.example.core.localization.appCopyFor
import com.example.core.model.AgentCategory
import com.example.core.model.AgentId
import com.example.core.model.NavinUiState
import com.example.core.orchestrator.AgentSessionDoc
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.NavinAiActionCardState
import com.example.core.orchestrator.NavinAiPendingAction
import com.example.core.orchestrator.OrchestratorUiState
import com.example.ui.components.AgentListCard
import com.example.ui.components.NavinAiChatPane
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.RecallLiveSnapshot
import com.example.ui.theme.NavinTheme

/**
 * Unified "Navin AI" Command Center combining conversational Chief Orchestrator chat
 * and the uniform directory of all 10 Specialist Agents (01–10).
 */
@Composable
fun AgentsHubScreen(
    state: NavinUiState,
    orchState: OrchestratorUiState,
    recallSnapshot: RecallLiveSnapshot,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onSelectCategory: (AgentCategory?) -> Unit,
    onOpenAgent: (AgentId) -> Unit,
    onOpenSmartRecall: () -> Unit,
    onAuthResult: (AuthResult) -> Unit,
    onLanguagePrefChange: (LanguagePreference) -> Unit,
    onDraftChange: (String) -> Unit,
    onSendQuery: (overrideQuery: String?) -> Unit,
    onNewSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismissHistory: () -> Unit,
    onSelectSession: (AgentSessionDoc) -> Unit,
    onDeleteSession: (String) -> Unit,
    onVoiceStatus: (Boolean, String?) -> Unit,
    onVoiceTranscript: (String) -> Unit,
    onClearError: () -> Unit,
    onAttachPdf: (android.net.Uri) -> Unit,
    onAttachImage: (android.net.Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onConfirmAction: (NavinAiActionCardState) -> Unit,
    onDismissAction: (String) -> Unit,
    onOpenActionTarget: (NavinAiPendingAction) -> Unit
) {
    val context = LocalContext.current
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    // 0 = Chat (ચેટ), 1 = Agents (એજન્ટ્સ)
    var selectedMode by rememberSaveable { mutableIntStateOf(0) }
    var showAttachMenu by remember { mutableStateOf(false) }

    val specialists = remember(state.selectedAgentCategory) {
        if (state.selectedAgentCategory == null) {
            AgentId.specialists
        } else {
            AgentId.specialists.filter { it.category == state.selectedAgentCategory }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedMode = 0
            onAttachPdf(uri)
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMode = 0
            onAttachImage(uri)
        }
    }

    val voiceIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onVoiceStatus(false, null)
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            selectedMode = 0
            onVoiceTranscript(spoken)
        }
    }

    fun launchSpeechRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onVoiceStatus(false, "Voice recognition is unavailable on this device.")
            return
        }
        val localeTag = when (orchState.languagePreference) {
            LanguagePreference.GU -> "gu-IN"
            LanguagePreference.HI -> "hi-IN"
            LanguagePreference.EN -> "en-IN"
            LanguagePreference.AUTO -> when (state.language) {
                AppLanguage.GU -> "gu-IN"
                AppLanguage.HI -> "hi-IN"
                AppLanguage.EN -> "en-IN"
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Navin AI")
        }
        runCatching {
            onVoiceStatus(true, null)
            voiceIntentLauncher.launch(intent)
        }.onFailure {
            onVoiceStatus(false, "Unable to open voice input.")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSpeechRecognition()
        else onVoiceStatus(false, "Microphone permission denied.")
    }

    fun triggerMic() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) launchSpeechRecognition()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.agentsHubSubtitle,
            onLanguageClick = onOpenLanguageSheet,
            onThemeToggleClick = onCycleTheme,
            onNotificationClick = onOpenNotifications,
            onMenuClick = onOpenMenu
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sleek Navy Hero Card with status pill ("● 10/10 સક્રિય")
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.72f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_orchestrator_hub_1797761438427),
                                contentDescription = stringResource(R.string.cd_orchestrator_diagram),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(20.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                navinColors.navyBanner.copy(alpha = 0.35f),
                                                navinColors.navyBanner.copy(alpha = 0.92f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Navin AI",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    // Single sleek active status pill replacing bottom English legend card
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = navinColors.navyBannerElevated.copy(alpha = 0.9f),
                                        border = BorderStroke(0.8.dp, navinColors.goldAccent.copy(alpha = 0.8f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(navinColors.successText)
                                            )
                                            Text(
                                                text = when (state.language) {
                                                    AppLanguage.GU -> "10/10 સક્રિય"
                                                    AppLanguage.HI -> "10/10 सक्रिय"
                                                    AppLanguage.EN -> "10/10 Live"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = navinColors.goldAccent
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = when (state.language) {
                                        AppLanguage.GU -> "એક જ જગ્યાએ AI ચેટ અને ૧૦ નિષ્ણાત એજન્ટ્સ"
                                        AppLanguage.HI -> "एक ही जगह AI चैट और 10 विशेषज्ञ एजेंट"
                                        AppLanguage.EN -> "Unified AI Chat & 10 Specialist Agents"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                            }
                        }
                    }
                }

                // Dual-Mode Segmented Switcher: ચેટ (Chat) | એજન્ટ્સ (Agents)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SegmentPill(
                                label = when (state.language) {
                                    AppLanguage.GU -> "ચેટ (Chat)"
                                    AppLanguage.HI -> "चैट (Chat)"
                                    AppLanguage.EN -> "Chat"
                                },
                                icon = Icons.Rounded.ChatBubbleOutline,
                                selected = selectedMode == 0,
                                onClick = { selectedMode = 0 },
                                testTag = "navin_ai_mode_chat",
                                modifier = Modifier.weight(1f)
                            )
                            SegmentPill(
                                label = when (state.language) {
                                    AppLanguage.GU -> "એજન્ટ્સ (Agents)"
                                    AppLanguage.HI -> "एजेंट्स (Agents)"
                                    AppLanguage.EN -> "Agents (10)"
                                },
                                icon = Icons.Rounded.GridView,
                                selected = selectedMode == 1,
                                onClick = { selectedMode = 1 },
                                testTag = "navin_ai_mode_agents",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (selectedMode == 0) {
                    // Unified Chat Workspace with Actionable Confirmation Cards
                    item {
                        NavinAiChatPane(
                            orchState = orchState,
                            appLanguage = state.language,
                            examTrack = state.examTrack,
                            selectedModel = state.selectedModel,
                            actionCards = orchState.actionCards,
                            recallSnapshot = recallSnapshot,
                            onAuthResult = onAuthResult,
                            onLanguagePrefChange = onLanguagePrefChange,
                            onNewSession = onNewSession,
                            onOpenHistory = onOpenHistory,
                            onDismissHistory = onDismissHistory,
                            onSelectSession = onSelectSession,
                            onDeleteSession = onDeleteSession,
                            onClearError = onClearError,
                            onQuickPromptClick = { prompt ->
                                onSendQuery(prompt)
                            },
                            onConfirmAction = onConfirmAction,
                            onDismissAction = onDismissAction,
                            onOpenActionTarget = onOpenActionTarget
                        )
                    }
                } else {
                    // Smart Recall shortcut card styled identically to AgentListCard
                    item {
                        Card(
                            onClick = onOpenSmartRecall,
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_hub_smart_recall_shortcut")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(navinColors.goldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Smart Recall",
                                        tint = navinColors.onGoldContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "R1–R5",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = navinColors.goldContainer.copy(alpha = 0.65f)
                                        ) {
                                            Text(
                                                text = when (state.language) {
                                                    AppLanguage.GU -> "રિવિઝન હબ"
                                                    AppLanguage.HI -> "रिवीज़न हब"
                                                    AppLanguage.EN -> "Revision Hub"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = navinColors.onGoldContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = when (state.language) {
                                            AppLanguage.GU -> "Smart Recall (રિવિઝન હબ)"
                                            AppLanguage.HI -> "Smart Recall (रिवीज़न हब)"
                                            AppLanguage.EN -> "Smart Recall Hub"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = when (state.language) {
                                            AppLanguage.GU -> "આજે બાકી: ${recallSnapshot.dueToday} • ફોકસ ટાઇમર અને સ્પેસ્ડ રિવિઝન ટ્રેકર."
                                            AppLanguage.HI -> "आज बाकी: ${recallSnapshot.dueToday} • फोकस टाइमर और स्पेस्ड रिवीज़न ट्रैकर।"
                                            AppLanguage.EN -> "Due today: ${recallSnapshot.dueToday} • Focus timer & spaced revision tracker."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minLines = 2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.size(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open Smart Recall",
                                        tint = navinColors.goldAccentStrong,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Filter chips: બધા, અભ્યાસ સામગ્રી, મૂલ્યાંકન, માર્ગદર્શન
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = copy.specialistsSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = state.selectedAgentCategory == null,
                                    onClick = { onSelectCategory(null) },
                                    label = { Text(copy.filterAll) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = navinColors.goldContainer,
                                        selectedLabelColor = navinColors.onGoldContainer
                                    ),
                                    modifier = Modifier.testTag("agent_filter_all")
                                )
                                listOf(
                                    AgentCategory.CONTENT,
                                    AgentCategory.ASSESSMENT,
                                    AgentCategory.COACHING
                                ).forEach { cat ->
                                    FilterChip(
                                        selected = state.selectedAgentCategory == cat,
                                        onClick = { onSelectCategory(cat) },
                                        label = { Text(agentCategoryLabel(cat, state.language)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        ),
                                        modifier = Modifier.testTag("agent_filter_${cat.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // Uniform 10 Specialist Agents (01–10)
                    items(specialists, key = { it.routeKey }) { agentId ->
                        AgentListCard(
                            agentId = agentId,
                            language = state.language,
                            onClick = { onOpenAgent(agentId) }
                        )
                    }
                }
            }
        }

        // Bottom Docked Quick-Action Chips (Chat mode) + Compact Quick Ask / Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(0.6.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Attachment preview / processing strip
                if (orchState.isProcessingAttachment) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text(
                            text = orchState.attachmentProgress.ifBlank {
                                when (state.language) {
                                    AppLanguage.GU -> "PDF / ઇમેજ વાંચી રહ્યા છીએ..."
                                    AppLanguage.HI -> "PDF / इमेज पढ़ रहे हैं..."
                                    AppLanguage.EN -> "Reading PDF / image..."
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (!orchState.attachedLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = navinColors.goldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = navinColors.onGoldContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = orchState.attachedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = navinColors.onGoldContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearAttachment) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove attachment",
                                    tint = navinColors.onGoldContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Quick-tap action chips directly above composer (only in Chat mode)
                if (selectedMode == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickActionChips(state.language).forEachIndexed { idx, chip ->
                            Surface(
                                onClick = {
                                    when (chip.actionKind) {
                                        QuickChipKind.SUMMARIZE -> {
                                            if (orchState.attachedContext.isNullOrBlank()) {
                                                onDraftChange(chip.query)
                                            } else {
                                                onSendQuery(chip.query)
                                            }
                                        }
                                        QuickChipKind.DRAFT -> onDraftChange(chip.query)
                                        QuickChipKind.SEND -> onSendQuery(chip.query)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                border = BorderStroke(0.8.dp, navinColors.cardBorder),
                                modifier = Modifier.testTag("navin_ai_quick_chip_$idx")
                            ) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Unified Quick Ask / Chat Composer Row (jumps straight into Chat if used from Agents mode!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        IconButton(
                            onClick = { showAttachMenu = true },
                            modifier = Modifier.testTag("navin_ai_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = "Attach PDF or Image",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (state.language) {
                                            AppLanguage.GU -> "PDF અપલોડ કરો (મહત્તમ 100 MB)"
                                            AppLanguage.HI -> "PDF अपलोड करें (अधिकतम 100 MB)"
                                            AppLanguage.EN -> "Upload PDF (max 100 MB)"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    pdfLauncher.launch(arrayOf("application/pdf"))
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (state.language) {
                                            AppLanguage.GU -> "ઇમેજ / ફોટો પસંદ કરો (મહત્તમ 25 MB)"
                                            AppLanguage.HI -> "इमेज / फोटो चुनें (अधिकतम 25 MB)"
                                            AppLanguage.EN -> "Pick Image / Photo (max 25 MB)"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    imageLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = orchState.draftQuery,
                        onValueChange = onDraftChange,
                        placeholder = {
                            Text(
                                text = if (selectedMode == 0) {
                                    when (state.language) {
                                        AppLanguage.GU -> "Navin AI ને કંઈ પણ પૂછો..."
                                        AppLanguage.HI -> "Navin AI से कुछ भी पूछें..."
                                        AppLanguage.EN -> "Ask Navin AI anything..."
                                    }
                                } else {
                                    when (state.language) {
                                        AppLanguage.GU -> "ઝડપથી ચેટમાં પૂછો..."
                                        AppLanguage.HI -> "जल्दी से चैट में पूछें..."
                                        AppLanguage.EN -> "Quick ask in Chat..."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = navinColors.goldAccent,
                            unfocusedBorderColor = navinColors.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("navin_ai_quick_ask_input")
                    )

                    IconButton(
                        onClick = ::triggerMic,
                        modifier = Modifier.testTag("navin_ai_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_input),
                            tint = if (orchState.isListeningVoice) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    val canSend = !orchState.isExecuting && (orchState.draftQuery.isNotBlank() || !orchState.attachedContext.isNullOrBlank())
                    Surface(
                        onClick = {
                            if (canSend) {
                                selectedMode = 0
                                onSendQuery(null)
                            }
                        },
                        shape = CircleShape,
                        color = if (canSend) navinColors.navyBanner else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("navin_ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (orchState.isExecuting) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = navinColors.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.cd_send_message),
                                    tint = if (canSend) navinColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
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
private fun SegmentPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) navinColors.navyBanner else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) navinColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class QuickChipKind { SEND, DRAFT, SUMMARIZE }

private data class QuickChipSpec(
    val label: String,
    val query: String,
    val actionKind: QuickChipKind
)

private fun quickActionChips(lang: AppLanguage): List<QuickChipSpec> = when (lang) {
    AppLanguage.GU -> listOf(
        QuickChipSpec("5 MCQs બનાવો", "GPSC માટે 5 MCQs બનાવો", QuickChipKind.SEND),
        QuickChipSpec("આજનો પ્લાન", "મારો આજનો અભ્યાસ પ્લાન બનાવો", QuickChipKind.SEND),
        QuickChipSpec("નોટ્સ સારાંશ", "મારી નોટ્સ અને PDF નો સારાંશ આપો", QuickChipKind.SUMMARIZE),
        QuickChipSpec("+ ટાસ્ક ઉમેરો", "+ ટાસ્ક ઉમેરો: ", QuickChipKind.DRAFT),
        QuickChipSpec("રિવિઝન ચેક", "રિવિઝન ચેક", QuickChipKind.SEND)
    )
    AppLanguage.HI -> listOf(
        QuickChipSpec("5 MCQs बनाएं", "GPSC के लिए 5 MCQs बनाएं", QuickChipKind.SEND),
        QuickChipSpec("आज का प्लान", "मेरा आज का अध्ययन प्लान बनाएं", QuickChipKind.SEND),
        QuickChipSpec("नोट्स सारांश", "मेरे नोट्स और PDF का सारांश दें", QuickChipKind.SUMMARIZE),
        QuickChipSpec("+ टास्क जोड़ें", "+ टास्क जोड़ें: ", QuickChipKind.DRAFT),
        QuickChipSpec("रिवीज़न चेक", "रिवीज़न चेक", QuickChipKind.SEND)
    )
    AppLanguage.EN -> listOf(
        QuickChipSpec("Generate 5 MCQs", "Generate 5 GPSC MCQs", QuickChipKind.SEND),
        QuickChipSpec("Today's Plan", "Create my study plan for today", QuickChipKind.SEND),
        QuickChipSpec("Summarize Notes", "Summarize my notes and PDF", QuickChipKind.SUMMARIZE),
        QuickChipSpec("+ Add Task", "+ Add Task: ", QuickChipKind.DRAFT),
        QuickChipSpec("Revision Check", "Revision check", QuickChipKind.SEND)
    )
}
