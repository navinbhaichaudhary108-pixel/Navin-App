package com.example.core.pyq

import android.content.Context
import com.example.core.firebase.FirebaseProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Private per-user Firestore sync under /users/{uid}/pyqs/{pyqId}.
 * Local Room DB remains the immediate offline-first source of truth.
 */
class PyqFirestoreSync(private val context: Context) {

    private fun firestoreOrNull(): FirebaseFirestore? =
        runCatching { FirebaseProvider.firestore(context) }.getOrNull()

    private fun safeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "pyq_${System.currentTimeMillis()}" }
    }

    suspend fun pushPyq(userId: String, entity: PyqEntity): Boolean {
        if (userId.isBlank()) return false
        val db = firestoreOrNull() ?: return false
        return runCatching {
            val data = hashMapOf<String, Any>(
                "userId" to userId,
                "examName" to entity.examName.take(100),
                "year" to entity.year,
                "subject" to entity.subject.take(100),
                "topic" to entity.topic.take(140),
                "questionText" to entity.questionText.take(2000),
                "optionsJson" to entity.optionsJson.take(4000),
                "correctOption" to entity.correctOption,
                "explanation" to entity.explanation.take(2000),
                "difficulty" to entity.difficulty,
                "sourceType" to entity.sourceType,
                "contentHash" to entity.contentHash.take(128),
                "updatedAtMs" to entity.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("pyqs").document(safeId(entity.id))
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deletePyq(userId: String, pyqId: String) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("users").document(userId)
                .collection("pyqs").document(safeId(pyqId))
                .delete()
                .await()
        }
    }

    suspend fun syncAll(userId: String, dao: PyqDao) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return

        // 1. Push dirty local records
        dao.getDirty().forEach { local ->
            if (pushPyq(userId, local)) {
                dao.upsert(local.copy(dirty = false))
            }
        }

        // 2. Pull remote records (last-write-wins via updatedAtMs)
        runCatching {
            val snap = db.collection("users").document(userId)
                .collection("pyqs").get().await()
            for (doc in snap.documents) {
                val questionText = doc.getString("questionText").orEmpty().trim()
                if (questionText.length < 5) continue
                val remoteMs = doc.getLong("updatedAtMs") ?: 0L
                val localById = dao.getById(doc.id)
                val hash = doc.getString("contentHash").orEmpty().ifBlank {
                    computePyqContentHash(
                        doc.getString("examName").orEmpty(),
                        (doc.getLong("year") ?: 2024L).toInt(),
                        questionText
                    )
                }
                val localByHash = dao.getByContentHash(hash)
                val existing = localById ?: localByHash
                if (existing == null || (!existing.dirty && remoteMs > existing.updatedAtMs)) {
                    dao.upsert(
                        PyqEntity(
                            id = existing?.id ?: doc.id,
                            examName = doc.getString("examName").orEmpty().ifBlank { "PSI" },
                            year = (doc.getLong("year") ?: 2024L).toInt(),
                            subject = doc.getString("subject").orEmpty().ifBlank { "General Studies" },
                            topic = doc.getString("topic").orEmpty().ifBlank { "General" },
                            questionText = questionText,
                            optionsJson = doc.getString("optionsJson").orEmpty().ifBlank { "[]" },
                            correctOption = doc.getString("correctOption").orEmpty(),
                            explanation = doc.getString("explanation").orEmpty(),
                            difficulty = doc.getString("difficulty").orEmpty().ifBlank { "medium" },
                            sourceType = doc.getString("sourceType").orEmpty().ifBlank { "manual" },
                            contentHash = hash,
                            updatedAtMs = remoteMs,
                            dirty = false
                        )
                    )
                }
            }
        }
    }
}
