package com.example.core.orchestrator

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.GoogleAuthHelper
import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.specialists.GeminiMultilingualOcrClient
import com.example.core.specialists.GeminiSearchClient
import com.example.core.specialists.PdfExtractionResult
import com.example.core.specialists.PdfTextExtractor
import com.example.core.specialists.SpecialistsRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class SpecialistExecutionUiState(
    val isLoading: Boolean = false,
    val result: DirectAgentResult? = null,
    val errorMessage: String? = null
)

data class OrchestratorUiState(
    val user: FirebaseUser? = null,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val signInPrompt: String? = null,
    val activeSessionId: String = newSessionId(),
    val activeSessionTitle: String = "",
    val languagePreference: LanguagePreference = LanguagePreference.AUTO,
    val draftQuery: String = "",
    val isExecuting: Boolean = false,
    val currentTasks: List<AgentTaskSnapshot> = emptyList(),
    val lastRoutingPlan: RoutingPlan? = null,
    val lastVerification: VerificationReport? = null,
    val lastModelUsed: String? = null,
    val lastFallbackUsed: Boolean = false,
    val messages: List<ChatTurn> = emptyList(),
    val savedSessions: List<AgentSessionDoc> = emptyList(),
    val specialistStates: Map<AgentId, SpecialistExecutionUiState> = emptyMap(),
    val errorMessage: String? = null,
    val showHistorySheet: Boolean = false,
    val isListeningVoice: Boolean = false,
    val voiceStatusMessage: String? = null,
    val actionCards: List<NavinAiActionCardState> = emptyList(),
    val attachedLabel: String? = null,
    val attachedContext: String? = null,
    val isProcessingAttachment: Boolean = false,
    val attachmentProgress: String = ""
) {
    companion object {
        fun newSessionId(): String = "sess_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    }
}

class OrchestratorViewModel(
    private val appContext: Context,
    private val repository: OrchestratorRepository = OrchestratorRepository(appContext),
    private val specialistsRepository: SpecialistsRepository = SpecialistsRepository(appContext),
    private val engine: OrchestratorEngine = OrchestratorEngine(
        aiGateway = GeminiOrchestratorClient(),
        persistence = repository,
        specialistsRepo = specialistsRepository,
        searchGateway = GeminiSearchClient()
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OrchestratorUiState(user = GoogleAuthHelper.currentUser())
    )
    val uiState: StateFlow<OrchestratorUiState> = _uiState.asStateFlow()

    private var sessionsObserverJob: Job? = null

    init {
        val existingUser = GoogleAuthHelper.currentUser()
        if (existingUser != null) {
            observeUserSessions(existingUser.uid)
        }
    }

    fun trySilentSignIn(context: Context) {
        if (_uiState.value.user != null) return
        viewModelScope.launch {
            val signedIn = GoogleAuthHelper.attemptAutoSignIn(context)
            if (signedIn != null) {
                onSignedIn(signedIn)
            }
        }
    }

    fun onAuthLoading(loading: Boolean) {
        _uiState.update { it.copy(isAuthLoading = loading, authError = null) }
    }

    fun onSignedIn(user: FirebaseUser) {
        _uiState.update {
            it.copy(
                user = user,
                isAuthLoading = false,
                authError = null,
                signInPrompt = null,
                errorMessage = null
            )
        }
        observeUserSessions(user.uid)
    }

    fun onAuthError(message: String?) {
        _uiState.update { it.copy(isAuthLoading = false, authError = message) }
    }

    fun setSignInPrompt(message: String?) {
        _uiState.update { it.copy(signInPrompt = message) }
    }

    fun signOut(context: Context) {
        sessionsObserverJob?.cancel()
        viewModelScope.launch {
            GoogleAuthHelper.signOut(context)
            _uiState.update {
                OrchestratorUiState(
                    user = null,
                    languagePreference = it.languagePreference
                )
            }
        }
    }

    private fun observeUserSessions(userId: String) {
        sessionsObserverJob?.cancel()
        sessionsObserverJob = viewModelScope.launch {
            repository.observeSessions(userId)
                .catch { e ->
                    _uiState.update { it.copy(errorMessage = e.message) }
                }
                .collect { result ->
                    result.onSuccess { list ->
                        _uiState.update { it.copy(savedSessions = list) }
                    }.onFailure { err ->
                        _uiState.update { it.copy(errorMessage = err.message) }
                    }
                }
        }
    }

    fun updateDraft(text: String) {
        _uiState.update { it.copy(draftQuery = text, errorMessage = null) }
    }

    fun setLanguagePreference(pref: LanguagePreference) {
        _uiState.update { it.copy(languagePreference = pref) }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun setVoiceListening(listening: Boolean, status: String? = null) {
        _uiState.update { it.copy(isListeningVoice = listening, voiceStatusMessage = status) }
    }

    fun appendVoiceTranscript(transcript: String) {
        if (transcript.isBlank()) return
        _uiState.update { state ->
            val updated = if (state.draftQuery.isBlank()) transcript else "${state.draftQuery} $transcript"
            state.copy(draftQuery = updated, isListeningVoice = false, voiceStatusMessage = null)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, authError = null, voiceStatusMessage = null) }
    }

    fun clearAttachment() {
        _uiState.update { it.copy(attachedLabel = null, attachedContext = null, isProcessingAttachment = false) }
    }

    fun enqueueActionCard(action: NavinAiPendingAction) {
        _uiState.update { state ->
            state.copy(actionCards = state.actionCards + NavinAiActionCardState(action = action))
        }
    }

    fun markActionCardConfirmed(actionId: String, message: String) {
        _uiState.update { state ->
            state.copy(
                actionCards = state.actionCards.map { card ->
                    if (card.action.id == actionId) {
                        card.copy(status = ActionCardStatus.CONFIRMED, confirmationMessage = message)
                    } else card
                }
            )
        }
    }

    fun dismissActionCard(actionId: String) {
        _uiState.update { state ->
            state.copy(
                actionCards = state.actionCards.map { card ->
                    if (card.action.id == actionId) card.copy(status = ActionCardStatus.DISMISSED) else card
                }
            )
        }
    }

    fun attachPdfFromUri(context: Context, uri: Uri, preferredLanguage: AppLanguage) {
        if (_uiState.value.isProcessingAttachment) return
        _uiState.update {
            it.copy(
                isProcessingAttachment = true,
                attachmentProgress = "Preparing PDF...",
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                val res = PdfTextExtractor.extractFromUri(
                    context = context,
                    uri = uri,
                    enableOcr = _uiState.value.user != null,
                    preferredLanguage = preferredLanguage,
                    onProgress = { stage, _, _ ->
                        _uiState.update { it.copy(attachmentProgress = stage) }
                    }
                )
                when (res) {
                    is PdfExtractionResult.Success -> {
                        val combined = PdfTextExtractor.buildWindowedContext(res.chunks, maxChars = 18_000)
                            .ifBlank { res.fullTextPreview.take(18_000) }
                        _uiState.update {
                            it.copy(
                                isProcessingAttachment = false,
                                attachmentProgress = "",
                                attachedLabel = "PDF: ${res.fileName} (${res.pageCount}p • ${PdfTextExtractor.formatMb(res.fileSizeBytes)})",
                                attachedContext = combined
                            )
                        }
                    }
                    is PdfExtractionResult.NoTextRequiresOcr -> {
                        _uiState.update {
                            it.copy(
                                isProcessingAttachment = false,
                                attachmentProgress = "",
                                errorMessage = res.reason.ifBlank { "Sign in with Google to run OCR on scanned PDF." }
                            )
                        }
                    }
                    is PdfExtractionResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isProcessingAttachment = false,
                                attachmentProgress = "",
                                errorMessage = res.errorMessage.ifBlank { "Unable to read selected PDF." }
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessingAttachment = false,
                        attachmentProgress = "",
                        errorMessage = e.message ?: "PDF reading failed."
                    )
                }
            }
        }
    }

    fun attachImageFromUri(context: Context, uri: Uri, preferredLanguage: AppLanguage) {
        if (_uiState.value.isProcessingAttachment) return
        val label = queryDisplayName(context, uri).ifBlank { "image.jpg" }
        _uiState.update {
            it.copy(
                isProcessingAttachment = true,
                attachmentProgress = "Checking image...",
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                if (_uiState.value.user == null) {
                    _uiState.update {
                        it.copy(
                            isProcessingAttachment = false,
                            attachmentProgress = "",
                            errorMessage = when (preferredLanguage) {
                                AppLanguage.GU -> "ઇમેજ OCR વાંચવા માટે Google થી સાઈન-ઈન કરો."
                                AppLanguage.HI -> "इमेज OCR पढ़ने के लिए Google से साइन-इन करें।"
                                AppLanguage.EN -> "Sign in with Google to extract text from images."
                            }
                        )
                    }
                    return@launch
                }
                val sizeErr = PdfTextExtractor.validateImageSize(context, uri, preferredLanguage)
                if (sizeErr != null) {
                    _uiState.update {
                        it.copy(isProcessingAttachment = false, attachmentProgress = "", errorMessage = sizeErr)
                    }
                    return@launch
                }
                _uiState.update { it.copy(attachmentProgress = "Scanning image (${preferredLanguage.code.uppercase()})...") }
                val bitmap = withContext(Dispatchers.IO) {
                    PdfTextExtractor.decodeBoundedBitmap(context, uri, maxDimensionPx = 1600)
                }
                if (bitmap == null) {
                    _uiState.update {
                        it.copy(
                            isProcessingAttachment = false,
                            attachmentProgress = "",
                            errorMessage = "Unable to decode selected image."
                        )
                    }
                    return@launch
                }
                val ocr = try {
                    GeminiMultilingualOcrClient().recognizePageText(bitmap, 1, preferredLanguage)
                } finally {
                    bitmap.recycle()
                }
                if (ocr.unreadable || ocr.text.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isProcessingAttachment = false,
                            attachmentProgress = "",
                            errorMessage = ocr.errorMessage.ifBlank { "No readable text detected in this image." }
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isProcessingAttachment = false,
                            attachmentProgress = "",
                            attachedLabel = "IMG: $label",
                            attachedContext = ocr.text.take(18_000)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isProcessingAttachment = false, errorMessage = e.message ?: "Image OCR failed.")
                }
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0).orEmpty() else ""
        }.orEmpty()
    }.getOrDefault("")

    fun startNewSession() {
        _uiState.update {
            it.copy(
                activeSessionId = OrchestratorUiState.newSessionId(),
                activeSessionTitle = "",
                messages = emptyList(),
                actionCards = emptyList(),
                attachedLabel = null,
                attachedContext = null,
                isProcessingAttachment = false,
                currentTasks = emptyList(),
                lastRoutingPlan = null,
                lastVerification = null,
                lastModelUsed = null,
                lastFallbackUsed = false,
                errorMessage = null,
                showHistorySheet = false
            )
        }
    }

    fun openSession(session: AgentSessionDoc) {
        val parsedTurns = session.messages.mapNotNull { ChatTurn.fromJsonString(it) }
        _uiState.update {
            it.copy(
                activeSessionId = session.id,
                activeSessionTitle = session.title,
                languagePreference = LanguagePreference.fromWire(session.preferredLanguage),
                messages = parsedTurns,
                currentTasks = emptyList(),
                lastRoutingPlan = null,
                lastVerification = null,
                errorMessage = null,
                showHistorySheet = false
            )
        }
    }

    fun deleteSession(sessionId: String) {
        val uid = _uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteSession(uid, sessionId)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            if (_uiState.value.activeSessionId == sessionId) {
                startNewSession()
            }
        }
    }

    fun sendQuery(
        examTrack: ExamTrack,
        appDefaultLanguage: AppLanguage,
        preferredModelId: String,
        overrideQuery: String? = null
    ) {
        val snapshot = _uiState.value
        val query = (overrideQuery ?: snapshot.draftQuery).trim()
        if ((query.isEmpty() && snapshot.attachedContext.isNullOrBlank()) || snapshot.isExecuting) return

        val effectiveQuery = if (query.isBlank() && !snapshot.attachedContext.isNullOrBlank()) {
            when (appDefaultLanguage) {
                AppLanguage.GU -> "આ જોડેલા દસ્તાવેજનો સારાંશ આપો"
                AppLanguage.HI -> "इस संलग्न दस्तावेज़ का सारांश दें"
                AppLanguage.EN -> "Summarize this attached document"
            }
        } else {
            query
        }

        // Check for deterministic local Study / Smart Recall / To-Do / Focus / Expense / Duty action first
        if (snapshot.attachedContext.isNullOrBlank()) {
            val parsedAction = NavinAiActionParser.parse(effectiveQuery)
            if (parsedAction != null) {
                val userTurn = ChatTurn(role = "user", text = effectiveQuery)
                _uiState.update {
                    it.copy(
                        draftQuery = "",
                        errorMessage = null,
                        messages = it.messages + userTurn,
                        actionCards = it.actionCards + NavinAiActionCardState(action = parsedAction)
                    )
                }
                return
            }
        }

        val uid = snapshot.user?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = when (appDefaultLanguage) {
                        AppLanguage.GU -> "લાઈવ AI જવાબ માટે Google થી સાઈન-ઈન કરો."
                        AppLanguage.HI -> "लाइव AI उत्तर के लिए Google से साइन-इन करें।"
                        AppLanguage.EN -> "Sign in with Google to run live Navin AI queries."
                    }
                )
            }
            return
        }

        val attachLabel = snapshot.attachedLabel
        val attachCtx = snapshot.attachedContext
        val displayUserText = if (!attachLabel.isNullOrBlank()) "[$attachLabel]\n$effectiveQuery" else effectiveQuery
        val engineQuery = if (!attachCtx.isNullOrBlank()) {
            "User Request: $effectiveQuery\n\nAttached Document Content ($attachLabel):\n$attachCtx"
        } else {
            effectiveQuery
        }

        val userTurn = ChatTurn(role = "user", text = displayUserText)
        val priorHistory = snapshot.messages
        val updatedMessagesWithUser = priorHistory + userTurn
        val sessionTitle = snapshot.activeSessionTitle.ifBlank { effectiveQuery.take(60) }

        _uiState.update {
            it.copy(
                draftQuery = "",
                attachedLabel = null,
                attachedContext = null,
                isExecuting = true,
                errorMessage = null,
                activeSessionTitle = sessionTitle,
                messages = updatedMessagesWithUser,
                currentTasks = emptyList()
            )
        }

        viewModelScope.launch {
            try {
                val result = engine.execute(
                    userId = uid,
                    sessionId = snapshot.activeSessionId,
                    query = engineQuery,
                    examTrack = examTrack,
                    languagePreference = snapshot.languagePreference,
                    appDefaultLanguage = appDefaultLanguage,
                    preferredModelId = preferredModelId,
                    conversationHistory = priorHistory,
                    onTaskUpdate = { liveTasks ->
                        _uiState.update { it.copy(currentTasks = liveTasks) }
                    }
                )

                val assistantTurn = ChatTurn(
                    role = "assistant",
                    text = result.finalResponse,
                    intent = result.routingPlan.intent.wireValue,
                    agents = result.routingPlan.selectedAgentIds,
                    verificationPassed = result.verification.passed,
                    warnings = result.verification.warnings
                )

                val finalTurns = updatedMessagesWithUser + assistantTurn
                _uiState.update {
                    it.copy(
                        isExecuting = false,
                        messages = finalTurns,
                        currentTasks = result.taskSnapshots,
                        lastRoutingPlan = result.routingPlan,
                        lastVerification = result.verification,
                        lastModelUsed = result.modelUsed,
                        lastFallbackUsed = result.fallbackUsed,
                        errorMessage = if (result.status == "failed") result.errorMessage else null
                    )
                }

                repository.saveSession(
                    userId = uid,
                    sessionId = snapshot.activeSessionId,
                    title = sessionTitle,
                    examTrackId = examTrack.id,
                    preferredLanguage = snapshot.languagePreference.wireValue,
                    turns = finalTurns
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isExecuting = false,
                        errorMessage = e.message ?: "Orchestrator execution failed."
                    )
                }
            }
        }
    }

    fun clearSpecialistResult(agentId: AgentId) {
        _uiState.update { state ->
            state.copy(specialistStates = state.specialistStates - agentId)
        }
    }

    fun runSpecialistAgent(
        agentId: AgentId,
        prompt: String,
        examTrack: ExamTrack,
        modeLabel: String,
        difficultyLabel: String,
        requestedCount: Int?,
        appDefaultLanguage: AppLanguage,
        preferredModelId: String,
        emptyPromptMessage: String,
        signInRequiredMessage: String
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    specialistStates = state.specialistStates + (
                        agentId to SpecialistExecutionUiState(errorMessage = emptyPromptMessage)
                    )
                )
            }
            return
        }
        val uid = _uiState.value.user?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update { state ->
                state.copy(
                    signInPrompt = signInRequiredMessage,
                    specialistStates = state.specialistStates + (
                        agentId to SpecialistExecutionUiState(errorMessage = signInRequiredMessage)
                    )
                )
            }
            return
        }
        if (_uiState.value.specialistStates[agentId]?.isLoading == true) return

        _uiState.update { state ->
            state.copy(
                specialistStates = state.specialistStates + (
                    agentId to SpecialistExecutionUiState(isLoading = true)
                )
            )
        }

        viewModelScope.launch {
            try {
                val res = engine.executeDirectAgent(
                    userId = uid,
                    agentId = agentId,
                    query = trimmed,
                    examTrack = examTrack,
                    modeLabel = modeLabel,
                    difficultyLabel = difficultyLabel,
                    requestedCount = requestedCount,
                    appDefaultLanguage = appDefaultLanguage,
                    preferredModelId = preferredModelId
                )
                _uiState.update { state ->
                    state.copy(
                        specialistStates = state.specialistStates + (
                            agentId to if (res.success) {
                                SpecialistExecutionUiState(isLoading = false, result = res)
                            } else {
                                SpecialistExecutionUiState(
                                    isLoading = false,
                                    errorMessage = res.errorMessage ?: "AI request failed."
                                )
                            }
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        specialistStates = state.specialistStates + (
                            agentId to SpecialistExecutionUiState(
                                isLoading = false,
                                errorMessage = e.localizedMessage ?: "AI execution failed."
                            )
                        )
                    )
                }
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrchestratorViewModel(context.applicationContext) as T
        }
    }
}
