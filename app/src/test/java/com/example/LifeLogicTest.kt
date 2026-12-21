package com.example

import com.example.core.life.DailyWellnessEntity
import com.example.core.life.FinanceTxEntity
import com.example.core.life.FinanceTxType
import com.example.core.life.FuelLogEntity
import com.example.core.life.HabitEntity
import com.example.core.life.HabitLogEntity
import com.example.core.life.LeaveBalanceEntity
import com.example.core.life.LedgerDirection
import com.example.core.life.LifeLogic
import com.example.core.life.MonthlySummaryInput
import com.example.core.life.VoiceCaptureAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeLogicTest {

    @Test
    fun displayOrDash_handlesBlankAndNull() {
        assertEquals("---", LifeLogic.displayOrDash(null))
        assertEquals("---", LifeLogic.displayOrDash("   "))
        assertEquals("GJ-01-AB-1234", LifeLogic.displayOrDash("GJ-01-AB-1234"))
        assertEquals("---", LifeLogic.formatRupeeOrDash(0.0))
        assertEquals("₹300", LifeLogic.formatRupeeOrDash(300.0))
    }

    @Test
    fun computeAverageMileage_calculatesCorrectlyFromOdometerLogs() {
        assertNull(LifeLogic.computeAverageMileage(emptyList()))
        val logs = listOf(
            FuelLogEntity(id = "f1", vehicleId = "v1", dateEpochDay = 100L, liters = 5.0, costAmount = 500.0, odometerKm = 1000.0),
            FuelLogEntity(id = "f2", vehicleId = "v1", dateEpochDay = 105L, liters = 4.0, costAmount = 400.0, odometerKm = 1200.0),
            FuelLogEntity(id = "f3", vehicleId = "v1", dateEpochDay = 110L, liters = 6.0, costAmount = 600.0, odometerKm = 1500.0)
        )
        // Total delta = 500 km, liters after initial = 4 + 6 = 10 L -> 50.0 km/L
        assertEquals(50.0, LifeLogic.computeAverageMileage(logs)!!, 0.05)
    }

    @Test
    fun computeWellnessScore_weightsHabitsWaterAndSleep() {
        val wellness = DailyWellnessEntity(epochDay = 200L, waterGlasses = 8, sleepHours = 7.5f)
        assertEquals(100, LifeLogic.computeWellnessScore(4, 4, wellness))
        assertEquals(70, LifeLogic.computeWellnessScore(2, 4, wellness))
        assertEquals(0, LifeLogic.computeWellnessScore(0, 4, null))
    }

    @Test
    fun parseVoiceCapture_parsesGujaratiExamplesAccurately() {
        val today = 20_000L

        val fuel = LifeLogic.parseVoiceCapture("પેટ્રોલ 300 રૂપિયા", today)
        assertTrue(fuel is VoiceCaptureAction.AddExpense)
        fuel as VoiceCaptureAction.AddExpense
        assertEquals("Fuel", fuel.category)
        assertEquals(300.0, fuel.amount, 0.01)

        val todo = LifeLogic.parseVoiceCapture("કાલે 7 વાગ્યે બંધારણ રિવિઝન", today)
        assertTrue(todo is VoiceCaptureAction.AddTodo)
        todo as VoiceCaptureAction.AddTodo
        assertEquals(today + 1L, todo.dueEpochDay)
        assertEquals("07:00", todo.scheduledTime)
        assertEquals("Revision", todo.category)

        val ledger = LifeLogic.parseVoiceCapture("રમેશને 500 આપ્યા", today)
        assertTrue(ledger is VoiceCaptureAction.AddLedger)
        ledger as VoiceCaptureAction.AddLedger
        assertEquals(500.0, ledger.amount, 0.01)
        assertEquals(LedgerDirection.GIVEN, ledger.direction)
        assertTrue(ledger.personName.contains("રમેશ"))

        val water = LifeLogic.parseVoiceCapture("પાણી 2 ગ્લાસ", today)
        assertEquals(VoiceCaptureAction.AddHabitWater(2), water)
    }

    @Test
    fun askMyData_answersFuelAndLeaveQueriesFromLocalData() {
        val today = 20_400L
        val tx = listOf(
            FinanceTxEntity(id = "t1", txType = FinanceTxType.EXPENSE.wireValue, amount = 450.0, category = "Fuel", dateEpochDay = today)
        )
        val leaves = listOf(
            LeaveBalanceEntity(id = "l1", leaveType = "CL", totalAllowed = 12, usedCount = 3)
        )
        val habits = listOf(HabitEntity(id = "h1", title = "Walk"))
        val logs = listOf(HabitLogEntity(habitId = "h1", epochDay = today, completed = true))

        val fuelAns = LifeLogic.askMyData("આ મહિને પેટ્રોલ ખર્ચ?", tx, leaves, emptyList(), habits, logs, emptyList(), 120, today)
        assertTrue(fuelAns.contains("₹450"))

        val clAns = LifeLogic.askMyData("કેટલી CL બાકી છે?", tx, leaves, emptyList(), habits, logs, emptyList(), 120, today)
        assertTrue(clAns.contains("9/12"))
    }

    @Test
    fun buildMonthlyReport_formatsCleanSummaryWithDashesWhenEmpty() {
        val report = LifeLogic.buildMonthlyReport(
            MonthlySummaryInput(
                monthLabel = "December 2026",
                studyMinutesTotal = 0,
                tasksCompleted = 0,
                tasksTotal = 0,
                habitStreakDays = 5,
                leaveSummary = "---",
                incomeTotal = 25_000.0,
                expenseTotal = 12_500.0,
                avgMileageKmpl = null
            )
        )
        assertTrue(report.contains("NAVIN APP"))
        assertTrue(report.contains("December 2026"))
        assertTrue(report.contains("---"))
        assertTrue(report.contains("₹12500"))
    }
}
