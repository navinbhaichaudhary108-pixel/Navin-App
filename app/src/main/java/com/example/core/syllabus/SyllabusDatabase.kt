package com.example.core.syllabus

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_exams")
data class CustomExamEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetEpochDay: Long = 0L,
    val description: String = "",
    val isCustom: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "syllabus_subjects")
data class SyllabusSubjectEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val titleGu: String,
    val titleHi: String,
    val titleEn: String,
    val topicsJson: String,
    val sortOrder: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "syllabus_exam_progress")
data class ExamProgressEntity(
    @PrimaryKey val examId: String,
    val completedIdsJson: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Dao
interface SyllabusDao {
    @Query("SELECT * FROM custom_exams ORDER BY updatedAtMs ASC")
    fun observeCustomExams(): Flow<List<CustomExamEntity>>

    @Query("SELECT * FROM custom_exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: String): CustomExamEntity?

    @Query("SELECT * FROM custom_exams WHERE dirty = 1")
    suspend fun getDirtyExams(): List<CustomExamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(entity: CustomExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExams(entities: List<CustomExamEntity>)

    @Query("DELETE FROM custom_exams WHERE id = :examId")
    suspend fun deleteExam(examId: String)

    @Query("SELECT * FROM syllabus_subjects WHERE examId = :examId ORDER BY sortOrder ASC, updatedAtMs ASC")
    fun observeSubjectsForExam(examId: String): Flow<List<SyllabusSubjectEntity>>

    @Query("SELECT * FROM syllabus_subjects WHERE examId = :examId ORDER BY sortOrder ASC, updatedAtMs ASC")
    suspend fun getSubjectsForExam(examId: String): List<SyllabusSubjectEntity>

    @Query("SELECT COUNT(*) FROM syllabus_subjects WHERE examId = :examId")
    suspend fun countSubjectsForExam(examId: String): Int

    @Query("SELECT * FROM syllabus_subjects WHERE id = :id LIMIT 1")
    suspend fun getSubjectById(id: String): SyllabusSubjectEntity?

    @Query("SELECT * FROM syllabus_subjects WHERE dirty = 1")
    suspend fun getDirtySubjects(): List<SyllabusSubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubject(entity: SyllabusSubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjects(entities: List<SyllabusSubjectEntity>)

    @Query("DELETE FROM syllabus_subjects WHERE id = :subjectId")
    suspend fun deleteSubject(subjectId: String)

    @Query("DELETE FROM syllabus_subjects WHERE examId = :examId")
    suspend fun deleteSubjectsForExam(examId: String)

    @Query("SELECT * FROM syllabus_exam_progress WHERE examId = :examId LIMIT 1")
    fun observeProgressForExam(examId: String): Flow<ExamProgressEntity?>

    @Query("SELECT * FROM syllabus_exam_progress WHERE examId = :examId LIMIT 1")
    suspend fun getProgressForExam(examId: String): ExamProgressEntity?

    @Query("SELECT * FROM syllabus_exam_progress WHERE dirty = 1")
    suspend fun getDirtyProgress(): List<ExamProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: ExamProgressEntity)

    @Query("DELETE FROM syllabus_exam_progress WHERE examId = :examId")
    suspend fun deleteProgressForExam(examId: String)
}

@Database(
    entities = [
        CustomExamEntity::class,
        SyllabusSubjectEntity::class,
        ExamProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SyllabusDatabase : RoomDatabase() {
    abstract fun syllabusDao(): SyllabusDao

    companion object {
        @Volatile
        private var INSTANCE: SyllabusDatabase? = null

        fun getInstance(context: Context): SyllabusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SyllabusDatabase::class.java,
                    "navin_syllabus.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
