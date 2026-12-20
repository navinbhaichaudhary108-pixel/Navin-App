package com.example.core.specialists

import android.content.Context
import com.example.core.firebase.FirebaseProvider
import com.example.core.firebase.GoogleAuthHelper
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.net.URI
import java.util.UUID

/**
 * User-isolated Firestore repository managing all 11 Phase 3 specialist collections.
 * Every operation uses the provisioned named Firestore database and strict user scoping.
 */
class SpecialistsRepository(
    context: Context,
    injectedDb: FirebaseFirestore? = null
) {

    private val appContext = context.applicationContext ?: context
    private val db: FirebaseFirestore by lazy {
        injectedDb ?: FirebaseProvider.firestore(appContext)
    }

    private fun requireUid(expectedUserId: String? = null): String {
        val current = GoogleAuthHelper.currentUserId()
            ?: throw IllegalStateException("Google Sign-In required to access saved study data.")
        if (expectedUserId != null && expectedUserId != current) {
            throw SecurityException("Cross-user access blocked.")
        }
        return current
    }

    private fun userCol(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "id_${UUID.randomUUID().toString().take(8)}" }.take(128)

    // ==================== PYQ ====================

    suspend fun savePyqSourceAndQuestions(
        userId: String,
        sourceTitle: String,
        examTrackId: String,
        year: Int,
        documentId: String,
        sourceRef: String,
        verifiedSource: Boolean,
        questions: List<PyqQuestionDoc>
    ): Result<Pair<Int, Int>> { // importedCount to skippedDuplicates
        val sourceId = safeId(DeduplicationHash.docId("pyqsrc", "$sourceTitle|$examTrackId|$year|$sourceRef"))
        val path = "users/$userId/pyq_sources/$sourceId"
        return try {
            val uid = requireUid(userId)
            val existingHashes = loadPyqHashes(uid)
            var imported = 0
            var duplicates = 0
            val uniqueQuestions = questions.filter { q ->
                val h = q.contentHash.ifBlank { DeduplicationHash.sha256(q.questionText) }
                if (existingHashes.contains(h)) {
                    duplicates++
                    false
                } else {
                    existingHashes.add(h)
                    true
                }
            }

            if (!userCol(uid, "pyq_sources").document(sourceId).get().await().exists()) {
                val srcData = mapOf(
                    "userId" to uid,
                    "title" to sourceTitle.take(160),
                    "examTrack" to examTrackId,
                    "year" to year.coerceIn(1950, 2035),
                    "documentId" to documentId.take(128),
                    "sourceRef" to sourceRef.take(300),
                    "questionCount" to uniqueQuestions.size.coerceIn(0, 500),
                    "verifiedSource" to verifiedSource,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                userCol(uid, "pyq_sources").document(sourceId).set(srcData).await()
            }

            uniqueQuestions.forEach { q ->
                val hash = q.contentHash.ifBlank { DeduplicationHash.sha256(q.questionText) }
                val qId = safeId("pyq_${hash.take(20)}")
                val payload = mapOf(
                    "userId" to uid,
                    "sourceId" to sourceId,
                    "examTrack" to examTrackId,
                    "year" to q.year.coerceIn(0, 2035),
                    "subject" to q.subject.ifBlank { "General Studies" }.take(100),
                    "topic" to q.topic.take(120),
                    "questionText" to q.questionText.take(2000),
                    "options" to q.options.take(4),
                    "correctOption" to q.correctOption.take(1),
                    "explanation" to q.explanation.take(2000),
                    "originType" to q.originType,
                    "contentHash" to hash,
                    "language" to q.language,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userCol(uid, "pyq_questions").document(qId).set(payload).await()
                imported++
            }
            Result.success(imported to duplicates)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadPyqQuestions(userId: String, examTrackId: String? = null): List<PyqQuestionDoc> {
        val path = "users/$userId/pyq_questions"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "pyq_questions").limit(200).get().await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                val track = d["examTrack"] as? String ?: "gpsc_1_2"
                if (examTrackId != null && track != examTrackId) return@mapNotNull null
                PyqQuestionDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    sourceId = d["sourceId"] as? String ?: "",
                    examTrack = track,
                    year = (d["year"] as? Number)?.toInt() ?: 0,
                    subject = d["subject"] as? String ?: "General Studies",
                    topic = d["topic"] as? String ?: "",
                    questionText = d["questionText"] as? String ?: "",
                    options = (d["options"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
                    correctOption = d["correctOption"] as? String ?: "",
                    explanation = d["explanation"] as? String ?: "",
                    originType = d["originType"] as? String ?: "verified_pyq",
                    contentHash = d["contentHash"] as? String ?: "",
                    language = d["language"] as? String ?: "gu"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun updatePyqQuestion(
        userId: String,
        questionId: String,
        subject: String,
        topic: String,
        correctOption: String,
        explanation: String
    ): Result<Unit> {
        val safeDocId = safeId(questionId)
        val path = "users/$userId/pyq_questions/$safeDocId"
        return try {
            val uid = requireUid(userId)
            val ans = correctOption.trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: ""
            userCol(uid, "pyq_questions").document(safeDocId).update(
                mapOf(
                    "subject" to subject.ifBlank { "General Studies" }.take(100),
                    "topic" to topic.take(120),
                    "correctOption" to ans,
                    "explanation" to explanation.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun loadPyqHashes(uid: String): MutableSet<String> =
        loadPyqQuestions(uid).map { it.contentHash }.toMutableSet()

    // ==================== CURRENT AFFAIRS ====================

    suspend fun saveCurrentAffairsItems(
        userId: String,
        items: List<CurrentAffairsItemDoc>,
        sources: List<GroundedSource>,
        fetchDateIso: String
    ): Result<Pair<Int, Int>> { // saved to skippedDuplicates
        val path = "users/$userId/current_affairs"
        return try {
            val uid = requireUid(userId)
            val existingHashes = loadCurrentAffairs(uid).map { it.contentHash }.toMutableSet()
            var saved = 0
            var skipped = 0

            items.forEach { item ->
                val hash = item.contentHash.ifBlank { DeduplicationHash.sha256("${item.title}|${item.sourceUrl}") }
                if (!existingHashes.add(hash)) {
                    skipped++
                } else {
                    val docId = safeId("ca_${hash.take(20)}")
                    val payload = mapOf(
                        "userId" to uid,
                        "title" to item.title.take(240),
                        "summary" to item.summary.take(2500),
                        "category" to item.category,
                        "region" to item.region.take(80),
                        "examTrack" to item.examTrack,
                        "language" to item.language,
                        "publishedDate" to item.publishedDate.take(40),
                        "sourceUrl" to item.sourceUrl.take(600),
                        "sourceTitle" to item.sourceTitle.take(180),
                        "outdated" to item.outdated,
                        "staticGkLinks" to item.staticGkLinks.take(10),
                        "contentHash" to hash,
                        "verifiedGrounded" to item.verifiedGrounded,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    userCol(uid, "current_affairs").document(docId).set(payload).await()
                    saved++
                }
            }

            sources.distinctBy { it.url }.take(15).forEach { src ->
                val srcId = safeId(DeduplicationHash.docId("casrc", src.url))
                val domain = runCatching { URI(src.url).host ?: "web" }.getOrDefault("web").take(120)
                val ref = userCol(uid, "current_affairs_sources").document(srcId)
                val existingDoc = ref.get().await()
                if (existingDoc.exists()) {
                    val nextCount = ((existingDoc.getLong("itemCount") ?: 0L).toInt() + 1).coerceIn(1, 5000)
                    ref.update(mapOf("lastFetchedDate" to fetchDateIso.take(40), "itemCount" to nextCount)).await()
                } else {
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "title" to src.title.take(180),
                            "url" to src.url.take(600),
                            "domain" to domain.ifBlank { "web" },
                            "lastFetchedDate" to fetchDateIso.take(40),
                            "itemCount" to 1,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(saved to skipped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadCurrentAffairs(userId: String, limit: Int = 50): List<CurrentAffairsItemDoc> {
        val path = "users/$userId/current_affairs"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "current_affairs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CurrentAffairsItemDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    title = d["title"] as? String ?: "",
                    summary = d["summary"] as? String ?: "",
                    category = d["category"] as? String ?: "general",
                    region = d["region"] as? String ?: "",
                    examTrack = d["examTrack"] as? String ?: "gpsc_1_2",
                    language = d["language"] as? String ?: "gu",
                    publishedDate = d["publishedDate"] as? String ?: "",
                    sourceUrl = d["sourceUrl"] as? String ?: "",
                    sourceTitle = d["sourceTitle"] as? String ?: "",
                    outdated = d["outdated"] as? Boolean ?: false,
                    staticGkLinks = (d["staticGkLinks"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
                    contentHash = d["contentHash"] as? String ?: "",
                    verifiedGrounded = d["verifiedGrounded"] as? Boolean ?: false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    // ==================== MOCK TESTS, ATTEMPTS, ANSWERS ====================

    suspend fun saveMockTest(userId: String, test: MockTestDoc): Result<String> {
        val testId = safeId(test.id.ifBlank { "mock_${UUID.randomUUID().toString().replace("-", "").take(14)}" })
        val path = "users/$userId/mock_tests/$testId"
        return try {
            val uid = requireUid(userId)
            userCol(uid, "mock_tests").document(testId).set(
                mapOf(
                    "userId" to uid,
                    "title" to test.title.take(160),
                    "examTrack" to test.examTrack,
                    "questionCount" to test.questions.size.coerceIn(1, 100),
                    "difficulty" to test.difficulty,
                    "durationMinutes" to test.durationMinutes.coerceIn(1, 300),
                    "positiveMarks" to test.positiveMarks,
                    "negativeMarks" to test.negativeMarks,
                    "language" to test.language,
                    "questions" to test.questions.take(100),
                    "status" to "ready",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(testId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun loadMockTests(userId: String, limit: Int = 20): List<MockTestDoc> {
        val path = "users/$userId/mock_tests"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "mock_tests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                MockTestDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    title = d["title"] as? String ?: "",
                    examTrack = d["examTrack"] as? String ?: "gpsc_1_2",
                    questionCount = (d["questionCount"] as? Number)?.toInt() ?: 25,
                    difficulty = d["difficulty"] as? String ?: "medium",
                    durationMinutes = (d["durationMinutes"] as? Number)?.toInt() ?: 30,
                    positiveMarks = (d["positiveMarks"] as? Number)?.toDouble() ?: 1.0,
                    negativeMarks = (d["negativeMarks"] as? Number)?.toDouble() ?: 0.3,
                    language = d["language"] as? String ?: "gu",
                    questions = (d["questions"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
                    status = d["status"] as? String ?: "ready"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun saveCompletedAttemptAndAnswers(
        userId: String,
        attempt: TestAttemptDoc,
        answers: List<TestAnswerDoc>
    ): Result<String> {
        val attemptId = safeId(attempt.id.ifBlank { "att_${UUID.randomUUID().toString().replace("-", "").take(14)}" })
        val path = "users/$userId/test_attempts/$attemptId"
        return try {
            val uid = requireUid(userId)
            userCol(uid, "test_attempts").document(attemptId).set(
                mapOf(
                    "userId" to uid,
                    "testId" to safeId(attempt.testId),
                    "testTitle" to attempt.testTitle.take(160),
                    "examTrack" to attempt.examTrack,
                    "status" to "submitted",
                    "totalQuestions" to attempt.totalQuestions.coerceIn(1, 100),
                    "answeredCount" to attempt.answeredCount.coerceIn(0, 100),
                    "correctCount" to attempt.correctCount.coerceIn(0, 100),
                    "wrongCount" to attempt.wrongCount.coerceIn(0, 100),
                    "skippedCount" to attempt.skippedCount.coerceIn(0, 100),
                    "rawScore" to attempt.rawScore,
                    "maxScore" to attempt.maxScore.coerceAtLeast(1.0),
                    "accuracyPercent" to attempt.accuracyPercent.coerceIn(0.0, 100.0),
                    "totalTimeSeconds" to attempt.totalTimeSeconds.coerceIn(0, 36000),
                    "startedAtMs" to attempt.startedAtMs,
                    "completedAtMs" to attempt.completedAtMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            answers.take(100).forEach { ans ->
                val ansId = safeId("${attemptId}_q${ans.questionIndex}")
                userCol(uid, "test_answers").document(ansId).set(
                    mapOf(
                        "userId" to uid,
                        "attemptId" to attemptId,
                        "testId" to safeId(ans.testId),
                        "questionIndex" to ans.questionIndex.coerceIn(0, 99),
                        "subject" to ans.subject.ifBlank { "General Studies" }.take(100),
                        "topic" to ans.topic.take(120),
                        "selectedOption" to ans.selectedOption.take(1),
                        "correctOption" to ans.correctOption.take(1).ifBlank { "A" },
                        "resultStatus" to ans.resultStatus,
                        "timeSpentSeconds" to ans.timeSpentSeconds.coerceIn(0, 7200),
                        "markedForReview" to ans.markedForReview,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(attemptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadTestAttempts(userId: String, limit: Int = 50): List<TestAttemptDoc> {
        val path = "users/$userId/test_attempts"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "test_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                TestAttemptDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    testId = d["testId"] as? String ?: "",
                    testTitle = d["testTitle"] as? String ?: "",
                    examTrack = d["examTrack"] as? String ?: "gpsc_1_2",
                    status = d["status"] as? String ?: "submitted",
                    totalQuestions = (d["totalQuestions"] as? Number)?.toInt() ?: 0,
                    answeredCount = (d["answeredCount"] as? Number)?.toInt() ?: 0,
                    correctCount = (d["correctCount"] as? Number)?.toInt() ?: 0,
                    wrongCount = (d["wrongCount"] as? Number)?.toInt() ?: 0,
                    skippedCount = (d["skippedCount"] as? Number)?.toInt() ?: 0,
                    rawScore = (d["rawScore"] as? Number)?.toDouble() ?: 0.0,
                    maxScore = (d["maxScore"] as? Number)?.toDouble() ?: 1.0,
                    accuracyPercent = (d["accuracyPercent"] as? Number)?.toDouble() ?: 0.0,
                    totalTimeSeconds = (d["totalTimeSeconds"] as? Number)?.toInt() ?: 0,
                    startedAtMs = (d["startedAtMs"] as? Number)?.toLong() ?: 0L,
                    completedAtMs = (d["completedAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun loadTestAnswers(userId: String, limit: Int = 500): List<TestAnswerDoc> {
        val path = "users/$userId/test_answers"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "test_answers").limit(limit.toLong()).get().await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                TestAnswerDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    attemptId = d["attemptId"] as? String ?: "",
                    testId = d["testId"] as? String ?: "",
                    questionIndex = (d["questionIndex"] as? Number)?.toInt() ?: 0,
                    subject = d["subject"] as? String ?: "General Studies",
                    topic = d["topic"] as? String ?: "",
                    selectedOption = d["selectedOption"] as? String ?: "",
                    correctOption = d["correctOption"] as? String ?: "A",
                    resultStatus = d["resultStatus"] as? String ?: "skipped",
                    timeSpentSeconds = (d["timeSpentSeconds"] as? Number)?.toInt() ?: 0,
                    markedForReview = d["markedForReview"] as? Boolean ?: false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    // ==================== ANALYTICS ====================

    suspend fun savePerformanceReport(userId: String, report: PerformanceReportDoc): Result<String> {
        val repId = safeId("rep_${report.periodType}_${UUID.randomUUID().toString().replace("-", "").take(10)}")
        val path = "users/$userId/performance_reports/$repId"
        return try {
            val uid = requireUid(userId)
            userCol(uid, "performance_reports").document(repId).set(
                mapOf(
                    "userId" to uid,
                    "periodType" to report.periodType,
                    "examTrack" to report.examTrack,
                    "attemptsAnalyzed" to report.attemptsAnalyzed,
                    "overallAccuracy" to report.overallAccuracy.coerceIn(0.0, 100.0),
                    "avgSecondsPerQuestion" to report.avgSecondsPerQuestion.coerceIn(0.0, 3600.0),
                    "weakTopics" to report.weakTopics.take(20),
                    "strongTopics" to report.strongTopics.take(20),
                    "recommendedRevision" to report.recommendedRevision.take(20),
                    "subjectBreakdown" to report.subjectBreakdown.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(repId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== KNOWLEDGE BASE ====================

    suspend fun saveKnowledgeDocumentAndChunks(
        userId: String,
        title: String,
        fileName: String,
        subject: String,
        topic: String,
        languageCode: String,
        extraction: PdfExtractionResult
    ): Result<KnowledgeDocumentDoc> {
        return try {
            val uid = requireUid(userId)
            when (extraction) {
                is PdfExtractionResult.Failure -> {
                    val docId = safeId("doc_err_${UUID.randomUUID().toString().replace("-", "").take(10)}")
                    val hash = DeduplicationHash.sha256("$fileName|failed|${System.currentTimeMillis()}")
                    val doc = KnowledgeDocumentDoc(
                        id = docId,
                        userId = uid,
                        title = title.take(160),
                        fileName = fileName.take(200),
                        subject = subject.take(100),
                        topic = topic.take(120),
                        pageCount = 0,
                        chunkCount = 0,
                        fileSizeBytes = 0L,
                        language = languageCode,
                        processingStatus = "failed",
                        errorMessage = extraction.errorMessage.take(500),
                        contentHash = hash
                    )
                    userCol(uid, "knowledge_documents").document(docId).set(knowledgeDocMap(uid, doc)).await()
                    Result.success(doc)
                }
                is PdfExtractionResult.NoTextRequiresOcr -> {
                    val hash = DeduplicationHash.sha256("$fileName|notext|${extraction.pageCount}")
                    val docId = safeId("doc_${hash.take(18)}")
                    val doc = KnowledgeDocumentDoc(
                        id = docId,
                        userId = uid,
                        title = title.take(160),
                        fileName = extraction.fileName.take(200),
                        subject = subject.take(100),
                        topic = topic.take(120),
                        pageCount = extraction.pageCount,
                        chunkCount = 0,
                        fileSizeBytes = extraction.fileSizeBytes,
                        language = languageCode,
                        processingStatus = "no_text_ocr_required",
                        errorMessage = extraction.reason.take(500),
                        contentHash = hash
                    )
                    userCol(uid, "knowledge_documents").document(docId).set(knowledgeDocMap(uid, doc)).await()
                    Result.success(doc)
                }
                is PdfExtractionResult.Success -> {
                    val docId = safeId("doc_${extraction.contentHash.take(20)}")
                    val ref = userCol(uid, "knowledge_documents").document(docId)
                    val existing = ref.get().await()
                    if (existing.exists() && existing.getString("processingStatus") == "processed") {
                        return Result.success(
                            KnowledgeDocumentDoc(
                                id = docId,
                                userId = uid,
                                title = existing.getString("title") ?: title,
                                fileName = existing.getString("fileName") ?: extraction.fileName,
                                subject = existing.getString("subject") ?: subject,
                                topic = existing.getString("topic") ?: topic,
                                pageCount = (existing.getLong("pageCount") ?: 0L).toInt(),
                                chunkCount = (existing.getLong("chunkCount") ?: 0L).toInt(),
                                fileSizeBytes = existing.getLong("fileSizeBytes") ?: 0L,
                                language = existing.getString("language") ?: languageCode,
                                processingStatus = "processed",
                                contentHash = extraction.contentHash
                            )
                        )
                    }
                    // Write chunks first so we never mark processed before chunks succeed
                    val boundedChunks = extraction.chunks.take(120)
                    boundedChunks.forEach { ch ->
                        val chId = safeId("${docId}_p${ch.pageNumber}_c${ch.chunkIndex}")
                        userCol(uid, "knowledge_chunks").document(chId).set(
                            mapOf(
                                "userId" to uid,
                                "documentId" to docId,
                                "subject" to subject.ifBlank { "General Studies" }.take(100),
                                "topic" to topic.take(120),
                                "pageNumber" to ch.pageNumber.coerceIn(1, 2000),
                                "chunkIndex" to ch.chunkIndex.coerceIn(0, 5000),
                                "text" to ch.text.take(6000),
                                "language" to languageCode,
                                "tokenEstimate" to ch.tokenEstimate.coerceIn(0, 4000),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    val notes = buildList {
                        if (extraction.ocrPagesUsed.isNotEmpty()) {
                            add("OCR used on page(s): ${extraction.ocrPagesUsed.joinToString(", ")}")
                        }
                        if (extraction.unreadablePages.isNotEmpty()) {
                            add("Unreadable/blank page(s): ${extraction.unreadablePages.take(20).joinToString(", ")}")
                        }
                    }.joinToString(" | ").take(500)
                    val doc = KnowledgeDocumentDoc(
                        id = docId,
                        userId = uid,
                        title = title.ifBlank { extraction.metadata.title }.ifBlank { extraction.fileName }.take(160),
                        fileName = extraction.fileName.take(200),
                        subject = subject.ifBlank { extraction.metadata.subject }.ifBlank { "General Studies" }.take(100),
                        topic = topic.take(120),
                        pageCount = extraction.pageCount,
                        chunkCount = boundedChunks.size,
                        fileSizeBytes = extraction.fileSizeBytes,
                        language = languageCode,
                        processingStatus = "processed",
                        errorMessage = notes,
                        contentHash = extraction.contentHash
                    )
                    ref.set(knowledgeDocMap(uid, doc)).await()
                    Result.success(doc)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/knowledge_documents")
            Result.failure(e)
        }
    }

    private fun knowledgeDocMap(uid: String, doc: KnowledgeDocumentDoc): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to doc.title,
        "fileName" to doc.fileName,
        "subject" to doc.subject,
        "topic" to doc.topic,
        "pageCount" to doc.pageCount,
        "chunkCount" to doc.chunkCount,
        "fileSizeBytes" to doc.fileSizeBytes,
        "language" to doc.language,
        "processingStatus" to doc.processingStatus,
        "errorMessage" to doc.errorMessage,
        "contentHash" to doc.contentHash,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    suspend fun loadKnowledgeDocuments(userId: String): List<KnowledgeDocumentDoc> {
        val path = "users/$userId/knowledge_documents"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "knowledge_documents")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                KnowledgeDocumentDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    title = d["title"] as? String ?: "",
                    fileName = d["fileName"] as? String ?: "",
                    subject = d["subject"] as? String ?: "General Studies",
                    topic = d["topic"] as? String ?: "",
                    pageCount = (d["pageCount"] as? Number)?.toInt() ?: 0,
                    chunkCount = (d["chunkCount"] as? Number)?.toInt() ?: 0,
                    fileSizeBytes = (d["fileSizeBytes"] as? Number)?.toLong() ?: 0L,
                    language = d["language"] as? String ?: "en",
                    processingStatus = d["processingStatus"] as? String ?: "pending",
                    errorMessage = d["errorMessage"] as? String ?: "",
                    contentHash = d["contentHash"] as? String ?: ""
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun loadKnowledgeChunks(userId: String, documentId: String? = null, limit: Int = 150): List<KnowledgeChunkDoc> {
        val path = "users/$userId/knowledge_chunks"
        return try {
            val uid = requireUid(userId)
            val base = userCol(uid, "knowledge_chunks")
            val snap = if (documentId.isNullOrBlank()) {
                base.limit(limit.toLong()).get().await()
            } else {
                base.whereEqualTo("documentId", safeId(documentId)).limit(limit.toLong()).get().await()
            }
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                KnowledgeChunkDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    documentId = d["documentId"] as? String ?: "",
                    subject = d["subject"] as? String ?: "General Studies",
                    topic = d["topic"] as? String ?: "",
                    pageNumber = (d["pageNumber"] as? Number)?.toInt() ?: 1,
                    chunkIndex = (d["chunkIndex"] as? Number)?.toInt() ?: 0,
                    text = d["text"] as? String ?: "",
                    language = d["language"] as? String ?: "en",
                    tokenEstimate = (d["tokenEstimate"] as? Number)?.toInt() ?: 0
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun logKnowledgeQuery(
        userId: String,
        documentId: String,
        query: String,
        answer: String,
        citations: List<String>,
        infoAvailable: Boolean,
        languageCode: String
    ): Result<Unit> {
        val qId = safeId("kq_${UUID.randomUUID().toString().replace("-", "").take(14)}")
        val path = "users/$userId/knowledge_queries/$qId"
        return try {
            val uid = requireUid(userId)
            userCol(uid, "knowledge_queries").document(qId).set(
                mapOf(
                    "userId" to uid,
                    "documentId" to documentId.take(128),
                    "query" to query.take(1000),
                    "answer" to answer.take(6000),
                    "citations" to citations.take(15),
                    "infoAvailable" to infoAvailable,
                    "language" to languageCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== QUESTION BANK BOOKMARKS & STUDENT MEMORY ====================

    suspend fun loadStudentMemoryList(userId: String, limit: Int = 100): List<com.example.core.orchestrator.StudentMemoryDoc> {
        val path = "users/$userId/student_memory"
        return try {
            val uid = requireUid(userId)
            val snap = userCol(uid, "student_memory")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                com.example.core.orchestrator.StudentMemoryDoc(
                    id = doc.id,
                    userId = d["userId"] as? String ?: "",
                    memoryType = d["memoryType"] as? String ?: "recent_topic",
                    key = d["key"] as? String ?: "",
                    value = d["value"] as? String ?: "",
                    examTrack = d["examTrack"] as? String ?: "gpsc_1_2",
                    language = d["language"] as? String ?: "gu",
                    createdAt = d["createdAt"] as? Timestamp,
                    updatedAt = d["updatedAt"] as? Timestamp
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun upsertMemoryRecord(
        userId: String,
        memoryType: String,
        key: String,
        value: String,
        examTrackId: String,
        languageCode: String
    ): Result<Unit> {
        val memId = safeId("${memoryType}_$key").take(80)
        val path = "users/$userId/student_memory/$memId"
        return try {
            val uid = requireUid(userId)
            val ref = userCol(uid, "student_memory").document(memId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "value" to value.take(1000),
                        "examTrack" to examTrackId,
                        "language" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "memoryType" to memoryType,
                        "key" to key.take(80),
                        "value" to value.take(1000),
                        "examTrack" to examTrackId,
                        "language" to languageCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemoryRecord(userId: String, memoryId: String): Result<Unit> {
        val safeDocId = safeId(memoryId)
        val path = "users/$userId/student_memory/$safeDocId"
        return try {
            val uid = requireUid(userId)
            userCol(uid, "student_memory").document(safeDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
