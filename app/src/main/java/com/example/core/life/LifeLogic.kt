package com.example.core.life

import com.example.core.recall.RecallScheduler
import java.util.Locale
import kotlin.math.roundToInt

/** Structured action parsed from natural Gujarati / Hindi / English text or voice input. */
sealed interface VoiceCaptureAction {
    data class AddExpense(
        val amount: Double,
        val category: String,
        val note: String
    ) : VoiceCaptureAction

    data class AddTodo(
        val title: String,
        val dueEpochDay: Long,
        val scheduledTime: String,
        val category: String
    ) : VoiceCaptureAction

    data class AddLedger(
        val personName: String,
        val amount: Double,
        val direction: LedgerDirection,
        val note: String
    ) : VoiceCaptureAction

    data class AddHabitWater(val glasses: Int) : VoiceCaptureAction

    data class Unknown(val rawText: String) : VoiceCaptureAction
}

data class MonthlySummaryInput(
    val monthLabel: String,
    val studyMinutesTotal: Int,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val habitStreakDays: Int,
    val leaveSummary: String,
    val incomeTotal: Double,
    val expenseTotal: Double,
    val avgMileageKmpl: Double?
)

/**
 * Pure Kotlin domain helpers for Navin App's Life OS:
 * - Safe "---" empty-value formatting
 * - Habit streak & Wellness Score (0–100)
 * - Automatic Fuel Mileage (km/L)
 * - Gujarati/English Voice-to-Action parser
 * - Local "Ask My Data" private query engine
 * - 1-Click Monthly Summary Report generator
 */
object LifeLogic {

    fun displayOrDash(value: String?): String =
        value?.trim()?.takeIf { it.isNotEmpty() } ?: "---"

    fun formatRupeeOrDash(amount: Double?): String {
        if (amount == null || amount <= 0.0) return "---"
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toLong()}"
        } else {
            String.format(Locale.ENGLISH, "₹%.2f", amount)
        }
    }

    fun formatRupee(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toLong()}"
        } else {
            String.format(Locale.ENGLISH, "₹%.2f", amount)
        }
    }

    /** Computes current streak for a single habit from its completed epochDays. */
    fun computeHabitStreak(logs: List<HabitLogEntity>, habitId: String, todayEpochDay: Long): Int {
        val activeDays = logs
            .filter { it.habitId == habitId && it.completed }
            .map { it.epochDay }
            .toSet()
        return RecallScheduler.computeStreakDays(activeDays, todayEpochDay)
    }

    /** Computes the best active habit streak across all habits. */
    fun computeBestActiveHabitStreak(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        todayEpochDay: Long
    ): Int {
        if (habits.isEmpty()) return 0
        return habits.maxOfOrNull { computeHabitStreak(logs, it.id, todayEpochDay) } ?: 0
    }

    /**
     * Wellness Score (0–100):
     * - 60% from completed daily habits
     * - 20% from water intake (target 8 glasses)
     * - 20% from sleep hours (optimal 7–8.5h)
     */
    fun computeWellnessScore(
        completedHabits: Int,
        totalHabits: Int,
        wellness: DailyWellnessEntity?
    ): Int {
        val habitPart = if (totalHabits > 0) {
            (completedHabits.toFloat() / totalHabits.toFloat()).coerceIn(0f, 1f) * 60f
        } else {
            0f
        }
        val waterPart = if (wellness != null) {
            (wellness.waterGlasses / 8f).coerceIn(0f, 1f) * 20f
        } else {
            0f
        }
        val sleepPart = when {
            wellness == null || wellness.sleepHours <= 0f -> 0f
            wellness.sleepHours in 6.5f..9f -> 20f
            wellness.sleepHours in 5.5f..6.5f -> 14f
            else -> 8f
        }
        return (habitPart + waterPart + sleepPart).roundToInt().coerceIn(0, 100)
    }

    /**
     * Computes consecutive fuel-fill mileage entries in km/L (sorted oldest -> newest).
     * Requires at least 2 logs with increasing odometerKm and positive liters.
     */
    fun computeAverageMileage(logs: List<FuelLogEntity>): Double? {
        if (logs.size < 2) return null
        val sorted = logs.sortedWith(compareBy<FuelLogEntity> { it.dateEpochDay }.thenBy { it.odometerKm })
        var totalKm = 0.0
        var totalLiters = 0.0
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val deltaKm = curr.odometerKm - prev.odometerKm
            if (deltaKm > 0.0 && curr.liters > 0.0) {
                totalKm += deltaKm
                totalLiters += curr.liters
            }
        }
        if (totalKm <= 0.0 || totalLiters <= 0.0) return null
        return ((totalKm / totalLiters) * 10.0).roundToInt() / 10.0
    }

    fun computeSegmentMileage(prev: FuelLogEntity, curr: FuelLogEntity): Double? {
        val deltaKm = curr.odometerKm - prev.odometerKm
        if (deltaKm <= 0.0 || curr.liters <= 0.0) return null
        return ((deltaKm / curr.liters) * 10.0).roundToInt() / 10.0
    }

    /**
     * Parses natural Gujarati, Hindi, or English voice/text snippets into a structured action
     * shown to the user for 1-tap confirmation before saving.
     */
    fun parseVoiceCapture(raw: String, todayEpochDay: Long): VoiceCaptureAction {
        val text = raw.trim()
        if (text.isEmpty()) return VoiceCaptureAction.Unknown(raw)
        val lower = text.lowercase(Locale.ROOT)
        val numberRegex = Regex("""(\d+(?:\.\d+)?)""")
        val firstNumber = numberRegex.find(text)?.groupValues?.get(1)?.toDoubleOrNull()

        // 1. Water intake shortcut ("પાણી 2 ગ્લાસ", "water 3")
        if ((lower.contains("પાણી") || lower.contains("पानी") || lower.contains("water")) && firstNumber != null) {
            return VoiceCaptureAction.AddHabitWater(firstNumber.toInt().coerceIn(1, 15))
        }

        // 2. Lend / Borrow ("રમેશને 500 આપ્યા", "gave ramesh 500", "સુરેશ પાસેથી 300 લીધા")
        val isGiven = lower.contains("આપ્યા") || lower.contains("આપ્યું") || lower.contains("दिए") || lower.contains("gave") || lower.contains("lent")
        val isTaken = lower.contains("લીધા") || lower.contains("લીધું") || lower.contains("लिए") || lower.contains("borrowed")
        if ((isGiven || isTaken) && firstNumber != null && firstNumber > 0.0) {
            val cleanedName = text
                .replace(Regex("""\d+(?:\.\d+)?"""), "")
                .replace("રૂપિયા", "")
                .replace("રुपये", "")
                .replace("रुपए", "")
                .replace("rs", "", ignoreCase = true)
                .replace("પાસેથી", "")
                .replace("આપ્યા", "")
                .replace("આપ્યું", "")
                .replace("લીધા", "")
                .replace("લીધું", "")
                .replace("gave", "", ignoreCase = true)
                .replace("lent", "", ignoreCase = true)
                .replace("borrowed", "", ignoreCase = true)
                .replace("to", "", ignoreCase = true)
                .replace("from", "", ignoreCase = true)
                .replace("को", "")
                .replace("से", "")
                .replace("दिए", "")
                .replace("लिए", "")
                .trim()
                .removeSuffix("ને")
                .trim()
                .ifBlank { "Friend" }
            return VoiceCaptureAction.AddLedger(
                personName = cleanedName.take(60),
                amount = firstNumber,
                direction = if (isTaken) LedgerDirection.TAKEN else LedgerDirection.GIVEN,
                note = text
            )
        }

        // 3. Reminder / To-Do ("કાલે 7 વાગ્યે બંધારણ રિવિઝન", "tomorrow 7 constitution revision")
        val isTomorrow = lower.contains("કાલે") || lower.contains("कल") || lower.contains("tomorrow")
        val isTaskCue = isTomorrow ||
            lower.contains("વાગ્યે") || lower.contains("बजे") ||
            lower.contains("રિવિઝન") || lower.contains("revision") ||
            lower.contains("વાંચવું") || lower.contains("todo") ||
            lower.contains("ટાસ્ક") || lower.contains("mcq") ||
            lower.contains("પ્રેક્ટિસ")
        if (isTaskCue && !lower.contains("રૂપિયા") && !lower.contains("પેટ્રોલ")) {
            val timeMatch = Regex("""(\d{1,2})(?::(\d{2}))?\s*(વાગ્યે|बजे|am|pm)?""", RegexOption.IGNORE_CASE).find(text)
            val scheduledTime = if (timeMatch != null) {
                val h = timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 7
                val m = timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
                String.format(Locale.ENGLISH, "%02d:%02d", h, m)
            } else {
                ""
            }
            val cleanedTitle = text
                .replace("કાલે", "")
                .replace("tomorrow", "", ignoreCase = true)
                .replace(Regex("""\d{1,2}(?::\d{2})?\s*(વાગ્યે|बजे)"""), "")
                .trim()
                .ifBlank { text }
            val cat = when {
                lower.contains("mcq") -> "MCQ"
                lower.contains("રિવિઝન") || lower.contains("revision") -> "Revision"
                else -> "Reading"
            }
            return VoiceCaptureAction.AddTodo(
                title = cleanedTitle.take(120),
                dueEpochDay = if (isTomorrow) todayEpochDay + 1L else todayEpochDay,
                scheduledTime = scheduledTime,
                category = cat
            )
        }

        // 4. Expense ("પેટ્રોલ 300 રૂપિયા", "petrol 300", "ચા 20")
        val category = when {
            lower.contains("પેટ્રોલ") || lower.contains("ડીઝલ") || lower.contains("पेट्रोल") || lower.contains("petrol") || lower.contains("fuel") -> "Fuel"
            lower.contains("બુક") || lower.contains("પુસ્તક") || lower.contains("book") || lower.contains("study") || lower.contains("ફી") -> "Books/Study"
            lower.contains("ખાવાનું") || lower.contains("જમવાનું") || lower.contains("ચા") || lower.contains("નાસ્તો") || lower.contains("food") || lower.contains("tea") || lower.contains("lunch") -> "Food"
            lower.contains("રિચાર્જ") || lower.contains("recharge") || lower.contains("wifi") || lower.contains("internet") -> "Recharge"
            lower.contains("ટ્રાવેલ") || lower.contains("બસ") || lower.contains("ટ્રેન") || lower.contains("travel") || lower.contains("bus") -> "Travel"
            lower.contains("દવા") || lower.contains("ડોક્ટર") || lower.contains("medical") || lower.contains("medicine") -> "Medical"
            lower.contains("ઘર") || lower.contains("પરિવાર") || lower.contains("family") -> "Family"
            else -> if (firstNumber != null && (lower.contains("રૂપિયા") || lower.contains("rs") || lower.contains("₹") || lower.contains("ખર્ચ"))) "Other" else ""
        }
        if (category.isNotEmpty() && firstNumber != null && firstNumber > 0.0) {
            return VoiceCaptureAction.AddExpense(
                amount = firstNumber,
                category = category,
                note = text
            )
        }

        return VoiceCaptureAction.Unknown(text)
    }

    /**
     * Local offline "Ask My Data" engine answering everyday questions in Gujarati, Hindi, or English
     * strictly against the user's own stored records.
     */
    fun askMyData(
        query: String,
        txList: List<FinanceTxEntity>,
        leaves: List<LeaveBalanceEntity>,
        fuelLogs: List<FuelLogEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        books: List<BookEntity>,
        studyMinutesTotal: Int,
        todayEpochDay: Long
    ): String {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return "પ્રશ્ન લખો (દા.ત. \"આ મહિને પેટ્રોલ ખર્ચ?\" અથવા \"કેટલી CL બાકી છે?\")"

        val (curYear, curMonth) = RecallScheduler.epochDayYearMonth(todayEpochDay)
        val monthTx = txList.filter { tx ->
            val (y, m) = RecallScheduler.epochDayYearMonth(tx.dateEpochDay)
            y == curYear && m == curMonth
        }

        return when {
            q.contains("પેટ્રોલ") || q.contains("petrol") || q.contains("fuel") || q.contains("ઈંધણ") -> {
                val fuelSpend = monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE && it.category.equals("Fuel", ignoreCase = true) }.sumOf { it.amount }
                val fuelLogSpend = fuelLogs.filter {
                    val (y, m) = RecallScheduler.epochDayYearMonth(it.dateEpochDay)
                    y == curYear && m == curMonth
                }.sumOf { it.costAmount }
                val total = fuelSpend + fuelLogSpend
                "આ મહિને પેટ્રોલ/ઈંધણ ખર્ચ: ${if (total > 0) formatRupee(total) else "---"} (ફાઇનાન્સ: ${formatRupee(fuelSpend)}, વાહન લોગ: ${formatRupee(fuelLogSpend)})"
            }
            q.contains("માઈલેજ") || q.contains("mileage") || q.contains("km/l") -> {
                val avg = computeAverageMileage(fuelLogs)
                "સરેરાશ વાહન માઈલેજ: ${if (avg != null) "$avg km/L" else "--- (ઓછામાં ઓછી 2 ફ્યુઅલ એન્ટ્રી ઉમેરો)"}"
            }
            q.contains("cl") || q.contains("el") || q.contains("hpl") || q.contains("રજા") || q.contains("leave") -> {
                if (leaves.isEmpty()) return "રજા બેલેન્સ: ---"
                val summary = leaves.joinToString(" • ") { "${it.leaveType}: ${it.remaining}/${it.totalAllowed} બાકી" }
                "તમારું રજા બેલેન્સ — $summary"
            }
            q.contains("ખર્ચ") || q.contains("expense") || q.contains("આવક") || q.contains("income") || q.contains("બજેટ") -> {
                val exp = monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE }.sumOf { it.amount }
                val inc = monthTx.filter { it.typeEnum == FinanceTxType.INCOME }.sumOf { it.amount }
                "આ મહિનો — આવક: ${formatRupee(inc)} | ખર્ચ: ${formatRupee(exp)} | બચત: ${formatRupee(inc - exp)}"
            }
            q.contains("habit") || q.contains("ટેવ") || q.contains("streak") || q.contains("સ્ટ્રીક") -> {
                val best = computeBestActiveHabitStreak(habits, habitLogs, todayEpochDay)
                "શ્રેષ્ઠ એક્ટિવ Habit Streak: $best દિવસ (${habits.size} કુલ ટેવો)"
            }
            q.contains("book") || q.contains("પુસ્તક") || q.contains("વાંચન") -> {
                val active = books.count { !it.isFinished }
                val done = books.count { it.isFinished }
                "પુસ્તકો — વાંચન ચાલુ: $active | પૂર્ણ: $done"
            }
            q.contains("study") || q.contains("અભ્યાસ") || q.contains("focus") || q.contains("કલાક") -> {
                "કુલ ફોકસ અભ્યાસ સમય: ${if (studyMinutesTotal > 0) RecallScheduler.formatDurationMinutes(studyMinutesTotal) else "---"}"
            }
            else -> {
                val exp = monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE }.sumOf { it.amount }
                val cl = leaves.firstOrNull { it.leaveType.equals("CL", ignoreCase = true) }?.remaining
                "ઝડપી સારાંશ — આ મહિને ખર્ચ: ${formatRupee(exp)} • CL બાકી: ${cl ?: "---"} • શ્રેષ્ઠ Streak: ${computeBestActiveHabitStreak(habits, habitLogs, todayEpochDay)}d"
            }
        }
    }

    /** Generates a clean, shareable/printable plain-text Monthly Summary Report. */
    fun buildMonthlyReport(input: MonthlySummaryInput): String {
        val pct = if (input.tasksTotal > 0) "${(input.tasksCompleted * 100) / input.tasksTotal}%" else "---"
        val balance = input.incomeTotal - input.expenseTotal
        val mileageStr = input.avgMileageKmpl?.let { "$it km/L" } ?: "---"
        val studyStr = if (input.studyMinutesTotal > 0) RecallScheduler.formatDurationMinutes(input.studyMinutesTotal) else "---"
        return buildString {
            appendLine("════════════════════════════")
            appendLine("  NAVIN APP • MONTHLY SUMMARY")
            appendLine("  ${input.monthLabel}")
            appendLine("════════════════════════════")
            appendLine()
            appendLine("📚 Study Hours: $studyStr")
            appendLine("✅ Task Completion: ${input.tasksCompleted}/${input.tasksTotal} ($pct)")
            appendLine("🔥 Best Habit Streak: ${input.habitStreakDays} days")
            appendLine("🏛️ Leave Summary: ${displayOrDash(input.leaveSummary)}")
            appendLine("💰 Income: ${formatRupee(input.incomeTotal)}")
            appendLine("💸 Expense: ${formatRupee(input.expenseTotal)}")
            appendLine("📈 Net Balance: ${formatRupee(balance)}")
            appendLine("🏍️ Avg Fuel Mileage: $mileageStr")
            appendLine()
            appendLine("Generated offline by Navin App (Study + Life OS)")
        }
    }
}
