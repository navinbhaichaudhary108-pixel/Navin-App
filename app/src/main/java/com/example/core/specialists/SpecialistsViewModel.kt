package com.example.core.specialists

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.orchestrator.GeminiOrchestratorClient
import com.example.core.orchestrator.GeneratedMcqItem
import com.example.core.orchestrator.OrchestratorAiGateway
import com.example.core.orchestrator.StudentMemoryDoc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SpecialistsUiState(
    val activeUserId: String? = null,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,

    // Knowledge Base
    val knowledgeDocs: List<KnowledgeDocumentDoc> = emptyList(),
    val knowledgeChunks: List<KnowledgeChunkDoc> = emptyList(),
    val isUploadingPdf: Boolean = false,
    val pdfOcrEnabled: Boolean = true,
    val pdfProgressStage: String = "",
    val pdfProgressCurrent: Int = 0,
    val pdfProgressTotal: Int = 0,
    val isQueryingKb: Boolean = false,
    val kbQueryDraft: String = "",
    val lastKbAnswer: GroundedKnowledgeAnswer? = null,

    // PYQ Analysis & Import Staging
    val pyqQuestions: List<PyqQuestionDoc> = emptyList(),
    val pyqReport: PyqTrendReport? = null,
    val isExtractingPyqs: Boolean = false,
    val pyqSelectedExamFilter: String? = null,
    val pyqImportDrafts: List<PyqQuestionDoc> = emptyList(),
    val pyqImportSourceTitle: String = "Structured Import",
    val pyqImportSourceRef: String = "manual_import",
    val pyqImportVerifiedSource: Boolean = false,
    val pyqImportSummaryNote: String? = null,

    // Current Affairs
    val currentAffairsItems: List<CurrentAffairsItemDoc> = emptyList(),
    val currentAffairsCategory: String = "general",
    val isFetchingAffairs: Boolean = false,
    val currentAffairsMcqs: List<GeneratedMcqItem> = emptyList(),
    val isGeneratingAffairsMcqs: Boolean = false,
    val lastAffairsDigestNote: String? = null,

    // Question Bank & Student Memory
    val memoryRecords: List<StudentMemoryDoc> = emptyList(),
    val questionBankFilter: QuestionBankFilterState = QuestionBankFilterState(),

    // Mock Test
    val mockTests: List<MockTestDoc> = emptyList(),
    val isGeneratingMock: Boolean = false,
    val mockGenGenerated: Int = 0,
    val mockGenTarget: Int = 25,
    val activeMockTest: MockTestDoc? = null,
    val activeMockQuestionIndex: Int = 0,
    val activeMockAnswers: Map<Int, String> = emptyMap(),
    val activeMockMarked: Set<Int> = emptySet(),
    val activeMockTimePerQ: Map<Int, Int> = emptyMap(),
    val mockStartedAtMs: Long = 0L,
    val mockSecondsElapsed: Int = 0,
    val isSubmittingMock: Boolean = false,
    val lastScoredResult: ScoredMockResult? = null,

    // Performance Analytics
    val testAttempts: List<TestAttemptDoc> = emptyList(),
    val testAnswers: List<TestAnswerDoc> = emptyList(),
    val analyticsPeriod: String = "overall",
    val analyticsComputation: AnalyticsComputation? = null,
    val isSavingReport: Boolean = false
) {
    val bookmarkedQuestionIds: Set<String>
        get() = memoryRecords.filter { it.memoryType == "note" && it.key.startsWith("bm_") }
            .map { it.key.removePrefix("bm_") }.toSet()

    val revisedQuestionIds: Set<String>
        get() = memoryRecords.filter { it.memoryType == "strong_topic" && it.key.startsWith("rev_") }
            .map { it.key.removePrefix("rev_") }.toSet()
}

class SpecialistsViewModel(
    context: Context,
    private val repository: SpecialistsRepository = SpecialistsRepository(context),
    private val aiGateway: OrchestratorAiGateway = GeminiOrchestratorClient(),
    private val searchGateway: GroundedSearchGateway = GeminiSearchClient()
) : ViewModel() {

    private val pyqAgent = PyqAnalysisAgent(aiGateway)
    private val currentAffairsAgent = CurrentAffairsAgent(searchGateway, aiGateway)
    private val mockTestAgent = MockTestAgent(aiGateway)
    private val knowledgeAgent = KnowledgeBaseAgent(aiGateway)

    private val _uiState = MutableStateFlow(SpecialistsUiState())
    val uiState: StateFlow<SpecialistsUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun syncUser(userId: String?, examTrack: ExamTrack, language: AppLanguage) {
        val current = _uiState.value.activeUserId
        if (userId.isNullOrBlank()) {
            timerJob?.cancel()
            _uiState.value = SpecialistsUiState(activeUserId = null)
            return
        }
        if (current != userId) {
            timerJob?.cancel()
            _uiState.value = SpecialistsUiState(activeUserId = userId)
            refreshAll(userId, examTrack, language)
        }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun refreshAll(userId: String, examTrack: ExamTrack, language: AppLanguage) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val docs = repository.loadKnowledgeDocuments(userId)
                val chunks = repository.loadKnowledgeChunks(userId)
                val pyqs = repository.loadPyqQuestions(userId)
                val affairs = repository.loadCurrentAffairs(userId)
                val mocks = repository.loadMockTests(userId)
                val attempts = repository.loadTestAttempts(userId)
                val answers = repository.loadTestAnswers(userId)
                val memories = repository.loadStudentMemoryList(userId)

                val pyqReport = pyqAgent.analyzeRecords(pyqs, language)
                val period = _uiState.value.analyticsPeriod
                val analytics = PerformanceAnalyticsAgent.computeReport(attempts, answers, examTrack, period)

                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        knowledgeDocs = docs,
                        knowledgeChunks = chunks,
                        pyqQuestions = pyqs,
                        pyqReport = pyqReport,
                        currentAffairsItems = affairs,
                        mockTests = mocks,
                        testAttempts = attempts,
                        testAnswers = answers,
                        memoryRecords = memories,
                        analyticsComputation = analytics
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        errorMessage = e.message ?: "Failed to refresh study records."
                    )
                }
            }
        }
    }

    // ==================== KNOWLEDGE BASE ====================

    fun updateKbQueryDraft(value: String) {
        _uiState.update { it.copy(kbQueryDraft = value) }
    }

    fun setPdfOcrEnabled(enabled: Boolean) {
        _uiState.update { it.copy(pdfOcrEnabled = enabled) }
    }

    fun uploadAndProcessPdf(
        context: Context,
        uri: Uri,
        subject: String,
        topic: String,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: run {
            _uiState.update { it.copy(errorMessage = "Sign in with Google to upload and save PDFs.") }
            return
        }
        if (_uiState.value.isUploadingPdf) return
        val useOcr = _uiState.value.pdfOcrEnabled
        _uiState.update {
            it.copy(
                isUploadingPdf = true,
                pdfProgressStage = "Validating PDF...",
                pdfProgressCurrent = 0,
                pdfProgressTotal = 0,
                errorMessage = null,
                statusMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val extraction = PdfTextExtractor.extractFromUri(
                    context = context,
                    uri = uri,
                    enableOcr = useOcr,
                    preferredLanguage = language,
                    onProgress = { stage, cur, tot ->
                        _uiState.update {
                            it.copy(
                                pdfProgressStage = stage,
                                pdfProgressCurrent = cur,
                                pdfProgressTotal = tot
                            )
                        }
                    }
                )
                val fileName = when (extraction) {
                    is PdfExtractionResult.Success -> extraction.fileName
                    is PdfExtractionResult.NoTextRequiresOcr -> extraction.fileName
                    is PdfExtractionResult.Failure -> extraction.fileName
                }
                val savedResult = repository.saveKnowledgeDocumentAndChunks(
                    userId = uid,
                    title = fileName.removeSuffix(".pdf").ifBlank { "Uploaded PDF" },
                    fileName = fileName,
                    subject = subject.ifBlank { "General Studies" },
                    topic = topic,
                    languageCode = language.code,
                    extraction = extraction
                )
                savedResult.onSuccess { doc ->
                    val docs = repository.loadKnowledgeDocuments(uid)
                    val chunks = repository.loadKnowledgeChunks(uid)
                    val msg = when (doc.processingStatus) {
                        "processed" -> buildString {
                            append("Processed '${doc.fileName}' (${doc.pageCount} pages, ${doc.chunkCount} chunks).")
                            if (doc.errorMessage.isNotBlank()) append(" ${doc.errorMessage}")
                        }
                        "no_text_ocr_required" -> "Saved '${doc.fileName}' as requiring OCR: ${doc.errorMessage}"
                        else -> "Could not process '${doc.fileName}': ${doc.errorMessage.ifBlank { "Unknown error" }}"
                    }
                    _uiState.update {
                        it.copy(
                            isUploadingPdf = false,
                            pdfProgressStage = "",
                            pdfProgressCurrent = 0,
                            pdfProgressTotal = 0,
                            knowledgeDocs = docs,
                            knowledgeChunks = chunks,
                            statusMessage = if (doc.processingStatus == "processed") msg else null,
                            errorMessage = if (doc.processingStatus != "processed") msg else null
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(isUploadingPdf = false, pdfProgressStage = "", errorMessage = err.message ?: "Failed to save PDF record.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isUploadingPdf = false, errorMessage = e.message ?: "PDF upload failed.")
                }
            }
        }
    }

    fun askKnowledgeBase(language: AppLanguage) {
        val snapshot = _uiState.value
        val uid = snapshot.activeUserId ?: run {
            _uiState.update { it.copy(errorMessage = "Sign in with Google to query your PDF Knowledge Base.") }
            return
        }
        val query = snapshot.kbQueryDraft.trim()
        if (query.isEmpty() || snapshot.isQueryingKb) return
        _uiState.update { it.copy(isQueryingKb = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            try {
                val ans = knowledgeAgent.answerFromDocuments(
                    query = query,
                    documents = snapshot.knowledgeDocs,
                    chunks = snapshot.knowledgeChunks,
                    language = language
                )
                repository.logKnowledgeQuery(
                    userId = uid,
                    documentId = ans.matchedChunks.firstOrNull()?.documentId.orEmpty(),
                    query = query,
                    answer = ans.answer,
                    citations = ans.citations,
                    infoAvailable = ans.infoAvailable,
                    languageCode = language.code
                )
                _uiState.update { it.copy(isQueryingKb = false, lastKbAnswer = ans) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isQueryingKb = false, errorMessage = e.message ?: "Knowledge Base query failed.")
                }
            }
        }
    }

    // ==================== PYQ ANALYSIS ====================

    fun setPyqExamFilter(examTrackId: String?) {
        _uiState.update { it.copy(pyqSelectedExamFilter = examTrackId) }
    }

    fun extractPyqsFromDocument(
        doc: KnowledgeDocumentDoc,
        examTrack: ExamTrack,
        year: Int,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: run {
            _uiState.update { it.copy(errorMessage = "Sign in with Google to extract PYQs.") }
            return
        }
        if (_uiState.value.isExtractingPyqs) return
        _uiState.update {
            it.copy(isExtractingPyqs = true, errorMessage = null, statusMessage = "Extracting real questions from '${doc.fileName}'...")
        }

        viewModelScope.launch {
            try {
                val docChunks = _uiState.value.knowledgeChunks.filter { it.documentId == doc.id }
                    .ifEmpty { repository.loadKnowledgeChunks(uid, doc.id) }
                if (docChunks.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isExtractingPyqs = false,
                            errorMessage = "No extracted text chunks found for '${doc.fileName}'."
                        )
                    }
                    return@launch
                }
                val extracted = pyqAgent.extractQuestionsFromPdfChunks(
                    chunks = docChunks,
                    examTrack = examTrack,
                    year = year.coerceIn(1950, 2035),
                    sourceId = doc.id,
                    language = language
                )
                if (extracted.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isExtractingPyqs = false,
                            errorMessage = "No structured 4-option MCQs were found verbatim in '${doc.fileName}'."
                        )
                    }
                    return@launch
                }
                val existingHashes = _uiState.value.pyqQuestions.map { it.contentHash }.toSet()
                val uniqueDrafts = extracted.filter { it.contentHash !in existingHashes }
                val dupCount = extracted.size - uniqueDrafts.size
                _uiState.update {
                    it.copy(
                        isExtractingPyqs = false,
                        pyqImportDrafts = uniqueDrafts,
                        pyqImportSourceTitle = doc.title.ifBlank { doc.fileName },
                        pyqImportSourceRef = doc.fileName,
                        pyqImportVerifiedSource = true,
                        pyqImportSummaryNote = "Staged ${uniqueDrafts.size} extracted PYQ(s) for review ($dupCount duplicate skipped). Review/edit before publishing.",
                        statusMessage = "Staged ${uniqueDrafts.size} PYQ(s) from '${doc.fileName}' — open PYQ module to review & publish."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isExtractingPyqs = false, errorMessage = e.message ?: "PYQ extraction failed.")
                }
            }
        }
    }

    fun stageStructuredPyqImport(
        rawText: String,
        sourceTitle: String,
        examTrack: ExamTrack,
        year: Int,
        language: AppLanguage
    ) {
        val existingHashes = _uiState.value.pyqQuestions.map { it.contentHash }.toSet()
        val preview = PyqImportParser.parseStructuredInput(
            rawText = rawText,
            defaultExamTrack = examTrack,
            defaultYear = year.coerceIn(1950, 2035),
            defaultLanguage = language,
            sourceId = "manual_${System.currentTimeMillis()}",
            existingHashes = existingHashes
        )
        val note = buildString {
            append("Parsed ${preview.drafts.size} valid draft(s)")
            if (preview.skippedDuplicates > 0) append(", ${preview.skippedDuplicates} duplicate skipped")
            if (preview.rejectedRows > 0) append(", ${preview.rejectedRows} rejected")
            if (preview.errors.isNotEmpty()) append(". First issue: ${preview.errors.first()}")
        }
        _uiState.update {
            it.copy(
                pyqImportDrafts = preview.drafts,
                pyqImportSourceTitle = sourceTitle.ifBlank { "Structured Import (${examTrack.shortCode})" },
                pyqImportSourceRef = "structured_json_csv",
                pyqImportVerifiedSource = preview.drafts.any { d -> d.originType == "verified_pyq" },
                pyqImportSummaryNote = note,
                statusMessage = if (preview.drafts.isNotEmpty()) note else null,
                errorMessage = if (preview.drafts.isEmpty()) note else null
            )
        }
    }

    fun updatePyqDraft(index: Int, updated: PyqQuestionDoc) {
        _uiState.update { st ->
            if (index !in st.pyqImportDrafts.indices) st
            else {
                val list = st.pyqImportDrafts.toMutableList()
                list[index] = updated
                st.copy(pyqImportDrafts = list)
            }
        }
    }

    fun removePyqDraft(index: Int) {
        _uiState.update { st ->
            if (index !in st.pyqImportDrafts.indices) st
            else st.copy(pyqImportDrafts = st.pyqImportDrafts.filterIndexed { i, _ -> i != index })
        }
    }

    fun clearPyqDrafts() {
        _uiState.update { it.copy(pyqImportDrafts = emptyList(), pyqImportSummaryNote = null) }
    }

    fun publishPyqDrafts(examTrack: ExamTrack, year: Int, language: AppLanguage) {
        val snapshot = _uiState.value
        val uid = snapshot.activeUserId ?: return
        if (snapshot.pyqImportDrafts.isEmpty() || snapshot.isExtractingPyqs) return
        _uiState.update { it.copy(isExtractingPyqs = true, errorMessage = null) }

        viewModelScope.launch {
            val saveRes = repository.savePyqSourceAndQuestions(
                userId = uid,
                sourceTitle = snapshot.pyqImportSourceTitle,
                examTrackId = examTrack.id,
                year = year.coerceIn(1950, 2035),
                documentId = snapshot.pyqImportDrafts.firstOrNull()?.sourceId.orEmpty(),
                sourceRef = snapshot.pyqImportSourceRef,
                verifiedSource = snapshot.pyqImportVerifiedSource,
                questions = snapshot.pyqImportDrafts
            )
            saveRes.onSuccess { (imported, skipped) ->
                val updatedPyqs = repository.loadPyqQuestions(uid)
                _uiState.update {
                    it.copy(
                        isExtractingPyqs = false,
                        pyqQuestions = updatedPyqs,
                        pyqReport = pyqAgent.analyzeRecords(updatedPyqs, language),
                        pyqImportDrafts = emptyList(),
                        pyqImportSummaryNote = null,
                        statusMessage = "Published $imported PYQ(s) ($skipped duplicate skipped)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isExtractingPyqs = false, errorMessage = err.message ?: "Failed to publish PYQ batch.")
                }
            }
        }
    }

    fun updatePublishedPyq(
        questionId: String,
        subject: String,
        topic: String,
        correctOption: String,
        explanation: String,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: return
        viewModelScope.launch {
            repository.updatePyqQuestion(uid, questionId, subject, topic, correctOption, explanation)
                .onSuccess {
                    val refreshed = repository.loadPyqQuestions(uid)
                    _uiState.update {
                        it.copy(
                            pyqQuestions = refreshed,
                            pyqReport = pyqAgent.analyzeRecords(refreshed, language),
                            statusMessage = "Updated question details."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to update question.") }
                }
        }
    }

    // ==================== CURRENT AFFAIRS ====================

    fun setCurrentAffairsCategory(category: String) {
        _uiState.update { it.copy(currentAffairsCategory = category) }
    }

    fun fetchCurrentAffairs(
        topicQuery: String,
        examTrack: ExamTrack,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: run {
            _uiState.update { it.copy(errorMessage = "Sign in with Google to fetch and save current affairs.") }
            return
        }
        if (_uiState.value.isFetchingAffairs) return
        _uiState.update { it.copy(isFetchingAffairs = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            try {
                val digest = currentAffairsAgent.fetchDailyBriefing(
                    topicQuery = topicQuery,
                    category = _uiState.value.currentAffairsCategory,
                    examTrack = examTrack,
                    language = language,
                    existingItems = _uiState.value.currentAffairsItems
                )
                var savedNote = "${digest.verifiedSources.size} verified web source(s), ${digest.duplicateCount} duplicate skipped"
                if (digest.items.isNotEmpty()) {
                    repository.saveCurrentAffairsItems(
                        userId = uid,
                        items = digest.items,
                        sources = digest.verifiedSources,
                        fetchDateIso = CurrentAffairsAgent.currentDateIso()
                    ).onSuccess { (saved, skipped) ->
                        savedNote = "Saved $saved new briefing(s), skipped $skipped duplicate(s) • ${digest.verifiedSources.size} source link(s)"
                    }
                }
                val refreshed = repository.loadCurrentAffairs(uid)
                _uiState.update {
                    it.copy(
                        isFetchingAffairs = false,
                        currentAffairsItems = refreshed,
                        lastAffairsDigestNote = savedNote,
                        statusMessage = savedNote
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFetchingAffairs = false,
                        errorMessage = e.message ?: "Live current affairs search failed."
                    )
                }
            }
        }
    }

    fun generateCurrentAffairsMcqs(examTrack: ExamTrack, language: AppLanguage, count: Int = 5) {
        val snapshot = _uiState.value
        if (snapshot.isGeneratingAffairsMcqs) return
        val verifiedCount = snapshot.currentAffairsItems.count { it.verifiedGrounded && it.summary.isNotBlank() }
        if (verifiedCount == 0) {
            _uiState.update {
                it.copy(errorMessage = "Fetch at least one verified grounded current affairs briefing before generating news MCQs.")
            }
            return
        }
        _uiState.update { it.copy(isGeneratingAffairsMcqs = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            try {
                val mcqs = currentAffairsAgent.generateMcqsFromVerifiedNews(
                    items = snapshot.currentAffairsItems,
                    examTrack = examTrack,
                    language = language,
                    count = count
                )
                _uiState.update {
                    it.copy(
                        isGeneratingAffairsMcqs = false,
                        currentAffairsMcqs = mcqs,
                        statusMessage = "Generated ${mcqs.size} MCQ(s) strictly from verified current affairs."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isGeneratingAffairsMcqs = false, errorMessage = e.message ?: "Failed to generate news MCQs.")
                }
            }
        }
    }

    // ==================== MOCK TEST ====================

    fun generateAndStartMockTest(
        examTrack: ExamTrack,
        questionCount: Int,
        difficulty: String,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: run {
            _uiState.update { it.copy(errorMessage = "Sign in with Google to generate and save mock tests.") }
            return
        }
        if (_uiState.value.isGeneratingMock) return

        val target = when {
            questionCount >= 100 -> 100
            questionCount >= 50 -> 50
            else -> 25
        }
        _uiState.update {
            it.copy(
                isGeneratingMock = true,
                mockGenGenerated = 0,
                mockGenTarget = target,
                errorMessage = null,
                statusMessage = "Generating $target-question ${examTrack.shortCode} mock test...",
                lastScoredResult = null
            )
        }
        viewModelScope.launch {
            try {
                val test = mockTestAgent.generateMockTest(
                    title = "${examTrack.shortCode} $target-Q ${difficulty.replaceFirstChar { it.uppercase() }} Mock",
                    examTrack = examTrack,
                    requestedCount = target,
                    difficulty = difficulty,
                    language = language,
                    existingPyqs = _uiState.value.pyqQuestions,
                    onProgress = { gen, tgt ->
                        _uiState.update { it.copy(mockGenGenerated = gen, mockGenTarget = tgt) }
                    }
                )
                val saveRes = repository.saveMockTest(uid, test)
                val savedId = saveRes.getOrElse { "mock_local_${UUID.randomUUID().toString().take(8)}" }
                val stored = test.copy(id = savedId)
                val allTests = repository.loadMockTests(uid)
                _uiState.update {
                    it.copy(
                        isGeneratingMock = false,
                        mockTests = if (allTests.any { t -> t.id == savedId }) allTests else listOf(stored) + allTests,
                        statusMessage = "Mock test ready (${stored.questionCount} Qs, ${stored.durationMinutes} min)."
                    )
                }
                startMockTest(stored)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isGeneratingMock = false, errorMessage = e.message ?: "Mock test generation failed.")
                }
            }
        }
    }

    fun startMockTest(test: MockTestDoc) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                activeMockTest = test,
                activeMockQuestionIndex = 0,
                activeMockAnswers = emptyMap(),
                activeMockMarked = emptySet(),
                activeMockTimePerQ = emptyMap(),
                mockStartedAtMs = now,
                mockSecondsElapsed = 0,
                lastScoredResult = null,
                errorMessage = null
            )
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { st ->
                    val testNow = st.activeMockTest ?: return@update st
                    val qIdx = st.activeMockQuestionIndex
                    val prevTime = st.activeMockTimePerQ[qIdx] ?: 0
                    val updatedMap = st.activeMockTimePerQ + (qIdx to (prevTime + 1))
                    val nextElapsed = st.mockSecondsElapsed + 1
                    val limitSec = testNow.durationMinutes * 60
                    if (nextElapsed >= limitSec) {
                        st.copy(mockSecondsElapsed = limitSec, activeMockTimePerQ = updatedMap)
                    } else {
                        st.copy(mockSecondsElapsed = nextElapsed, activeMockTimePerQ = updatedMap)
                    }
                }
                val active = _uiState.value.activeMockTest ?: break
                if (_uiState.value.mockSecondsElapsed >= active.durationMinutes * 60) {
                    submitActiveMockTest(ExamTrack.entries.find { it.id == active.examTrack } ?: ExamTrack.GPSC_1_2)
                    break
                }
            }
        }
    }

    fun selectMockAnswer(questionIndex: Int, optionLetter: String) {
        _uiState.update { st ->
            val current = st.activeMockAnswers[questionIndex]
            val updated = if (current == optionLetter) {
                st.activeMockAnswers - questionIndex
            } else {
                st.activeMockAnswers + (questionIndex to optionLetter)
            }
            st.copy(activeMockAnswers = updated)
        }
    }

    fun toggleMarkForReview(questionIndex: Int) {
        _uiState.update { st ->
            val updated = if (questionIndex in st.activeMockMarked) {
                st.activeMockMarked - questionIndex
            } else {
                st.activeMockMarked + questionIndex
            }
            st.copy(activeMockMarked = updated)
        }
    }

    fun goToMockQuestion(index: Int) {
        _uiState.update { st ->
            val size = st.activeMockTest?.parsedQuestions()?.size ?: return@update st
            st.copy(activeMockQuestionIndex = index.coerceIn(0, (size - 1).coerceAtLeast(0)))
        }
    }

    fun exitActiveMockTest() {
        timerJob?.cancel()
        _uiState.update { it.copy(activeMockTest = null) }
    }

    fun clearMockReview() {
        _uiState.update { it.copy(lastScoredResult = null) }
    }

    fun submitActiveMockTest(examTrack: ExamTrack) {
        val snapshot = _uiState.value
        val active = snapshot.activeMockTest ?: return
        val uid = snapshot.activeUserId ?: return
        if (snapshot.isSubmittingMock) return
        timerJob?.cancel()
        _uiState.update { it.copy(isSubmittingMock = true, errorMessage = null) }
        viewModelScope.launch {
            val attemptId = "att_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val scored = mockTestAgent.scoreAttempt(
                test = active,
                selectedAnswers = snapshot.activeMockAnswers,
                timeSpentByQuestion = snapshot.activeMockTimePerQ,
                markedForReview = snapshot.activeMockMarked,
                startedAtMs = snapshot.mockStartedAtMs,
                completedAtMs = System.currentTimeMillis(),
                attemptId = attemptId
            )
            try {
                repository.saveCompletedAttemptAndAnswers(uid, scored.attempt, scored.answers)
                val attempts = repository.loadTestAttempts(uid)
                val answers = repository.loadTestAnswers(uid)
                val comp = PerformanceAnalyticsAgent.computeReport(attempts, answers, examTrack, snapshot.analyticsPeriod)
                if (attempts.isNotEmpty()) {
                    repository.savePerformanceReport(uid, comp.report)
                    // Sync real weak & strong subjects into Student Memory for Chief Orchestrator / Study Planner
                    comp.report.weakTopics.take(5).forEach { topic ->
                        val k = topic.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(50)
                        if (k.isNotBlank()) repository.upsertMemoryRecord(uid, "weak_topic", k, topic, examTrack.id, "en")
                    }
                    comp.report.strongTopics.take(5).forEach { topic ->
                        val k = topic.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(50)
                        if (k.isNotBlank()) repository.upsertMemoryRecord(uid, "strong_topic", k, topic, examTrack.id, "en")
                    }
                }
                val memories = repository.loadStudentMemoryList(uid)
                _uiState.update {
                    it.copy(
                        isSubmittingMock = false,
                        activeMockTest = null,
                        lastScoredResult = scored,
                        testAttempts = attempts,
                        testAnswers = answers,
                        memoryRecords = memories,
                        analyticsComputation = comp,
                        statusMessage = "Test submitted: ${scored.attempt.rawScore} / ${scored.attempt.maxScore} (${scored.attempt.accuracyPercent}% accuracy)."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingMock = false,
                        activeMockTest = null,
                        lastScoredResult = scored,
                        errorMessage = "Scored locally, but failed to save attempt: ${e.message}"
                    )
                }
            }
        }
    }

    // ==================== ANALYTICS ====================

    fun setAnalyticsPeriod(periodType: String, examTrack: ExamTrack) {
        val snapshot = _uiState.value
        val comp = PerformanceAnalyticsAgent.computeReport(
            attempts = snapshot.testAttempts,
            answers = snapshot.testAnswers,
            examTrack = examTrack,
            periodType = periodType
        )
        _uiState.update { it.copy(analyticsPeriod = periodType, analyticsComputation = comp) }
    }

    fun saveCurrentAnalyticsReport(examTrack: ExamTrack) {
        val snapshot = _uiState.value
        val uid = snapshot.activeUserId ?: return
        val comp = snapshot.analyticsComputation ?: return
        if (snapshot.isSavingReport) return
        if (comp.report.attemptsAnalyzed == 0) {
            _uiState.update { it.copy(errorMessage = "Complete at least one mock test before saving an analytics report.") }
            return
        }
        _uiState.update { it.copy(isSavingReport = true, errorMessage = null) }
        viewModelScope.launch {
            repository.savePerformanceReport(uid, comp.report)
                .onSuccess {
                    _uiState.update { it.copy(isSavingReport = false, statusMessage = "Saved ${comp.report.periodType} performance report.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSavingReport = false, errorMessage = err.message ?: "Failed to save report.") }
                }
        }
    }

    // ==================== QUESTION BANK & STUDENT MEMORY ====================

    fun updateQuestionBankFilter(transform: (QuestionBankFilterState) -> QuestionBankFilterState) {
        _uiState.update { it.copy(questionBankFilter = transform(it.questionBankFilter)) }
    }

    fun toggleQuestionBookmark(item: QuestionBankItem, examTrack: ExamTrack, language: AppLanguage) {
        val uid = _uiState.value.activeUserId ?: return
        val key = "bm_${item.id}".take(70)
        val existing = _uiState.value.memoryRecords.firstOrNull { it.memoryType == "note" && it.key == key }
        viewModelScope.launch {
            if (existing != null) {
                repository.deleteMemoryRecord(uid, existing.id)
            } else {
                repository.upsertMemoryRecord(
                    userId = uid,
                    memoryType = "note",
                    key = key,
                    value = "${item.subject}: ${item.questionText.take(200)}",
                    examTrackId = examTrack.id,
                    languageCode = language.code
                )
            }
            _uiState.update { it.copy(memoryRecords = repository.loadStudentMemoryList(uid)) }
        }
    }

    fun toggleQuestionRevised(item: QuestionBankItem, examTrack: ExamTrack, language: AppLanguage) {
        val uid = _uiState.value.activeUserId ?: return
        val key = "rev_${item.id}".take(70)
        val existing = _uiState.value.memoryRecords.firstOrNull { it.memoryType == "strong_topic" && it.key == key }
        viewModelScope.launch {
            if (existing != null) {
                repository.deleteMemoryRecord(uid, existing.id)
            } else {
                repository.upsertMemoryRecord(
                    userId = uid,
                    memoryType = "strong_topic",
                    key = key,
                    value = "Revised: ${item.topic} (${item.questionText.take(120)})",
                    examTrackId = examTrack.id,
                    languageCode = language.code
                )
            }
            _uiState.update { it.copy(memoryRecords = repository.loadStudentMemoryList(uid)) }
        }
    }

    fun addStudentMemory(
        memoryType: String,
        value: String,
        examTrack: ExamTrack,
        language: AppLanguage
    ) {
        val uid = _uiState.value.activeUserId ?: return
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return
        val key = DeduplicationHash.sha256("$memoryType|$trimmed").take(24)
        viewModelScope.launch {
            repository.upsertMemoryRecord(uid, memoryType, key, trimmed, examTrack.id, language.code)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            memoryRecords = repository.loadStudentMemoryList(uid),
                            statusMessage = "Saved learning record."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save record.") }
                }
        }
    }

    fun deleteStudentMemory(memoryId: String) {
        val uid = _uiState.value.activeUserId ?: return
        viewModelScope.launch {
            repository.deleteMemoryRecord(uid, memoryId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            memoryRecords = repository.loadStudentMemoryList(uid),
                            statusMessage = "Deleted learning record."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to delete record.") }
                }
        }
    }

    fun translateAffairsItem(
        item: CurrentAffairsItemDoc,
        targetLanguage: AppLanguage
    ) {
        if (_uiState.value.isFetchingAffairs) return
        _uiState.update { it.copy(isFetchingAffairs = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val translated = currentAffairsAgent.translateVerifiedSummary(item, targetLanguage)
                _uiState.update {
                    it.copy(
                        isFetchingAffairs = false,
                        statusMessage = "${targetLanguage.englishName} summary:\n$translated"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isFetchingAffairs = false, errorMessage = e.message ?: "Translation failed.")
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpecialistsViewModel(context.applicationContext) as T
        }
    }
}
