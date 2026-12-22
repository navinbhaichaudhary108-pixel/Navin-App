package com.example

import com.example.core.orchestrator.NavinAiActionParser
import com.example.core.orchestrator.NavinAiPendingAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavinAiActionParserTest {

    @Test
    fun parseRevisionCheck_gujarati() {
        val action = NavinAiActionParser.parse("રિવિઝન ચેક")
        assertTrue(action is NavinAiPendingAction.RevisionCheck)
    }

    @Test
    fun parseExpense_withRupeeAndGujaratiCategory() {
        val action = NavinAiActionParser.parse("₹૧૫૦ ચા અને નાસ્તો") as? NavinAiPendingAction.AddExpense
        assertNotNull(action)
        assertEquals(150.0, action!!.amount, 0.001)
        assertEquals("Food", action.category)
    }

    @Test
    fun parseTodo_gujaratiAndMinutes() {
        val action = NavinAiActionParser.parse("+ ટાસ્ક ઉમેરો: બંધારણ રિવિઝન 45 મિનિટ") as? NavinAiPendingAction.AddTodo
        assertNotNull(action)
        assertEquals(45, action!!.estimatedMinutes)
        assertEquals("Indian Polity & Constitution", action.subject)
    }

    @Test
    fun parseRecallTopic_gujarati() {
        val action = NavinAiActionParser.parse("Smart Recall માં ઉમેરો: ગુજરાતની નદીઓ") as? NavinAiPendingAction.AddRecallTopic
        assertNotNull(action)
        assertEquals("Gujarat General Knowledge", action!!.subject)
        assertTrue(action.title.contains("ગુજરાતની નદીઓ"))
    }

    @Test
    fun parseFocusGoal_minutes() {
        val action = NavinAiActionParser.parse("30 મિનિટ ફોકસ બંધારણ") as? NavinAiPendingAction.StartFocus
        assertNotNull(action)
        assertEquals(30, action!!.minutes)
    }

    @Test
    fun parseDutyNote_locationSplit() {
        val action = NavinAiActionParser.parse("ડ્યુટી નોટ: ગાંધીનગર - ફિલ્ડ ઇન્સ્પેક્શન") as? NavinAiPendingAction.AddDutyNote
        assertNotNull(action)
        assertEquals("ગાંધીનગર", action!!.location)
        assertEquals("ફિલ્ડ ઇન્સ્પેક્શન", action.note)
    }

    @Test
    fun parseMcqRequest_returnsNullSoLiveOrchestratorRuns() {
        assertNull(NavinAiActionParser.parse("GPSC માટે 5 MCQs બનાવો"))
    }
}
