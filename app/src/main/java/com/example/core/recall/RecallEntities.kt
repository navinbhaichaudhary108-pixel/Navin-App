package com.example.core.recall

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RecallRating(val wireValue: String) {
    HARD("hard"),
    MEDIUM("medium"),
    EASY("easy");

    companion object {
        fun fromWire(value: String): RecallRating =
            entries.firstOrNull { it.wireValue == value } ?: MEDIUM
    }
}

@Entity(tableName = "recall_items")
data class RecallItemEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val title: String,
    val pagesCount: Int = 0,
    val estimatedMinutes: Int = 20,
    val revisionLevel: Int = 1, // 1..5 => R1..R5
    val nextDueEpochDay: Long,
    val lastReviewedEpochDay: Long = 0L,
    val lastRating: String = "",
    val reviewCount: Int = 0,
    val sourceType: String = "manual", // manual | syllabus | notes
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val presetId: String = "",
    val presetTitle: String = "",
    val category: String = "Focus",
    val subject: String = "General Studies",
    val topicId: String = "",
    val topicTitle: String = "",
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationSeconds: Int,
    val isBreak: Boolean = false,
    val dateEpochDay: Long,
    val hourOfDay: Int, // 0..23
    val dirty: Boolean = true
)

@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String = "Focus",
    val isCountdown: Boolean = false,
    val durationMinutes: Int = 25,
    val isPinned: Boolean = false,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

data class ExamCountdownConfig(
    val examTitle: String = "GPSC Exam",
    val examDateEpochDay: Long = RecallScheduler.todayEpochDay() + 30L,
    val dailyGoalMinutes: Int = 120,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0
)

data class SubjectMasterySummary(
    val subject: String,
    val totalTopics: Int,
    val strongTopics: Int, // R4 or R5
    val overdueCount: Int,
    val strengthPercent: Int
)

data class DailyActivityBucket(
    val epochDay: Long,
    val dayOfMonth: Int,
    val focusMinutes: Int
)
