package com.example.core.services

import com.example.core.localization.AppLanguage
import com.example.core.model.AgentId
import com.example.core.model.GeminiModelOption

/**
 * Gemini AI Logic service contract for Navin App (Phase 2).
 *
 * - ZERO API keys are hardcoded or bundled inside client code.
 * - Live inference uses Firebase AI Logic (`Firebase.ai`) protected by Firebase App Check.
 * - Never return fake AI responses when unauthenticated or when a specialist is not yet connected.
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
    const val IS_LIVE_CONNECTED = true

    fun checkStatus(): AgentExecutionResult.ReadySchema =
        AgentExecutionResult.ReadySchema("Firebase AI Logic + App Check active for Chief Orchestrator.")
}
