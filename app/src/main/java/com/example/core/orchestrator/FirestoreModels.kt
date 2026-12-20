package com.example.core.orchestrator

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class AgentSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val examTrack: String = "gpsc_1_2",
    val preferredLanguage: String = "gu",
    val status: String = "active",
    val messageCount: Int = 0,
    val lastMessagePreview: String = "",
    val messages: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val agentId: String = "",
    val status: String = "queued",
    val executionMode: String = "sequential",
    val intent: String = "",
    val inputSummary: String = "",
    val outputSummary: String = "",
    val errorMessage: String = "",
    val retryCount: Int = 0,
    val durationMs: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentMemoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memoryType: String = "recent_topic",
    val key: String = "",
    val value: String = "",
    val examTrack: String = "gpsc_1_2",
    val language: String = "gu",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentExecutionLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val intent: String = "",
    val selectedAgents: List<String> = emptyList(),
    val detectedLanguage: String = "gu",
    val responseLanguage: String = "gu",
    val modelUsed: String = "",
    val fallbackUsed: Boolean = false,
    val verificationPassed: Boolean = false,
    val verificationWarnings: List<String> = emptyList(),
    val totalDurationMs: Int = 0,
    val status: String = "success",
    val errorSummary: String = "",
    val createdAt: Timestamp? = null
)

data class ChatTurn(
    val role: String, // "user" | "assistant" | "system"
    val text: String,
    val intent: String = "",
    val agents: List<String> = emptyList(),
    val verificationPassed: Boolean = true,
    val warnings: List<String> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun toJsonString(): String = JSONObject().apply {
        put("role", role)
        put("text", text.take(2500))
        put("intent", intent)
        put("agents", agents.joinToString(","))
        put("verified", verificationPassed)
        put("warnings", warnings.joinToString(" | "))
        put("ts", timestampMs)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): ChatTurn? = runCatching {
            val obj = JSONObject(raw)
            ChatTurn(
                role = obj.optString("role", "assistant"),
                text = obj.optString("text", ""),
                intent = obj.optString("intent", ""),
                agents = obj.optString("agents", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                verificationPassed = obj.optBoolean("verified", true),
                warnings = obj.optString("warnings", "")
                    .split(" | ")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                timestampMs = obj.optLong("ts", 0L)
            )
        }.getOrNull()
    }
}
