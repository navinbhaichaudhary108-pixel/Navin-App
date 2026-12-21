package com.example.core.recall

import android.content.Context

class RecallPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): ExamCountdownConfig {
        val defaultExamDay = RecallScheduler.todayEpochDay() + 30L
        return ExamCountdownConfig(
            examTitle = prefs.getString(KEY_EXAM_TITLE, "GPSC Exam").orEmpty().ifBlank { "GPSC Exam" },
            examDateEpochDay = prefs.getLong(KEY_EXAM_DAY, defaultExamDay),
            dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL_MIN, 120).coerceIn(15, 720),
            reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 7).coerceIn(0, 23),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        )
    }

    fun saveConfig(config: ExamCountdownConfig) {
        prefs.edit()
            .putString(KEY_EXAM_TITLE, config.examTitle.trim().ifBlank { "GPSC Exam" }.take(80))
            .putLong(KEY_EXAM_DAY, config.examDateEpochDay)
            .putInt(KEY_DAILY_GOAL_MIN, config.dailyGoalMinutes.coerceIn(15, 720))
            .putBoolean(KEY_REMINDER_ENABLED, config.reminderEnabled)
            .putInt(KEY_REMINDER_HOUR, config.reminderHour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, config.reminderMinute.coerceIn(0, 59))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "navin_recall_prefs"
        private const val KEY_EXAM_TITLE = "exam_title"
        private const val KEY_EXAM_DAY = "exam_epoch_day"
        private const val KEY_DAILY_GOAL_MIN = "daily_goal_minutes"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
    }
}
