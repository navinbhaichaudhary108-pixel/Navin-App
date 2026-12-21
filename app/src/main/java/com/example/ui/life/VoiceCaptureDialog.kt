package com.example.ui.life

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.life.LedgerDirection
import com.example.core.life.LifeLogic
import com.example.core.life.VoiceCaptureAction
import com.example.core.recall.RecallScheduler
import com.example.ui.theme.NavinTheme

/**
 * Gujarati / Hindi / English Voice-to-Action capture dialog with a 1-tap confirmation preview
 * before saving to Expense, To-Do, Lend/Borrow Ledger, or Water tracker.
 */
@Composable
fun VoiceCaptureDialog(
    copy: LifeCopy,
    onDismiss: () -> Unit,
    onConfirmAction: (VoiceCaptureAction) -> Unit
) {
    val navinColors = NavinTheme.colors
    val today = RecallScheduler.todayEpochDay()
    var rawText by remember { mutableStateOf("") }
    val parsed = remember(rawText, today) {
        if (rawText.isBlank()) null else LifeLogic.parseVoiceCapture(rawText, today)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) rawText = spoken
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = navinColors.goldAccentStrong)
                Text(copy.voiceCaptureTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "દા.ત.:\n• \"પેટ્રોલ 300 રૂપિયા\"\n• \"કાલે 7 વાગ્યે બંધારણ રિવિઝન\"\n• \"રમેશને 500 આપ્યા\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Type or speak in Gujarati / English") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "gu-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Navin App Voice Capture")
                            }
                            speechLauncher.launch(intent)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Speak (gu-IN / en-IN)", color = navinColors.goldAccentStrong)
                }

                // 1-Tap Preview Card
                parsed?.let { action ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = navinColors.goldContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, navinColors.goldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = navinColors.goldAccentStrong, modifier = Modifier.size(16.dp))
                                Text("Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = navinColors.onGoldContainer)
                            }
                            when (action) {
                                is VoiceCaptureAction.AddExpense -> {
                                    Text("Expense • ${action.category} • ${LifeLogic.formatRupee(action.amount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(action.note, style = MaterialTheme.typography.bodySmall)
                                }
                                is VoiceCaptureAction.AddTodo -> {
                                    Text("To-Do • ${action.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    val dayStr = RecallScheduler.formatShortDate(action.dueEpochDay)
                                    Text("$dayStr ${action.scheduledTime} • ${action.category}", style = MaterialTheme.typography.bodySmall)
                                }
                                is VoiceCaptureAction.AddLedger -> {
                                    val dir = if (action.direction == LedgerDirection.GIVEN) "Given (આપ્યા)" else "Taken (લીધા)"
                                    Text("Ledger • ${action.personName} • ${LifeLogic.formatRupee(action.amount)} ($dir)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                is VoiceCaptureAction.AddHabitWater -> {
                                    Text("Wellness • +${action.glasses} glass(es) water", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                is VoiceCaptureAction.Unknown -> {
                                    Text("Will save as a quick To-Do: \"${action.rawText}\"", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAction = parsed ?: return@Button
                    val toSave = if (finalAction is VoiceCaptureAction.Unknown) {
                        VoiceCaptureAction.AddTodo(finalAction.rawText.take(120), today, "", "Reading")
                    } else {
                        finalAction
                    }
                    onConfirmAction(toSave)
                },
                enabled = rawText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Confirm & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(copy.cancel) }
        }
    )
}
