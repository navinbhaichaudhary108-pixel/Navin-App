package com.example.core.todo

import android.content.Context
import android.util.Log
import com.example.core.firebase.FirebaseProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val TAG = "TodoFirestoreSync"

/**
 * Per-user Firebase Firestore cloud sync for TodoItemEntity and DailyReflectionEntity.
 * Strictly isolated under /users/{uid}/todo_items and /users/{uid}/todo_reflections.
 */
class TodoFirestoreSync(private val context: Context) {

    private val db: FirebaseFirestore?
        get() = runCatching { FirebaseProvider.firestore(context) }.getOrNull()

    suspend fun pushTodo(userId: String, item: TodoItemEntity): Boolean {
        val firestore = db ?: return false
        return runCatching {
            val payload = hashMapOf(
                "userId" to userId,
                "title" to item.title.take(180).ifBlank { "Task" },
                "notes" to item.notes.take(1200),
                "horizon" to item.horizonEnum.wireValue,
                "timeSlot" to item.timeSlotEnum.wireValue,
                "scheduledTime" to item.scheduledTime.take(16),
                "priority" to item.priorityEnum.wireValue,
                "energyLevel" to item.energyEnum.wireValue,
                "subjectTag" to item.subjectTag.take(100).ifBlank { "General Studies" },
                "category" to item.category.take(40).ifBlank { "Reading" },
                "estimatedMinutes" to item.estimatedMinutes.coerceIn(1, 600),
                "dueDateEpochDay" to item.dueDateEpochDay,
                "reminderTime" to item.reminderTime.take(16),
                "repeatRule" to item.repeatEnum.wireValue,
                "subTasksJson" to item.subTasksJson.take(4000),
                "isTopThree" to item.isTopThree,
                "isCompleted" to item.isCompleted,
                "completedAtMs" to item.completedAtMs,
                "reflectionNote" to item.reflectionNote.take(800),
                "linkedRecallId" to item.linkedRecallId.take(128),
                "updatedAtMs" to item.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("todo_items").document(item.id)
                .set(payload)
                .await()
            true
        }.onFailure { Log.w(TAG, "pushTodo skipped: ${it.message}") }.getOrDefault(false)
    }

    suspend fun deleteTodo(userId: String, id: String) {
        val firestore = db ?: return
        runCatching {
            firestore.collection("users").document(userId)
                .collection("todo_items").document(id)
                .delete()
                .await()
        }.onFailure { Log.w(TAG, "deleteTodo skipped: ${it.message}") }
    }

    suspend fun pushReflection(userId: String, reflection: DailyReflectionEntity): Boolean {
        val firestore = db ?: return false
        return runCatching {
            val docId = "day_${reflection.epochDay}"
            val payload = hashMapOf(
                "userId" to userId,
                "epochDay" to reflection.epochDay,
                "note" to reflection.note.take(1200),
                "updatedAtMs" to reflection.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("todo_reflections").document(docId)
                .set(payload)
                .await()
            true
        }.onFailure { Log.w(TAG, "pushReflection skipped: ${it.message}") }.getOrDefault(false)
    }

    suspend fun pullAll(userId: String, dao: TodoDao) {
        val firestore = db ?: return
        runCatching {
            val userRef = firestore.collection("users").document(userId)

            val remoteTodos = userRef.collection("todo_items").get().await().documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val title = d["title"] as? String ?: return@mapNotNull null
                TodoItemEntity(
                    id = doc.id,
                    title = title,
                    notes = d["notes"] as? String ?: "",
                    horizon = d["horizon"] as? String ?: TodoHorizon.DAILY.wireValue,
                    timeSlot = d["timeSlot"] as? String ?: TodoTimeSlot.ANYTIME.wireValue,
                    scheduledTime = d["scheduledTime"] as? String ?: "",
                    priority = d["priority"] as? String ?: TodoPriority.MEDIUM.wireValue,
                    energyLevel = d["energyLevel"] as? String ?: TodoEnergyLevel.HIGH_FOCUS.wireValue,
                    subjectTag = d["subjectTag"] as? String ?: "General Studies",
                    category = d["category"] as? String ?: "Reading",
                    estimatedMinutes = (d["estimatedMinutes"] as? Number)?.toInt() ?: 30,
                    dueDateEpochDay = (d["dueDateEpochDay"] as? Number)?.toLong() ?: 0L,
                    reminderTime = d["reminderTime"] as? String ?: "",
                    repeatRule = d["repeatRule"] as? String ?: TodoRepeatRule.NONE.wireValue,
                    subTasksJson = d["subTasksJson"] as? String ?: "[]",
                    isTopThree = d["isTopThree"] as? Boolean ?: false,
                    isCompleted = d["isCompleted"] as? Boolean ?: false,
                    completedAtMs = (d["completedAtMs"] as? Number)?.toLong() ?: 0L,
                    reflectionNote = d["reflectionNote"] as? String ?: "",
                    linkedRecallId = d["linkedRecallId"] as? String ?: "",
                    updatedAtMs = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    dirty = false
                )
            }
            if (remoteTodos.isNotEmpty()) {
                val localById = dao.getAllTodos().associateBy { it.id }
                val merged = remoteTodos.filter { r ->
                    val local = localById[r.id]
                    local == null || (!local.dirty && r.updatedAtMs >= local.updatedAtMs)
                }
                if (merged.isNotEmpty()) dao.upsertTodos(merged)
            }

            val remoteReflections = userRef.collection("todo_reflections").get().await().documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val epochDay = (d["epochDay"] as? Number)?.toLong() ?: return@mapNotNull null
                DailyReflectionEntity(
                    epochDay = epochDay,
                    note = d["note"] as? String ?: "",
                    updatedAtMs = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    dirty = false
                )
            }
            if (remoteReflections.isNotEmpty()) {
                dao.upsertReflections(remoteReflections)
            }

            dao.getDirtyTodos().forEach { item ->
                if (pushTodo(userId, item)) dao.markTodoSynced(item.id)
            }
            dao.getDirtyReflections().forEach { ref ->
                if (pushReflection(userId, ref)) dao.markReflectionSynced(ref.epochDay)
            }
        }.onFailure {
            Log.w(TAG, "pullAll skipped: ${it.message}")
        }
    }
}
