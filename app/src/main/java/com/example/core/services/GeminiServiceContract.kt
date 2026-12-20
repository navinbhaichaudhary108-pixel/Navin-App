package com.example.core.services

import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.GeminiModelOption

/**
 * Phase 1 Secure Gemini API Contract for Navin App.
 *
 * - ZERO API keys are hardcoded or bundled inside client code.
 * - Live inference MUST execute server-side (or via App Check protected Phase 2 backend).
 * - Never return fake AI responses when unconfigured.
 */
data class AgentRequestContract(
    val agentId: AgentId,
    val model: GeminiModelOption,
    val language: AppLanguage,
    val prompt: String,
    val modeIndex: Int,
    val difficultyIndex: Int,
    val targetCount: Int
)

sealed interface AgentExecutionResult {
    data object NotConnectedPhase1 : AgentExecutionResult
    data class ReadySchema(val summary: String) : AgentExecutionResult
}

object GeminiServiceContract {
    const val IS_LIVE_CONNECTED = false

    fun checkStatus(): AgentExecutionResult.NotConnectedPhase1 =
        AgentExecutionResult.NotConnectedPhase1
}
