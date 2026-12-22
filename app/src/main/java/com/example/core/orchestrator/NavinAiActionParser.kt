package com.example.core.orchestrator

import com.example.core.recall.RecallScheduler
import java.util.UUID

/**
 * Structured, user-confirmed app actions triggered directly from Navin AI Chat.
 * Nothing mutates Room/Firestore until the user taps Confirm on the rendered card.
 */
sealed interface NavinAiPendingAction {
    val id: String
    val sourceQuery: String

    data class AddTodo(
        override val id: String = newActionId("todo"),
        override val sourceQuery: String,
        val title: String,
        val subject: String = "General Studies",
        val estimatedMinutes: Int = 30,
        val dueEpochDay: Long = RecallScheduler.todayEpochDay()
    ) : NavinAiPendingAction

    data class AddRecallTopic(
        override val id: String = newActionId("recall"),
        override val sourceQuery: String,
        val subject: String,
        val title: String,
        val estimatedMinutes: Int = 25
    ) : NavinAiPendingAction

    data class StartFocus(
        override val id: String = newActionId("focus"),
        override val sourceQuery: String,
        val title: String,
        val subject: String = "General Studies",
        val minutes: Int = 25
    ) : NavinAiPendingAction

    data class AddExpense(
        override val id: String = newActionId("exp"),
        override val sourceQuery: String,
        val amount: Double,
        val category: String,
        val note: String
    ) : NavinAiPendingAction

    data class AddDutyNote(
        override val id: String = newActionId("duty"),
        override val sourceQuery: String,
        val location: String,
        val note: String
    ) : NavinAiPendingAction

    data class RevisionCheck(
        override val id: String = newActionId("revchk"),
        override val sourceQuery: String
    ) : NavinAiPendingAction

    companion object {
        private fun newActionId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
    }
}

enum class ActionCardStatus {
    PENDING,
    CONFIRMED,
    DISMISSED
}

data class NavinAiActionCardState(
    val action: NavinAiPendingAction,
    val status: ActionCardStatus = ActionCardStatus.PENDING,
    val confirmationMessage: String = ""
)

/**
 * Deterministic multilingual parser (Gujarati, Hindi, English) that detects
 * actionable Study & Life OS commands inside Navin AI Chat.
 */
object NavinAiActionParser {

    private val numberRegex = Regex("""(\d+(?:\.\d{1,2})?)""")
    private val currencyRegex = Regex("""(?:₹|rs\.?|inr)\s*(\d+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '૦'..'૯' -> sb.append(('0'.code + (ch.code - '૦'.code)).toChar())
                in '०'..'९' -> sb.append(('0'.code + (ch.code - '०'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parse(rawInput: String, todayEpochDay: Long = RecallScheduler.todayEpochDay()): NavinAiPendingAction? {
        val trimmed = rawInput.trim()
        if (trimmed.length < 3) return null
        val norm = normalizeDigits(trimmed)
        val lower = norm.lowercase()

        // 1. Live Smart Recall / Revision status check
        if (containsAny(
                lower,
                "રિવિઝન ચેક", "રિવિઝન સ્ટેટસ", "revision check", "smart recall status",
                "रिवीज़न चेक", "रिवीजन चेक", "due topics", "આજનું રિવિઝન"
            )
        ) {
            return NavinAiPendingAction.RevisionCheck(sourceQuery = trimmed)
        }

        // 2. Expense logging (Life OS Money Manager)
        val hasCurrency = norm.contains('₹') || currencyRegex.containsMatchIn(norm)
        val hasExpenseWord = containsAny(
            lower,
            "ખર્ચ", "expense", "spent", "rupee", "rupees", "खर्च", "પૈસા", "बिल", "બીલ"
        )
        if (hasCurrency || hasExpenseWord) {
            val amount = currencyRegex.find(norm)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                ?: numberRegex.find(norm)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            if (amount != null && amount > 0.0) {
                val category = detectExpenseCategory(lower)
                val cleanNote = stripPrefixes(
                    trimmed,
                    listOf("ખર્ચ ઉમેરો", "ખર્ચ", "expense", "add expense", "spent", "खर्च जोड़ें", "खर्च", "₹")
                ).replace(amount.toInt().toString(), "").trim().ifBlank { category }
                return NavinAiPendingAction.AddExpense(
                    sourceQuery = trimmed,
                    amount = amount,
                    category = category,
                    note = cleanNote.take(120)
                )
            }
        }

        // 3. Duty / Field Diary note (Life OS)
        if (containsAny(
                lower,
                "ડ્યુટી નોટ", "ફિલ્ડ નોટ", "ફિલ્ડ ડાયરી", "duty note", "field note",
                "field diary", "ड्यूटी नोट", "फील्ड नोट", "फील्ड डायरी"
            )
        ) {
            val payload = stripPrefixes(
                trimmed,
                listOf("ડ્યુટી નોટ", "ફિલ્ડ નોટ", "ફિલ્ડ ડાયરી", "duty note", "field note", "field diary", "ड्यूटी नोट", "फील्ड नोट", "फील्ड डायरी")
            )
            val parts = payload.split("-", "–", "|").map { it.trim() }.filter { it.isNotEmpty() }
            val location = if (parts.size >= 2) parts.first() else ""
            val note = if (parts.size >= 2) parts.drop(1).joinToString(" - ") else payload.ifBlank { trimmed }
            return NavinAiPendingAction.AddDutyNote(
                sourceQuery = trimmed,
                location = location.take(80),
                note = note.take(400)
            )
        }

        // 4. Smart Recall topic add (R1–R5)
        if (containsAny(
                lower,
                "smart recall", "recall માં", "રિવિઝન ઉમેરો", "રિવિઝનમાં ઉમેરો",
                "add to recall", "add recall", "रिवीज़न जोड़ें", "રિકોલ ઉમેરો"
            )
        ) {
            val title = stripPrefixes(
                trimmed,
                listOf(
                    "smart recall માં ઉમેરો", "smart recall", "recall માં ઉમેરો", "recall માં",
                    "રિવિઝનમાં ઉમેરો", "રિવિઝન ઉમેરો", "રિકોલ ઉમેરો",
                    "add to recall", "add recall", "रिवीज़न जोड़ें"
                )
            ).ifBlank { trimmed }
            val subject = IntentClassifier.detectSubject(lower)
            val mins = extractMinutes(lower) ?: 25
            return NavinAiPendingAction.AddRecallTopic(
                sourceQuery = trimmed,
                subject = subject,
                title = title.take(120),
                estimatedMinutes = mins
            )
        }

        // 5. Focus Timer Goal
        if (containsAny(
                lower,
                "ફોકસ", "focus timer", "start focus", "focus goal", "pomodoro", "ફોકસ ટાઇમર",
                "फोकस", "टाइमर शुरू"
            ) && !containsAny(lower, "mcq", "mcqs", "quiz")
        ) {
            val mins = extractMinutes(lower) ?: 25
            val label = stripPrefixes(
                trimmed,
                listOf(
                    "ફોકસ ગોલ", "ફોકસ ટાઇમર", "ફોકસ શરૂ કરો", "ફોકસ",
                    "start focus", "focus timer", "focus goal", "focus",
                    "फोकस गोल", "फोकस टाइमर", "फोकस"
                )
            ).ifBlank { "Focus Session" }
            return NavinAiPendingAction.StartFocus(
                sourceQuery = trimmed,
                title = label.take(100),
                subject = IntentClassifier.detectSubject(lower),
                minutes = mins.coerceIn(5, 180)
            )
        }

        // 6. To-Do task add
        if (containsAny(
                lower,
                "+ ટાસ્ક", "ટાસ્ક ઉમેરો", "add task", "+ task", "to-do", "todo",
                "ટાસ્ક", "+ टास्क", "टास्क जोड़ें", "टास्क"
            )
        ) {
            val isTomorrow = containsAny(lower, "કાલે", "tomorrow", "कल")
            val mins = extractMinutes(lower) ?: 30
            val title = stripPrefixes(
                trimmed,
                listOf(
                    "+ ટાસ્ક ઉમેરો", "ટાસ્ક ઉમેરો", "ટાસ્ક",
                    "+ task", "add task", "add todo", "to-do", "todo",
                    "+ टास्क जोड़ें", "टास्क जोड़ें", "टास्क"
                )
            ).ifBlank { "" }
            if (title.isNotBlank()) {
                return NavinAiPendingAction.AddTodo(
                    sourceQuery = trimmed,
                    title = title.take(140),
                    subject = IntentClassifier.detectSubject(lower),
                    estimatedMinutes = mins,
                    dueEpochDay = if (isTomorrow) todayEpochDay + 1 else todayEpochDay
                )
            }
        }

        return null
    }

    private fun extractMinutes(lower: String): Int? {
        val minRegex = Regex("""(\d{1,3})\s*(?:min|mins|minute|minutes|મિનિટ|मिनट|m\b)""")
        minRegex.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return it.coerceIn(5, 240)
        }
        val hrRegex = Regex("""(\d{1,2})\s*(?:hr|hrs|hour|hours|કલાક|घंटा|घंटे)""")
        hrRegex.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return (it * 60).coerceIn(15, 360)
        }
        return null
    }

    private fun detectExpenseCategory(lower: String): String = when {
        containsAny(lower, "ચા", "નાસ્તો", "જમવાનું", "tea", "food", "lunch", "dinner", "snack", "चाय", "खाना") -> "Food"
        containsAny(lower, "પેટ્રોલ", "petrol", "fuel", "diesel", "ડીઝલ", "पेट्रोल") -> "Fuel"
        containsAny(lower, "બુક", "book", "books", "pen", "note", "notes", "પુસ્તક", "किताब", "study") -> "Study"
        containsAny(lower, "બસ", "ટ્રેન", "bus", "train", "travel", "auto", "मुसाફરી", "यात्रा") -> "Travel"
        containsAny(lower, "બિલ", "bill", "recharge", "રીચાર્જ", "light", "wifi", "बिल") -> "Bills"
        else -> "Other"
    }

    private fun stripPrefixes(input: String, prefixes: List<String>): String {
        var result = input.trim()
        for (p in prefixes.sortedByDescending { it.length }) {
            val idx = result.indexOf(p, ignoreCase = true)
            if (idx == 0) {
                result = result.substring(p.length).trim()
                break
            }
        }
        return result.trimStart(':', '-', '–', '—', '•', ',').trim()
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
