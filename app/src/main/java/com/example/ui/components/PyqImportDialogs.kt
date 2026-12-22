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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.localization.AppLanguage
import com.example.core.pyq.DEFAULT_PYQ_EXAM_CHIPS
import com.example.core.pyq.PyqDifficulty
import com.example.core.pyq.PyqRecord
import com.example.core.pyq.PyqSourceType
import com.example.core.pyq.parseBulkPyqText
import com.example.ui.theme.NavinTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPyqOptionsSheet(
    language: AppLanguage,
    defaultExam: String,
    defaultYear: Int,
    onDefaultExamChange: (String) -> Unit,
    onDefaultYearChange: (Int) -> Unit,
    onPickPdf: () -> Unit,
    onScanCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onOpenManual: () -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val years = listOf(2025, 2024, 2023, 2022, 2021, 2020)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.GU -> "+ નવું પેપર / PYQ ઉમેરો"
                    AppLanguage.HI -> "+ नया पेपर / PYQ जोड़ें"
                    AppLanguage.EN -> "+ Add New Paper / PYQ"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (language) {
                    AppLanguage.GU -> "પરીક્ષા અને વર્ષ પસંદ કરો, પછી આયાત પદ્ધતિ પસંદ કરો."
                    AppLanguage.HI -> "परीक्षा और वर्ष चुनें, फिर आयात तरीका चुनें।"
                    AppLanguage.EN -> "Choose default exam & year, then pick an import method."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Default Exam tag chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DEFAULT_PYQ_EXAM_CHIPS.forEach { exam ->
                    FilterChip(
                        selected = defaultExam == exam,
                        onClick = { onDefaultExamChange(exam) },
                        label = { Text(exam, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.navyBanner,
                            selectedLabelColor = navinColors.onNavyBanner
                        )
                    )
                }
            }

            // Default Year chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                years.forEach { year ->
                    FilterChip(
                        selected = defaultYear == year,
                        onClick = { onDefaultYearChange(year) },
                        label = { Text(year.toString()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = navinColors.goldContainer,
                            selectedLabelColor = navinColors.onGoldContainer
                        )
                    )
                }
            }

            HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.6f))

            PyqImportOptionCard(
                icon = Icons.Rounded.PictureAsPdf,
                title = when (language) {
                    AppLanguage.GU -> "PDF માંથી આયાત કરો"
                    AppLanguage.HI -> "PDF से आयात करें"
                    AppLanguage.EN -> "Import from PDF"
                },
                subtitle = when (language) {
                    AppLanguage.GU -> "જૂના પ્રશ્નપત્રની PDF પસંદ કરો (મહત્તમ 100 MB) — AI પ્રશ્નો અલગ કરશે."
                    AppLanguage.HI -> "पुराने प्रश्नपत्र की PDF चुनें (अधिकतम 100 MB) — AI प्रश्न निकालेगा।"
                    AppLanguage.EN -> "Pick a question paper PDF (max 100 MB) — AI extracts MCQs & tags."
                },
                badgeText = "AI Parser",
                testTag = "pyq_import_pdf_option",
                onClick = {
                    onDismiss()
                    onPickPdf()
                }
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = navinColors.subtleSurface,
                border = BorderStroke(1.dp, navinColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = navinColors.goldContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = navinColors.onGoldContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "ફોટોમાંથી સ્કેન કરો (OCR)"
                                    AppLanguage.HI -> "फ़ोटो से स्कैन करें (OCR)"
                                    AppLanguage.EN -> "Scan from Photo (OCR)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.GU -> "પેપરનો ફોટો પાડો અથવા ગેલેરીમાંથી પસંદ કરો (મહત્તમ 25 MB)."
                                    AppLanguage.HI -> "पेपर की फ़ोटो लें या गैलरी से चुनें (अधिकतम 25 MB)।"
                                    AppLanguage.EN -> "Snap paper page or pick from gallery (max 25 MB) for AI OCR."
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
                                onScanCamera()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = navinColors.navyBanner,
                                contentColor = navinColors.onNavyBanner
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pyq_import_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "કેમેરા"
                                    AppLanguage.HI -> "कैमरा"
                                    AppLanguage.EN -> "Camera"
                                },
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPickGallery()
                            },
                            border = BorderStroke(1.dp, navinColors.navyBanner.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pyq_import_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "ગેલેરી"
                                    AppLanguage.HI -> "गैलरी"
                                    AppLanguage.EN -> "Gallery"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            PyqImportOptionCard(
                icon = Icons.Rounded.EditNote,
                title = when (language) {
                    AppLanguage.GU -> "જાતે લખીને / બલ્ક પેસ્ટ કરો"
                    AppLanguage.HI -> "मैनुअल लिखें / बल्क पेस्ट करें"
                    AppLanguage.EN -> "Manual Type / Bulk Paste"
                },
                subtitle = when (language) {
                    AppLanguage.GU -> "એક પ્રશ્નનું ફોર્મ ભરો અથવા એકસાથે ઘણા પ્રશ્નો પેસ્ટ કરો."
                    AppLanguage.HI -> "एक प्रश्न भरें या एक साथ कई प्रश्न पेस्ट करें।"
                    AppLanguage.EN -> "Add one verified PYQ or paste multiple questions to auto-split."
                },
                badgeText = "Instant",
                testTag = "pyq_import_manual_option",
                onClick = {
                    onDismiss()
                    onOpenManual()
                }
            )
        }
    }
}

@Composable
private fun PyqImportOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    testTag: String,
    onClick: () -> Unit
) {
    val navinColors = NavinTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = navinColors.subtleSurface,
        border = BorderStroke(1.dp, navinColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = navinColors.navyBanner,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = navinColors.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = navinColors.goldContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = navinColors.onGoldContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ManualPyqDialog(
    language: AppLanguage,
    defaultExam: String,
    defaultYear: Int,
    onSaveSingle: (PyqRecord) -> Unit,
    onStageBulkPreview: (List<PyqRecord>) -> Unit,
    onDismiss: () -> Unit
) {
    val navinColors = NavinTheme.colors
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Single, 1 = Bulk Paste
    var exam by remember { mutableStateOf(defaultExam) }
    var yearStr by remember { mutableStateOf(defaultYear.toString()) }
    var subject by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var questionText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctOpt by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(PyqDifficulty.MEDIUM) }
    var explanation by remember { mutableStateOf("") }
    var bulkText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, navinColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "જાતે PYQ ઉમેરો / પેસ્ટ"
                            AppLanguage.HI -> "मैनुअल PYQ जोड़ें / पेस्ट"
                            AppLanguage.EN -> "Add PYQ Manually / Paste"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Dual segmented mode tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(navinColors.subtleSurface, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        when (language) {
                            AppLanguage.GU -> "એક પ્રશ્ન"
                            AppLanguage.HI -> "एक प्रश्न"
                            AppLanguage.EN -> "Single PYQ"
                        },
                        when (language) {
                            AppLanguage.GU -> "બલ્ક પેસ્ટ"
                            AppLanguage.HI -> "बल्क पेस्ट"
                            AppLanguage.EN -> "Bulk Paste"
                        }
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = modeTab == idx
                        Surface(
                            onClick = {
                                modeTab = idx
                                localError = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) navinColors.navyBanner else navinColors.subtleSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pyq_manual_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) navinColors.onNavyBanner else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = exam,
                        onValueChange = { exam = it },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "પરીક્ષા"
                                    AppLanguage.HI -> "परीक्षा"
                                    AppLanguage.EN -> "Exam"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { if (it.length <= 4) yearStr = it.filter(Char::isDigit) },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "વર્ષ"
                                    AppLanguage.HI -> "वर्ष"
                                    AppLanguage.EN -> "Year"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "વિષય"
                                    AppLanguage.HI -> "विषय"
                                    AppLanguage.EN -> "Subject"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "ટોપિક"
                                    AppLanguage.HI -> "टॉपिक"
                                    AppLanguage.EN -> "Topic"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (modeTab == 0) {
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = {
                            questionText = it
                            localError = null
                        },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "પ્રશ્ન લખો *"
                                    AppLanguage.HI -> "प्रश्न लिखें *"
                                    AppLanguage.EN -> "Question Text *"
                                }
                            )
                        },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pyq_single_question_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("A") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("B") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("C") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("D") }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "સાચો જવાબ (વૈકલ્પિક)"
                            AppLanguage.HI -> "सही उत्तर (वैकल्पिक)"
                            AppLanguage.EN -> "Correct Answer (Optional)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEach { letter ->
                            FilterChip(
                                selected = correctOpt == letter,
                                onClick = { correctOpt = if (correctOpt == letter) "" else letter },
                                label = { Text(letter, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.successBg,
                                    selectedLabelColor = navinColors.successText
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PyqDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(diff.label(language)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "ટૂંકી સમજૂતી (વૈકલ્પિક)"
                                    AppLanguage.HI -> "संक्षिप्त व्याख्या (वैकल्पिक)"
                                    AppLanguage.EN -> "Explanation (Optional)"
                                }
                            )
                        },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = {
                            bulkText = it
                            localError = null
                        },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.GU -> "બધા પ્રશ્નો અહીં પેસ્ટ કરો (1., 2., Q1., JSON)..."
                                    AppLanguage.HI -> "सभी प्रश्न यहाँ पेस्ट करें (1., 2., Q1., JSON)..."
                                    AppLanguage.EN -> "Paste multiple PYQs (1., 2., Q1., or JSON)..."
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                "1. ભારતીય બંધારણનું આમુખ કોના દ્વારા રજૂ કરાયું?\nA) જવાહરલાલ નેહરુ\nB) ડૉ. આંબેડકર\nAns: A",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pyq_bulk_paste_input")
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "ટીપ: પ્રશ્નો નંબર (1., 2., પ્ર.1) સાથે પેસ્ટ કરશો તો આપોઆપ અલગ થશે."
                            AppLanguage.HI -> "टिप: प्रश्न नंबर (1., 2.) के साथ पेस्ट करने पर स्वतः अलग होंगे।"
                            AppLanguage.EN -> "Tip: Numbered questions (1., 2., Q1.) auto-split into preview items."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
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
                        onClick = {
                            val parsedYear = yearStr.toIntOrNull()?.takeIf { it in 1950..2035 } ?: defaultYear
                            val safeExam = exam.trim().ifBlank { defaultExam.ifBlank { "PSI" } }
                            val safeSubject = subject.trim().ifBlank { "General Studies" }
                            val safeTopic = topic.trim().ifBlank { safeSubject }

                            if (modeTab == 0) {
                                if (questionText.trim().length < 5) {
                                    localError = when (language) {
                                        AppLanguage.GU -> "કૃપા કરીને ઓછામાં ઓછો ૫ અક્ષરોનો પ્રશ્ન લખો."
                                        AppLanguage.HI -> "कृपया कम से कम 5 अक्षरों का प्रश्न लिखें।"
                                        AppLanguage.EN -> "Please enter a question (min 5 characters)."
                                    }
                                    return@Button
                                }
                                val opts = listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotBlank() }
                                onSaveSingle(
                                    PyqRecord(
                                        examName = safeExam,
                                        year = parsedYear,
                                        subject = safeSubject,
                                        topic = safeTopic,
                                        questionText = questionText.trim(),
                                        options = opts,
                                        correctOption = correctOpt,
                                        explanation = explanation.trim(),
                                        difficulty = difficulty,
                                        sourceType = PyqSourceType.MANUAL
                                    )
                                )
                                onDismiss()
                            } else {
                                val split = parseBulkPyqText(
                                    rawText = bulkText,
                                    defaultExam = safeExam,
                                    defaultYear = parsedYear,
                                    defaultSubject = safeSubject,
                                    defaultTopic = safeTopic
                                )
                                if (split.isEmpty()) {
                                    localError = when (language) {
                                        AppLanguage.GU -> "કોઈ પ્રશ્ન અલગ થઈ શક્યો નથી. કૃપા કરીને સ્પષ્ટ લખાણ પેસ્ટ કરો."
                                        AppLanguage.HI -> "कोई प्रश्न अलग नहीं हो सका। कृपया स्पष्ट पाठ पेस्ट करें।"
                                        AppLanguage.EN -> "Could not parse any questions. Check formatting."
                                    }
                                    return@Button
                                }
                                onStageBulkPreview(split)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = navinColors.navyBanner,
                            contentColor = navinColors.onNavyBanner
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pyq_manual_save_button")
                    ) {
                        Icon(
                            imageVector = if (modeTab == 0) Icons.Rounded.Save else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (modeTab == 0) {
                                when (language) {
                                    AppLanguage.GU -> "PYQ સાચવો"
                                    AppLanguage.HI -> "PYQ सहेजें"
                                    AppLanguage.EN -> "Save PYQ"
                                }
                            } else {
                                when (language) {
                                    AppLanguage.GU -> "પ્રીવ્યૂ જુઓ"
                                    AppLanguage.HI -> "प्रीव्यू देखें"
                                    AppLanguage.EN -> "Preview Split"
                                }
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PyqImportPreviewSheet(
    language: AppLanguage,
    records: List<PyqRecord>,
    onRemove: (String) -> Unit,
    onConfirmSave: () -> Unit,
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "આયાત પ્રીવ્યૂ (${records.size} પ્રશ્નો)"
                            AppLanguage.HI -> "आयात प्रीव्यू (${records.size} प्रश्न)"
                            AppLanguage.EN -> "Import Preview (${records.size} PYQs)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.GU -> "સાચવતા પહેલા પ્રશ્નો ચકાસી લો. અનિચ્છનીય પ્રશ્ન દૂર કરી શકાય."
                            AppLanguage.HI -> "सहेजने से पहले प्रश्न जांच लें।"
                            AppLanguage.EN -> "Review extracted questions before saving to your vault."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(records, key = { it.contentHash }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = navinColors.subtleSurface,
                        border = BorderStroke(1.dp, navinColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(6.dp), color = navinColors.navyBanner) {
                                    Text(
                                        text = "${rec.examName} • ${rec.year}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = navinColors.onNavyBanner,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = navinColors.goldContainer) {
                                    Text(
                                        text = rec.subject,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = navinColors.onGoldContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onRemove(rec.contentHash) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove question",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = rec.questionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (rec.options.isNotEmpty()) {
                                val letters = listOf("A", "B", "C", "D")
                                Text(
                                    text = rec.options.mapIndexed { idx, opt -> "${letters.getOrElse(idx) { "-" }}) $opt" }
                                        .joinToString("  •  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (rec.correctOption.isNotBlank()) {
                                Text(
                                    text = "✓ ${rec.correctOption}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = navinColors.successText
                                )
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
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when (language) {
                            AppLanguage.GU -> "રદ કરો"
                            AppLanguage.HI -> "रद्द करें"
                            AppLanguage.EN -> "Discard"
                        }
                    )
                }
                Button(
                    onClick = onConfirmSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = navinColors.navyBanner,
                        contentColor = navinColors.onNavyBanner
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pyq_preview_save_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        when (language) {
                            AppLanguage.GU -> "${records.size} PYQs વોલ્ટમાં સાચવો"
                            AppLanguage.HI -> "${records.size} PYQs वॉल्ट में सहेजें"
                            AppLanguage.EN -> "Save ${records.size} PYQs"
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
