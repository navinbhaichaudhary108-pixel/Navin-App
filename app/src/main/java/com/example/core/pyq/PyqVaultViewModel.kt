package com.example.core.pyq

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.localization.AppLanguage
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.specialists.PdfExtractionResult
import com.example.core.specialists.PdfTextExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PyqVaultUiState(
    val allRecords: List<PyqRecord> = emptyList(),
    val searchQuery: String = "",
    val selectedExamChip: String = "ALL",
    val selectedYearFilter: PyqYearFilter = PyqYearFilter.ALL,
    val selectedAnalysisMode: PyqAnalysisMode = PyqAnalysisMode.TREND,
    val topicInput: String = "",
    val isImporting: Boolean = false,
    val importStageMessage: String = "",
    val pendingPreview: List<PyqRecord> = emptyList(),
    val isAnalyzing: Boolean = false,
    val aiInsight: PyqAiInsightResult? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val isSyncing: Boolean = false
) {
    val availableExamChips: List<String>
        get() {
            val dynamicExams = allRecords.map { it.examName.trim() }
                .filter { it.isNotBlank() && DEFAULT_PYQ_EXAM_CHIPS.none { d -> matchesPyqExamFilter(it, d) } }
                .distinct()
            return DEFAULT_PYQ_EXAM_CHIPS + dynamicExams
        }

    val filteredRecords: List<PyqRecord>
        get() {
            val q = searchQuery.trim().lowercase()
            return allRecords.filter { rec ->
                val examOk = matchesPyqExamFilter(rec.examName, selectedExamChip)
                val yearOk = selectedYearFilter.matches(rec.year)
                val searchOk = q.isBlank() ||
                    rec.subject.lowercase().contains(q) ||
                    rec.topic.lowercase().contains(q) ||
                    rec.questionText.lowercase().contains(q) ||
                    rec.examName.lowercase().contains(q)
                examOk && yearOk && searchOk
            }
        }
}

class PyqVaultViewModel(
    private val appContext: Context,
    private val dao: PyqDao,
    private val sync: PyqFirestoreSync
) : ViewModel() {

    private val _uiState = MutableStateFlow(PyqVaultUiState())
    val uiState: StateFlow<PyqVaultUiState> = _uiState.asStateFlow()

    private var activeUserId: String? = null
    private var activeLanguage: AppLanguage = AppLanguage.GU

    init {
        viewModelScope.launch {
            dao.observeAll().collect { entities ->
                _uiState.update { it.copy(allRecords = entities.map(PyqEntity::toModel)) }
            }
        }
    }

    fun syncWithCloud(userId: String?, language: AppLanguage) {
        activeLanguage = language
        val uid = userId?.takeIf { it.isNotBlank() }
        if (uid == null) {
            activeUserId = null
            return
        }
        if (uid == activeUserId && _uiState.value.isSyncing) return
        activeUserId = uid
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            runCatching { sync.syncAll(uid, dao) }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun setSearchQuery(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun selectExamChip(chip: String) {
        _uiState.update { it.copy(selectedExamChip = chip, aiInsight = null) }
    }

    fun selectYearFilter(filter: PyqYearFilter) {
        _uiState.update { it.copy(selectedYearFilter = filter, aiInsight = null) }
    }

    fun selectAnalysisMode(mode: PyqAnalysisMode) {
        _uiState.update { it.copy(selectedAnalysisMode = mode) }
    }

    fun setTopicInput(value: String) {
        _uiState.update { it.copy(topicInput = value) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun stagePreviewRecords(records: List<PyqRecord>, language: AppLanguage) {
        if (records.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorBanner = when (language) {
                        AppLanguage.GU -> "કોઈ માન્ય પ્રશ્ન મળ્યો નથી. કૃપા કરીને સ્પષ્ટ લખાણ ઉમેરો."
                        AppLanguage.HI -> "कोई मान्य प्रश्न नहीं मिला। कृपया स्पष्ट पाठ जोड़ें।"
                        AppLanguage.EN -> "No valid questions found to preview."
                    }
                )
            }
            return
        }
        _uiState.update { it.copy(pendingPreview = records, errorBanner = null) }
    }

    fun removeFromPreview(contentHash: String) {
        _uiState.update {
            it.copy(pendingPreview = it.pendingPreview.filterNot { rec -> rec.contentHash == contentHash })
        }
    }

    fun clearPreview() {
        _uiState.update { it.copy(pendingPreview = emptyList()) }
    }

    fun importFromPdf(
        uri: Uri,
        defaultExam: String,
        defaultYear: Int,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ) {
        activeLanguage = language
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    errorBanner = null,
                    statusBanner = null,
                    importStageMessage = when (language) {
                        AppLanguage.GU -> "PDF વાંચી રહ્યાં છીએ..."
                        AppLanguage.HI -> "PDF पढ़ा जा रहा है..."
                        AppLanguage.EN -> "Reading PDF..."
                    }
                )
            }
            val extraction = PdfTextExtractor.extractFromUri(
                context = appContext,
                uri = uri,
                enableOcr = true,
                preferredLanguage = language,
                onProgress = { stage, _, _ ->
                    _uiState.update { it.copy(importStageMessage = stage) }
                }
            )
            when (extraction) {
                is PdfExtractionResult.Failure -> {
                    _uiState.update {
                        it.copy(isImporting = false, importStageMessage = "", errorBanner = extraction.errorMessage)
                    }
                }
                is PdfExtractionResult.NoTextRequiresOcr -> {
                    _uiState.update {
                        it.copy(isImporting = false, importStageMessage = "", errorBanner = extraction.reason)
                    }
                }
                is PdfExtractionResult.Success -> {
                    _uiState.update {
                        it.copy(
                            importStageMessage = when (language) {
                                AppLanguage.GU -> "AI દ્વારા પ્રશ્નો અલગ કરી રહ્યાં છીએ..."
                                AppLanguage.HI -> "AI द्वारा प्रश्न अलग किए जा रहे हैं..."
                                AppLanguage.EN -> "Extracting structured PYQs with AI..."
                            }
                        )
                    }
                    val combinedText = extraction.chunks.joinToString("\n\n") { it.text }
                    when (
                        val aiRes = PyqAiExtractor.parsePdfTextWithAi(
                            rawText = combinedText,
                            defaultExam = defaultExam,
                            defaultYear = defaultYear,
                            language = language,
                            preferredModelId = preferredModelId,
                            onProgress = { stage ->
                                _uiState.update { it.copy(importStageMessage = stage) }
                            }
                        )
                    ) {
                        is PyqExtractResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isImporting = false,
                                    importStageMessage = "",
                                    pendingPreview = aiRes.records
                                )
                            }
                        }
                        is PyqExtractResult.Error -> {
                            // Try deterministic offline bulk splitter as helpful backup before failing
                            val fallback = parseBulkPyqText(
                                rawText = combinedText,
                                defaultExam = defaultExam,
                                defaultYear = defaultYear,
                                defaultSubject = "General Studies",
                                defaultTopic = defaultExam
                            )
                            if (fallback.isNotEmpty()) {
                                _uiState.update {
                                    it.copy(
                                        isImporting = false,
                                        importStageMessage = "",
                                        pendingPreview = fallback
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(isImporting = false, importStageMessage = "", errorBanner = aiRes.message)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun importFromPhoto(
        uri: Uri,
        defaultExam: String,
        defaultYear: Int,
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ) {
        activeLanguage = language
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    errorBanner = null,
                    statusBanner = null,
                    importStageMessage = when (language) {
                        AppLanguage.GU -> "ફોટો OCR સ્કેન ચાલુ છે..."
                        AppLanguage.HI -> "फ़ोटो OCR स्कैन हो रहा है..."
                        AppLanguage.EN -> "Scanning photo with AI OCR..."
                    }
                )
            }
            when (
                val aiRes = PyqAiExtractor.parsePhotoWithAi(
                    context = appContext,
                    imageUri = uri,
                    defaultExam = defaultExam,
                    defaultYear = defaultYear,
                    language = language,
                    preferredModelId = preferredModelId
                )
            ) {
                is PyqExtractResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            importStageMessage = "",
                            pendingPreview = aiRes.records
                        )
                    }
                }
                is PyqExtractResult.Error -> {
                    _uiState.update {
                        it.copy(isImporting = false, importStageMessage = "", errorBanner = aiRes.message)
                    }
                }
            }
        }
    }

    fun commitPreviewToVault(language: AppLanguage) {
        val staged = _uiState.value.pendingPreview
        if (staged.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            var savedCount = 0
            var skippedCount = 0
            val savedEntities = mutableListOf<PyqEntity>()
            staged.distinctBy { it.contentHash }.forEach { rec ->
                val existing = dao.getByContentHash(rec.contentHash)
                if (existing != null) {
                    skippedCount++
                } else {
                    val entity = rec.copy(updatedAtMs = now).toEntity(dirty = true)
                    dao.upsert(entity)
                    savedEntities.add(entity)
                    savedCount++
                }
            }
            _uiState.update {
                it.copy(
                    pendingPreview = emptyList(),
                    statusBanner = when (language) {
                        AppLanguage.GU -> if (skippedCount > 0) "$savedCount નવા PYQs સાચવાયા ($skippedCount ડુપ્લિકેટ ટાળ્યા)." else "$savedCount વેરિફાઈડ PYQs સાચવાયા."
                        AppLanguage.HI -> if (skippedCount > 0) "$savedCount नए PYQs सहेजे गए ($skippedCount डुप्लिकेट छोड़े)।" else "$savedCount सत्यापित PYQs सहेजे गए।"
                        AppLanguage.EN -> if (skippedCount > 0) "Saved $savedCount new PYQs ($skippedCount duplicates skipped)." else "Saved $savedCount verified PYQs."
                    },
                    errorBanner = null
                )
            }
            val uid = activeUserId
            if (!uid.isNullOrBlank()) {
                savedEntities.forEach { entity ->
                    if (sync.pushPyq(uid, entity)) {
                        dao.upsert(entity.copy(dirty = false))
                    }
                }
            }
        }
    }

    fun saveSinglePyq(record: PyqRecord, language: AppLanguage) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val normalized = record.copy(
                contentHash = computePyqContentHash(record.examName, record.year, record.questionText),
                updatedAtMs = now
            )
            val existing = dao.getByContentHash(normalized.contentHash)
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        errorBanner = when (language) {
                            AppLanguage.GU -> "આ પ્રશ્ન પહેલેથી જ તમારા PYQ વોલ્ટમાં હાજર છે."
                            AppLanguage.HI -> "यह प्रश्न पहले से ही आपके PYQ वॉल्ट में मौजूद है।"
                            AppLanguage.EN -> "This question already exists in your PYQ vault."
                        }
                    )
                }
                return@launch
            }
            val entity = normalized.toEntity(dirty = true)
            dao.upsert(entity)
            _uiState.update {
                it.copy(
                    statusBanner = when (language) {
                        AppLanguage.GU -> "વેરિફાઈડ PYQ સફળતાપૂર્વક ઉમેરાયો."
                        AppLanguage.HI -> "सत्यापित PYQ सफलतापूर्वक जोड़ा गया।"
                        AppLanguage.EN -> "Verified PYQ saved successfully."
                    },
                    errorBanner = null
                )
            }
            val uid = activeUserId
            if (!uid.isNullOrBlank() && sync.pushPyq(uid, entity)) {
                dao.upsert(entity.copy(dirty = false))
            }
        }
    }

    fun deletePyq(pyqId: String) {
        viewModelScope.launch {
            dao.deleteById(pyqId)
            val uid = activeUserId
            if (!uid.isNullOrBlank()) {
                sync.deletePyq(uid, pyqId)
            }
        }
    }

    fun runAiTrendAnalysis(
        language: AppLanguage,
        preferredModelId: String = OrchestratorAiGateway.PRIMARY_MODEL_ID
    ) {
        val current = _uiState.value
        val scoped = current.filteredRecords
        val topicQuery = current.topicInput.trim()
        val matching = if (topicQuery.isBlank()) {
            scoped
        } else {
            val q = topicQuery.lowercase()
            scoped.filter {
                it.topic.lowercase().contains(q) ||
                    it.subject.lowercase().contains(q) ||
                    it.questionText.lowercase().contains(q)
            }
        }

        if (matching.isEmpty()) {
            _uiState.update {
                it.copy(
                    aiInsight = null,
                    errorBanner = when (language) {
                        AppLanguage.GU -> "વિશ્લેષણ માટે પહેલા વેરિફાઈડ PYQ પેપર અથવા પ્રશ્નો ઉમેરો."
                        AppLanguage.HI -> "विश्लेषण के लिए पहले सत्यापित PYQ पेपर या प्रश्न जोड़ें।"
                        AppLanguage.EN -> "Import verified PYQs first to run trend analysis."
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, errorBanner = null) }
            val result = PyqAiExtractor.generateTrendInsightsWithAi(
                records = matching,
                topicQuery = topicQuery,
                mode = current.selectedAnalysisMode,
                yearFilter = current.selectedYearFilter,
                language = language,
                preferredModelId = preferredModelId
            )
            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    aiInsight = result,
                    statusBanner = if (result != null) {
                        when (language) {
                            AppLanguage.GU -> "${matching.size} વેરિફાઈડ PYQs પર AI ટ્રેન્ડ વિશ્લેષણ પૂર્ણ."
                            AppLanguage.HI -> "${matching.size} सत्यापित PYQs पर AI ट्रेंड विश्लेषण पूर्ण।"
                            AppLanguage.EN -> "AI trend analysis complete for ${matching.size} verified PYQs."
                        }
                    } else null
                )
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val db = PyqVaultDatabase.getInstance(appCtx)
            return PyqVaultViewModel(
                appContext = appCtx,
                dao = db.pyqDao(),
                sync = PyqFirestoreSync(appCtx)
            ) as T
        }
    }
}
