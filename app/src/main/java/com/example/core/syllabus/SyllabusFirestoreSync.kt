package com.example.core.syllabus

import android.content.Context
import com.example.core.firebase.FirebaseProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Private per-user offline-first Firestore sync for custom exams, syllabus trees,
 * and nano-topic completion progress under /users/{uid}/...
 */
class SyllabusFirestoreSync(private val context: Context) {

    private fun firestoreOrNull(): FirebaseFirestore? =
        runCatching { FirebaseProvider.firestore(context) }.getOrNull()

    private fun safeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "syl_${System.currentTimeMillis()}" }
    }

    suspend fun pushExam(userId: String, exam: CustomExamEntity): Boolean {
        if (userId.isBlank()) return false
        val db = firestoreOrNull() ?: return false
        return runCatching {
            val data = hashMapOf<String, Any>(
                "userId" to userId,
                "name" to exam.name.take(120),
                "targetEpochDay" to exam.targetEpochDay,
                "description" to exam.description.take(400),
                "isCustom" to exam.isCustom,
                "updatedAtMs" to exam.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("syllabus_exams").document(safeId(exam.id))
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteExam(userId: String, examId: String) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("users").document(userId)
                .collection("syllabus_exams").document(safeId(examId))
                .delete()
                .await()
        }
    }

    suspend fun pushSubject(userId: String, subject: SyllabusSubjectEntity): Boolean {
        if (userId.isBlank()) return false
        val db = firestoreOrNull() ?: return false
        if (subject.topicsJson.length > 60_000) return false
        return runCatching {
            val data = hashMapOf<String, Any>(
                "userId" to userId,
                "examId" to safeId(subject.examId),
                "titleGu" to subject.titleGu.take(180),
                "titleHi" to subject.titleHi.take(180),
                "titleEn" to subject.titleEn.take(180),
                "topicsJson" to subject.topicsJson,
                "sortOrder" to subject.sortOrder,
                "updatedAtMs" to subject.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("syllabus_subjects").document(safeId(subject.id))
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteSubject(userId: String, subjectId: String) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("users").document(userId)
                .collection("syllabus_subjects").document(safeId(subjectId))
                .delete()
                .await()
        }
    }

    suspend fun pushProgress(userId: String, progress: ExamProgressEntity): Boolean {
        if (userId.isBlank()) return false
        val db = firestoreOrNull() ?: return false
        if (progress.completedIdsJson.length > 40_000) return false
        return runCatching {
            val data = hashMapOf<String, Any>(
                "userId" to userId,
                "examId" to safeId(progress.examId),
                "completedIdsJson" to progress.completedIdsJson,
                "updatedAtMs" to progress.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("syllabus_progress").document(safeId(progress.examId))
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteProgress(userId: String, examId: String) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("users").document(userId)
                .collection("syllabus_progress").document(safeId(examId))
                .delete()
                .await()
        }
    }

    suspend fun syncAll(userId: String, dao: SyllabusDao) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return

        // 1. Push local dirty records first
        dao.getDirtyExams().forEach { exam ->
            if (pushExam(userId, exam)) dao.upsertExam(exam.copy(dirty = false))
        }
        dao.getDirtySubjects().forEach { subj ->
            if (pushSubject(userId, subj)) dao.upsertSubject(subj.copy(dirty = false))
        }
        dao.getDirtyProgress().forEach { prog ->
            if (pushProgress(userId, prog)) dao.upsertProgress(prog.copy(dirty = false))
        }

        // 2. Pull remote records (last-write-wins via updatedAtMs)
        runCatching {
            val examSnap = db.collection("users").document(userId)
                .collection("syllabus_exams").get().await()
            for (doc in examSnap.documents) {
                val remoteMs = doc.getLong("updatedAtMs") ?: 0L
                val local = dao.getExamById(doc.id)
                if (local == null || (!local.dirty && remoteMs > local.updatedAtMs)) {
                    dao.upsertExam(
                        CustomExamEntity(
                            id = doc.id,
                            name = doc.getString("name").orEmpty().ifBlank { "Custom Exam" },
                            targetEpochDay = doc.getLong("targetEpochDay") ?: 0L,
                            description = doc.getString("description").orEmpty(),
                            isCustom = doc.getBoolean("isCustom") ?: true,
                            updatedAtMs = remoteMs,
                            dirty = false
                        )
                    )
                }
            }
        }

        runCatching {
            val subjSnap = db.collection("users").document(userId)
                .collection("syllabus_subjects").get().await()
            for (doc in subjSnap.documents) {
                val remoteMs = doc.getLong("updatedAtMs") ?: 0L
                val local = dao.getSubjectById(doc.id)
                if (local == null || (!local.dirty && remoteMs > local.updatedAtMs)) {
                    val gu = doc.getString("titleGu").orEmpty()
                    if (gu.isBlank()) continue
                    dao.upsertSubject(
                        SyllabusSubjectEntity(
                            id = doc.id,
                            examId = doc.getString("examId").orEmpty(),
                            titleGu = gu,
                            titleHi = doc.getString("titleHi").orEmpty().ifBlank { gu },
                            titleEn = doc.getString("titleEn").orEmpty().ifBlank { gu },
                            topicsJson = doc.getString("topicsJson").orEmpty(),
                            sortOrder = (doc.getLong("sortOrder") ?: 0L).toInt(),
                            updatedAtMs = remoteMs,
                            dirty = false
                        )
                    )
                }
            }
        }

        runCatching {
            val progSnap = db.collection("users").document(userId)
                .collection("syllabus_progress").get().await()
            for (doc in progSnap.documents) {
                val examId = doc.getString("examId").orEmpty().ifBlank { doc.id }
                val remoteMs = doc.getLong("updatedAtMs") ?: 0L
                val local = dao.getProgressForExam(examId)
                if (local == null || (!local.dirty && remoteMs > local.updatedAtMs)) {
                    dao.upsertProgress(
                        ExamProgressEntity(
                            examId = examId,
                            completedIdsJson = doc.getString("completedIdsJson").orEmpty(),
                            updatedAtMs = remoteMs,
                            dirty = false
                        )
                    )
                }
            }
        }
    }
}
