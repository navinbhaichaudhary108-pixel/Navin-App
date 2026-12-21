package com.example

import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoItemEntity
import com.example.core.todo.TodoLogic
import com.example.core.todo.TodoRepeatRule
import com.example.core.todo.TodoSubTask
import com.example.core.todo.TodoSubTaskCodec
import com.example.core.todo.TodoTimeSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TodoLogicTest {

    @Test
    fun subTaskCodec_roundTripsCorrectly() {
        val original = listOf(
            TodoSubTask(id = "s1", title = "Read Articles 12-18", isDone = true),
            TodoSubTask(id = "s2", title = "Solve 15 PYQs", isDone = false)
        )
        val encoded = TodoSubTaskCodec.encode(original)
        val decoded = TodoSubTaskCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun subTaskCodec_handlesInvalidOrBlankJson() {
        assertEquals(emptyList<TodoSubTask>(), TodoSubTaskCodec.decode(""))
        assertEquals(emptyList<TodoSubTask>(), TodoSubTaskCodec.decode("not-json"))
        assertEquals(emptyList<TodoSubTask>(), TodoSubTaskCodec.decode(null))
    }

    @Test
    fun canPinTopThree_enforcesMaxThreeIncompleteDailyItems() {
        val day = 20_000L
        val items = listOf(
            TodoItemEntity(id = "1", title = "A", horizon = TodoHorizon.DAILY.wireValue, dueDateEpochDay = day, isTopThree = true),
            TodoItemEntity(id = "2", title = "B", horizon = TodoHorizon.DAILY.wireValue, dueDateEpochDay = day, isTopThree = true),
            TodoItemEntity(id = "3", title = "C", horizon = TodoHorizon.DAILY.wireValue, dueDateEpochDay = day, isTopThree = true),
            TodoItemEntity(id = "4", title = "D", horizon = TodoHorizon.DAILY.wireValue, dueDateEpochDay = day, isTopThree = false)
        )
        assertFalse(TodoLogic.canPinTopThree(items, day, candidateId = "4"))
        // Editing an already-pinned item stays allowed
        assertTrue(TodoLogic.canPinTopThree(items, day, candidateId = "2"))
        // Completing one frees a slot
        val withOneDone = items.map { if (it.id == "1") it.copy(isCompleted = true) else it }
        assertTrue(TodoLogic.canPinTopThree(withOneDone, day, candidateId = "4"))
        // Another day has its own independent Top-3 budget
        assertTrue(TodoLogic.canPinTopThree(items, day + 1L, candidateId = "new"))
    }

    @Test
    fun nextRepeatEpochDay_returnsExpectedOffsets() {
        assertNull(TodoLogic.nextRepeatEpochDay(100L, TodoRepeatRule.NONE))
        assertEquals(101L, TodoLogic.nextRepeatEpochDay(100L, TodoRepeatRule.DAILY))
        assertEquals(107L, TodoLogic.nextRepeatEpochDay(100L, TodoRepeatRule.WEEKLY))
        assertEquals(130L, TodoLogic.nextRepeatEpochDay(100L, TodoRepeatRule.MONTHLY))
    }

    @Test
    fun scheduledHour_parsesValidTimeAndFallsBackToSlot() {
        assertEquals(6, TodoLogic.scheduledHour("06:30", TodoTimeSlot.NIGHT))
        assertEquals(19, TodoLogic.scheduledHour("19:45", TodoTimeSlot.MORNING))
        assertEquals(7, TodoLogic.scheduledHour("", TodoTimeSlot.MORNING))
        assertEquals(14, TodoLogic.scheduledHour("invalid", TodoTimeSlot.AFTERNOON))
        assertEquals(18, TodoLogic.scheduledHour("25:00", TodoTimeSlot.EVENING))
        assertEquals(21, TodoLogic.scheduledHour("", TodoTimeSlot.NIGHT))
        assertEquals(10, TodoLogic.scheduledHour("", TodoTimeSlot.ANYTIME))
    }

    @Test
    fun shouldPromptRecallBridge_matchesReadingRevisionNotesOnly() {
        assertTrue(TodoLogic.shouldPromptRecallBridge("Reading"))
        assertTrue(TodoLogic.shouldPromptRecallBridge("revision"))
        assertTrue(TodoLogic.shouldPromptRecallBridge(" Notes "))
        assertFalse(TodoLogic.shouldPromptRecallBridge("MCQ"))
        assertFalse(TodoLogic.shouldPromptRecallBridge("Mock Test"))
    }

    @Test
    fun parseAiLinesToTasks_extractsCleanBulletAndNumberedItems() {
        val raw = """
            Here is your breakdown:
            - **Read Constitution Part III** (Articles 12-35)
            * Revise Writs under Article 32
            • Practice 20 Polity PYQs
            1. Make short notes on Directive Principles
            2) Attempt 10-minute rapid recall quiz
            - **Read Constitution Part III** (Articles 12-35)
            Just a trailing paragraph without bullet.
        """.trimIndent()

        val parsed = TodoLogic.parseAiLinesToTasks(raw)
        assertEquals(
            listOf(
                "Read Constitution Part III (Articles 12-35)",
                "Revise Writs under Article 32",
                "Practice 20 Polity PYQs",
                "Make short notes on Directive Principles",
                "Attempt 10-minute rapid recall quiz"
            ),
            parsed
        )
    }
}
