package com.example.core.recall

import android.content.Context
import android.util.Log
import com.example.core.firebase.FirebaseProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private const val TAG = "RecallFirestoreSync"

/**
 * Per-user Firebase Firestore cloud sync for Smart Recall, Focus Sessions,
 * Timer Presets, and Exam Countdown settings.
 * All operations strictly operate under /users/{uid}/... matching firestore.rules.
 */
class RecallFirestoreSync(private val context: Context) {

    private val db: FirebaseFirestore?
        get() = runCatching { FirebaseProvider.firestore(context) }.getOrNull()

    suspend fun pushRecallItem(userId: String, item: RecallItemEntity): Boolean {
        val firestore = db ?: return false
        return runCatching {
            val payload = hashMapOf(
                "userId" to userId,
                "subject" to item.subject.take(100).ifBlank { "General Studies" },
                "title" to item.title.take(160).ifBlank { "Topic" },
                "pagesCount" to item.pagesCount.coerceIn(0, 5000),
                "estimatedMinutes" to item.estimatedMinutes.coerceIn(1, 600),
                "revisionLevel" to item.revisionLevel.coerceIn(1, 5),
                "nextDueEpochDay" to item.nextDueEpochDay,
                "lastReviewedEpochDay" to item.lastReviewedEpochDay,
                "lastRating" to item.lastRating.take(16),
                "reviewCount" to item.reviewCount.coerceIn(0, 10000),
                "sourceType" to item.sourceType.take(20).ifBlank { "manual" },
                "notes" to item.notes.take(1000),
                "updatedAtMs" to item.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("recall_items").document(item.id)
                .set(payload)
                .await()
            true
        }.onFailure { Log.w(TAG, "pushRecallItem skipped: ${it.message}") }.getOrDefault(false)
    }

    suspend fun deleteRecallItem(userId: String, id: String) {
        val firestore = db ?: return
        runCatching {
            firestore.collection("users").document(userId)
                .collection("recall_items").document(id)
                .delete()
                .await()
        }.onFailure { Log.w(TAG, "deleteRecallItem skipped: ${it.message}") }
    }

    suspend fun pushFocusSession(userId: String, session: FocusSessionEntity): Boolean {
        val firestore = db ?: return false
        return runCatching {
            val payload = hashMapOf(
                "userId" to userId,
                "presetId" to session.presetId.take(128),
                "presetTitle" to session.presetTitle.take(120),
                "category" to session.category.take(60).ifBlank { "Focus" },
                "subject" to session.subject.take(100).ifBlank { "General Studies" },
                "topicId" to session.topicId.take(128),
                "topicTitle" to session.topicTitle.take(160),
                "startedAtMs" to session.startedAtMs,
                "endedAtMs" to session.endedAtMs,
                "durationSeconds" to session.durationSeconds.coerceIn(0, 86400),
                "isBreak" to session.isBreak,
                "dateEpochDay" to session.dateEpochDay,
                "hourOfDay" to session.hourOfDay.coerceIn(0, 23),
                "createdAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("focus_sessions").document(session.id)
                .set(payload)
                .await()
            true
        }.onFailure { Log.w(TAG, "pushFocusSession skipped: ${it.message}") }.getOrDefault(false)
    }

    suspend fun pushTimerPreset(userId: String, preset: TimerPresetEntity): Boolean {
        val firestore = db ?: return false
        return runCatching {
            val payload = hashMapOf(
                "userId" to userId,
                "title" to preset.title.take(120).ifBlank { "Timer" },
                "category" to preset.category.take(60).ifBlank { "Focus" },
                "isCountdown" to preset.isCountdown,
                "durationMinutes" to preset.durationMinutes.coerceIn(1, 300),
                "isPinned" to preset.isPinned,
                "isDefault" to preset.isDefault,
                "sortOrder" to preset.sortOrder.coerceIn(0, 500),
                "updatedAtMs" to preset.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("timer_presets").document(preset.id)
                .set(payload)
                .await()
            true
        }.onFailure { Log.w(TAG, "pushTimerPreset skipped: ${it.message}") }.getOrDefault(false)
    }

    suspend fun deleteTimerPreset(userId: String, id: String) {
        val firestore = db ?: return
        runCatching {
            firestore.collection("users").document(userId)
                .collection("timer_presets").document(id)
                .delete()
                .await()
        }.onFailure { Log.w(TAG, "deleteTimerPreset skipped: ${it.message}") }
    }

    suspend fun pushSettings(userId: String, config: ExamCountdownConfig) {
        val firestore = db ?: return
        runCatching {
            val payload = hashMapOf(
                "userId" to userId,
                "examTitle" to config.examTitle.take(80).ifBlank { "GPSC Exam" },
                "examDateEpochDay" to config.examDateEpochDay,
                "dailyGoalMinutes" to config.dailyGoalMinutes.coerceIn(15, 720),
                "reminderEnabled" to config.reminderEnabled,
                "reminderHour" to config.reminderHour.coerceIn(0, 23),
                "reminderMinute" to config.reminderMinute.coerceIn(0, 59),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("recall_settings").document("config")
                .set(payload)
                .await()
        }.onFailure { Log.w(TAG, "pushSettings skipped: ${it.message}") }
    }

    suspend fun pullAll(userId: String, dao: RecallDao, prefs: RecallPreferences): ExamCountdownConfig? {
        val firestore = db ?: return null
        return runCatching {
            val userRef = firestore.collection("users").document(userId)

            val remoteItems = userRef.collection("recall_items").get().await().documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                RecallItemEntity(
                    id = doc.id,
                    subject = data["subject"] as? String ?: "General Studies",
                    title = data["title"] as? String ?: return@mapNotNull null,
                    pagesCount = (data["pagesCount"] as? Number)?.toInt() ?: 0,
                    estimatedMinutes = (data["estimatedMinutes"] as? Number)?.toInt() ?: 20,
                    revisionLevel = (data["revisionLevel"] as? Number)?.toInt() ?: 1,
                    nextDueEpochDay = (data["nextDueEpochDay"] as? Number)?.toLong() ?: RecallScheduler.todayEpochDay(),
                    lastReviewedEpochDay = (data["lastReviewedEpochDay"] as? Number)?.toLong() ?: 0L,
                    lastRating = data["lastRating"] as? String ?: "",
                    reviewCount = (data["reviewCount"] as? Number)?.toInt() ?: 0,
                    sourceType = data["sourceType"] as? String ?: "manual",
                    notes = data["notes"] as? String ?: "",
                    updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    dirty = false
                )
            }
            if (remoteItems.isNotEmpty()) {
                val localById = dao.getAllRecallItems().associateBy { it.id }
                val merged = remoteItems.filter { r ->
                    val local = localById[r.id]
                    local == null || (!local.dirty && r.updatedAtMs >= local.updatedAtMs)
                }
                if (merged.isNotEmpty()) dao.upsertRecallItems(merged)
            }

            val remoteSessions = userRef.collection("focus_sessions").get().await().documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                FocusSessionEntity(
                    id = doc.id,
                    presetId = data["presetId"] as? String ?: "",
                    presetTitle = data["presetTitle"] as? String ?: "",
                    category = data["category"] as? String ?: "Focus",
                    subject = data["subject"] as? String ?: "General Studies",
                    topicId = data["topicId"] as? String ?: "",
                    topicTitle = data["topicTitle"] as? String ?: "",
                    startedAtMs = (data["startedAtMs"] as? Number)?.toLong() ?: return@mapNotNull null,
                    endedAtMs = (data["endedAtMs"] as? Number)?.toLong() ?: 0L,
                    durationSeconds = (data["durationSeconds"] as? Number)?.toInt() ?: 0,
                    isBreak = data["isBreak"] as? Boolean ?: false,
                    dateEpochDay = (data["dateEpochDay"] as? Number)?.toLong() ?: RecallScheduler.todayEpochDay(),
                    hourOfDay = (data["hourOfDay"] as? Number)?.toInt() ?: 9,
                    dirty = false
                )
            }
            if (remoteSessions.isNotEmpty()) {
                dao.upsertFocusSessions(remoteSessions)
            }

            val remotePresets = userRef.collection("timer_presets").get().await().documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                TimerPresetEntity(
                    id = doc.id,
                    title = data["title"] as? String ?: return@mapNotNull null,
                    category = data["category"] as? String ?: "Focus",
                    isCountdown = data["isCountdown"] as? Boolean ?: false,
                    durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 25,
                    isPinned = data["isPinned"] as? Boolean ?: false,
                    isDefault = data["isDefault"] as? Boolean ?: false,
                    sortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0,
                    updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    dirty = false
                )
            }
            if (remotePresets.isNotEmpty()) {
                dao.upsertTimerPresets(remotePresets)
            }

            // Push any local dirty changes created offline
            dao.getDirtyRecallItems().forEach { item ->
                if (pushRecallItem(userId, item)) dao.markRecallItemSynced(item.id)
            }
            dao.getDirtyFocusSessions().forEach { s ->
                if (pushFocusSession(userId, s)) dao.markFocusSessionSynced(s.id)
            }
            dao.getDirtyTimerPresets().forEach { p ->
                if (pushTimerPreset(userId, p)) dao.markTimerPresetSynced(p.id)
            }

            val settingsDoc = userRef.collection("recall_settings").document("config").get().await()
            val sData = settingsDoc.data
            if (sData != null) {
                val pulled = ExamCountdownConfig(
                    examTitle = sData["examTitle"] as? String ?: "GPSC Exam",
                    examDateEpochDay = (sData["examDateEpochDay"] as? Number)?.toLong() ?: (RecallScheduler.todayEpochDay() + 30L),
                    dailyGoalMinutes = (sData["dailyGoalMinutes"] as? Number)?.toInt() ?: 120,
                    reminderEnabled = sData["reminderEnabled"] as? Boolean ?: false,
                    reminderHour = (sData["reminderHour"] as? Number)?.toInt() ?: 7,
                    reminderMinute = (sData["reminderMinute"] as? Number)?.toInt() ?: 0
                )
                prefs.saveConfig(pulled)
                pulled
            } else {
                prefs.loadConfig()
            }
        }.onFailure {
            Log.w(TAG, "pullAll skipped: ${it.message}")
        }.getOrNull()
    }
}
