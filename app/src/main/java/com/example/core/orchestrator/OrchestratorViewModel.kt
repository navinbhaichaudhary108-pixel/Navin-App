package com.example.core.orchestrator

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.GoogleAuthHelper
import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.specialists.GeminiSearchClient
import com.example.core.specialists.SpecialistsRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val voiceStatusMessage: String? = null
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

    fun startNewSession() {
        _uiState.update {
            it.copy(
                activeSessionId = OrchestratorUiState.newSessionId(),
                activeSessionTitle = "",
                messages = emptyList(),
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
        preferredModelId: String
    ) {
        val snapshot = _uiState.value
        val query = snapshot.draftQuery.trim()
        if (query.isEmpty() || snapshot.isExecuting) return

        val uid = snapshot.user?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Sign in with Google to run live Chief Orchestrator queries and save session history.")
            }
            return
        }

        val userTurn = ChatTurn(role = "user", text = query)
        val priorHistory = snapshot.messages
        val updatedMessagesWithUser = priorHistory + userTurn
        val sessionTitle = snapshot.activeSessionTitle.ifBlank { query.take(60) }

        _uiState.update {
            it.copy(
                draftQuery = "",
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
                    query = query,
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
