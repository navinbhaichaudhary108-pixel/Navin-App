package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.firebase.AuthResult
import com.example.core.firebase.GoogleSignInButton
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.specialists.CurrentAffairsItemDoc
import com.example.core.specialists.KnowledgeDocumentDoc
import com.example.core.specialists.PyqQuestionDoc
import com.example.core.specialists.SpecialistsUiState
import com.example.ui.theme.NavinTheme
import java.util.Calendar

@Composable
fun SpecialistAuthGateCard(
    moduleTitle: String,
    isAuthLoading: Boolean,
    authError: String?,
    onAuthResult: (AuthResult) -> Unit
) {
    val navinColors = NavinTheme.colors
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
                    text = "Sign in to use $moduleTitle",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Your PDFs, PYQs, mock test attempts, current affairs briefings, and analytics are stored privately per user in Firestore. Google Sign-In is required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GoogleSignInButton(
                label = "Sign in with Google",
                isLoading = isAuthLoading,
                onResult = onAuthResult
            )
            authError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun SpecialistStatusBanners(
    statusMessage: String?,
    errorMessage: String?,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    if (!statusMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = navinColors.goldContainer,
            border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = navinColors.onGoldContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss status",
                        tint = navinColors.onGoldContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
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
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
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
}

@Composable
fun KnowledgeBaseLivePanel(
    state: SpecialistsUiState,
    examTrack: ExamTrack,
    language: AppLanguage,
    onToggleOcr: (Boolean) -> Unit,
    onUploadPdf: (android.net.Uri, String, String) -> Unit,
    onQueryDraftChange: (String) -> Unit,
    onAsk: () -> Unit,
    onExtractPyqs: (KnowledgeDocumentDoc, Int) -> Unit,
    onOpenPyqReview: () -> Unit = {},
    onRefresh: () -> Unit,
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var subject by remember { mutableStateOf("General Studies") }
    var topic by remember { mutableStateOf("") }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadPdf(uri, subject, topic)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        // Upload card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PDF Knowledge Base", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("kb_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh documents")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("kb_subject_input")
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topic (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("kb_topic_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.pdfOcrEnabled,
                        onClick = { onToggleOcr(!state.pdfOcrEnabled) },
                        label = { Text(if (state.pdfOcrEnabled) "OCR ON (${language.code.uppercase()})" else "OCR OFF") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        ),
                        modifier = Modifier.testTag("kb_ocr_toggle")
                    )
                    Text(
                        text = "Max 100 MB PDF • GU / HI / EN OCR fallback",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    enabled = !state.isUploadingPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kb_upload_pdf_button")
                ) {
                    if (state.isUploadingPdf) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.pdfProgressStage.ifBlank { "Processing PDF..." }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Text or Scanned PDF")
                    }
                }
                if (state.isUploadingPdf) {
                    val progress = if (state.pdfProgressTotal > 0) {
                        (state.pdfProgressCurrent.toFloat() / state.pdfProgressTotal.toFloat()).coerceIn(0f, 1f)
                    } else null
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "${state.pdfProgressStage} (${state.pdfProgressCurrent}/${state.pdfProgressTotal})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)))
                        }
                    }
                }
                if (state.pyqImportDrafts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onOpenPyqReview,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kb_open_pyq_drafts")
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Review ${state.pyqImportDrafts.size} Staged PYQ Draft(s)")
                    }
                }
                Text(
                    text = "Uses Android Document Picker (zero storage permission). Unreadable or encrypted PDFs are never marked processed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Grounded Q&A card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ask Your Uploaded PDFs", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.kbQueryDraft,
                    onValueChange = onQueryDraftChange,
                    placeholder = { Text("Ask a question grounded in your PDFs (GU / HI / EN)...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("kb_query_input")
                )
                Button(
                    onClick = onAsk,
                    enabled = !state.isQueryingKb && state.kbQueryDraft.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kb_ask_button")
                ) {
                    if (state.isQueryingKb) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching passages...")
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Answer with Page Citations")
                    }
                }

                state.lastKbAnswer?.let { ans ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ans.infoAvailable) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else navinColors.pendingBg,
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (ans.retrievalMode == "hybrid_semantic") navinColors.goldContainer else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = if (ans.retrievalMode == "hybrid_semantic") "HYBRID SEMANTIC" else "LEXICAL MATCH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ans.retrievalMode == "hybrid_semantic") navinColors.onGoldContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = if (ans.infoAvailable) "GROUNDED" else "NOT FOUND IN PDF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ans.infoAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = ans.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (ans.citations.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ans.citations.forEach { cite ->
                                        Surface(shape = RoundedCornerShape(50), color = navinColors.goldContainer) {
                                            Text(
                                                text = cite,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = navinColors.onGoldContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

        // Document list
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Saved Documents (${state.knowledgeDocs.size})", style = MaterialTheme.typography.titleMedium)
                if (state.knowledgeDocs.isEmpty()) {
                    Text(
                        text = "--- No PDFs uploaded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.knowledgeDocs.forEach { doc ->
                        val isProcessed = doc.processingStatus == "processed"
                        val badgeColor = when (doc.processingStatus) {
                            "processed" -> MaterialTheme.colorScheme.primaryContainer
                            "no_text_ocr_required" -> navinColors.pendingBg
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = doc.fileName.ifBlank { doc.title },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${doc.subject} • ${doc.pageCount}p • ${doc.chunkCount} chunks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = badgeColor) {
                                        Text(
                                            text = doc.processingStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (doc.errorMessage.isNotBlank()) {
                                    Text(
                                        text = doc.errorMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (isProcessed) {
                                    OutlinedButton(
                                        onClick = { onExtractPyqs(doc, currentYear) },
                                        enabled = !state.isExtractingPyqs,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kb_extract_pyq_${doc.id}")
                                    ) {
                                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (state.isExtractingPyqs) "Extracting PYQs..." else "Extract Verified PYQs (${examTrack.shortCode}, ${language.code.uppercase()})"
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

@Composable
fun PyqLivePanel(
    state: SpecialistsUiState,
    examTrack: ExamTrack,
    onSelectExamFilter: (String?) -> Unit,
    onOpenKnowledgeBase: () -> Unit,
    onStageStructuredImport: (rawText: String, sourceTitle: String, year: Int) -> Unit,
    onUpdateDraft: (Int, PyqQuestionDoc) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onClearDrafts: () -> Unit,
    onPublishDrafts: (Int) -> Unit,
    onUpdatePublishedPyq: (questionId: String, subject: String, topic: String, correctOption: String, explanation: String) -> Unit,
    onRefresh: () -> Unit,
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var expandedId by remember { mutableStateOf<String?>(null) }
    var editingPublishedId by remember { mutableStateOf<String?>(null) }
    var showImportForm by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importSourceTitle by remember { mutableStateOf("") }
    var importYearText by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }

    val filtered = remember(state.pyqQuestions, state.pyqSelectedExamFilter) {
        if (state.pyqSelectedExamFilter == null) state.pyqQuestions
        else state.pyqQuestions.filter { it.examTrack == state.pyqSelectedExamFilter }
    }
    val parsedYear = importYearText.toIntOrNull()?.coerceIn(1950, 2035) ?: Calendar.getInstance().get(Calendar.YEAR)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PYQ Trend Summary", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("pyq_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh PYQs")
                    }
                }

                val report = state.pyqReport
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Verified", (report?.totalVerifiedQuestions ?: 0).toString(), Modifier.weight(1f))
                    StatMiniTile("Model", (report?.totalModelQuestions ?: 0).toString(), Modifier.weight(1f))
                    StatMiniTile("Repeated", (report?.repeatedQuestionCount ?: 0).toString(), Modifier.weight(1f))
                }
                Text(
                    text = report?.summaryText ?: "---",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!report?.recurringTopics.isNullOrEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        report.recurringTopics.forEach { (topicName, count) ->
                            Surface(shape = RoundedCornerShape(50), color = navinColors.goldContainer) {
                                Text(
                                    text = "$topicName (${count}x)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = navinColors.onGoldContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenKnowledgeBase,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pyq_goto_kb_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Paper", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { showImportForm = !showImportForm },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pyq_toggle_structured_import")
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showImportForm) "Hide Import" else "JSON / CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Structured JSON / CSV Import Card
        if (showImportForm) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Structured PYQ Import (JSON / CSV)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Paste JSON array / {\"questions\":[...]} or CSV with headers: question,optionA,optionB,optionC,optionD,correctOption,subject,topic,year,originType. Duplicates are skipped.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = importSourceTitle,
                            onValueChange = { importSourceTitle = it },
                            label = { Text("Source Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("pyq_import_title")
                        )
                        OutlinedTextField(
                            value = importYearText,
                            onValueChange = { importYearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f).testTag("pyq_import_year")
                        )
                    }
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("Paste JSON or CSV rows here (${examTrack.shortCode})...") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("pyq_import_textarea")
                    )
                    Button(
                        onClick = {
                            onStageStructuredImport(importText, importSourceTitle, parsedYear)
                        },
                        enabled = importText.isNotBlank() && !state.isExtractingPyqs,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pyq_stage_import_button")
                    ) {
                        Text("Parse & Stage for Review")
                    }
                }
            }
        }

        // Editable Draft Review & Publish Card
        if (state.pyqImportDrafts.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.3.dp, navinColors.goldAccent)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Review Drafts (${state.pyqImportDrafts.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onClearDrafts, modifier = Modifier.testTag("pyq_clear_drafts_button")) {
                            Text("Discard All")
                        }
                    }
                    state.pyqImportSummaryNote?.let { note ->
                        Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    state.pyqImportDrafts.take(15).forEachIndexed { idx, draft ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = draft.originType == "verified_pyq",
                                        onClick = {
                                            val next = if (draft.originType == "verified_pyq") "model_question" else "verified_pyq"
                                            onUpdateDraft(idx, draft.copy(originType = next))
                                        },
                                        label = { Text(if (draft.originType == "verified_pyq") "VERIFIED PYQ" else "MODEL") }
                                    )
                                    IconButton(
                                        onClick = { onRemoveDraft(idx) },
                                        modifier = Modifier.testTag("pyq_draft_remove_$idx")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove draft")
                                    }
                                }
                                Text(draft.questionText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = draft.subject,
                                        onValueChange = { onUpdateDraft(idx, draft.copy(subject = it)) },
                                        label = { Text("Subject") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = draft.topic,
                                        onValueChange = { onUpdateDraft(idx, draft.copy(topic = it)) },
                                        label = { Text("Topic") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Ans:", style = MaterialTheme.typography.labelSmall)
                                    listOf("A", "B", "C", "D").forEach { letter ->
                                        FilterChip(
                                            selected = draft.correctOption.equals(letter, ignoreCase = true),
                                            onClick = { onUpdateDraft(idx, draft.copy(correctOption = letter)) },
                                            label = { Text(letter) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = draft.explanation,
                                    onValueChange = { onUpdateDraft(idx, draft.copy(explanation = it)) },
                                    label = { Text("Explanation") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onPublishDrafts(parsedYear) },
                        enabled = !state.isExtractingPyqs,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pyq_publish_drafts_button")
                    ) {
                        if (state.isExtractingPyqs) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publishing...")
                        } else {
                            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Publish ${state.pyqImportDrafts.size} Reviewed Question(s)")
                        }
                    }
                }
            }
        }

        // Exam filters
        val availableExams = state.pyqQuestions.map { it.examTrack }.distinct()
        if (availableExams.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.pyqSelectedExamFilter == null,
                    onClick = { onSelectExamFilter(null) },
                    label = { Text("All (${state.pyqQuestions.size})") }
                )
                availableExams.forEach { examId ->
                    FilterChip(
                        selected = state.pyqSelectedExamFilter == examId,
                        onClick = { onSelectExamFilter(examId) },
                        label = { Text(examId.uppercase()) }
                    )
                }
            }
        }

        // Question rows
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Imported Questions (${filtered.size})", style = MaterialTheme.typography.titleMedium)
                if (filtered.isEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "હજુ કોઈ વેરિફાઈડ પ્રશ્નો ઉમેરાયા નથી. PDF અપલોડ કરીને શરૂ કરો.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenKnowledgeBase,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PDF અપલોડ કરો (Max 100 MB)")
                        }
                    }
                } else {
                    filtered.take(40).forEach { q ->
                        val isExpanded = expandedId == q.id
                        val isEditing = editingPublishedId == q.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, navinColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedId = if (isExpanded) null else q.id }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (q.originType == "verified_pyq") navinColors.goldContainer else MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = if (q.originType == "verified_pyq") "VERIFIED PYQ" else "MODEL",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "${q.examTrack.uppercase()} • ${if (q.year > 0) q.year else "---"} • ${q.subject}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingPublishedId = if (isEditing) null else q.id
                                            expandedId = q.id
                                        },
                                        modifier = Modifier.testTag("pyq_edit_${q.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit question metadata", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(text = q.questionText, style = MaterialTheme.typography.bodyMedium)
                                if (isExpanded) {
                                    q.options.forEachIndexed { idx, opt ->
                                        val letter = listOf("A", "B", "C", "D").getOrElse(idx) { "?" }
                                        val isCorrect = q.correctOption.equals(letter, ignoreCase = true)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OptionBadge(letter = letter, highlighted = isCorrect)
                                            Text(text = opt, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    HorizontalDivider(color = navinColors.cardBorder)
                                    if (isEditing) {
                                        var editSubject by remember(q.id) { mutableStateOf(q.subject) }
                                        var editTopic by remember(q.id) { mutableStateOf(q.topic) }
                                        var editAns by remember(q.id) { mutableStateOf(q.correctOption) }
                                        var editExpl by remember(q.id) { mutableStateOf(q.explanation) }
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedTextField(value = editSubject, onValueChange = { editSubject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                                                OutlinedTextField(value = editTopic, onValueChange = { editTopic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.weight(1f))
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text("Ans:", style = MaterialTheme.typography.labelSmall)
                                                listOf("A", "B", "C", "D").forEach { letter ->
                                                    FilterChip(
                                                        selected = editAns.equals(letter, ignoreCase = true),
                                                        onClick = { editAns = letter },
                                                        label = { Text(letter) }
                                                    )
                                                }
                                            }
                                            OutlinedTextField(value = editExpl, onValueChange = { editExpl = it }, label = { Text("Explanation") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { editingPublishedId = null }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                                                Button(
                                                    onClick = {
                                                        onUpdatePublishedPyq(q.id, editSubject, editTopic, editAns, editExpl)
                                                        editingPublishedId = null
                                                    },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("Save") }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Answer: ${q.correctOption.ifBlank { "---" }} • ${q.explanation.ifBlank { "---" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun CurrentAffairsLivePanel(
    state: SpecialistsUiState,
    examTrack: ExamTrack,
    language: AppLanguage,
    onSelectCategory: (String) -> Unit,
    onFetchBriefing: (String) -> Unit,
    onGenerateMcqs: () -> Unit,
    onTranslateItem: (CurrentAffairsItemDoc, AppLanguage) -> Unit = { _, _ -> },
    onClearBanners: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val uriHandler = LocalUriHandler.current
    var queryText by remember { mutableStateOf("") }
    val categories = listOf(
        "general" to "All",
        "gujarat" to "Gujarat",
        "national" to "National",
        "international" to "International",
        "schemes" to "Schemes",
        "science_tech" to "Sci & Tech",
        "environment" to "Environment",
        "economy" to "Economy"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecialistStatusBanners(state.statusMessage, state.errorMessage, onClearBanners)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, navinColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Grounded Current Affairs (${examTrack.shortCode})", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = state.currentAffairsCategory == key,
                            onClick = { onSelectCategory(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = navinColors.goldContainer,
                                selectedLabelColor = navinColors.onGoldContainer
                            ),
                            modifier = Modifier.testTag("ca_cat_$key")
                        )
                    }
                }
                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    placeholder = { Text("Focus topic (optional, e.g. Gujarat budget, ISRO)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ca_query_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onFetchBriefing(queryText) },
                        enabled = !state.isFetchingAffairs,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ca_fetch_button")
                    ) {
                        if (state.isFetchingAffairs) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fetch Verified", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onGenerateMcqs,
                        enabled = !state.isGeneratingAffairsMcqs,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ca_generate_mcq_button")
                    ) {
                        if (state.isGeneratingAffairsMcqs) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("News MCQs", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(
                    text = "Powered by Google Search grounding (${language.code.uppercase()}). Citations are shown only when verified web links are returned.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Generated MCQs from verified news
        if (state.currentAffairsMcqs.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MCQs from Verified News (${state.currentAffairsMcqs.size})", style = MaterialTheme.typography.titleMedium)
                    state.currentAffairsMcqs.forEachIndexed { idx, mcq ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${idx + 1}. ${mcq.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            mcq.options.forEachIndexed { oIdx, opt ->
                                val letter = listOf("A", "B", "C", "D").getOrElse(oIdx) { "?" }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionBadge(letter = letter, highlighted = mcq.correctOption == letter)
                                    Text(opt, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                text = "Ans: ${mcq.correctOption} • ${mcq.explanation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < state.currentAffairsMcqs.lastIndex) HorizontalDivider(color = navinColors.cardBorder)
                    }
                }
            }
        }

        // Briefings list
        if (state.currentAffairsItems.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navinColors.cardBorder)
            ) {
                Text(
                    text = "--- No briefings fetched yet. Tap Fetch Verified to retrieve live grounded updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            state.currentAffairsItems.forEach { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, navinColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (item.verifiedGrounded) navinColors.goldContainer else navinColors.pendingBg
                            ) {
                                Text(
                                    text = if (item.verifiedGrounded) "GROUNDED" else "UNVERIFIED",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        val trustTag = item.staticGkLinks.firstOrNull {
                            it in setOf("OFFICIAL GOV", "TRUSTED PUBLIC", "WEB SOURCE", "UNVERIFIED")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${item.publishedDate.ifBlank { "---" }} • ${item.category.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (trustTag != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (trustTag == "OFFICIAL GOV") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = trustTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (trustTag == "OFFICIAL GOV") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (item.outdated) {
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("OUTDATED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }
                        Text(item.summary, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            AppLanguage.entries.forEach { target ->
                                FilterChip(
                                    selected = item.language == target.code,
                                    onClick = { onTranslateItem(item, target) },
                                    enabled = !state.isFetchingAffairs,
                                    label = { Text(target.code.uppercase()) },
                                    modifier = Modifier.testTag("ca_translate_${target.code}")
                                )
                            }
                        }
                        if (item.sourceUrl.startsWith("http://") || item.sourceUrl.startsWith("https://")) {
                            OutlinedButton(
                                onClick = { runCatching { uriHandler.openUri(item.sourceUrl) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(item.sourceTitle.ifBlank { item.sourceUrl }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OptionBadge(letter: String, highlighted: Boolean) {
    val navinColors = NavinTheme.colors
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) navinColors.onGoldContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatMiniTile(label: String, value: String, modifier: Modifier = Modifier) {
    val navinColors = NavinTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
