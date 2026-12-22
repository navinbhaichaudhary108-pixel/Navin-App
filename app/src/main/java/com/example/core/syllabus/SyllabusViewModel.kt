package com.example.core.syllabus

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.data.SyllabusData
import com.example.core.data.SyllabusSubject
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.specialists.PdfExtractionResult
import com.example.core.specialists.PdfTextExtractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SyllabusTrackerUiState(
    val exams: List<SyllabusExamProfile> = emptyList(),
    val selectedExamId: String = ExamTrack.PSI.id,
    val subjects: List<SyllabusSubject> = emptyList(),
    val completedNanoIds: Set<String> = emptySet(),
    val isImporting: Boolean = false,
    val importStage: String = "",
    val importError: String? = null,
    val importPreview: List<SyllabusSubject>? = null,
    val recallPrompt: Pair<String, String>? = null,
    val statusMessage: String? = null
) {
    val selectedExam: SyllabusExamProfile?
        get() = exams.firstOrNull { it.id == selectedExamId } ?: exams.firstOrNull()

    val totalNanoCount: Int
        get() = subjects.sumOf { it.allNanoIds().size }

    val completedVisibleCount: Int
        get() {
            val allIds = subjects.flatMap { it.allNanoIds() }.toSet()
            return completedNanoIds.count { it in allIds }
        }
}

class SyllabusViewModel(
    private val context: Context,
    private val dao: SyllabusDao,
    private val sync: SyllabusFirestoreSync
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyllabusTrackerUiState())
    val uiState: StateFlow<SyllabusTrackerUiState> = _uiState.asStateFlow()

    private var activeUserId: String? = null
    private var currentLanguage: AppLanguage = AppLanguage.GU
    private var subjectJob: Job? = null
    private var progressJob: Job? = null
    private var customExamsCache: List<CustomExamEntity> = emptyList()
    private var legacyCompletedCache: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            dao.observeCustomExams().collect { list ->
                customExamsCache = list
                rebuildExamList()
            }
        }
        selectExam(ExamTrack.PSI.id)
    }

    fun syncLanguageAndUser(
        language: AppLanguage,
        userId: String?,
        defaultExamTrack: ExamTrack,
        legacyCompletedNanoTopics: Set<String>
    ) {
        val langChanged = currentLanguage != language
        currentLanguage = language
        legacyCompletedCache = legacyCompletedNanoTopics
        if (langChanged || _uiState.value.exams.isEmpty()) {
            rebuildExamList()
        }
        if (activeUserId != userId) {
            activeUserId = userId
            if (!userId.isNullOrBlank()) {
                viewModelScope.launch {
                    sync.syncAll(userId, dao)
                }
            }
        }
        // Keep current selection valid
        if (_uiState.value.exams.none { it.id == _uiState.value.selectedExamId }) {
            selectExam(defaultExamTrack.id)
        }
    }

    private fun rebuildExamList() {
        val builtIn = SyllabusHierarchyCodec.builtInExams(currentLanguage)
        val builtInIds = builtIn.map { it.id }.toSet()
        val customs = customExamsCache
            .filter { it.id !in builtInIds }
            .map {
                SyllabusExamProfile(
                    id = it.id,
                    name = it.name,
                    targetEpochDay = it.targetEpochDay,
                    description = it.description,
                    isCustom = true
                )
            }
        val merged = builtIn + customs
        _uiState.update { it.copy(exams = merged) }
    }

    fun selectExam(examId: String) {
        _uiState.update { it.copy(selectedExamId = examId, importError = null, importPreview = null) }

        subjectJob?.cancel()
        progressJob?.cancel()

        viewModelScope.launch {
            seedBuiltInIfNeeded(examId)
        }

        subjectJob = viewModelScope.launch {
            dao.observeSubjectsForExam(examId).collect { entities ->
                val mapped = entities.map { it.toDomain() }
                _uiState.update { it.copy(subjects = mapped) }
            }
        }

        progressJob = viewModelScope.launch {
            dao.observeProgressForExam(examId).collect { progress ->
                val ids = if (progress != null) {
                    SyllabusHierarchyCodec.decodeIdSet(progress.completedIdsJson)
                } else if (isBuiltInExam(examId) && legacyCompletedCache.isNotEmpty()) {
                    legacyCompletedCache
                } else {
                    emptySet()
                }
                _uiState.update { it.copy(completedNanoIds = ids) }
            }
        }
    }

    private fun isBuiltInExam(examId: String): Boolean =
        ExamTrack.entries.any { it.id == examId }

    private suspend fun seedBuiltInIfNeeded(examId: String) {
        if (!isBuiltInExam(examId)) return
        if (dao.countSubjectsForExam(examId) > 0) return
        val now = System.currentTimeMillis()
        val seeded = SyllabusData.subjects.mapIndexed { idx, s ->
            // Prefix IDs per exam so editing or checking off in PSI never mutates GPSC/UPSC
            val prefixedTopics = s.topics.map { t ->
                t.copy(
                    id = "${examId}_${t.id}",
                    microTopics = t.microTopics.map { m ->
                        m.copy(
                            id = "${examId}_${m.id}",
                            nanoTopics = m.nanoTopics.map { n ->
                                n.copy(id = "${examId}_${n.id}")
                            }
                        )
                    }
                )
            }
            SyllabusSubjectEntity(
                id = "${examId}_${s.id}",
                examId = examId,
                titleGu = s.gu,
                titleHi = s.hi,
                titleEn = s.en,
                topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(prefixedTopics),
                sortOrder = idx,
                updatedAtMs = now,
                dirty = false
            )
        }
        dao.upsertSubjects(seeded)

        // Migrate any existing completed nano IDs from DataStore once
        if (legacyCompletedCache.isNotEmpty() && dao.getProgressForExam(examId) == null) {
            val mappedLegacy = legacyCompletedCache.map { "${examId}_$it" }.toSet()
            dao.upsertProgress(
                ExamProgressEntity(
                    examId = examId,
                    completedIdsJson = SyllabusHierarchyCodec.encodeIdSet(mappedLegacy),
                    updatedAtMs = now,
                    dirty = false
                )
            )
        }
    }

    fun addCustomExam(name: String, targetEpochDay: Long, description: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val examId = SyllabusHierarchyCodec.newId("exam")
        val now = System.currentTimeMillis()
        val entity = CustomExamEntity(
            id = examId,
            name = cleanName,
            targetEpochDay = targetEpochDay,
            description = description.trim(),
            isCustom = true,
            updatedAtMs = now,
            dirty = true
        )
        viewModelScope.launch {
            dao.upsertExam(entity)
            activeUserId?.let { uid ->
                if (sync.pushExam(uid, entity)) dao.upsertExam(entity.copy(dirty = false))
            }
            selectExam(examId)
            _uiState.update {
                it.copy(
                    statusMessage = when (currentLanguage) {
                        AppLanguage.GU -> "\"$cleanName\" પરીક્ષા ઉમેરાઈ ગઈ."
                        AppLanguage.HI -> "\"$cleanName\" परीक्षा जोड़ी गई।"
                        AppLanguage.EN -> "Added exam \"$cleanName\"."
                    }
                )
            }
        }
    }

    fun deleteCustomExam(examId: String) {
        if (isBuiltInExam(examId)) return
        viewModelScope.launch {
            val existingSubjects = dao.getSubjectsForExam(examId)
            dao.deleteSubjectsForExam(examId)
            dao.deleteProgressForExam(examId)
            dao.deleteExam(examId)
            activeUserId?.let { uid ->
                existingSubjects.forEach { sync.deleteSubject(uid, it.id) }
                sync.deleteProgress(uid, examId)
                sync.deleteExam(uid, examId)
            }
            selectExam(ExamTrack.PSI.id)
        }
    }

    fun toggleNanoTopic(subjectLabel: String, nanoId: String, nanoLabel: String) {
        val examId = _uiState.value.selectedExamId
        val currentlyCompleted = nanoId in _uiState.value.completedNanoIds
        val updated = if (currentlyCompleted) {
            _uiState.value.completedNanoIds - nanoId
        } else {
            _uiState.value.completedNanoIds + nanoId
        }
        val now = System.currentTimeMillis()
        val entity = ExamProgressEntity(
            examId = examId,
            completedIdsJson = SyllabusHierarchyCodec.encodeIdSet(updated),
            updatedAtMs = now,
            dirty = true
        )
        _uiState.update {
            it.copy(
                completedNanoIds = updated,
                recallPrompt = if (!currentlyCompleted) (subjectLabel to nanoLabel) else null
            )
        }
        viewModelScope.launch {
            dao.upsertProgress(entity)
            activeUserId?.let { uid ->
                if (sync.pushProgress(uid, entity)) dao.upsertProgress(entity.copy(dirty = false))
            }
        }
    }

    fun clearRecallPrompt() {
        _uiState.update { it.copy(recallPrompt = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearImportError() {
        _uiState.update { it.copy(importError = null) }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(importPreview = null) }
    }

    fun saveNode(target: SyllabusNodeEditorTarget, inputText: String) {
        val clean = inputText.trim()
        if (clean.isBlank()) return
        val examId = _uiState.value.selectedExamId
        val now = System.currentTimeMillis()

        viewModelScope.launch {
            when (target.level) {
                SyllabusNodeLevel.SUBJECT -> {
                    if (target.isEdit && target.subjectId != null) {
                        val existing = dao.getSubjectById(target.subjectId) ?: return@launch
                        val updated = existing.copy(
                            titleGu = clean,
                            titleHi = clean,
                            titleEn = clean,
                            updatedAtMs = now,
                            dirty = true
                        )
                        persistSubject(updated)
                    } else {
                        val nextOrder = dao.countSubjectsForExam(examId)
                        val newSubj = SyllabusSubjectEntity(
                            id = SyllabusHierarchyCodec.newId("subj"),
                            examId = examId,
                            titleGu = clean,
                            titleHi = clean,
                            titleEn = clean,
                            topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(emptyList()),
                            sortOrder = nextOrder,
                            updatedAtMs = now,
                            dirty = true
                        )
                        persistSubject(newSubj)
                    }
                }
                SyllabusNodeLevel.TOPIC -> {
                    val subjectId = target.subjectId ?: return@launch
                    val existing = dao.getSubjectById(subjectId) ?: return@launch
                    val topics = SyllabusHierarchyCodec.decodeTopicsJson(existing.topicsJson).toMutableList()
                    if (target.isEdit && target.topicId != null) {
                        val idx = topics.indexOfFirst { it.id == target.topicId }
                        if (idx >= 0) topics[idx] = topics[idx].copy(gu = clean, hi = clean, en = clean)
                    } else {
                        topics.add(SyllabusHierarchyCodec.makeUniformTopic(clean))
                    }
                    persistSubject(existing.copy(topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(topics), updatedAtMs = now, dirty = true))
                }
                SyllabusNodeLevel.MICRO -> {
                    val subjectId = target.subjectId ?: return@launch
                    val topicId = target.topicId ?: return@launch
                    val existing = dao.getSubjectById(subjectId) ?: return@launch
                    val topics = SyllabusHierarchyCodec.decodeTopicsJson(existing.topicsJson).map { t ->
                        if (t.id != topicId) t
                        else {
                            val micros = t.microTopics.toMutableList()
                            if (target.isEdit && target.microId != null) {
                                val idx = micros.indexOfFirst { it.id == target.microId }
                                if (idx >= 0) micros[idx] = micros[idx].copy(gu = clean, hi = clean, en = clean)
                            } else {
                                micros.add(SyllabusHierarchyCodec.makeUniformMicro(clean))
                            }
                            t.copy(microTopics = micros)
                        }
                    }
                    persistSubject(existing.copy(topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(topics), updatedAtMs = now, dirty = true))
                }
                SyllabusNodeLevel.NANO -> {
                    val subjectId = target.subjectId ?: return@launch
                    val topicId = target.topicId ?: return@launch
                    val microId = target.microId ?: return@launch
                    val existing = dao.getSubjectById(subjectId) ?: return@launch
                    val topics = SyllabusHierarchyCodec.decodeTopicsJson(existing.topicsJson).map { t ->
                        if (t.id != topicId) t
                        else t.copy(
                            microTopics = t.microTopics.map { m ->
                                if (m.id != microId) m
                                else {
                                    val nanos = m.nanoTopics.toMutableList()
                                    if (target.isEdit && target.nanoId != null) {
                                        val idx = nanos.indexOfFirst { it.id == target.nanoId }
                                        if (idx >= 0) nanos[idx] = nanos[idx].copy(gu = clean, hi = clean, en = clean)
                                    } else {
                                        nanos.add(SyllabusHierarchyCodec.makeUniformNano(clean))
                                    }
                                    m.copy(nanoTopics = nanos)
                                }
                            }
                        )
                    }
                    persistSubject(existing.copy(topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(topics), updatedAtMs = now, dirty = true))
                }
            }
        }
    }

    fun deleteNode(target: SyllabusDeleteTarget) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (target.level == SyllabusNodeLevel.SUBJECT) {
                dao.deleteSubject(target.subjectId)
                activeUserId?.let { uid -> sync.deleteSubject(uid, target.subjectId) }
                return@launch
            }
            val existing = dao.getSubjectById(target.subjectId) ?: return@launch
            val topics = SyllabusHierarchyCodec.decodeTopicsJson(existing.topicsJson)
            val updatedTopics = when (target.level) {
                SyllabusNodeLevel.TOPIC -> topics.filterNot { it.id == target.topicId }
                SyllabusNodeLevel.MICRO -> topics.map { t ->
                    if (t.id != target.topicId) t
                    else t.copy(microTopics = t.microTopics.filterNot { it.id == target.microId })
                }
                SyllabusNodeLevel.NANO -> topics.map { t ->
                    if (t.id != target.topicId) t
                    else t.copy(
                        microTopics = t.microTopics.map { m ->
                            if (m.id != target.microId) m
                            else m.copy(nanoTopics = m.nanoTopics.filterNot { it.id == target.nanoId })
                        }
                    )
                }
                SyllabusNodeLevel.SUBJECT -> topics
            }
            persistSubject(
                existing.copy(
                    topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(updatedTopics),
                    updatedAtMs = now,
                    dirty = true
                )
            )
        }
    }

    fun importFromBulkText(subjectName: String, rawText: String) {
        val parsed = SyllabusHierarchyCodec.parseBulkText(subjectName, rawText)
        if (parsed.isEmpty()) {
            _uiState.update {
                it.copy(
                    importError = when (currentLanguage) {
                        AppLanguage.GU -> "કૃપા કરીને ઓછામાં ઓછી એક લાઈન અથવા ટોપિક લખો."
                        AppLanguage.HI -> "कृपया कम से कम एक पंक्ति या टॉपिक लिखें।"
                        AppLanguage.EN -> "Please enter at least one topic line."
                    }
                )
            }
            return
        }
        _uiState.update { it.copy(importPreview = parsed, importError = null) }
    }

    fun importFromPdf(uri: Uri, preferredModelId: String) {
        if (activeUserId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    importError = when (currentLanguage) {
                        AppLanguage.GU -> "AI દ્વારા PDF સ્કેન કરવા માટે પહેલા પ્રોફાઈલમાંથી Google સાઈન-ઈન કરો."
                        AppLanguage.HI -> "AI से PDF स्कैन करने के लिए पहले प्रोफ़ाइल में Google साइन-इन करें।"
                        AppLanguage.EN -> "Please sign in with Google in Profile to import PDFs with AI."
                    }
                )
            }
            return
        }
        val examName = _uiState.value.selectedExam?.name ?: "Exam"
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    importError = null,
                    importStage = when (currentLanguage) {
                        AppLanguage.GU -> "PDF માંથી લખાણ કાઢી રહ્યું છે..."
                        AppLanguage.HI -> "PDF से पाठ निकाला जा रहा है..."
                        AppLanguage.EN -> "Extracting text from PDF..."
                    }
                )
            }
            val result = PdfTextExtractor.extractFromUri(
                context = context,
                uri = uri,
                enableOcr = true,
                preferredLanguage = currentLanguage
            ) { stage, _, _ ->
                _uiState.update { it.copy(importStage = stage) }
            }
            when (result) {
                is PdfExtractionResult.Success -> {
                    _uiState.update {
                        it.copy(
                            importStage = when (currentLanguage) {
                                AppLanguage.GU -> "Syllabus Agent દ્વારા ૪-સ્તરનું માળખું બની રહ્યું છે..."
                                AppLanguage.HI -> "Syllabus Agent द्वारा 4-स्तरीय संरचना बन रही है..."
                                AppLanguage.EN -> "Syllabus Agent is structuring the 4-level tree..."
                            }
                        )
                    }
                    val combinedText = result.chunks.joinToString("\n") { it.text }
                    when (
                        val aiRes = SyllabusAiParser.parseTextWithAi(
                            rawText = combinedText,
                            examName = examName,
                            language = currentLanguage,
                            preferredModelId = preferredModelId,
                            onProgress = { stage ->
                                _uiState.update { it.copy(importStage = stage) }
                            }
                        )
                    ) {
                        is SyllabusParseResult.Success -> _uiState.update {
                            it.copy(isImporting = false, importStage = "", importPreview = aiRes.subjects)
                        }
                        is SyllabusParseResult.Error -> _uiState.update {
                            it.copy(isImporting = false, importStage = "", importError = aiRes.message)
                        }
                    }
                }
                is PdfExtractionResult.NoTextRequiresOcr -> _uiState.update {
                    it.copy(isImporting = false, importStage = "", importError = result.reason)
                }
                is PdfExtractionResult.Failure -> _uiState.update {
                    it.copy(isImporting = false, importStage = "", importError = result.errorMessage)
                }
            }
        }
    }

    fun importFromPhoto(uri: Uri, preferredModelId: String) {
        if (activeUserId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    importError = when (currentLanguage) {
                        AppLanguage.GU -> "AI દ્વારા ફોટો સ્કેન કરવા માટે પહેલા પ્રોફાઈલમાંથી Google સાઈન-ઈન કરો."
                        AppLanguage.HI -> "AI से फ़ोटो स्कैन करने के लिए पहले प्रोफ़ाइल में Google साइन-इन करें।"
                        AppLanguage.EN -> "Please sign in with Google in Profile to scan photos with AI."
                    }
                )
            }
            return
        }
        val examName = _uiState.value.selectedExam?.name ?: "Exam"
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    importError = null,
                    importStage = when (currentLanguage) {
                        AppLanguage.GU -> "Gemini Vision દ્વારા ફોટોમાંથી સિલેબસ વાંચી રહ્યું છે..."
                        AppLanguage.HI -> "Gemini Vision द्वारा फ़ोटो से सिलेबस पढ़ा जा रहा है..."
                        AppLanguage.EN -> "Scanning syllabus photo with Gemini Vision..."
                    }
                )
            }
            when (val aiRes = SyllabusAiParser.parsePhotoWithAi(context, uri, examName, currentLanguage, preferredModelId)) {
                is SyllabusParseResult.Success -> _uiState.update {
                    it.copy(isImporting = false, importStage = "", importPreview = aiRes.subjects)
                }
                is SyllabusParseResult.Error -> _uiState.update {
                    it.copy(isImporting = false, importStage = "", importError = aiRes.message)
                }
            }
        }
    }

    fun confirmSavePreview() {
        val preview = _uiState.value.importPreview ?: return
        val examId = _uiState.value.selectedExamId
        viewModelScope.launch {
            val baseOrder = dao.countSubjectsForExam(examId)
            val now = System.currentTimeMillis()
            val entities = preview.mapIndexed { idx, s ->
                val prefixedId = SyllabusHierarchyCodec.newId("subj")
                SyllabusSubjectEntity(
                    id = prefixedId,
                    examId = examId,
                    titleGu = s.gu,
                    titleHi = s.hi,
                    titleEn = s.en,
                    topicsJson = SyllabusHierarchyCodec.encodeTopicsJson(s.topics),
                    sortOrder = baseOrder + idx,
                    updatedAtMs = now + idx,
                    dirty = true
                )
            }
            dao.upsertSubjects(entities)
            activeUserId?.let { uid ->
                entities.forEach { e ->
                    if (sync.pushSubject(uid, e)) dao.upsertSubject(e.copy(dirty = false))
                }
            }
            val (_, _, nanoCount) = SyllabusHierarchyCodec.countNodes(preview)
            _uiState.update {
                it.copy(
                    importPreview = null,
                    statusMessage = when (currentLanguage) {
                        AppLanguage.GU -> "${preview.size} વિષયો ($nanoCount નેનો-ટોપિક્સ) ઉમેરાઈ ગયા."
                        AppLanguage.HI -> "${preview.size} विषय ($nanoCount नैनो-टॉपिक) जोड़े गए।"
                        AppLanguage.EN -> "Saved ${preview.size} subjects ($nanoCount nano-topics)."
                    }
                )
            }
        }
    }

    private suspend fun persistSubject(entity: SyllabusSubjectEntity) {
        dao.upsertSubject(entity)
        activeUserId?.let { uid ->
            if (sync.pushSubject(uid, entity)) dao.upsertSubject(entity.copy(dirty = false))
        }
    }

    private fun SyllabusSubjectEntity.toDomain(): SyllabusSubject = SyllabusSubject(
        id = id,
        gu = titleGu,
        hi = titleHi,
        en = titleEn,
        topics = SyllabusHierarchyCodec.decodeTopicsJson(topicsJson)
    )

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val db = SyllabusDatabase.getInstance(appCtx)
            return SyllabusViewModel(
                context = appCtx,
                dao = db.syllabusDao(),
                sync = SyllabusFirestoreSync(appCtx)
            ) as T
        }
    }
}
