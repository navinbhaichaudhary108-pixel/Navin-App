package com.example.core.recall

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecallItemEntity::class,
        FocusSessionEntity::class,
        TimerPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RecallDatabase : RoomDatabase() {
    abstract fun recallDao(): RecallDao

    companion object {
        @Volatile
        private var INSTANCE: RecallDatabase? = null

        fun getInstance(context: Context): RecallDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RecallDatabase::class.java,
                    "navin_recall_hub.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureDefaultPresets(dao: RecallDao) {
            if (dao.countTimerPresets() > 0) return
            val now = System.currentTimeMillis()
            dao.upsertTimerPresets(
                listOf(
                    TimerPresetEntity(
                        id = "preset_revision",
                        title = "Revision",
                        category = "Revision",
                        isCountdown = false,
                        durationMinutes = 30,
                        isPinned = true,
                        isDefault = true,
                        sortOrder = 0,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    TimerPresetEntity(
                        id = "preset_quick_focus",
                        title = "Quick Focus / Theory Reading",
                        category = "Theory",
                        isCountdown = false,
                        durationMinutes = 45,
                        isPinned = true,
                        isDefault = true,
                        sortOrder = 1,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    TimerPresetEntity(
                        id = "preset_pyq_practice",
                        title = "PYQ Practice",
                        category = "Practice",
                        isCountdown = false,
                        durationMinutes = 40,
                        isPinned = false,
                        isDefault = true,
                        sortOrder = 2,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    TimerPresetEntity(
                        id = "preset_break_5",
                        title = "Break",
                        category = "Break",
                        isCountdown = true,
                        durationMinutes = 5,
                        isPinned = false,
                        isDefault = true,
                        sortOrder = 3,
                        updatedAtMs = now,
                        dirty = false
                    )
                )
            )
        }
    }
}
