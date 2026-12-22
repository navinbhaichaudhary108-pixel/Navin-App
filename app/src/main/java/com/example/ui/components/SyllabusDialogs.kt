package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.data.SyllabusSubject
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallScheduler
import com.example.core.syllabus.SyllabusDeleteTarget
import com.example.core.syllabus.SyllabusHierarchyCodec
import com.example.core.syllabus.SyllabusNodeEditorTarget
import com.example.core.syllabus.SyllabusNodeLevel
import com.example.ui.theme.NavinTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomExamDialog(
    language: AppLanguage,
    onSave: (name: String, targetEpochDay: Long, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val todayEpoch = remember { RecallScheduler.todayEpochDay() }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var targetEpochDay by remember { mutableLongStateOf(todayEpoch + 60L) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDate = remember(targetEpochDay) {
        val millis = targetEpochDay * 86_400_000L
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (language) {
                    AppLanguage.GU -> "નવી પરીક્ષા ઉમેરો"
                    AppLanguage.HI -> "नई परीक्षा जोड़ें"
                    AppLanguage.EN -> "Add Custom Exam"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = {
                        Text(
                            when (language) {
                                AppLanguage.GU -> "પરીક્ષાનું નામ (દા.ત., તલાટી, TAT)"
                                AppLanguage.HI -> "परीक्षा का नाम"
                                AppLanguage.EN -> "Exam Name"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_exam_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    maxLines = 2,
                    label = {
                        Text(
                            when (language) {
                                AppLanguage.GU -> "ટૂંકું વર્ણન (વૈકલ્પિક)"
                                AppLanguage.HI -> "संक्षिप्त विवरण (वैकल्पिक)"
                                AppLanguage.EN -> "Description (Optional)"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, navinColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = navinColors.goldAccentStrong,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "લક્ષ્ય તારીખ (D-Day)"
                                    AppLanguage.HI -> "लक्ष्य तिथि (D-Day)"
                                    AppLanguage.EN -> "Target Date (D-Day)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$formattedDate • ${RecallScheduler.formatCountdownBadge(targetEpochDay, todayEpoch)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30L, 60L, 90L, 180L).forEach { days ->
                        FilterChip(
                            selected = targetEpochDay == todayEpoch + days,
                            onClick = { targetEpochDay = todayEpoch + days },
                            label = { Text("+$days d") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, targetEpochDay, description) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = navinColors.navyBanner,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("custom_exam_save_button")
            ) {
                Text(
                    when (language) {
                        AppLanguage.GU -> "ઉમેરો"
                        AppLanguage.HI -> "जोड़ें"
                        AppLanguage.EN -> "Save Exam"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    when (language) {
                        AppLanguage.GU -> "રદ કરો"
                        AppLanguage.HI -> "रद्द करें"
                        AppLanguage.EN -> "Cancel"
                    }
                )
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = targetEpochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            targetEpochDay = ms / 86_400_000L
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        when (language) {
                            AppLanguage.GU -> "પસંદ કરો"
                            AppLanguage.HI -> "चुनें"
                            AppLanguage.EN -> "OK"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        when (language) {
                            AppLanguage.GU -> "રદ કરો"
                            AppLanguage.HI -> "रद्द करें"
                            AppLanguage.EN -> "Cancel"
                        }
                    )
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSyllabusOptionsSheet(
    examName: String,
    language: AppLanguage,
    onPickPdf: () -> Unit,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onOpenManual: () -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = navinColors.goldAccentStrong,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "સિલેબસ ઉમેરો"
                            AppLanguage.HI -> "सिलेबस जोड़ें"
                            AppLanguage.EN -> "Add Syllabus Content"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = examName,
                        style = MaterialTheme.typography.labelMedium,
                        color = navinColors.goldAccentStrong
                    )
                }
            }

            // Option A: Import from PDF
            SyllabusOptionCard(
                icon = Icons.Rounded.PictureAsPdf,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                title = when (language) {
                    AppLanguage.GU -> "PDF માંથી ઉમેરો"
                    AppLanguage.HI -> "PDF से जोड़ें"
                    AppLanguage.EN -> "Import from PDF"
                },
                subtitle = when (language) {
                    AppLanguage.GU -> "Syllabus Agent (AI) આપમેળે 4-સ્તર માળખું બનાવશે (મહત્તમ 100 MB)"
                    AppLanguage.HI -> "Syllabus Agent (AI) स्वतः 4-स्तरीय संरचना बनाएगा (अधिकतम 100 MB)"
                    AppLanguage.EN -> "Syllabus Agent parses PDF into 4-level hierarchy (max 100 MB)"
                },
                onClick = {
                    onDismiss()
                    onPickPdf()
                },
                modifier = Modifier.testTag("syllabus_opt_pdf")
            )

            // Option B: Scan Photo / Gallery
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(navinColors.goldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = navinColors.onGoldContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "ફોટોમાંથી ઉમેરો (Scan / Gallery)"
                                    AppLanguage.HI -> "फ़ोटो से जोड़ें (स्कैन / गैलरी)"
                                    AppLanguage.EN -> "Scan Photo or Gallery"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "Gemini Vision OCR દ્વારા છપાયેલ સિલેબસ વાંચો (મહત્તમ 25 MB)"
                                    AppLanguage.HI -> "Gemini Vision OCR से मुद्रित सिलेबस स्कैन करें (अधिकतम 25 MB)"
                                    AppLanguage.EN -> "Extract printed syllabus with Gemini Vision OCR (max 25 MB)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                onCaptureCamera()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = navinColors.navyBanner,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("syllabus_opt_camera")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "કેમેરા"
                                    AppLanguage.HI -> "कैमरा"
                                    AppLanguage.EN -> "Camera"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPickGallery()
                            },
                            border = BorderStroke(1.dp, navinColors.goldAccentStrong),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("syllabus_opt_gallery")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "ગેલેરી"
                                    AppLanguage.HI -> "गैलरी"
                                    AppLanguage.EN -> "Gallery"
                                }
                            )
                        }
                    }
                }
            }

            // Option C: Manual Typing / Paste
            SyllabusOptionCard(
                icon = Icons.Rounded.EditNote,
                iconBg = navinColors.successBg,
                iconTint = navinColors.successText,
                title = when (language) {
                    AppLanguage.GU -> "જાતે ટાઈપ કરીને ઉમેરો / પેસ્ટ"
                    AppLanguage.HI -> "स्वयं टाइप करके / पेस्ट करें"
                    AppLanguage.EN -> "Manual Typing or Bulk Paste"
                },
                subtitle = when (language) {
                    AppLanguage.GU -> "નવો વિષય ઉમેરો અથવા બુલેટ લિસ્ટ પેસ્ટ કરીને ઓટો-સ્પ્લિટ કરો"
                    AppLanguage.HI -> "नया विषय जोड़ें या बुलेट लिस्ट पेस्ट करके ऑटो-विभाजित करें"
                    AppLanguage.EN -> "Add a single topic or paste bulk bullet points to auto-split"
                },
                onClick = {
                    onDismiss()
                    onOpenManual()
                },
                modifier = Modifier.testTag("syllabus_opt_manual")
            )
        }
    }
}

@Composable
private fun SyllabusOptionCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ManualSyllabusNodeDialog(
    target: SyllabusNodeEditorTarget,
    language: AppLanguage,
    onSaveSingle: (text: String) -> Unit,
    onBulkPaste: (subjectName: String, rawText: String) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val allowBulk = !target.isEdit && target.level == SyllabusNodeLevel.SUBJECT
    var mode by remember { mutableIntStateOf(0) } // 0 = Single, 1 = Bulk Paste
    var singleText by remember { mutableStateOf(target.initialText) }
    var bulkSubject by remember { mutableStateOf("") }
    var bulkText by remember { mutableStateOf("") }

    val levelLabel = when (target.level) {
        SyllabusNodeLevel.SUBJECT -> when (language) {
            AppLanguage.GU -> "વિષય"
            AppLanguage.HI -> "विषय"
            AppLanguage.EN -> "Subject"
        }
        SyllabusNodeLevel.TOPIC -> when (language) {
            AppLanguage.GU -> "ટોપિક"
            AppLanguage.HI -> "टॉपिक"
            AppLanguage.EN -> "Topic"
        }
        SyllabusNodeLevel.MICRO -> when (language) {
            AppLanguage.GU -> "માઈક્રો ટોપિક"
            AppLanguage.HI -> "माइक्रो टॉपिक"
            AppLanguage.EN -> "Micro-topic"
        }
        SyllabusNodeLevel.NANO -> when (language) {
            AppLanguage.GU -> "નેનો ટોપિક"
            AppLanguage.HI -> "नैनो टॉपिक"
            AppLanguage.EN -> "Nano-topic"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (target.isEdit) {
                    when (language) {
                        AppLanguage.GU -> "$levelLabel સુધારો"
                        AppLanguage.HI -> "$levelLabel संपादित करें"
                        AppLanguage.EN -> "Edit $levelLabel"
                    }
                } else {
                    when (language) {
                        AppLanguage.GU -> "નવો $levelLabel ઉમેરો"
                        AppLanguage.HI -> "नया $levelLabel जोड़ें"
                        AppLanguage.EN -> "Add $levelLabel"
                    }
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (target.parentLabel.isNotBlank()) {
                    Text(
                        text = target.parentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = navinColors.goldAccentStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (allowBulk) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mode == 0,
                            onClick = { mode = 0 },
                            label = {
                                Text(
                                    when (language) {
                                        AppLanguage.GU -> "એક વિષય"
                                        AppLanguage.HI -> "एकल"
                                        AppLanguage.EN -> "Single"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            )
                        )
                        FilterChip(
                            selected = mode == 1,
                            onClick = { mode = 1 },
                            label = {
                                Text(
                                    when (language) {
                                        AppLanguage.GU -> "બલ્ક પેસ્ટ"
                                        AppLanguage.HI -> "बल्क पेस्ट"
                                        AppLanguage.EN -> "Bulk Paste"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            )
                        )
                    }
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = singleText,
                        onValueChange = { singleText = it },
                        label = { Text(levelLabel) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("syllabus_node_input")
                    )
                } else {
                    OutlinedTextField(
                        value = bulkSubject,
                        onValueChange = { bulkSubject = it },
                        singleLine = true,
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "વિષયનું નામ (વૈકલ્પિક)"
                                    AppLanguage.HI -> "विषय का नाम"
                                    AppLanguage.EN -> "Subject Name (optional)"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "બુલેટ લિસ્ટ પેસ્ટ કરો (- અથવા 1. થી)"
                                    AppLanguage.HI -> "बुलेट सूची पेस्ट करें"
                                    AppLanguage.EN -> "Paste bullet lines (- or 1.)"
                                }
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("syllabus_bulk_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == 0) onSaveSingle(singleText) else onBulkPaste(bulkSubject, bulkText)
                },
                enabled = if (mode == 0) singleText.isNotBlank() else bulkText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = navinColors.navyBanner,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("syllabus_node_save_button")
            ) {
                Text(
                    if (mode == 1) {
                        when (language) {
                            AppLanguage.GU -> "પૂર્વાવલોકન"
                            AppLanguage.HI -> "पूर्वावलोकन"
                            AppLanguage.EN -> "Preview"
                        }
                    } else {
                        when (language) {
                            AppLanguage.GU -> "સાચવો"
                            AppLanguage.HI -> "सहेजें"
                            AppLanguage.EN -> "Save"
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    when (language) {
                        AppLanguage.GU -> "રદ કરો"
                        AppLanguage.HI -> "रद्द करें"
                        AppLanguage.EN -> "Cancel"
                    }
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyllabusImportPreviewSheet(
    subjects: List<SyllabusSubject>,
    examName: String,
    language: AppLanguage,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (topicCount, microCount, nanoCount) = remember(subjects) { SyllabusHierarchyCodec.countNodes(subjects) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.GU -> "પૂર્વાવલોકન — $examName"
                    AppLanguage.HI -> "पूर्वावलोकन — $examName"
                    AppLanguage.EN -> "Import Preview — $examName"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = navinColors.goldContainer
            ) {
                Text(
                    text = "${subjects.size} વિષય • $topicCount ટોપિક • $microCount માઈક્રો • $nanoCount નેનો",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = navinColors.onGoldContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(subjects, key = { it.id }) { subject ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, navinColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = subject.label(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            subject.topics.forEach { topic ->
                                HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.5f))
                                Text(
                                    text = "• ${topic.label(language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                topic.microTopics.forEach { micro ->
                                    Text(
                                        text = "   ◦ ${micro.label(language)} (${micro.nanoTopics.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.GU -> "રદ કરો"
                            AppLanguage.HI -> "रद्द करें"
                            AppLanguage.EN -> "Cancel"
                        }
                    )
                }
                Button(
                    onClick = onConfirmSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = navinColors.navyBanner,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("syllabus_preview_save_button")
                ) {
                    Text(
                        when (language) {
                            AppLanguage.GU -> "પરીક્ષામાં સાચવો"
                            AppLanguage.HI -> "परीक्षा में सहेजें"
                            AppLanguage.EN -> "Save to Exam"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteSyllabusConfirmDialog(
    target: SyllabusDeleteTarget,
    language: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (language) {
                    AppLanguage.GU -> "કાઢી નાખવું છે?"
                    AppLanguage.HI -> "क्या हटाना चाहते हैं?"
                    AppLanguage.EN -> "Delete Item?"
                }
            )
        },
        text = {
            Text(target.label)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(
                    when (language) {
                        AppLanguage.GU -> "કાઢો"
                        AppLanguage.HI -> "हटाएं"
                        AppLanguage.EN -> "Delete"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    when (language) {
                        AppLanguage.GU -> "રદ કરો"
                        AppLanguage.HI -> "रद्द करें"
                        AppLanguage.EN -> "Cancel"
                    }
                )
            }
        }
    )
}
