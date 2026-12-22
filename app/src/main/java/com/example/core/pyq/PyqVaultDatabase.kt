package com.example.core.pyq

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "pyq_records",
    indices = [Index(value = ["contentHash"], unique = true)]
)
data class PyqEntity(
    @PrimaryKey val id: String,
    val examName: String,
    val year: Int,
    val subject: String,
    val topic: String,
    val questionText: String,
    val optionsJson: String,
    val correctOption: String,
    val explanation: String,
    val difficulty: String,
    val sourceType: String,
    val contentHash: String,
    val updatedAtMs: Long,
    val dirty: Boolean = true
) {
    fun toModel(): PyqRecord = PyqRecord(
        id = id,
        examName = examName,
        year = year,
        subject = subject,
        topic = topic,
        questionText = questionText,
        options = decodeOptionsJson(optionsJson),
        correctOption = correctOption,
        explanation = explanation,
        difficulty = PyqDifficulty.fromKey(difficulty),
        sourceType = PyqSourceType.fromKey(sourceType),
        contentHash = contentHash,
        updatedAtMs = updatedAtMs
    )
}

fun PyqRecord.toEntity(dirty: Boolean = true): PyqEntity = PyqEntity(
    id = id,
    examName = examName.trim().ifBlank { "PSI" },
    year = if (year in 1950..2035) year else 2024,
    subject = subject.trim().ifBlank { "General Studies" },
    topic = topic.trim().ifBlank { subject.trim().ifBlank { "General" } },
    questionText = questionText.trim(),
    optionsJson = encodeOptionsJson(options),
    correctOption = correctOption.trim().uppercase().take(1).let { if (it in setOf("A", "B", "C", "D")) it else "" },
    explanation = explanation.trim(),
    difficulty = difficulty.storageKey,
    sourceType = sourceType.storageKey,
    contentHash = contentHash.ifBlank { computePyqContentHash(examName, year, questionText) },
    updatedAtMs = updatedAtMs,
    dirty = dirty
)

@Dao
interface PyqDao {
    @Query("SELECT * FROM pyq_records ORDER BY year DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<PyqEntity>>

    @Query("SELECT * FROM pyq_records ORDER BY year DESC, updatedAtMs DESC")
    suspend fun getAll(): List<PyqEntity>

    @Query("SELECT * FROM pyq_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PyqEntity?

    @Query("SELECT * FROM pyq_records WHERE contentHash = :hash LIMIT 1")
    suspend fun getByContentHash(hash: String): PyqEntity?

    @Query("SELECT * FROM pyq_records WHERE dirty = 1")
    suspend fun getDirty(): List<PyqEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PyqEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PyqEntity>)

    @Query("DELETE FROM pyq_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [PyqEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PyqVaultDatabase : RoomDatabase() {
    abstract fun pyqDao(): PyqDao

    companion object {
        @Volatile
        private var INSTANCE: PyqVaultDatabase? = null

        fun getInstance(context: Context): PyqVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PyqVaultDatabase::class.java,
                    "navin_pyq_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
