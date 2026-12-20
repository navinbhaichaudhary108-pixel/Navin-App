package com.example.core.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.data.PreferencesRepository
import com.example.core.data.StoredPreferences
import com.example.core.localization.AppLanguage
import com.example.core.model.AgentCategory
import com.example.core.model.AgentDraft
import com.example.core.model.AgentId
import com.example.core.model.ExamTrack
import com.example.core.model.FontScaleOption
import com.example.core.model.GeminiModelOption
import com.example.core.model.NavinUiState
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NavinViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NavinUiState())
    val uiState: StateFlow<NavinUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .catch { emit(StoredPreferences()) }
                .collect { stored ->
                _uiState.update { current ->
                    current.copy(
                        language = stored.language,
                        themeMode = stored.themeMode,
                        fontScale = stored.fontScale,
                        examTrack = stored.examTrack,
                        selectedModel = stored.selectedModel,
                        offlineCacheEnabled = stored.offlineCacheEnabled,
                        completedNanoTopics = stored.completedNanoTopics
                    )
                }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language, showLanguageSheet = false) }
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun selectThemeMode(themeMode: ThemeMode) {
        _uiState.update { it.copy(themeMode = themeMode, showThemeSheet = false) }
        viewModelScope.launch { preferencesRepository.setThemeMode(themeMode) }
    }

    fun cycleQuickTheme() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        selectThemeMode(next)
    }

    fun selectFontScale(option: FontScaleOption) {
        _uiState.update { it.copy(fontScale = option) }
        viewModelScope.launch { preferencesRepository.setFontScale(option) }
    }

    fun selectExamTrack(track: ExamTrack) {
        _uiState.update { it.copy(examTrack = track) }
        viewModelScope.launch { preferencesRepository.setExamTrack(track) }
    }

    fun selectGeminiModel(model: GeminiModelOption) {
        _uiState.update { it.copy(selectedModel = model) }
        viewModelScope.launch { preferencesRepository.setSelectedModel(model) }
    }

    fun setOfflineCacheEnabled(enabled: Boolean) {
        _uiState.update { it.copy(offlineCacheEnabled = enabled) }
        viewModelScope.launch { preferencesRepository.setOfflineCacheEnabled(enabled) }
    }

    fun toggleNanoTopic(topicId: String) {
        _uiState.update { current ->
            val updated = if (topicId in current.completedNanoTopics) {
                current.completedNanoTopics - topicId
            } else {
                current.completedNanoTopics + topicId
            }
            current.copy(completedNanoTopics = updated)
        }
        viewModelScope.launch { preferencesRepository.toggleNanoTopic(topicId) }
    }

    fun updateModuleSearch(query: String) {
        _uiState.update { it.copy(moduleSearchQuery = query) }
    }

    fun selectAgentCategory(category: AgentCategory?) {
        _uiState.update { it.copy(selectedAgentCategory = category) }
    }

    fun setLanguageSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showLanguageSheet = visible) }
    }

    fun setThemeSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showThemeSheet = visible) }
    }

    fun setNotificationSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationSheet = visible) }
    }

    fun updateAgentPrompt(agentId: AgentId, prompt: String) {
        _uiState.update { state ->
            val current = state.agentDrafts[agentId] ?: AgentDraft()
            state.copy(agentDrafts = state.agentDrafts + (agentId to current.copy(prompt = prompt, lastValidatedAt = null)))
        }
    }

    fun updateAgentMode(agentId: AgentId, modeIndex: Int) {
        _uiState.update { state ->
            val current = state.agentDrafts[agentId] ?: AgentDraft()
            state.copy(agentDrafts = state.agentDrafts + (agentId to current.copy(selectedOptionIndex = modeIndex)))
        }
    }

    fun updateAgentDifficulty(agentId: AgentId, difficultyIndex: Int) {
        _uiState.update { state ->
            val current = state.agentDrafts[agentId] ?: AgentDraft()
            state.copy(agentDrafts = state.agentDrafts + (agentId to current.copy(selectedDifficultyIndex = difficultyIndex)))
        }
    }

    fun updateAgentCount(agentId: AgentId, count: Int) {
        _uiState.update { state ->
            val current = state.agentDrafts[agentId] ?: AgentDraft()
            state.copy(agentDrafts = state.agentDrafts + (agentId to current.copy(selectedCount = count.coerceIn(5, 100))))
        }
    }

    /**
     * Phase 1 local schema validation only — intentionally does NOT call any fake AI endpoint.
     */
    fun validateAgentDraft(agentId: AgentId) {
        val timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        _uiState.update { state ->
            val current = state.agentDrafts[agentId] ?: AgentDraft()
            val queued = if (current.prompt.isNotBlank()) {
                current.submittedQueries + current.prompt.trim()
            } else {
                current.submittedQueries
            }
            state.copy(
                agentDrafts = state.agentDrafts + (
                    agentId to current.copy(
                        prompt = if (agentId.isOrchestrator && current.prompt.isNotBlank()) "" else current.prompt,
                        submittedQueries = queued.takeLast(5),
                        lastValidatedAt = timestamp
                    )
                )
            )
        }
    }

    class Factory(private val repository: PreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NavinViewModel(repository) as T
        }
    }
}
