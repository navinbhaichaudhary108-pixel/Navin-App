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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.localization.AppLanguage
import com.example.core.pyq.PyqAnalysisMode
import com.example.core.pyq.PyqPriorityTier
import com.example.core.pyq.PyqRecord
import com.example.core.pyq.PyqTopicWeight
import com.example.core.pyq.PyqVaultUiState
import com.example.core.pyq.PyqVaultViewModel
import com.example.core.pyq.PyqYearFilter
import com.example.core.pyq.computeLocalTrendAnalytics
import com.example.ui.components.AddPyqOptionsSheet
import com.example.ui.components.ManualPyqDialog
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.components.PyqImportPreviewSheet
import com.example.ui.theme.NavinTheme
import java.io.File

/**
 * Clean, visual, zero-clutter PYQ Analyzer screen with 3-way verified PYQ import
 * (PDF, Camera/Gallery OCR, Manual/Bulk Paste) synced offline-first + users/{uid}/pyqs.
 */
@Composable
fun PyqAnalyzerScreen(
    pyqState: PyqVaultUiState,
    pyqViewModel: PyqVaultViewModel,
    language: AppLanguage,
    preferredModelId: String,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onOpenKnowledgeBase: () -> Unit
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors

    var showAddSheet by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var defaultImportExam by remember { mutableStateOf("PSI") }
    var defaultImportYear by remember { mutableIntStateOf(2024) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var expandedPyqId by remember { mutableStateOf<String?>(null) }

    val filteredRecords = pyqState.filteredRecords
    val localAnalytics = remember(filteredRecords, pyqState.topicInput, language) {
        computeLocalTrendAnalytics(filteredRecords, pyqState.topicInput, language)
    }

    // Option A — Real PDF picker
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pyqViewModel.importFromPdf(
                uri = uri,
                defaultExam = defaultImportExam,
                defaultYear = defaultImportYear,
                language = language,
                preferredModelId = preferredModelId
            )
        }
    }

    // Option B1 — Gallery Photo Picker (zero storage permissions)
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pyqViewModel.importFromPhoto(
                uri = uri,
                defaultExam = defaultImportExam,
                defaultYear = defaultImportYear,
                language = language,
                preferredModelId = preferredModelId
            )
        }
    }

    // Option B2 — Camera capture via FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val uri = pendingCameraUri
        if (captured && uri != null) {
            pyqViewModel.importFromPhoto(
                uri = uri,
                defaultExam = defaultImportExam,
                defaultYear = defaultImportYear,
                language = language,
                preferredModelId = preferredModelId
            )
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createPyqTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    fun launchCameraScan() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createPyqTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NavinDetailTopBar(
                title = when (language) {
                    AppLanguage.GU -> "PYQ વિશ્લેષણ એજન્ટ"
                    AppLanguage.HI -> "PYQ विश्लेषण एजेंट"
                    AppLanguage.EN -> "PYQ Analyzer"
                },
                subtitle = when (language) {
                    AppLanguage.GU -> "વેરિફાઈડ પ્રશ્નપત્ર ટ્રેન્ડ & ભારાંક"
                    AppLanguage.HI -> "सत्यापित प्रश्नपत्र ट्रेंड और वेटेज"
                    AppLanguage.EN -> "Verified Paper Trends & Weightage"
                },
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("pyq_analyzer_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Sleek Top Hero Card (clean summary, no raw internal IDs)
                item {
                    PyqHeroCard(
                        language = language,
                        isSyncing = pyqState.isSyncing,
                        totalVaultCount = pyqState.allRecords.size,
                        onAddPaperClick = { showAddSheet = true }
                    )
                }

                // Inline importing progress bar
                if (pyqState.isImporting) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = navinColors.goldContainer,
                            border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = navinColors.navyBanner,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = pyqState.importStageMessage.ifBlank {
                                        when (language) {
                                            AppLanguage.GU -> "પ્રશ્નો તૈયાર થઈ રહ્યાં છે..."
                                            AppLanguage.HI -> "प्रश्न तैयार हो रहे हैं..."
                                            AppLanguage.EN -> "Processing PYQs..."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = navinColors.onGoldContainer
                                )
                            }
                        }
                    }
                }

                // Status / Error banners
                if (!pyqState.statusBanner.isNullOrBlank() || !pyqState.errorBanner.isNullOrBlank()) {
                    item {
                        val isError = !pyqState.errorBanner.isNullOrBlank()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isError) MaterialTheme.colorScheme.errorContainer else navinColors.successBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isError) pyqState.errorBanner.orEmpty() else pyqState.statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else navinColors.successText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = pyqViewModel::clearBanners) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else navinColors.successText
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Search Bar & Exam Filter Chips (+ નવું પેપર)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pyqState.searchQuery,
                            onValueChange = pyqViewModel::setSearchQuery,
                            placeholder = {
                                Text(
                                    when (language) {
                                        AppLanguage.GU -> "વિષય અથવા ટોપિક શોધો..."
                                        AppLanguage.HI -> "विषय या टॉपिक खोजें..."
                                        AppLanguage.EN -> "Search subject or topic..."
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                if (pyqState.searchQuery.isNotBlank()) {
                                    IconButton(onClick = { pyqViewModel.setSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = navinColors.navyBanner,
                                unfocusedBorderColor = navinColors.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pyq_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = pyqState.selectedExamChip == "ALL",
                                onClick = { pyqViewModel.selectExamChip("ALL") },
                                label = {
                                    Text(
                                        when (language) {
                                            AppLanguage.GU -> "બધા"
                                            AppLanguage.HI -> "सभी"
                                            AppLanguage.EN -> "All"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.navyBanner,
                                    selectedLabelColor = navinColors.onNavyBanner
                                ),
                                modifier = Modifier.testTag("pyq_chip_all")
                            )

                            pyqState.availableExamChips.forEach { exam ->
                                FilterChip(
                                    selected = pyqState.selectedExamChip == exam,
                                    onClick = {
                                        pyqViewModel.selectExamChip(exam)
                                        defaultImportExam = exam
                                    },
                                    label = { Text(exam, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = navinColors.navyBanner,
                                        selectedLabelColor = navinColors.onNavyBanner
                                    )
                                )
                            }

                            Surface(
                                onClick = { showAddSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                color = navinColors.goldContainer,
                                border = BorderStroke(1.dp, navinColors.goldAccent),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pyq_add_paper_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = navinColors.onGoldContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when (language) {
                                            AppLanguage.GU -> "નવું પેપર"
                                            AppLanguage.HI -> "नया पेपर"
                                            AppLanguage.EN -> "Add Paper"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = navinColors.onGoldContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Analysis Input Card (Topic + Mode Pills + Year Filter + AI CTA)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = null,
                                    tint = navinColors.goldAccentStrong,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = when (language) {
                                        AppLanguage.GU -> "ટોપિક / ટ્રેન્ડ વિશ્લેષણ"
                                        AppLanguage.HI -> "टॉपिक / ट्रेंड विश्लेषण"
                                        AppLanguage.EN -> "Topic & Trend Analysis"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            OutlinedTextField(
                                value = pyqState.topicInput,
                                onValueChange = pyqViewModel::setTopicInput,
                                placeholder = {
                                    Text(
                                        when (language) {
                                            AppLanguage.GU -> "દા.ત. આમુખ (Preamble)"
                                            AppLanguage.HI -> "उदा. प्रस्तावना (Preamble)"
                                            AppLanguage.EN -> "e.g., Preamble (આમુખ)"
                                        }
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pyq_topic_input")
                            )

                            // Mode pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PyqAnalysisMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = pyqState.selectedAnalysisMode == mode,
                                        onClick = { pyqViewModel.selectAnalysisMode(mode) },
                                        label = { Text(mode.label(language), maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.navyBanner,
                                            selectedLabelColor = navinColors.onNavyBanner
                                        )
                                    )
                                }
                            }

                            // Year filter pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PyqYearFilter.entries.forEach { yf ->
                                    FilterChip(
                                        selected = pyqState.selectedYearFilter == yf,
                                        onClick = { pyqViewModel.selectYearFilter(yf) },
                                        label = { Text(yf.label(language), maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = navinColors.goldContainer,
                                            selectedLabelColor = navinColors.onGoldContainer
                                        )
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    pyqViewModel.runAiTrendAnalysis(
                                        language = language,
                                        preferredModelId = preferredModelId
                                    )
                                },
                                enabled = !pyqState.isAnalyzing,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = navinColors.navyBanner,
                                    contentColor = navinColors.onNavyBanner
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("pyq_analyze_cta_button")
                            ) {
                                if (pyqState.isAnalyzing) {
                                    CircularProgressIndicator(
                                        color = navinColors.goldAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = navinColors.goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = when (language) {
                                        AppLanguage.GU -> "AI દ્વારા ટ્રેન્ડ વિશ્લેષણ કરો"
                                        AppLanguage.HI -> "AI से ट्रेंड विश्लेषण करें"
                                        AppLanguage.EN -> "Analyze Trends with AI"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 4. Two Compact KPI Stat Cards (always honest numbers)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PyqKpiCard(
                            icon = Icons.Rounded.BarChart,
                            label = when (language) {
                                AppLanguage.GU -> "કુલ ઉપલબ્ધ PYQs"
                                AppLanguage.HI -> "कुल उपलब्ध PYQs"
                                AppLanguage.EN -> "Total Available PYQs"
                            },
                            value = localAnalytics.totalMatching.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        PyqKpiCard(
                            icon = Icons.Rounded.TrendingUp,
                            label = when (language) {
                                AppLanguage.GU -> "છેલ્લા વર્ષોનો ટ્રેન્ડ"
                                AppLanguage.HI -> "पिछले वर्षों का ट्रेंड"
                                AppLanguage.EN -> "Recent Year Trend"
                            },
                            value = localAnalytics.trendLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 5. Empty State OR Visual Weightage + Gold Key Insights
                if (localAnalytics.isEmpty) {
                    item {
                        PyqEmptyStateCard(
                            language = language,
                            onPdfClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                            onPhotoClick = { launchCameraScan() },
                            onManualClick = { showManualDialog = true }
                        )
                    }
                } else {
                    // Ranked Topic Weightage Card with Progress Bars
                    item {
                        PyqWeightageCard(
                            language = language,
                            rankedTopics = localAnalytics.rankedTopics
                        )
                    }

                    // Soft Gold Key Insights Callout Box
                    item {
                        val activeInsights = pyqState.aiInsight?.insights?.takeIf { it.isNotEmpty() }
                            ?: localAnalytics.keyInsights
                        val headline = pyqState.aiInsight?.trendHeadline.orEmpty()
                        val patternNote = pyqState.aiInsight?.patternNote.orEmpty()
                        PyqKeyInsightsBox(
                            language = language,
                            headline = headline,
                            insights = activeInsights,
                            patternNote = patternNote,
                            isAiPowered = pyqState.aiInsight != null
                        )
                    }

                    // Verified PYQ Records Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = navinColors.successText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "વેરિફાઈડ આયાત કરેલ PYQs (${filteredRecords.size})"
                                    AppLanguage.HI -> "सत्यापित आयातित PYQs (${filteredRecords.size})"
                                    AppLanguage.EN -> "Verified Imported PYQs (${filteredRecords.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    items(filteredRecords.take(30), key = { it.id }) { rec ->
                        PyqRecordCard(
                            record = rec,
                            language = language,
                            expanded = expandedPyqId == rec.id,
                            onToggle = {
                                expandedPyqId = if (expandedPyqId == rec.id) null else rec.id
                            },
                            onDelete = { pyqViewModel.deletePyq(rec.id) }
                        )
                    }
                }

                // 6. Bottom Shortcut to Knowledge Base
                item {
                    OutlinedButton(
                        onClick = onOpenKnowledgeBase,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, navinColors.navyBanner.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("pyq_open_kb_shortcut")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = navinColors.navyBanner,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.GU -> "Knowledge Base માંથી નવું PYQ પેપર અપલોડ કરો"
                                AppLanguage.HI -> "Knowledge Base से नया PYQ पेपर अपलोड करें"
                                AppLanguage.EN -> "Upload PYQ paper via Knowledge Base"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = navinColors.navyBanner,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // 3-Way Import Bottom Sheet
    if (showAddSheet) {
        AddPyqOptionsSheet(
            language = language,
            defaultExam = defaultImportExam,
            defaultYear = defaultImportYear,
            onDefaultExamChange = { defaultImportExam = it },
            onDefaultYearChange = { defaultImportYear = it },
            onPickPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
            onScanCamera = { launchCameraScan() },
            onPickGallery = {
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onOpenManual = { showManualDialog = true },
            onDismiss = { showAddSheet = false }
        )
    }

    // Manual Form + Bulk Paste Dialog
    if (showManualDialog) {
        ManualPyqDialog(
            language = language,
            defaultExam = defaultImportExam,
            defaultYear = defaultImportYear,
            onSaveSingle = { rec -> pyqViewModel.saveSinglePyq(rec, language) },
            onStageBulkPreview = { recs -> pyqViewModel.stagePreviewRecords(recs, language) },
            onDismiss = { showManualDialog = false }
        )
    }

    // Preview Sheet Before Saving PDF / Photo / Bulk Parsed PYQs
    if (pyqState.pendingPreview.isNotEmpty()) {
        PyqImportPreviewSheet(
            language = language,
            records = pyqState.pendingPreview,
            onRemove = pyqViewModel::removeFromPreview,
            onConfirmSave = { pyqViewModel.commitPreviewToVault(language) },
            onDismiss = pyqViewModel::clearPreview
        )
    }
}

@Composable
private fun PyqHeroCard(
    language: AppLanguage,
    isSyncing: Boolean,
    totalVaultCount: Int,
    onAddPaperClick: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(navinColors.navyBanner, navinColors.navyBannerElevated)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.GU -> "PYQ વિશ્લેષણ એજન્ટ (PYQ Analyzer)"
                                AppLanguage.HI -> "PYQ विश्लेषण एजेंट (PYQ Analyzer)"
                                AppLanguage.EN -> "PYQ Analyzer Agent"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = navinColors.onNavyBanner
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.GU -> "વેરિફાઈડ પ્રશ્નપત્રોમાંથી ટ્રેન્ડ, વિષયવાર વેઈટેજ અને મહત્વના ટોપિક્સ શોધો."
                                AppLanguage.HI -> "सत्यापित प्रश्नपत्रों से ट्रेंड, विषयवार वेटेज और महत्वपूर्ण टॉपिक जानें।"
                                AppLanguage.EN -> "Track real topic trends, subject weightage & key takeaways from verified papers."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = navinColors.onNavyBanner.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = onAddPaperClick,
                        shape = RoundedCornerShape(12.dp),
                        color = navinColors.goldAccent,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pyq_hero_add_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add PYQ Paper",
                                tint = navinColors.navyBanner,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "ઉમેરો"
                                    AppLanguage.HI -> "जोड़ें"
                                    AppLanguage.EN -> "Add"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = navinColors.navyBanner
                            )
                        }
                    }
                }

                // Clean user-facing badges only (no internal IDs or raw model tags)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroBadgePill(label = "PSI / GPSC")
                    HeroBadgePill(label = "Gemini AI")
                    HeroBadgePill(
                        label = if (isSyncing) {
                            when (language) {
                                AppLanguage.GU -> "સિંક ચાલુ..."
                                AppLanguage.HI -> "सिंक हो रहा..."
                                AppLanguage.EN -> "Syncing..."
                            }
                        } else {
                            when (language) {
                                AppLanguage.GU -> "● સક્રિય • $totalVaultCount PYQs"
                                AppLanguage.HI -> "● सक्रिय • $totalVaultCount PYQs"
                                AppLanguage.EN -> "● Active • $totalVaultCount PYQs"
                            }
                        },
                        goldDot = true
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBadgePill(label: String, goldDot: Boolean = false) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = navinColors.onNavyBanner.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, navinColors.onNavyBanner.copy(alpha = 0.28f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (goldDot) navinColors.goldAccent else navinColors.onNavyBanner,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PyqKpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = navinColors.goldAccentStrong,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PyqEmptyStateCard(
    language: AppLanguage,
    onPdfClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onManualClick: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pyq_empty_state_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = navinColors.goldContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = navinColors.onGoldContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = when (language) {
                    AppLanguage.GU -> "હજુ કોઈ વેરિફાઈડ PYQ પેપર ઉમેરાયું નથી"
                    AppLanguage.HI -> "अभी कोई सत्यापित PYQ पेपर नहीं जोड़ा गया है"
                    AppLanguage.EN -> "No verified PYQ papers imported yet"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (language) {
                    AppLanguage.GU -> "અમે નકલી પ્રશ્નો બતાવતા નથી. વાસ્તવિક ટ્રેન્ડ વિશ્લેષણ માટે તમારું પેપર ઉમેરો:"
                    AppLanguage.HI -> "हम नकली प्रश्न नहीं दिखाते। सटीक ट्रेंड के लिए अपना पेपर जोड़ें:"
                    AppLanguage.EN -> "Only real imported questions are analyzed. Add your first paper:"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmptyActionTile(
                    icon = Icons.Rounded.PictureAsPdf,
                    label = when (language) {
                        AppLanguage.GU -> "PDF અપલોડ"
                        AppLanguage.HI -> "PDF अपलोड"
                        AppLanguage.EN -> "Upload PDF"
                    },
                    testTag = "pyq_empty_pdf_btn",
                    onClick = onPdfClick,
                    modifier = Modifier.weight(1f)
                )
                EmptyActionTile(
                    icon = Icons.Rounded.CameraAlt,
                    label = when (language) {
                        AppLanguage.GU -> "ફોટો સ્કેન"
                        AppLanguage.HI -> "फ़ोटो स्कैन"
                        AppLanguage.EN -> "Scan Photo"
                    },
                    testTag = "pyq_empty_photo_btn",
                    onClick = onPhotoClick,
                    modifier = Modifier.weight(1f)
                )
                EmptyActionTile(
                    icon = Icons.Rounded.EditNote,
                    label = when (language) {
                        AppLanguage.GU -> "જાતે ઉમેરો"
                        AppLanguage.HI -> "मैनुअल जोड़ें"
                        AppLanguage.EN -> "Type / Paste"
                    },
                    testTag = "pyq_empty_manual_btn",
                    onClick = onManualClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmptyActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = navinColors.subtleSurface,
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = navinColors.navyBanner,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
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
private fun PyqWeightageCard(
    language: AppLanguage,
    rankedTopics: List<PyqTopicWeight>
) {
    val navinColors = NavinTheme.colors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.GU -> "ટોપિકવાર વેઈટેજ રેન્કિંગ"
                    AppLanguage.HI -> "टॉपिकवार वेटेज रैंकिंग"
                    AppLanguage.EN -> "Ranked Topic Weightage"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            rankedTopics.forEach { row ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.topic,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${row.subject} • ${row.count} Q (${row.percent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (row.priority) {
                                PyqPriorityTier.VERY_HIGH -> navinColors.goldContainer
                                PyqPriorityTier.HIGH -> navinColors.subtleSurface
                                PyqPriorityTier.MEDIUM -> navinColors.subtleSurface
                            }
                        ) {
                            Text(
                                text = row.priority.label(language),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when (row.priority) {
                                    PyqPriorityTier.VERY_HIGH -> navinColors.onGoldContainer
                                    PyqPriorityTier.HIGH -> navinColors.navyBanner
                                    PyqPriorityTier.MEDIUM -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { row.fraction },
                        color = if (row.priority == PyqPriorityTier.VERY_HIGH) {
                            navinColors.goldAccentStrong
                        } else {
                            navinColors.navyBanner
                        },
                        trackColor = navinColors.subtleSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun PyqKeyInsightsBox(
    language: AppLanguage,
    headline: String,
    insights: List<String>,
    patternNote: String,
    isAiPowered: Boolean
) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = navinColors.goldContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = navinColors.onGoldContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = when (language) {
                        AppLanguage.GU -> "💡 મુખ્ય તારણો (Key Insights)"
                        AppLanguage.HI -> "💡 मुख्य निष्कर्ष (Key Insights)"
                        AppLanguage.EN -> "💡 Key Insights"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = navinColors.onGoldContainer,
                    modifier = Modifier.weight(1f)
                )
                if (isAiPowered) {
                    Surface(shape = RoundedCornerShape(8.dp), color = navinColors.navyBanner) {
                        Text(
                            text = "Gemini AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = navinColors.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (headline.isNotBlank()) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            insights.take(3).forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (patternNote.isNotBlank()) {
                Text(
                    text = patternNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PyqRecordCard(
    record: PyqRecord,
    language: AppLanguage,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Card(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = navinColors.navyBanner) {
                    Text(
                        text = "${record.examName} • ${record.year}",
                        style = MaterialTheme.typography.labelSmall,
                        color = navinColors.onNavyBanner,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = navinColors.goldContainer) {
                    Text(
                        text = record.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = navinColors.onGoldContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = record.sourceType.label(language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = record.questionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) 12 else 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (record.options.isNotEmpty()) {
                        val letters = listOf("A", "B", "C", "D")
                        record.options.forEachIndexed { idx, opt ->
                            val isCorrect = record.correctOption == letters.getOrNull(idx)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCorrect) navinColors.successBg else navinColors.subtleSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${letters.getOrElse(idx) { "-" }}) $opt",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCorrect) navinColors.successText else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    if (record.explanation.isNotBlank()) {
                        Text(
                            text = record.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${record.topic} • ${record.difficulty.label(language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete PYQ",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun createPyqTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val file = File(dir, "pyq_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
