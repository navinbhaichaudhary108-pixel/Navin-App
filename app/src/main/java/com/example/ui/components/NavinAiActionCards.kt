package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.life.LifeLogic
import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.ActionCardStatus
import com.example.core.orchestrator.NavinAiActionCardState
import com.example.core.orchestrator.NavinAiPendingAction
import com.example.ui.theme.NavinTheme

data class RecallLiveSnapshot(
    val dueToday: Int,
    val missedCount: Int,
    val streakDays: Int,
    val countdownBadge: String
)

@Composable
fun NavinAiActionConfirmCard(
    cardState: NavinAiActionCardState,
    language: AppLanguage,
    recallSnapshot: RecallLiveSnapshot,
    onConfirm: (NavinAiActionCardState) -> Unit,
    onDismiss: (String) -> Unit,
    onOpenTarget: (NavinAiPendingAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    val action = cardState.action
    if (cardState.status == ActionCardStatus.DISMISSED) return

    val (icon, badgeText, titleText, detailText) = actionCardMeta(action, language, recallSnapshot)
    val isRevisionCheck = action is NavinAiPendingAction.RevisionCheck
    val isConfirmed = cardState.status == ActionCardStatus.CONFIRMED

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isConfirmed) navinColors.successBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isConfirmed) navinColors.successText.copy(alpha = 0.6f) else navinColors.goldAccent.copy(alpha = 0.85f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("navin_ai_action_card_${action.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isConfirmed) navinColors.successText.copy(alpha = 0.16f)
                            else navinColors.goldContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isConfirmed) Icons.Rounded.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isConfirmed) navinColors.successText else navinColors.onGoldContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isConfirmed) navinColors.successText.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (isConfirmed) savedBadge(language) else badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isConfirmed) navinColors.successText else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = if (isConfirmed && cardState.confirmationMessage.isNotBlank()) cardState.confirmationMessage else detailText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    isRevisionCheck -> {
                        Button(
                            onClick = { onOpenTarget(action) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = navinColors.navyBanner,
                                contentColor = navinColors.onNavyBanner
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("navin_ai_open_recall_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(openLabel(language), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onDismiss(action.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = dismissLabel(language), modifier = Modifier.size(18.dp))
                        }
                    }
                    isConfirmed -> {
                        Button(
                            onClick = { onOpenTarget(action) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = navinColors.successText,
                                contentColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(openLabel(language), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    else -> {
                        Button(
                            onClick = { onConfirm(cardState) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = navinColors.navyBanner,
                                contentColor = navinColors.onNavyBanner
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("navin_ai_confirm_action_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(confirmLabel(language), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onDismiss(action.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(cancelLabel(language), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private data class ActionCardMeta(
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val detail: String
)

private fun actionCardMeta(
    action: NavinAiPendingAction,
    lang: AppLanguage,
    recall: RecallLiveSnapshot
): ActionCardMeta = when (action) {
    is NavinAiPendingAction.AddTodo -> ActionCardMeta(
        icon = Icons.Rounded.TaskAlt,
        badge = when (lang) {
            AppLanguage.GU -> "To-Do ટાસ્ક"
            AppLanguage.HI -> "To-Do टास्क"
            AppLanguage.EN -> "To-Do Task"
        },
        title = action.title,
        detail = when (lang) {
            AppLanguage.GU -> "વિષય: ${action.subject} • ~${action.estimatedMinutes} મિનિટ (Room/Cloud માં સાચવાશે)"
            AppLanguage.HI -> "विषय: ${action.subject} • ~${action.estimatedMinutes} मिनट (Room/Cloud में सहेजा जाएगा)"
            AppLanguage.EN -> "Subject: ${action.subject} • ~${action.estimatedMinutes} min (saves to Room/Cloud)"
        }
    )
    is NavinAiPendingAction.AddRecallTopic -> ActionCardMeta(
        icon = Icons.Rounded.AutoAwesome,
        badge = "Smart Recall • R1–R5",
        title = action.title,
        detail = when (lang) {
            AppLanguage.GU -> "વિષય: ${action.subject} • ~${action.estimatedMinutes} મિનિટ (R1 તરીકે ઉમેરાશે)"
            AppLanguage.HI -> "विषय: ${action.subject} • ~${action.estimatedMinutes} मिनट (R1 के रूप में जुड़ेगा)"
            AppLanguage.EN -> "Subject: ${action.subject} • ~${action.estimatedMinutes} min (scheduled as R1)"
        }
    )
    is NavinAiPendingAction.StartFocus -> ActionCardMeta(
        icon = Icons.Rounded.Timer,
        badge = when (lang) {
            AppLanguage.GU -> "Focus ગોલ"
            AppLanguage.HI -> "Focus गोल"
            AppLanguage.EN -> "Focus Goal"
        },
        title = "${action.title} (${action.minutes}m)",
        detail = when (lang) {
            AppLanguage.GU -> "વિષય: ${action.subject} • 1-ટેપથી Focus Timer શરૂ થશે"
            AppLanguage.HI -> "विषय: ${action.subject} • 1-टैप से Focus Timer शुरू होगा"
            AppLanguage.EN -> "Subject: ${action.subject} • 1-tap launches Focus Timer"
        }
    )
    is NavinAiPendingAction.AddExpense -> ActionCardMeta(
        icon = Icons.Rounded.AccountBalanceWallet,
        badge = when (lang) {
            AppLanguage.GU -> "ખર્ચ (Life OS)"
            AppLanguage.HI -> "खर्च (Life OS)"
            AppLanguage.EN -> "Expense (Life OS)"
        },
        title = "${LifeLogic.formatRupee(action.amount)} • ${action.category}",
        detail = when (lang) {
            AppLanguage.GU -> "નોંધ: ${action.note} (UPI • આજની તારીખ)"
            AppLanguage.HI -> "नोट: ${action.note} (UPI • आज की तारीख)"
            AppLanguage.EN -> "Note: ${action.note} (UPI • Today)"
        }
    )
    is NavinAiPendingAction.AddDutyNote -> ActionCardMeta(
        icon = Icons.Rounded.Badge,
        badge = when (lang) {
            AppLanguage.GU -> "ડ્યુટી / ફિલ્ડ નોટ"
            AppLanguage.HI -> "ड्यूटी / फील्ड नोट"
            AppLanguage.EN -> "Duty / Field Note"
        },
        title = action.location.ifBlank {
            when (lang) {
                AppLanguage.GU -> "આજની ફિલ્ડ નોંધ"
                AppLanguage.HI -> "आज का फील्ड नोट"
                AppLanguage.EN -> "Today's Field Note"
            }
        },
        detail = action.note
    )
    is NavinAiPendingAction.RevisionCheck -> ActionCardMeta(
        icon = Icons.Rounded.AutoAwesome,
        badge = "Smart Recall",
        title = when (lang) {
            AppLanguage.GU -> "આજની રિવિઝન સ્થિતિ"
            AppLanguage.HI -> "आज की रिवीज़न स्थिति"
            AppLanguage.EN -> "Live Revision Snapshot"
        },
        detail = when (lang) {
            AppLanguage.GU -> "આજે બાકી: ${recall.dueToday} • ચૂકેલા: ${recall.missedCount} • સ્ટ્રીક: 🔥 ${recall.streakDays} • ${recall.countdownBadge}"
            AppLanguage.HI -> "आज बाकी: ${recall.dueToday} • छूटे: ${recall.missedCount} • स्ट्रीक: 🔥 ${recall.streakDays} • ${recall.countdownBadge}"
            AppLanguage.EN -> "Due today: ${recall.dueToday} • Missed: ${recall.missedCount} • Streak: 🔥 ${recall.streakDays} • ${recall.countdownBadge}"
        }
    )
}

private fun confirmLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "પુષ્ટિ કરો"
    AppLanguage.HI -> "पुष्टि करें"
    AppLanguage.EN -> "Confirm"
}

private fun cancelLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "રદ કરો"
    AppLanguage.HI -> "रद्द करें"
    AppLanguage.EN -> "Cancel"
}

private fun dismissLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "બંધ કરો"
    AppLanguage.HI -> "बंद करें"
    AppLanguage.EN -> "Dismiss"
}

private fun openLabel(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "ખોલો"
    AppLanguage.HI -> "खोलें"
    AppLanguage.EN -> "Open"
}

private fun savedBadge(lang: AppLanguage) = when (lang) {
    AppLanguage.GU -> "સાચવાઈ ગયું"
    AppLanguage.HI -> "सहेजा गया"
    AppLanguage.EN -> "Saved"
}
