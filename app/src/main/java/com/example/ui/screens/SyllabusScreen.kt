package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.localization.AppLanguage
import com.example.core.localization.appCopyFor
import com.example.core.model.NavinUiState
import com.example.core.syllabus.SyllabusDeleteTarget
import com.example.core.syllabus.SyllabusNodeEditorTarget
import com.example.core.syllabus.SyllabusNodeLevel
import com.example.core.syllabus.SyllabusTrackerUiState
import com.example.ui.components.AddCustomExamDialog
import com.example.ui.components.AddSyllabusOptionsSheet
import com.example.ui.components.DeleteSyllabusConfirmDialog
import com.example.ui.components.ManualSyllabusNodeDialog
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.NavinEmptyState
import com.example.ui.components.SyllabusImportPreviewSheet
import com.example.ui.theme.NavinTheme
import java.io.File

@Composable
fun SyllabusScreen(
    state: NavinUiState,
    syllabusState: SyllabusTrackerUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onSelectExam: (String) -> Unit,
    onAddCustomExam: (name: String, targetEpochDay: Long, description: String) -> Unit,
    onDeleteCustomExam: (String) -> Unit,
    onToggleNanoTopic: (subjectLabel: String, nanoId: String, nanoLabel: String) -> Unit,
    onSaveNode: (SyllabusNodeEditorTarget, String) -> Unit,
    onDeleteNode: (SyllabusDeleteTarget) -> Unit,
    onImportPdf: (Uri) -> Unit,
    onImportPhoto: (Uri) -> Unit,
    onImportBulkText: (subjectName: String, rawText: String) -> Unit,
    onConfirmSavePreview: () -> Unit,
    onDismissPreview: () -> Unit,
    onClearImportError: () -> Unit,
    onClearRecallPrompt: () -> Unit,
    onClearStatusMessage: () -> Unit,
    onAddTopicToRecall: (subject: String, topic: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    val expandedSubjects = remember { mutableStateMapOf<String, Boolean>() }
    val expandedTopics = remember { mutableStateMapOf<String, Boolean>() }
    val expandedMicros = remember { mutableStateMapOf<String, Boolean>() }

    var showAddExamDialog by remember { mutableStateOf(false) }
    var showAddSyllabusSheet by remember { mutableStateOf(false) }
    var showDeleteExamDialog by remember { mutableStateOf(false) }
    var nodeEditorTarget by remember { mutableStateOf<SyllabusNodeEditorTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<SyllabusDeleteTarget?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportPdf(uri) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onImportPhoto(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved && pendingCameraUri != null) {
            onImportPhoto(pendingCameraUri!!)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    fun launchCameraWithPermission() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val activeExam = syllabusState.selectedExam
    val totalNano = syllabusState.totalNanoCount
    val completedCount = syllabusState.completedVisibleCount
    val overallProgress = if (totalNano > 0) completedCount.toFloat() / totalNano.toFloat() else 0f
    val addExamLabel = when (state.language) {
        AppLanguage.GU -> "+ પરીક્ષા ઉમેરો"
        AppLanguage.HI -> "+ परीक्षा जोड़ें"
        AppLanguage.EN -> "+ Add Exam"
    }
    val addSyllabusLabel = when (state.language) {
        AppLanguage.GU -> "સિલેબસ ઉમેરો"
        AppLanguage.HI -> "सिलेबस जोड़ें"
        AppLanguage.EN -> "Add Syllabus"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NavinBrandTopBar(
                language = state.language,
                themeMode = state.themeMode,
                subtitle = copy.syllabusScreenSubtitle,
                onLanguageClick = onOpenLanguageSheet,
                onThemeToggleClick = onCycleTheme,
                onNotificationClick = onOpenNotifications,
                onMenuClick = onOpenMenu
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Overall Progress Banner + Exam-Wise Switcher + "+ પરીક્ષા ઉમેરો"
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                            border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = copy.syllabusScreenTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.onNavyBanner
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = activeExam?.name ?: "---",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = navinColors.goldAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            activeExam?.countdownBadge()?.let { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = navinColors.goldAccent
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = navinColors.navyBanner,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (activeExam?.isCustom == true) {
                                        IconButton(
                                            onClick = { showDeleteExamDialog = true },
                                            modifier = Modifier.testTag("syllabus_delete_exam_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete custom exam",
                                                tint = navinColors.onNavyBanner.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = navinColors.goldAccent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = if (totalNano == 0 || completedCount == 0) copy.missingValue else "${(overallProgress * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Exam selector chips + Add Custom Exam button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    syllabusState.exams.forEach { exam ->
                                        val selected = exam.id == syllabusState.selectedExamId
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectExam(exam.id) },
                                            label = {
                                                Text(
                                                    text = exam.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = navinColors.goldAccent,
                                                selectedLabelColor = navinColors.navyBanner,
                                                containerColor = Color.White.copy(alpha = 0.12f),
                                                labelColor = Color.White
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = Color.White.copy(alpha = 0.28f),
                                                selectedBorderColor = navinColors.goldAccent
                                            ),
                                            modifier = Modifier.testTag("syllabus_exam_chip_${exam.id}")
                                        )
                                    }
                                    Surface(
                                        onClick = { showAddExamDialog = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = navinColors.goldAccent.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, navinColors.goldAccent),
                                        modifier = Modifier.testTag("syllabus_add_exam_button")
                                    ) {
                                        Text(
                                            text = addExamLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { overallProgress },
                                    color = navinColors.goldAccent,
                                    trackColor = navinColors.onNavyBanner.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${copy.syllabusCompletedLabel}: $completedCount / $totalNano",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = navinColors.onNavyBanner.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // Live status / AI import progress banner
                    if (syllabusState.isImporting) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = navinColors.goldContainer),
                                border = BorderStroke(1.dp, navinColors.goldAccent)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        color = navinColors.onGoldContainer,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = syllabusState.importStage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = navinColors.onGoldContainer
                                    )
                                }
                            }
                        }
                    }

                    syllabusState.importError?.let { errMsg ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onClearImportError) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    syllabusState.statusMessage?.let { msg ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = navinColors.successBg,
                                border = BorderStroke(1.dp, navinColors.successText.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = navinColors.successText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onClearStatusMessage) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss",
                                            tint = navinColors.successText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Subtle Smart Recall prompt when a Nano-topic is checked off
                    syllabusState.recallPrompt?.let { (subjLabel, nanoLabel) ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = navinColors.goldContainer,
                                border = BorderStroke(1.dp, navinColors.goldAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("syllabus_recall_prompt_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = navinColors.onGoldContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when (state.language) {
                                            AppLanguage.GU -> "\"$nanoLabel\" ને Smart Recall (R1–R5) માં ઉમેરવું છે?"
                                            AppLanguage.HI -> "\"$nanoLabel\" को Smart Recall (R1–R5) में जोड़ें?"
                                            AppLanguage.EN -> "Add \"$nanoLabel\" to Smart Recall (R1–R5)?"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = navinColors.onGoldContainer,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            onAddTopicToRecall(subjLabel, nanoLabel)
                                            onClearRecallPrompt()
                                        }
                                    ) {
                                        Text(
                                            text = when (state.language) {
                                                AppLanguage.GU -> "ઉમેરો"
                                                AppLanguage.HI -> "जोड़ें"
                                                AppLanguage.EN -> "Add"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = navinColors.navyBanner
                                        )
                                    }
                                    IconButton(onClick = onClearRecallPrompt) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss",
                                            tint = navinColors.onGoldContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Empty state for new custom exam
                    if (syllabusState.subjects.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    NavinEmptyState(
                                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                                        title = when (state.language) {
                                            AppLanguage.GU -> "હજી સુધી કોઈ સિલેબસ નથી"
                                            AppLanguage.HI -> "अभी तक कोई सिलेबस नहीं"
                                            AppLanguage.EN -> "No syllabus added yet"
                                        },
                                        body = when (state.language) {
                                            AppLanguage.GU -> "PDF, ફોટો (કેમેરા/ગેલેરી) અથવા જાતે ટાઈપ કરીને આ પરીક્ષાનો સિલેબસ ઉમેરો."
                                            AppLanguage.HI -> "PDF, फ़ोटो या स्वयं टाइप करके इस परीक्षा का सिलेबस जोड़ें।"
                                            AppLanguage.EN -> "Import via PDF, scan a photo, or type manually to build this exam's tree."
                                        }
                                    )
                                    Button(
                                        onClick = { showAddSyllabusSheet = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = navinColors.navyBanner,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(addSyllabusLabel)
                                    }
                                }
                            }
                        }
                    } else {
                        // 4-Level Expandable Hierarchy: Subject -> Topic -> Micro -> Nano
                        items(syllabusState.subjects, key = { it.id }) { subject ->
                            val subjectNanoIds = remember(subject) { subject.allNanoIds() }
                            val subjectDone = subjectNanoIds.count { it in syllabusState.completedNanoIds }
                            val subjectProgress = if (subjectNanoIds.isNotEmpty()) subjectDone.toFloat() / subjectNanoIds.size else 0f
                            val isSubjectExpanded = expandedSubjects[subject.id] == true

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, navinColors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("syllabus_subject_${subject.id}")
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedSubjects[subject.id] = !isSubjectExpanded }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = subject.label(state.language),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { subjectProgress },
                                                color = navinColors.goldAccent,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(50))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "$subjectDone/${subjectNanoIds.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = if (isSubjectExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Subject-level quick actions strip (+ Topic, Edit, Delete)
                                    AnimatedVisibility(visible = isSubjectExpanded) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        nodeEditorTarget = SyllabusNodeEditorTarget(
                                                            isEdit = false,
                                                            level = SyllabusNodeLevel.TOPIC,
                                                            subjectId = subject.id,
                                                            parentLabel = subject.label(state.language)
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        when (state.language) {
                                                            AppLanguage.GU -> "ટોપિક"
                                                            AppLanguage.HI -> "टॉपिक"
                                                            AppLanguage.EN -> "Topic"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        nodeEditorTarget = SyllabusNodeEditorTarget(
                                                            isEdit = true,
                                                            level = SyllabusNodeLevel.SUBJECT,
                                                            subjectId = subject.id,
                                                            initialText = subject.label(state.language)
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit subject", modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        deleteTarget = SyllabusDeleteTarget(
                                                            level = SyllabusNodeLevel.SUBJECT,
                                                            subjectId = subject.id,
                                                            label = subject.label(state.language)
                                                        )
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete subject",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            subject.topics.forEach { topic ->
                                                val isTopicExpanded = expandedTopics[topic.id] == true
                                                HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { expandedTopics[topic.id] = !isTopicExpanded }
                                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = topic.label(state.language),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            nodeEditorTarget = SyllabusNodeEditorTarget(
                                                                isEdit = false,
                                                                level = SyllabusNodeLevel.MICRO,
                                                                subjectId = subject.id,
                                                                topicId = topic.id,
                                                                parentLabel = topic.label(state.language)
                                                            )
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Add, contentDescription = "Add micro-topic", modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            nodeEditorTarget = SyllabusNodeEditorTarget(
                                                                isEdit = true,
                                                                level = SyllabusNodeLevel.TOPIC,
                                                                subjectId = subject.id,
                                                                topicId = topic.id,
                                                                initialText = topic.label(state.language)
                                                            )
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit topic", modifier = Modifier.size(17.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            deleteTarget = SyllabusDeleteTarget(
                                                                level = SyllabusNodeLevel.TOPIC,
                                                                subjectId = subject.id,
                                                                topicId = topic.id,
                                                                label = topic.label(state.language)
                                                            )
                                                        }
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete topic",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = if (isTopicExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }

                                                AnimatedVisibility(visible = isTopicExpanded) {
                                                    Column(modifier = Modifier.padding(start = 10.dp, bottom = 8.dp)) {
                                                        topic.microTopics.forEach { micro ->
                                                            val isMicroExpanded = expandedMicros[micro.id] == true
                                                            Surface(
                                                                shape = RoundedCornerShape(10.dp),
                                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(vertical = 3.dp)
                                                            ) {
                                                                Column {
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .clickable { expandedMicros[micro.id] = !isMicroExpanded }
                                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = micro.label(state.language),
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f)
                                                                        )
                                                                        IconButton(
                                                                            onClick = {
                                                                                nodeEditorTarget = SyllabusNodeEditorTarget(
                                                                                    isEdit = false,
                                                                                    level = SyllabusNodeLevel.NANO,
                                                                                    subjectId = subject.id,
                                                                                    topicId = topic.id,
                                                                                    microId = micro.id,
                                                                                    parentLabel = micro.label(state.language)
                                                                                )
                                                                            }
                                                                        ) {
                                                                            Icon(Icons.Rounded.Add, contentDescription = "Add nano-topic", modifier = Modifier.size(18.dp))
                                                                        }
                                                                        IconButton(
                                                                            onClick = {
                                                                                onAddTopicToRecall(
                                                                                    subject.label(state.language),
                                                                                    micro.label(state.language)
                                                                                )
                                                                            },
                                                                            modifier = Modifier.testTag("syllabus_add_recall_${micro.id}")
                                                                        ) {
                                                                            Icon(
                                                                                imageVector = Icons.Rounded.PlaylistAdd,
                                                                                contentDescription = "Add to Recall",
                                                                                tint = navinColors.goldAccentStrong,
                                                                                modifier = Modifier.size(20.dp)
                                                                            )
                                                                        }
                                                                        Icon(
                                                                            imageVector = if (isMicroExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                    AnimatedVisibility(visible = isMicroExpanded) {
                                                                        Column(modifier = Modifier.padding(start = 4.dp, end = 6.dp, bottom = 6.dp)) {
                                                                            micro.nanoTopics.forEach { nano ->
                                                                                val checked = nano.id in syllabusState.completedNanoIds
                                                                                Row(
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .clip(RoundedCornerShape(8.dp))
                                                                                        .clickable {
                                                                                            onToggleNanoTopic(
                                                                                                subject.label(state.language),
                                                                                                nano.id,
                                                                                                nano.label(state.language)
                                                                                            )
                                                                                        }
                                                                                        .padding(vertical = 2.dp),
                                                                                    verticalAlignment = Alignment.CenterVertically
                                                                                ) {
                                                                                    Checkbox(
                                                                                        checked = checked,
                                                                                        onCheckedChange = {
                                                                                            onToggleNanoTopic(
                                                                                                subject.label(state.language),
                                                                                                nano.id,
                                                                                                nano.label(state.language)
                                                                                            )
                                                                                        },
                                                                                        colors = CheckboxDefaults.colors(
                                                                                            checkedColor = navinColors.goldAccentStrong,
                                                                                            checkmarkColor = MaterialTheme.colorScheme.surface
                                                                                        )
                                                                                    )
                                                                                    Text(
                                                                                        text = nano.label(state.language),
                                                                                        style = MaterialTheme.typography.bodySmall,
                                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                                        modifier = Modifier.weight(1f)
                                                                                    )
                                                                                    IconButton(
                                                                                        onClick = {
                                                                                            deleteTarget = SyllabusDeleteTarget(
                                                                                                level = SyllabusNodeLevel.NANO,
                                                                                                subjectId = subject.id,
                                                                                                topicId = topic.id,
                                                                                                microId = micro.id,
                                                                                                nanoId = nano.id,
                                                                                                label = nano.label(state.language)
                                                                                            )
                                                                                        }
                                                                                    ) {
                                                                                        Icon(
                                                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                                                            contentDescription = "Delete nano-topic",
                                                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                            modifier = Modifier.size(16.dp)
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
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prominent "+ સિલેબસ ઉમેરો" Floating Action Button
        ExtendedFloatingActionButton(
            onClick = { showAddSyllabusSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(addSyllabusLabel, fontWeight = FontWeight.Bold) },
            containerColor = navinColors.goldAccent,
            contentColor = navinColors.navyBanner,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("syllabus_add_button")
        )
    }

    if (showAddExamDialog) {
        AddCustomExamDialog(
            language = state.language,
            onSave = { name, targetEpochDay, desc ->
                onAddCustomExam(name, targetEpochDay, desc)
                showAddExamDialog = false
            },
            onDismiss = { showAddExamDialog = false }
        )
    }

    if (showAddSyllabusSheet) {
        AddSyllabusOptionsSheet(
            examName = activeExam?.name ?: "",
            language = state.language,
            onPickPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
            onCaptureCamera = ::launchCameraWithPermission,
            onPickGallery = {
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onOpenManual = {
                nodeEditorTarget = SyllabusNodeEditorTarget(
                    isEdit = false,
                    level = SyllabusNodeLevel.SUBJECT
                )
            },
            onDismiss = { showAddSyllabusSheet = false }
        )
    }

    nodeEditorTarget?.let { target ->
        ManualSyllabusNodeDialog(
            target = target,
            language = state.language,
            onSaveSingle = { text ->
                onSaveNode(target, text)
                nodeEditorTarget = null
            },
            onBulkPaste = { subj, raw ->
                nodeEditorTarget = null
                onImportBulkText(subj, raw)
            },
            onDismiss = { nodeEditorTarget = null }
        )
    }

    syllabusState.importPreview?.let { preview ->
        SyllabusImportPreviewSheet(
            subjects = preview,
            examName = activeExam?.name ?: "",
            language = state.language,
            onConfirmSave = onConfirmSavePreview,
            onDismiss = onDismissPreview
        )
    }

    deleteTarget?.let { target ->
        DeleteSyllabusConfirmDialog(
            target = target,
            language = state.language,
            onConfirm = {
                onDeleteNode(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showDeleteExamDialog && activeExam != null) {
        AlertDialog(
            onDismissRequest = { showDeleteExamDialog = false },
            title = {
                Text(
                    when (state.language) {
                        AppLanguage.GU -> "પરીક્ષા કાઢી નાખવી છે?"
                        AppLanguage.HI -> "परीक्षा हटाना चाहते हैं?"
                        AppLanguage.EN -> "Delete Custom Exam?"
                    }
                )
            },
            text = { Text(activeExam.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomExam(activeExam.id)
                        showDeleteExamDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(
                        when (state.language) {
                            AppLanguage.GU -> "કાઢો"
                            AppLanguage.HI -> "हटाएं"
                            AppLanguage.EN -> "Delete"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteExamDialog = false }) {
                    Text(
                        when (state.language) {
                            AppLanguage.GU -> "રદ કરો"
                            AppLanguage.HI -> "रद्द करें"
                            AppLanguage.EN -> "Cancel"
                        }
                    )
                }
            }
        )
    }
}

private fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val file = File(dir, "syllabus_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
