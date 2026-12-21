package com.example.core.recall

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecallDao {

    // ---- Recall Items ----
    @Query("SELECT * FROM recall_items ORDER BY nextDueEpochDay ASC, subject ASC, title ASC")
    fun observeRecallItems(): Flow<List<RecallItemEntity>>

    @Query("SELECT * FROM recall_items")
    suspend fun getAllRecallItems(): List<RecallItemEntity>

    @Query("SELECT COUNT(*) FROM recall_items")
    suspend fun countRecallItems(): Int

    @Query("SELECT COUNT(*) FROM recall_items WHERE nextDueEpochDay <= :todayEpochDay")
    suspend fun countDueOrOverdue(todayEpochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecallItem(item: RecallItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecallItems(items: List<RecallItemEntity>)

    @Query("DELETE FROM recall_items WHERE id = :id")
    suspend fun deleteRecallItem(id: String)

    @Query("SELECT * FROM recall_items WHERE dirty = 1")
    suspend fun getDirtyRecallItems(): List<RecallItemEntity>

    @Query("UPDATE recall_items SET dirty = 0 WHERE id = :id")
    suspend fun markRecallItemSynced(id: String)

    // ---- Focus Sessions ----
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMs DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSessions(sessions: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteFocusSession(id: String)

    @Query("SELECT * FROM focus_sessions WHERE dirty = 1")
    suspend fun getDirtyFocusSessions(): List<FocusSessionEntity>

    @Query("UPDATE focus_sessions SET dirty = 0 WHERE id = :id")
    suspend fun markFocusSessionSynced(id: String)

    // ---- Timer Presets ----
    @Query("SELECT * FROM timer_presets ORDER BY isPinned DESC, sortOrder ASC, title ASC")
    fun observeTimerPresets(): Flow<List<TimerPresetEntity>>

    @Query("SELECT * FROM timer_presets")
    suspend fun getAllTimerPresets(): List<TimerPresetEntity>

    @Query("SELECT COUNT(*) FROM timer_presets")
    suspend fun countTimerPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimerPreset(preset: TimerPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimerPresets(presets: List<TimerPresetEntity>)

    @Query("DELETE FROM timer_presets WHERE id = :id")
    suspend fun deleteTimerPreset(id: String)

    @Query("SELECT * FROM timer_presets WHERE dirty = 1")
    suspend fun getDirtyTimerPresets(): List<TimerPresetEntity>

    @Query("UPDATE timer_presets SET dirty = 0 WHERE id = :id")
    suspend fun markTimerPresetSynced(id: String)
}
