package com.example.core.orchestrator

import android.content.Context
import com.example.core.firebase.FirebaseProvider
import com.example.core.firebase.GoogleAuthHelper
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

interface OrchestratorPersistence {
    suspend fun saveSession(
        userId: String,
        sessionId: String,
        title: String,
        examTrackId: String,
        preferredLanguage: String,
        turns: List<ChatTurn>
    ): Result<Unit>

    suspend fun createTask(
        userId: String,
        taskId: String,
        sessionId: String,
        agentId: String,
        executionMode: ExecutionMode,
        intent: String,
        inputSummary: String,
        initialStatus: TaskExecutionStatus
    ): Result<Unit>

    suspend fun updateTask(
        userId: String,
        taskId: String,
        status: TaskExecutionStatus,
        outputSummary: String,
        errorMessage: String,
        retryCount: Int,
        durationMs: Long
    ): Result<Unit>

    suspend fun saveMemory(
        userId: String,
        memoryType: String,
        key: String,
        value: String,
        examTrackId: String,
        languageCode: String
    ): Result<Unit>

    suspend fun loadRecentMemory(userId: String, limit: Int = 8): List<StudentMemoryDoc>

    suspend fun logExecution(
        userId: String,
        sessionId: String,
        intent: String,
        selectedAgents: List<String>,
        detectedLanguage: String,
        responseLanguage: String,
        modelUsed: String,
        fallbackUsed: Boolean,
        verificationPassed: Boolean,
        verificationWarnings: List<String>,
        totalDurationMs: Long,
        status: String,
        errorSummary: String
    ): Result<Unit>
}

class OrchestratorRepository(
    context: Context,
    injectedDb: FirebaseFirestore? = null
) : OrchestratorPersistence {

    private val appContext = context.applicationContext ?: context
    private val db: FirebaseFirestore by lazy {
        injectedDb ?: FirebaseProvider.firestore(appContext)
    }

    private fun requireUid(expectedUserId: String? = null): String {
        val current = GoogleAuthHelper.currentUserId()
            ?: throw IllegalStateException("Google Sign-In is required to access saved AI sessions.")
        if (expectedUserId != null && expectedUserId != current) {
            throw SecurityException("Cross-user access blocked.")
        }
        return current
    }

    private fun sessionsRef(userId: String) =
        db.collection("users").document(userId).collection("agent_sessions")

    private fun tasksRef(userId: String) =
        db.collection("users").document(userId).collection("agent_tasks")

    private fun memoryRef(userId: String) =
        db.collection("users").document(userId).collection("student_memory")

    private fun logsRef(userId: String) =
        db.collection("users").document(userId).collection("agent_execution_logs")

    fun observeSessions(userId: String): Flow<Result<List<AgentSessionDoc>>> = callbackFlow {
        val safeUid = runCatching { requireUid(userId) }.getOrElse {
            trySend(Result.failure(it))
            close()
            return@callbackFlow
        }
        val path = "users/$safeUid/agent_sessions"
        val registration = sessionsRef(safeUid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { mapSession(it) }.orEmpty()
                trySend(Result.success(docs))
            }
        awaitClose { registration.remove() }
    }

    fun observeRecentLogs(userId: String, limit: Int = 15): Flow<Result<List<AgentExecutionLogDoc>>> = callbackFlow {
        val safeUid = runCatching { requireUid(userId) }.getOrElse {
            trySend(Result.failure(it))
            close()
            return@callbackFlow
        }
        val path = "users/$safeUid/agent_execution_logs"
        val registration = logsRef(safeUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { mapLog(it) }.orEmpty()
                trySend(Result.success(docs))
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveSession(
        userId: String,
        sessionId: String,
        title: String,
        examTrackId: String,
        preferredLanguage: String,
        turns: List<ChatTurn>
    ): Result<Unit> {
        val path = "users/$userId/agent_sessions/$sessionId"
        return try {
            val uid = requireUid(userId)
            val safeId = sanitizeId(sessionId)
            val docRef = sessionsRef(uid).document(safeId)
            val existing = docRef.get().await()
            val boundedTurns = turns.takeLast(50).map { it.toJsonString() }
            val preview = turns.lastOrNull()?.text.orEmpty().take(400)
            val safeTitle = title.trim().ifBlank { "Study Session" }.take(120)

            if (existing.exists()) {
                val updateData = mapOf<String, Any?>(
                    "title" to safeTitle,
                    "examTrack" to examTrackId,
                    "preferredLanguage" to preferredLanguage,
                    "status" to "active",
                    "messageCount" to turns.size.coerceAtMost(2000),
                    "lastMessagePreview" to preview,
                    "messages" to boundedTurns,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateData).await()
            } else {
                val createData = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to safeTitle,
                    "examTrack" to examTrackId,
                    "preferredLanguage" to preferredLanguage,
                    "status" to "active",
                    "messageCount" to turns.size.coerceAtMost(2000),
                    "lastMessagePreview" to preview,
                    "messages" to boundedTurns,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createData).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun createTask(
        userId: String,
        taskId: String,
        sessionId: String,
        agentId: String,
        executionMode: ExecutionMode,
        intent: String,
        inputSummary: String,
        initialStatus: TaskExecutionStatus
    ): Result<Unit> {
        val path = "users/$userId/agent_tasks/$taskId"
        return try {
            val uid = requireUid(userId)
            val safeId = sanitizeId(taskId)
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "sessionId" to sanitizeId(sessionId),
                "agentId" to agentId,
                "status" to initialStatus.wireValue,
                "executionMode" to executionMode.wireValue,
                "intent" to intent.take(100),
                "inputSummary" to inputSummary.take(500),
                "outputSummary" to "",
                "errorMessage" to "",
                "retryCount" to 0,
                "durationMs" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            tasksRef(uid).document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateTask(
        userId: String,
        taskId: String,
        status: TaskExecutionStatus,
        outputSummary: String,
        errorMessage: String,
        retryCount: Int,
        durationMs: Long
    ): Result<Unit> {
        val path = "users/$userId/agent_tasks/$taskId"
        return try {
            val uid = requireUid(userId)
            val safeId = sanitizeId(taskId)
            val updates = mapOf<String, Any?>(
                "status" to status.wireValue,
                "outputSummary" to outputSummary.take(4000),
                "errorMessage" to errorMessage.take(500),
                "retryCount" to retryCount.coerceIn(0, 5),
                "durationMs" to durationMs.toInt().coerceIn(0, 600_000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            tasksRef(uid).document(safeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveMemory(
        userId: String,
        memoryType: String,
        key: String,
        value: String,
        examTrackId: String,
        languageCode: String
    ): Result<Unit> {
        val memId = sanitizeId("${memoryType}_$key").take(80)
        val path = "users/$userId/student_memory/$memId"
        return try {
            val uid = requireUid(userId)
            val docRef = memoryRef(uid).document(memId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf<String, Any?>(
                    "value" to value.take(1000),
                    "examTrack" to examTrackId,
                    "language" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val create = mapOf<String, Any?>(
                    "userId" to uid,
                    "memoryType" to memoryType,
                    "key" to key.take(80),
                    "value" to value.take(1000),
                    "examTrack" to examTrackId,
                    "language" to languageCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(create).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun loadRecentMemory(userId: String, limit: Int): List<StudentMemoryDoc> {
        val path = "users/$userId/student_memory"
        return try {
            val uid = requireUid(userId)
            val snapshot = memoryRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            snapshot.documents.mapNotNull { mapMemory(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    override suspend fun logExecution(
        userId: String,
        sessionId: String,
        intent: String,
        selectedAgents: List<String>,
        detectedLanguage: String,
        responseLanguage: String,
        modelUsed: String,
        fallbackUsed: Boolean,
        verificationPassed: Boolean,
        verificationWarnings: List<String>,
        totalDurationMs: Long,
        status: String,
        errorSummary: String
    ): Result<Unit> {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/agent_execution_logs/$logId"
        return try {
            val uid = requireUid(userId)
            val data = mapOf<String, Any?>(
                "userId" to uid,
                "sessionId" to sanitizeId(sessionId),
                "intent" to intent.take(100),
                "selectedAgents" to selectedAgents.take(10),
                "detectedLanguage" to detectedLanguage,
                "responseLanguage" to responseLanguage,
                "modelUsed" to modelUsed.take(80),
                "fallbackUsed" to fallbackUsed,
                "verificationPassed" to verificationPassed,
                "verificationWarnings" to verificationWarnings.take(10),
                "totalDurationMs" to totalDurationMs.toInt().coerceIn(0, 600_000),
                "status" to status,
                "errorSummary" to errorSummary.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            logsRef(uid).document(logId).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/agent_sessions/$sessionId"
        return try {
            val uid = requireUid(userId)
            sessionsRef(uid).document(sanitizeId(sessionId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val path = "users/$userId/student_memory/$memoryId"
        return try {
            val uid = requireUid(userId)
            memoryRef(uid).document(sanitizeId(memoryId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun mapSession(doc: DocumentSnapshot): AgentSessionDoc? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return AgentSessionDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            title = data["title"] as? String ?: "",
            examTrack = data["examTrack"] as? String ?: "gpsc_1_2",
            preferredLanguage = data["preferredLanguage"] as? String ?: "gu",
            status = data["status"] as? String ?: "active",
            messageCount = (data["messageCount"] as? Number)?.toInt() ?: 0,
            lastMessagePreview = data["lastMessagePreview"] as? String ?: "",
            messages = (data["messages"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
            createdAt = data["createdAt"] as? com.google.firebase.Timestamp,
            updatedAt = data["updatedAt"] as? com.google.firebase.Timestamp
        )
    }

    private fun mapMemory(doc: DocumentSnapshot): StudentMemoryDoc? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return StudentMemoryDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            memoryType = data["memoryType"] as? String ?: "recent_topic",
            key = data["key"] as? String ?: "",
            value = data["value"] as? String ?: "",
            examTrack = data["examTrack"] as? String ?: "gpsc_1_2",
            language = data["language"] as? String ?: "gu",
            createdAt = data["createdAt"] as? com.google.firebase.Timestamp,
            updatedAt = data["updatedAt"] as? com.google.firebase.Timestamp
        )
    }

    private fun mapLog(doc: DocumentSnapshot): AgentExecutionLogDoc? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return AgentExecutionLogDoc(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            sessionId = data["sessionId"] as? String ?: "",
            intent = data["intent"] as? String ?: "",
            selectedAgents = (data["selectedAgents"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
            detectedLanguage = data["detectedLanguage"] as? String ?: "gu",
            responseLanguage = data["responseLanguage"] as? String ?: "gu",
            modelUsed = data["modelUsed"] as? String ?: "",
            fallbackUsed = data["fallbackUsed"] as? Boolean ?: false,
            verificationPassed = data["verificationPassed"] as? Boolean ?: false,
            verificationWarnings = (data["verificationWarnings"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
            totalDurationMs = (data["totalDurationMs"] as? Number)?.toInt() ?: 0,
            status = data["status"] as? String ?: "success",
            errorSummary = data["errorSummary"] as? String ?: "",
            createdAt = data["createdAt"] as? com.google.firebase.Timestamp
        )
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "id_${System.currentTimeMillis()}" }.take(128)
}
