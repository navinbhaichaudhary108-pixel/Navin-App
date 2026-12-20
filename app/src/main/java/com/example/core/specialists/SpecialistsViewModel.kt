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
    val isQueryingKb: Boolean = false,
    val kbQueryDraft: String = "",
    val lastKbAnswer: GroundedKnowledgeAnswer? = null,

    // PYQ Analysis
    val pyqQuestions: List<PyqQuestionDoc> = emptyList(),
    val pyqReport: PyqTrendReport? = null,
    val isExtractingPyqs: Boolean = false,
    val pyqSelectedExamFilter: String? = null,

    // Current Affairs
    val currentAffairsItems: List<CurrentAffairsItemDoc> = emptyList(),
    val currentAffairsCategory: String = "general",
    val isFetchingAffairs: Boolean = false,
    val currentAffairsMcqs: List<GeneratedMcqItem> = emptyList(),
    val isGeneratingAffairsMcqs: Boolean = false,
    val lastAffairsDigestNote: String? = null,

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
)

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

        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPdf = true, errorMessage = null, statusMessage = "Extracting PDF text on device...") }
            try {
                val extraction = PdfTextExtractor.extractFromUri(context, uri)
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
                        "processed" -> "Processed '${doc.fileName}' (${doc.pageCount} pages, ${doc.chunkCount} chunks)."
                        "no_text_ocr_required" -> "Saved '${doc.fileName}' as requiring OCR — no selectable text layer was found."
                        else -> "Could not process '${doc.fileName}': ${doc.errorMessage.ifBlank { "Unknown error" }}"
                    }
                    _uiState.update {
                        it.copy(
                            isUploadingPdf = false,
                            knowledgeDocs = docs,
                            knowledgeChunks = chunks,
                            statusMessage = if (doc.processingStatus == "processed") msg else null,
                            errorMessage = if (doc.processingStatus != "processed") msg else null
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(isUploadingPdf = false, errorMessage = err.message ?: "Failed to save PDF record.")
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

        viewModelScope.launch {
            _uiState.update { it.copy(isQueryingKb = true, errorMessage = null, statusMessage = null) }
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

        viewModelScope.launch {
            _uiState.update {
                it.copy(isExtractingPyqs = true, errorMessage = null, statusMessage = "Extracting real questions from '${doc.fileName}'...")
            }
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
                val saveRes = repository.savePyqSourceAndQuestions(
                    userId = uid,
                    sourceTitle = doc.title.ifBlank { doc.fileName },
                    examTrackId = examTrack.id,
                    year = year.coerceIn(1950, 2035),
                    documentId = doc.id,
                    sourceRef = doc.fileName,
                    verifiedSource = true,
                    questions = extracted
                )
                saveRes.onSuccess { (imported, skipped) ->
                    val updatedPyqs = repository.loadPyqQuestions(uid)
                    _uiState.update {
                        it.copy(
                            isExtractingPyqs = false,
                            pyqQuestions = updatedPyqs,
                            pyqReport = pyqAgent.analyzeRecords(updatedPyqs, language),
                            statusMessage = "Imported $imported verified PYQ(s) from '${doc.fileName}' ($skipped duplicate skipped)."
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(isExtractingPyqs = false, errorMessage = err.message ?: "Failed to store extracted PYQs.")
                    }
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

        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingAffairs = true, errorMessage = null, statusMessage = null) }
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
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingAffairsMcqs = true, errorMessage = null, statusMessage = null) }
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
        viewModelScope.launch {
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
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingMock = true, errorMessage = null) }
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
                }
                _uiState.update {
                    it.copy(
                        isSubmittingMock = false,
                        activeMockTest = null,
                        lastScoredResult = scored,
                        testAttempts = attempts,
                        testAnswers = answers,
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
        if (comp.report.attemptsAnalyzed == 0) {
            _uiState.update { it.copy(errorMessage = "Complete at least one mock test before saving an analytics report.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingReport = true, errorMessage = null) }
            repository.savePerformanceReport(uid, comp.report)
                .onSuccess {
                    _uiState.update { it.copy(isSavingReport = false, statusMessage = "Saved ${comp.report.periodType} performance report.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSavingReport = false, errorMessage = err.message ?: "Failed to save report.") }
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
