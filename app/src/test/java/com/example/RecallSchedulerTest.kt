package com.example

import com.example.core.localization.AppLanguage
import com.example.core.recall.FocusSessionEntity
import com.example.core.recall.RecallItemEntity
import com.example.core.recall.RecallRating
import com.example.core.recall.RecallScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallSchedulerTest {

    @Test
    fun nextSchedule_hardKeepsLevelAndSetsOneDay() {
        val (lvl, days) = RecallScheduler.nextSchedule(3, RecallRating.HARD)
        assertEquals(3, lvl)
        assertEquals(1, days)
    }

    @Test
    fun nextSchedule_mediumAdvancesAndUsesStandardIntervals() {
        assertEquals(2 to 3, RecallScheduler.nextSchedule(1, RecallRating.MEDIUM))
        assertEquals(3 to 7, RecallScheduler.nextSchedule(2, RecallRating.MEDIUM))
        assertEquals(4 to 14, RecallScheduler.nextSchedule(3, RecallRating.MEDIUM))
        assertEquals(5 to 30, RecallScheduler.nextSchedule(4, RecallRating.MEDIUM))
        assertEquals(5 to 45, RecallScheduler.nextSchedule(5, RecallRating.MEDIUM))
    }

    @Test
    fun nextSchedule_easyUsesLongerIntervalsAndCapsAtR5() {
        assertEquals(2 to 5, RecallScheduler.nextSchedule(1, RecallRating.EASY))
        assertEquals(3 to 12, RecallScheduler.nextSchedule(2, RecallRating.EASY))
        assertEquals(5 to 60, RecallScheduler.nextSchedule(5, RecallRating.EASY))
    }

    @Test
    fun countdownBadge_formatsDDayFutureAndPast() {
        val today = 20_000L
        assertEquals("D-Day", RecallScheduler.formatCountdownBadge(today, today))
        assertEquals("D-10", RecallScheduler.formatCountdownBadge(today + 10L, today))
        assertEquals("D+10", RecallScheduler.formatCountdownBadge(today - 10L, today))
    }

    @Test
    fun computeStreakDays_handlesTodayYesterdayAndGap() {
        val today = 20_000L
        assertEquals(3, RecallScheduler.computeStreakDays(setOf(today, today - 1, today - 2), today))
        assertEquals(2, RecallScheduler.computeStreakDays(setOf(today - 1, today - 2), today))
        assertEquals(0, RecallScheduler.computeStreakDays(setOf(today - 2, today - 3), today))
        assertEquals(0, RecallScheduler.computeStreakDays(emptySet(), today))
    }

    @Test
    fun computeSubjectMastery_calculatesStrengthStrongAndOverdue() {
        val today = 20_000L
        val items = listOf(
            RecallItemEntity(id = "1", subject = "Math", title = "A", revisionLevel = 5, nextDueEpochDay = today + 2),
            RecallItemEntity(id = "2", subject = "Math", title = "B", revisionLevel = 1, nextDueEpochDay = today - 3)
        )
        val result = RecallScheduler.computeSubjectMastery(items, today)
        assertEquals(1, result.size)
        assertEquals("Math", result[0].subject)
        assertEquals(2, result[0].totalTopics)
        assertEquals(1, result[0].strongTopics)
        assertEquals(1, result[0].overdueCount)
        assertEquals(60, result[0].strengthPercent) // avg(100, 20)
    }

    @Test
    fun buildMonthlyHeatmap_aggregatesNonBreakSessionsOnly() {
        val day5 = RecallScheduler.calendarToEpochDay(2026, 11, 5) // Dec 5, 2026
        val sessions = listOf(
            FocusSessionEntity(
                id = "s1",
                startedAtMs = 1000L,
                endedAtMs = 2000L,
                durationSeconds = 3600,
                isBreak = false,
                dateEpochDay = day5,
                hourOfDay = 9
            ),
            FocusSessionEntity(
                id = "s2",
                startedAtMs = 3000L,
                endedAtMs = 4000L,
                durationSeconds = 600,
                isBreak = true,
                dateEpochDay = day5,
                hourOfDay = 10
            )
        )
        val buckets = RecallScheduler.buildMonthlyHeatmap(2026, 11, sessions)
        assertEquals(31, buckets.size)
        assertEquals(60, buckets[4].focusMinutes)
        assertEquals(0, buckets[0].focusMinutes)
    }

    @Test
    fun formatRelativeDue_supportsAllThreeLanguages() {
        val today = 20_000L
        assertEquals("આજે", RecallScheduler.formatRelativeDue(today, today, AppLanguage.GU))
        assertEquals("आज", RecallScheduler.formatRelativeDue(today, today, AppLanguage.HI))
        assertEquals("In 3 days", RecallScheduler.formatRelativeDue(today + 3, today, AppLanguage.EN))
        assertTrue(RecallScheduler.formatRelativeDue(today - 5, today, AppLanguage.EN).contains("5 days ago"))
    }
}
