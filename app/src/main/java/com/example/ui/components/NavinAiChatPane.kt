package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.firebase.GoogleSignInButton
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.model.GeminiModelOption
import com.example.core.orchestrator.ActionCardStatus
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AgentSessionDoc
import com.example.core.orchestrator.AgentTaskSnapshot
import com.example.core.orchestrator.ChatTurn
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.NavinAiActionCardState
import com.example.core.orchestrator.NavinAiPendingAction
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.orchestrator.TaskExecutionStatus
import com.example.ui.theme.NavinTheme

/**
 * Clean conversational workspace embedded inside Navin AI's Chat tab.
 * Omits cluttered bottom English legend cards and keeps execution logs collapsible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavinAiChatPane(
    orchState: OrchestratorUiState,
    appLanguage: AppLanguage,
    examTrack: ExamTrack,
    selectedModel: GeminiModelOption,
    actionCards: List<NavinAiActionCardState>,
    recallSnapshot: RecallLiveSnapshot,
    onAuthResult: (AuthResult) -> Unit,
    onLanguagePrefChange: (LanguagePreference) -> Unit,
    onNewSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismissHistory: () -> Unit,
    onSelectSession: (AgentSessionDoc) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearError: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onConfirmAction: (NavinAiActionCardState) -> Unit,
    onDismissAction: (String) -> Unit,
    onOpenActionTarget: (NavinAiPendingAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    var logExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Session control + language preference strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguagePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = orchState.languagePreference == pref,
                        onClick = { onLanguagePrefChange(pref) },
                        label = { Text(pref.shortLabel, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        ),
                        modifier = Modifier.testTag("navin_ai_lang_${pref.wireValue}")
                    )
                }
            }
            if (orchState.user != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNewSession,
                        modifier = Modifier.testTag("navin_ai_new_session")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = stringResource(R.string.cd_new_session),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("navin_ai_history")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.cd_session_history),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Inline Google Sign-In prompt if signed out (local actions like To-Do/Recall/Expense still work!)
        if (orchState.user == null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = navinColors.goldAccentStrong,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (appLanguage) {
                                AppLanguage.GU -> "લાઈવ AI ચેટ માટે સાઈન-ઈન કરો"
                                AppLanguage.HI -> "लाइव AI चैट के लिए साइन-इन करें"
                                AppLanguage.EN -> "Sign in for live AI responses"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = when (appLanguage) {
                            AppLanguage.GU -> "ટાસ્ક, રિવિઝન ચેક, ખર્ચ અને ડ્યુટી નોટ્સ ઓફલાઇન પણ કામ કરશે. લાઈવ Gemini AI માટે Google થી સાઈન-ઈન કરો."
                            AppLanguage.HI -> "टास्क, रिवीज़न चेक, खर्च और ड्यूटी नोट्स ऑफ़लाइन भी काम करेंगे। लाइव Gemini AI के लिए Google से साइन-इन करें।"
                            AppLanguage.EN -> "Tasks, revision checks, expenses & duty notes work offline. Sign in with Google for live Gemini AI."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GoogleSignInButton(
                        label = when (appLanguage) {
                            AppLanguage.GU -> "Google થી સાઈન-ઈન કરો"
                            AppLanguage.HI -> "Google से साइन-इन करें"
                            AppLanguage.EN -> "Sign in with Google"
                        },
                        isLoading = orchState.isAuthLoading,
                        onResult = onAuthResult
                    )
                    orchState.authError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Error banner
        val bannerError = orchState.errorMessage ?: orchState.voiceStatusMessage
        if (!bannerError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bannerError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearError) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Collapsible Agent Execution Log (keeps raw logs out of the main chat!)
        if (orchState.isExecuting || orchState.currentTasks.isNotEmpty()) {
            Card(
                onClick = { logExpanded = !logExpanded },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (orchState.isExecuting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = navinColors.goldAccentStrong,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = navinColors.successText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (orchState.isExecuting) {
                                when (appLanguage) {
                                    AppLanguage.GU -> "Navin AI વિચારી રહ્યું છે..."
                                    AppLanguage.HI -> "Navin AI तैयार कर रहा है..."
                                    AppLanguage.EN -> "Navin AI is working..."
                                }
                            } else {
                                when (appLanguage) {
                                    AppLanguage.GU -> "એજન્ટ લોગ (${orchState.currentTasks.size})"
                                    AppLanguage.HI -> "एजेंट लॉग (${orchState.currentTasks.size})"
                                    AppLanguage.EN -> "Agent log (${orchState.currentTasks.size})"
                                }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (logExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    AnimatedVisibility(visible = logExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            orchState.currentTasks.forEach { task ->
                                CompactTaskLogRow(task)
                            }
                            orchState.lastModelUsed?.let { model ->
                                Text(
                                    text = "$model${if (orchState.lastFallbackUsed) " (fallback)" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Actionable Confirmation Cards (To-Do, Smart Recall, Focus, Expense, Duty, Revision Check)
        actionCards.filter { it.status != ActionCardStatus.DISMISSED }.forEach { card ->
            NavinAiActionConfirmCard(
                cardState = card,
                language = appLanguage,
                recallSnapshot = recallSnapshot,
                onConfirm = onConfirmAction,
                onDismiss = onDismissAction,
                onOpenTarget = onOpenActionTarget
            )
        }

        // Chat thread or sleek starter card
        if (orchState.messages.isEmpty() && actionCards.none { it.status != ActionCardStatus.DISMISSED }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(navinColors.navyBanner),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = navinColors.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when (appLanguage) {
                                    AppLanguage.GU -> "Navin AI કમાન્ડ સેન્ટર"
                                    AppLanguage.HI -> "Navin AI कमांड सेंटर"
                                    AppLanguage.EN -> "Navin AI Command Center"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${examTrack.shortCode} • ${selectedModel.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = when (appLanguage) {
                            AppLanguage.GU -> "MCQ, મોક ટેસ્ટ, PDF/ઇમેજ સારાંશ, Smart Recall, To-Do ટાસ્ક, Focus ગોલ, ₹ ખર્ચ અથવા ડ્યુટી નોટ સીધું અહીં લખો."
                            AppLanguage.HI -> "MCQ, मॉक टेस्ट, PDF/इमेज सारांश, Smart Recall, To-Do टास्क, Focus गोल, ₹ खर्च या ड्यूटी नोट सीधे यहाँ लिखें।"
                            AppLanguage.EN -> "Ask for MCQs, mock tests, PDF/image summaries, Smart Recall topics, To-Do tasks, Focus goals, ₹ expenses, or duty notes right here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    starterExamples(appLanguage).forEach { example ->
                        Surface(
                            onClick = { onQuickPromptClick(example) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = example,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                orchState.messages.forEach { turn ->
                    NavinChatBubble(turn = turn)
                }
            }
        }
    }

    if (orchState.showHistorySheet) {
        ModalBottomSheet(onDismissRequest = onDismissHistory) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (appLanguage) {
                        AppLanguage.GU -> "સાચવેલી ચેટ (${orchState.savedSessions.size})"
                        AppLanguage.HI -> "सहेजी गई चैट (${orchState.savedSessions.size})"
                        AppLanguage.EN -> "Saved Chats (${orchState.savedSessions.size})"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider(color = navinColors.cardBorder)
                if (orchState.savedSessions.isEmpty()) {
                    Text(
                        text = "---",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    orchState.savedSessions.forEach { session ->
                        Surface(
                            onClick = { onSelectSession(session) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title.ifBlank { "Navin AI Chat" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${session.messageCount} msgs • ${session.preferredLanguage.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSession(session.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete session",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun NavinChatBubble(turn: ChatTurn) {
    val navinColors = NavinTheme.colors
    val isUser = turn.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) navinColors.navyBanner else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.86f else 0.96f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser && turn.agents.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        turn.agents.forEach { agentId ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = navinColors.goldContainer
                            ) {
                                Text(
                                    text = AgentRegistry.get(agentId)?.name ?: agentId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = navinColors.onGoldContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) navinColors.onNavyBanner else MaterialTheme.colorScheme.onSurface
                )
                if (!isUser && turn.warnings.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = stringResource(R.string.cd_verification_badge),
                            tint = navinColors.pendingText,
                            modifier = Modifier.padding(top = 1.dp).size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = turn.warnings.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = navinColors.pendingText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTaskLogRow(task: AgentTaskSnapshot) {
    val navinColors = NavinTheme.colors
    val statusColor = when (task.status) {
        TaskExecutionStatus.COMPLETED -> navinColors.successText
        TaskExecutionStatus.RUNNING -> navinColors.goldAccentStrong
        TaskExecutionStatus.FAILED -> MaterialTheme.colorScheme.error
        TaskExecutionStatus.NOT_CONNECTED -> navinColors.pendingText
        TaskExecutionStatus.QUEUED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (task.status) {
            TaskExecutionStatus.RUNNING -> CircularProgressIndicator(strokeWidth = 2.dp, color = statusColor, modifier = Modifier.size(14.dp))
            TaskExecutionStatus.COMPLETED -> Icon(Icons.Rounded.CheckCircle, null, tint = statusColor, modifier = Modifier.size(14.dp))
            TaskExecutionStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, null, tint = statusColor, modifier = Modifier.size(14.dp))
            TaskExecutionStatus.NOT_CONNECTED -> Icon(Icons.Rounded.CloudOff, null, tint = statusColor, modifier = Modifier.size(14.dp))
            TaskExecutionStatus.QUEUED -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = task.agentName,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(task.status.wireValue.uppercase())
                if (task.durationMs > 0) append(" • ${task.durationMs}ms")
            },
            style = MaterialTheme.typography.labelSmall,
            color = statusColor
        )
    }
}

private fun starterExamples(lang: AppLanguage): List<String> = when (lang) {
    AppLanguage.GU -> listOf(
        "GPSC માટે 5 MCQs બનાવો",
        "+ ટાસ્ક ઉમેરો: બંધારણ રિવિઝન 45 મિનિટ",
        "₹150 ચા અને નાસ્તો",
        "Smart Recall માં ઉમેરો: ગુજરાતની નદીઓ"
    )
    AppLanguage.HI -> listOf(
        "GPSC के लिए 5 MCQs बनाएं",
        "+ टास्क जोड़ें: संविधान रिवीज़न 45 मिनट",
        "₹150 चाय और नाश्ता",
        "रिवीज़न जोड़ें: गुजरात की नदियां"
    )
    AppLanguage.EN -> listOf(
        "Generate 5 GPSC MCQs",
        "+ Add Task: Polity revision 45 min",
        "Expense ₹150 Tea & Snacks",
        "Add to recall: Gujarat rivers"
    )
}
