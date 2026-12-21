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

        suspend fun ensureStarterTopics(dao: RecallDao) {
            if (dao.countRecallItems() > 0) return
            val today = RecallScheduler.todayEpochDay()
            val now = System.currentTimeMillis()
            dao.upsertRecallItems(
                listOf(
                    RecallItemEntity(
                        id = "starter_polity_fr",
                        subject = "બંધારણ (Constitution)",
                        title = "મૂળભૂત અધિકારો (Articles 12–35)",
                        pagesCount = 12,
                        estimatedMinutes = 25,
                        revisionLevel = 1,
                        nextDueEpochDay = today,
                        lastReviewedEpochDay = 0L,
                        sourceType = "syllabus",
                        notes = "Fundamental Rights, Writs under Art 32 & 226",
                        createdAtMs = now,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    RecallItemEntity(
                        id = "starter_env_bio",
                        subject = "પર્યાવરણ (Environment)",
                        title = "જૈવવિવિધતા અને રાષ્ટ્રીય ઉદ્યાનો (Gir, Blackbuck)",
                        pagesCount = 8,
                        estimatedMinutes = 20,
                        revisionLevel = 2,
                        nextDueEpochDay = today,
                        lastReviewedEpochDay = 0L,
                        sourceType = "syllabus",
                        notes = "Gujarat national parks, Ramsar wetlands & IUCN categories",
                        createdAtMs = now,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    RecallItemEntity(
                        id = "starter_polity_panchayat",
                        subject = "બંધારણ (Constitution)",
                        title = "પંચાયતી રાજ • 73મો બંધારણીય સુધારો",
                        pagesCount = 10,
                        estimatedMinutes = 25,
                        revisionLevel = 3,
                        nextDueEpochDay = today - 2L,
                        lastReviewedEpochDay = today - 9L,
                        lastRating = RecallRating.MEDIUM.wireValue,
                        reviewCount = 2,
                        sourceType = "syllabus",
                        notes = "Balwantrai Mehta committee & Gujarat Panchayats Act 1993",
                        createdAtMs = now,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    RecallItemEntity(
                        id = "starter_eng_vocab",
                        subject = "English",
                        title = "Vocabulary • Synonyms, Antonyms & Idioms",
                        pagesCount = 6,
                        estimatedMinutes = 15,
                        revisionLevel = 4,
                        nextDueEpochDay = today + 3L,
                        lastReviewedEpochDay = today - 1L,
                        lastRating = RecallRating.EASY.wireValue,
                        reviewCount = 4,
                        sourceType = "manual",
                        notes = "High-frequency GPSC/CCE vocabulary set",
                        createdAtMs = now,
                        updatedAtMs = now,
                        dirty = false
                    ),
                    RecallItemEntity(
                        id = "starter_math_percent",
                        subject = "ગણિત (Mathematics)",
                        title = "ટકાવારી, નફો-ખોટ અને સાદું વ્યાજ",
                        pagesCount = 0,
                        estimatedMinutes = 30,
                        revisionLevel = 5,
                        nextDueEpochDay = today + 5L,
                        lastReviewedEpochDay = today - 2L,
                        lastRating = RecallRating.EASY.wireValue,
                        reviewCount = 5,
                        sourceType = "manual",
                        notes = "Shortcut formulas for GSSSB & CCE prelims",
                        createdAtMs = now,
                        updatedAtMs = now,
                        dirty = false
                    )
                )
            )
        }
    }
}
