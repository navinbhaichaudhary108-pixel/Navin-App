package com.example.core.recall

import com.example.core.localization.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Pure Kotlin spaced-repetition, countdown, streak, heatmap, and date helpers.
 * Uses Calendar instead of java.time so everything works natively down to minSdk 24.
 */
object RecallScheduler {

    private const val MILLIS_PER_DAY = 86_400_000L

    /** Current local calendar date represented as integer days since Unix epoch (UTC-normalized). */
    fun todayEpochDay(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return calendarToEpochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    fun calendarToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        val local = Calendar.getInstance().apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return local.timeInMillis
    }

    fun epochDayYearMonth(epochDay: Long): Pair<Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return utc.get(Calendar.YEAR) to utc.get(Calendar.MONTH)
    }

    fun monthFirstDayOfWeekMonZero(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
        }
        // Calendar.MONDAY = 2 .. SUNDAY = 1 -> map to Mon=0 .. Sun=6
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return (dow + 5) % 7
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Spaced-repetition next interval calculator:
     * - HARD: +1 day (keeps level steady or steps back safely to R1+)
     * - MEDIUM: advances one revision level (R1->R2: 3d, R2->R3: 7d, R3->R4: 14d, R4->R5: 30d, R5->R5: 45d)
     * - EASY: advances level with a longer interval (R1->R2: 5d, R2->R3: 12d, R3->R4: 25d, R4->R5: 45d, R5->R5: 60d)
     */
    fun nextSchedule(currentLevel: Int, rating: RecallRating): Pair<Int, Int> {
        val lvl = currentLevel.coerceIn(1, 5)
        return when (rating) {
            RecallRating.HARD -> lvl to 1
            RecallRating.MEDIUM -> {
                val nextLvl = (lvl + 1).coerceAtMost(5)
                val days = when (lvl) {
                    1 -> 3
                    2 -> 7
                    3 -> 14
                    4 -> 30
                    else -> 45
                }
                nextLvl to days
            }
            RecallRating.EASY -> {
                val nextLvl = (lvl + 1).coerceAtMost(5)
                val days = when (lvl) {
                    1 -> 5
                    2 -> 12
                    3 -> 25
                    4 -> 45
                    else -> 60
                }
                nextLvl to days
            }
        }
    }

    fun masteryPercentForLevel(level: Int): Int = when (level.coerceIn(1, 5)) {
        1 -> 20
        2 -> 40
        3 -> 60
        4 -> 80
        else -> 100
    }

    fun formatCountdownBadge(examEpochDay: Long, todayEpochDay: Long = todayEpochDay()): String {
        val diff = examEpochDay - todayEpochDay
        return when {
            diff == 0L -> "D-Day"
            diff > 0L -> "D-$diff"
            else -> "D+${-diff}"
        }
    }

    fun computeStreakDays(activeEpochDays: Set<Long>, todayEpochDay: Long = todayEpochDay()): Int {
        if (activeEpochDays.isEmpty()) return 0
        var cursor = if (todayEpochDay in activeEpochDays) {
            todayEpochDay
        } else if ((todayEpochDay - 1L) in activeEpochDays) {
            todayEpochDay - 1L
        } else {
            return 0
        }
        var streak = 0
        while (cursor in activeEpochDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun computeSubjectMastery(
        items: List<RecallItemEntity>,
        todayEpochDay: Long = todayEpochDay()
    ): List<SubjectMasterySummary> {
        return items.groupBy { it.subject.ifBlank { "General Studies" } }
            .map { (subject, group) ->
                val avgPct = group.map { masteryPercentForLevel(it.revisionLevel) }.average().roundToInt()
                val strong = group.count { it.revisionLevel >= 4 }
                val overdue = group.count { it.nextDueEpochDay < todayEpochDay }
                SubjectMasterySummary(
                    subject = subject,
                    totalTopics = group.size,
                    strongTopics = strong,
                    overdueCount = overdue,
                    strengthPercent = avgPct.coerceIn(0, 100)
                )
            }
            .sortedByDescending { it.overdueCount * 100 + (100 - it.strengthPercent) }
    }

    fun buildMonthlyHeatmap(
        year: Int,
        monthZeroBased: Int,
        sessions: List<FocusSessionEntity>
    ): List<DailyActivityBucket> {
        val days = daysInMonth(year, monthZeroBased)
        val minutesByDay = sessions
            .filter { !it.isBreak }
            .groupBy { it.dateEpochDay }
            .mapValues { (_, list) -> (list.sumOf { it.durationSeconds } / 60) }
        return (1..days).map { day ->
            val epochDay = calendarToEpochDay(year, monthZeroBased, day)
            DailyActivityBucket(
                epochDay = epochDay,
                dayOfMonth = day,
                focusMinutes = minutesByDay[epochDay] ?: 0
            )
        }
    }

    fun formatShortDate(epochDay: Long): String {
        val fmt = SimpleDateFormat("EEE, d MMM", Locale.ENGLISH)
        return fmt.format(epochDayToMillis(epochDay))
    }

    fun formatFullDate(epochDay: Long): String {
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH)
        return fmt.format(epochDayToMillis(epochDay))
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(cal.time)
    }

    fun formatDurationShort(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val totalMinutes = safe / 60
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatDurationMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatTimerClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ENGLISH, "%02d:%02d", m, s)
        }
    }

    fun formatRelativeDue(dueEpochDay: Long, todayEpochDay: Long, lang: AppLanguage): String {
        val diff = dueEpochDay - todayEpochDay
        return when (lang) {
            AppLanguage.GU -> when {
                diff == 0L -> "આજે"
                diff == 1L -> "આવતીકાલે"
                diff > 1L -> "$diff દિવસ પછી"
                diff == -1L -> "ગઈકાલે (1 દિવસ બાકી)"
                else -> "${-diff} દિવસ પહેલા"
            }
            AppLanguage.HI -> when {
                diff == 0L -> "आज"
                diff == 1L -> "कल"
                diff > 1L -> "$diff दिन बाद"
                diff == -1L -> "कल बाकी (1 दिन)"
                else -> "${-diff} दिन पहले"
            }
            AppLanguage.EN -> when {
                diff == 0L -> "Today"
                diff == 1L -> "Tomorrow"
                diff > 1L -> "In $diff days"
                diff == -1L -> "1 day ago"
                else -> "${-diff} days ago"
            }
        }
    }

    /** Normalized default subjects harmonizing Gujarati/English labels across Tabs. */
    val defaultSubjects: List<String> = listOf(
        "બંધારણ (Constitution)",
        "પર્યાવરણ (Environment)",
        "ગણિત (Mathematics)",
        "Reasoning",
        "ગુજરાતી",
        "English",
        "ઇતિહાસ (History)",
        "ભૂગોળ (Geography)",
        "અર્થતંત્ર (Economy)",
        "વિજ્ઞાન અને ટેકનોલોજી",
        "કરંટ અફેર્સ"
    )
}
