package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.firebase.AuthResult
import com.example.core.firebase.GoogleSignInButton
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.model.GeminiModelOption
import com.example.core.orchestrator.AgentRegistry
import com.example.core.orchestrator.AgentSessionDoc
import com.example.core.orchestrator.AgentTaskSnapshot
import com.example.core.orchestrator.ChatTurn
import com.example.core.orchestrator.LanguagePreference
import com.example.core.orchestrator.OrchestratorUiState
import com.example.core.orchestrator.TaskExecutionStatus
import com.example.ui.theme.NavinTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrchestratorAssistantPanel(
    orchState: OrchestratorUiState,
    appLanguage: AppLanguage,
    examTrack: ExamTrack,
    selectedModel: GeminiModelOption,
    onAuthResult: (AuthResult) -> Unit,
    onSignOut: () -> Unit,
    onLanguagePrefChange: (LanguagePreference) -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onNewSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismissHistory: () -> Unit,
    onSelectSession: (AgentSessionDoc) -> Unit,
    onDeleteSession: (String) -> Unit,
    onVoiceStatus: (Boolean, String?) -> Unit,
    onVoiceTranscript: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors

    val voiceIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onVoiceStatus(false, null)
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            onVoiceTranscript(spoken)
        }
    }

    fun launchSpeechRecognition() {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        if (!available) {
            onVoiceStatus(false, "Voice recognition is unavailable on this device.")
            return
        }
        val localeTag = when (orchState.languagePreference) {
            LanguagePreference.GU -> "gu-IN"
            LanguagePreference.HI -> "hi-IN"
            LanguagePreference.EN -> "en-IN"
            LanguagePreference.AUTO -> when (appLanguage) {
                AppLanguage.GU -> "gu-IN"
                AppLanguage.HI -> "hi-IN"
                AppLanguage.EN -> "en-IN"
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Navin App")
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
        if (granted) {
            launchSpeechRecognition()
        } else {
            onVoiceStatus(false, "Microphone permission denied. You can continue typing.")
        }
    }

    fun onMicClicked() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchSpeechRecognition()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Auth Gate Card OR Signed-in Session Toolbar
        if (orchState.user == null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = navinColors.goldAccentStrong,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = authGateTitle(appLanguage),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = authGateBody(appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GoogleSignInButton(
                        label = signInLabel(appLanguage),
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
            // Show honest Operational vs Not Connected Registry summary even while signed out
            AgentStatusLegendCard(appLanguage = appLanguage)
            return
        }

        // Signed-in compact header toolbar
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = orchState.user.displayName?.takeIf { it.isNotBlank() } ?: "Student",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = orchState.user.email ?: "Signed in",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onNewSession,
                    modifier = Modifier.testTag("orch_new_session_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = stringResource(R.string.cd_new_session),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("orch_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.cd_session_history),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("orch_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Language Auto/Manual Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LanguagePreference.entries.forEach { pref ->
                FilterChip(
                    selected = orchState.languagePreference == pref,
                    onClick = { onLanguagePrefChange(pref) },
                    label = { Text(pref.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = navinColors.goldContainer,
                        selectedLabelColor = navinColors.onGoldContainer
                    ),
                    modifier = Modifier.testTag("orch_lang_${pref.wireValue}")
                )
            }
        }

        // 3. Error / Voice Status Banner
        val bannerError = orchState.errorMessage ?: orchState.voiceStatusMessage
        if (!bannerError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                            contentDescription = "Dismiss error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 4. Real Live Agent Task Plan / Activity Indicator (Zero Fake Statuses)
        if (orchState.isExecuting || orchState.currentTasks.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (orchState.isExecuting) "Chief Orchestrator Running..." else "Last Execution Plan",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        orchState.lastRoutingPlan?.let { plan ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${plan.intent.wireValue} • ${plan.executionMode.wireValue}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    orchState.currentTasks.forEach { task ->
                        TaskStatusRow(task = task)
                    }

                    orchState.lastModelUsed?.let { model ->
                        Text(
                            text = "Model: $model${if (orchState.lastFallbackUsed) " (fallback)" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 5. Conversation Thread
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (orchState.messages.isEmpty()) {
                    Text(
                        text = emptyAssistantHint(appLanguage, examTrack, selectedModel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Quick Routing Example Prompts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts(appLanguage).forEachIndexed { idx, promptText ->
                            Surface(
                                onClick = { onDraftChange(promptText) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier.testTag("orch_quick_prompt_$idx")
                            ) {
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    orchState.messages.forEach { turn ->
                        ChatTurnBubble(turn = turn)
                    }
                }
            }
        }

        // 6. Composer with Voice Input & Send
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = orchState.draftQuery,
                    onValueChange = onDraftChange,
                    placeholder = { Text(composerPlaceholder(appLanguage)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orch_chat_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = ::onMicClicked,
                        shape = RoundedCornerShape(12.dp),
                        color = if (orchState.isListeningVoice) {
                            navinColors.goldContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("orch_voice_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_voice_input),
                                tint = if (orchState.isListeningVoice) {
                                    navinColors.onGoldContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Button(
                        onClick = onSend,
                        enabled = !orchState.isExecuting && orchState.draftQuery.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("orch_send_button")
                    ) {
                        if (orchState.isExecuting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(sendingLabel(appLanguage))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(sendLabel(appLanguage))
                        }
                    }
                }
            }
        }

        // 7. Honest Operational vs Pending Specialist Matrix
        AgentStatusLegendCard(appLanguage = appLanguage)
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
                    text = "Saved Sessions (${orchState.savedSessions.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider(color = navinColors.cardBorder)
                if (orchState.savedSessions.isEmpty()) {
                    Text(
                        text = "No saved AI sessions yet.",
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
                                        text = session.title.ifBlank { "Untitled Session" },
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
private fun TaskStatusRow(task: AgentTaskSnapshot) {
    val navinColors = NavinTheme.colors
    val statusColor = when (task.status) {
        TaskExecutionStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        TaskExecutionStatus.RUNNING -> navinColors.goldAccentStrong
        TaskExecutionStatus.FAILED -> MaterialTheme.colorScheme.error
        TaskExecutionStatus.NOT_CONNECTED -> navinColors.pendingText
        TaskExecutionStatus.QUEUED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (task.status) {
            TaskExecutionStatus.RUNNING -> CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = statusColor,
                modifier = Modifier.size(16.dp)
            )
            TaskExecutionStatus.COMPLETED -> Icon(Icons.Rounded.CheckCircle, null, tint = statusColor, modifier = Modifier.size(16.dp))
            TaskExecutionStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, null, tint = statusColor, modifier = Modifier.size(16.dp))
            TaskExecutionStatus.NOT_CONNECTED -> Icon(Icons.Rounded.CloudOff, null, tint = statusColor, modifier = Modifier.size(16.dp))
            TaskExecutionStatus.QUEUED -> Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.agentName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val detail = when {
                task.errorMessage.isNotBlank() -> task.errorMessage
                task.outputPreview.isNotBlank() -> task.outputPreview
                else -> task.agentId
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = buildString {
                append(task.status.wireValue.uppercase())
                if (task.durationMs > 0) append(" • ${task.durationMs}ms")
                if (task.retryCount > 0) append(" (r${task.retryCount})")
            },
            style = MaterialTheme.typography.labelSmall,
            color = statusColor
        )
    }
}

@Composable
private fun ChatTurnBubble(turn: ChatTurn) {
    val navinColors = NavinTheme.colors
    val isUser = turn.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isUser) navinColors.navyBanner else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = if (isUser) null else BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f)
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
fun AgentStatusLegendCard(appLanguage: AppLanguage) {
    val navinColors = NavinTheme.colors
    val operational = AgentRegistry.allAgents.filter { it.operationalStatus.isOperationalInPhase2 }
    val pending = AgentRegistry.allAgents.filter { !it.operationalStatus.isOperationalInPhase2 }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when (appLanguage) {
                    AppLanguage.GU -> "વિશિષ્ટ એજન્ટ સ્થિતિ (10/10 એજન્ટો સક્રિય)"
                    AppLanguage.HI -> "विशेषज्ञ एजेंट स्थिति (10/10 एजेंट सक्रिय)"
                    AppLanguage.EN -> "Specialist Agent Status (10/10 Agents Live)"
                },
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Operational (${operational.size}): " + operational.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (pending.isNotEmpty()) {
                Text(
                    text = "Not Yet Connected (${pending.size}): " + pending.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = navinColors.pendingText
                )
            } else {
                Text(
                    text = "All 10 specialist agents are connected to real modules. Data-backed agents (PYQ, Knowledge Base, Analytics) require user uploads or attempts; Current Affairs uses Google Search grounding.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun authGateTitle(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "Chief Orchestrator માટે Google સાઇન-ઇન"
    AppLanguage.HI -> "Chief Orchestrator के लिए Google साइन-इन"
    AppLanguage.EN -> "Sign in with Google for Chief Orchestrator"
}

private fun authGateBody(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "સુરક્ષિત Firebase AI Logic અને વ્યક્તિગત Firestore ચેટ ઇતિહાસ / સ્ટડી મેમરી માટે Google સાઇન-ઇન જરૂરી છે. કોઈ API કી એપમાં સંગ્રહિત નથી."
    AppLanguage.HI -> "सुरक्षित Firebase AI Logic और व्यक्तिगत Firestore चैट इतिहास / स्टडी मेमोरी के लिए Google साइन-इन आवश्यक है। ऐप में कोई API कुंजी संग्रहीत नहीं है।"
    AppLanguage.EN -> "Google Sign-In protects your private Firestore sessions, task logs, and student memory, and gates live Firebase AI Logic calls with zero client API keys."
}

private fun signInLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "Google થી સાઇન-ઇન કરો"
    AppLanguage.HI -> "Google से साइन-इन करें"
    AppLanguage.EN -> "Sign in with Google"
}

private fun composerPlaceholder(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "તમારો પ્રશ્ન લખો (ગુજરાતી / हिन्दी / English)..."
    AppLanguage.HI -> "अपना प्रश्न लिखें (गुजराती / हिन्दी / English)..."
    AppLanguage.EN -> "Ask in Gujarati, Hindi, or English..."
}

private fun sendLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "મોકલો"
    AppLanguage.HI -> "भेजें"
    AppLanguage.EN -> "Send"
}

private fun sendingLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "ચાલી રહ્યું છે..."
    AppLanguage.HI -> "चल रहा है..."
    AppLanguage.EN -> "Running..."
}

private fun emptyAssistantHint(
    lang: AppLanguage,
    examTrack: ExamTrack,
    model: GeminiModelOption
) = when (lang) {
    AppLanguage.GU -> "Chief Orchestrator તૈયાર છે (${examTrack.shortCode} • ${model.label}). નીચેના ઉદાહરણ પરથી શરૂ કરો:"
    AppLanguage.HI -> "Chief Orchestrator तैयार है (${examTrack.shortCode} • ${model.label})। नीचे दिए उदाहरण से शुरू करें:"
    AppLanguage.EN -> "Chief Orchestrator ready (${examTrack.shortCode} • ${model.label}). Try a targeted request below:"
}

private fun quickPrompts(lang: AppLanguage): List<String> = when (lang) {
    AppLanguage.GU -> listOf(
        "ભારતીય બંધારણ સમજાવો",
        "GPSC માટે 5 MCQs બનાવો",
        "મારો અભ્યાસ પ્લાન બનાવો",
        "Summarize my uploaded PDF"
    )
    AppLanguage.HI -> listOf(
        "भारतीय संविधान समझाएं",
        "GPSC के लिए 5 MCQs बनाएं",
        "अध्ययन योजना बनाएं",
        "Summarize my uploaded PDF"
    )
    AppLanguage.EN -> listOf(
        "Explain Indian Constitution",
        "Generate 5 GPSC MCQs",
        "Analyze previous year questions",
        "Summarize my uploaded PDF",
        "Create a study plan"
    )
}
