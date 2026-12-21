package com.example.core.todo

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class TodoHorizon(val wireValue: String) {
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly");

    companion object {
        fun fromWire(value: String?): TodoHorizon =
            entries.firstOrNull { it.wireValue == value } ?: DAILY
    }
}

enum class TodoTimeSlot(val wireValue: String, val sortOrder: Int) {
    MORNING("morning", 0),
    AFTERNOON("afternoon", 1),
    EVENING("evening", 2),
    NIGHT("night", 3),
    ANYTIME("anytime", 4);

    companion object {
        fun fromWire(value: String?): TodoTimeSlot =
            entries.firstOrNull { it.wireValue == value } ?: ANYTIME
    }
}

enum class TodoPriority(val wireValue: String, val sortOrder: Int) {
    HIGH("high", 0),
    MEDIUM("medium", 1),
    LOW("low", 2);

    companion object {
        fun fromWire(value: String?): TodoPriority =
            entries.firstOrNull { it.wireValue == value } ?: MEDIUM
    }
}

enum class TodoEnergyLevel(val wireValue: String) {
    HIGH_FOCUS("high_focus"),
    LIGHT("light");

    companion object {
        fun fromWire(value: String?): TodoEnergyLevel =
            entries.firstOrNull { it.wireValue == value } ?: HIGH_FOCUS
    }
}

enum class TodoRepeatRule(val wireValue: String) {
    NONE("none"),
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly");

    companion object {
        fun fromWire(value: String?): TodoRepeatRule =
            entries.firstOrNull { it.wireValue == value } ?: NONE
    }
}

data class TodoSubTask(
    val id: String,
    val title: String,
    val isDone: Boolean = false
)

object TodoSubTaskCodec {
    fun encode(list: List<TodoSubTask>): String {
        val arr = JSONArray()
        list.forEach { st ->
            arr.put(
                JSONObject().apply {
                    put("id", st.id)
                    put("title", st.title.take(160))
                    put("isDone", st.isDone)
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<TodoSubTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) continue
                    add(
                        TodoSubTask(
                            id = obj.optString("id").ifBlank { "st_$i" },
                            title = title,
                            isDone = obj.optBoolean("isDone", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Rich exam-ready task entity persisted offline via Room and synced per-user to Firestore.
 */
@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val horizon: String = TodoHorizon.DAILY.wireValue,
    val timeSlot: String = TodoTimeSlot.ANYTIME.wireValue,
    val scheduledTime: String = "", // optional e.g. "06:30" or "18:00"
    val priority: String = TodoPriority.MEDIUM.wireValue,
    val energyLevel: String = TodoEnergyLevel.HIGH_FOCUS.wireValue,
    val subjectTag: String = "General Studies",
    val category: String = "Reading", // Reading | MCQ | Revision | Mock Test | Notes
    val estimatedMinutes: Int = 30,
    val dueDateEpochDay: Long = 0L,
    val reminderTime: String = "", // optional "HH:mm"
    val repeatRule: String = TodoRepeatRule.NONE.wireValue,
    val subTasksJson: String = "[]",
    val isTopThree: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAtMs: Long = 0L,
    val reflectionNote: String = "",
    val linkedRecallId: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val horizonEnum: TodoHorizon get() = TodoHorizon.fromWire(horizon)
    val timeSlotEnum: TodoTimeSlot get() = TodoTimeSlot.fromWire(timeSlot)
    val priorityEnum: TodoPriority get() = TodoPriority.fromWire(priority)
    val energyEnum: TodoEnergyLevel get() = TodoEnergyLevel.fromWire(energyLevel)
    val repeatEnum: TodoRepeatRule get() = TodoRepeatRule.fromWire(repeatRule)
    val subTasks: List<TodoSubTask> get() = TodoSubTaskCodec.decode(subTasksJson)
}

@Entity(tableName = "daily_reflections")
data class DailyReflectionEntity(
    @PrimaryKey val epochDay: Long,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

data class TodoRoutineTemplate(
    val id: String,
    val titleGu: String,
    val titleHi: String,
    val titleEn: String,
    val subjectTag: String,
    val category: String,
    val timeSlot: TodoTimeSlot,
    val priority: TodoPriority,
    val energyLevel: TodoEnergyLevel,
    val estimatedMinutes: Int
)

object TodoTemplates {
    val routines: List<TodoRoutineTemplate> = listOf(
        TodoRoutineTemplate(
            id = "tpl_current_affairs",
            titleGu = "કરંટ અફેર્સ",
            titleHi = "करंट अफेयर्स",
            titleEn = "Current Affairs",
            subjectTag = "કરંટ અફેર્સ",
            category = "Reading",
            timeSlot = TodoTimeSlot.MORNING,
            priority = TodoPriority.HIGH,
            energyLevel = TodoEnergyLevel.LIGHT,
            estimatedMinutes = 30
        ),
        TodoRoutineTemplate(
            id = "tpl_mcq_20",
            titleGu = "20 MCQ પ્રેક્ટિસ",
            titleHi = "20 MCQ प्रैक्टिस",
            titleEn = "20 MCQ Practice",
            subjectTag = "General Studies",
            category = "MCQ",
            timeSlot = TodoTimeSlot.AFTERNOON,
            priority = TodoPriority.HIGH,
            energyLevel = TodoEnergyLevel.HIGH_FOCUS,
            estimatedMinutes = 25
        ),
        TodoRoutineTemplate(
            id = "tpl_pyq_analysis",
            titleGu = "PYQ વિશ્લેષણ",
            titleHi = "PYQ विश्लेषण",
            titleEn = "PYQ Analysis",
            subjectTag = "બંધારણ (Constitution)",
            category = "Mock Test",
            timeSlot = TodoTimeSlot.EVENING,
            priority = TodoPriority.MEDIUM,
            energyLevel = TodoEnergyLevel.HIGH_FOCUS,
            estimatedMinutes = 40
        ),
        TodoRoutineTemplate(
            id = "tpl_polity_rev",
            titleGu = "બંધારણ રિવિઝન",
            titleHi = "संविधान रिवीजन",
            titleEn = "Constitution Revision",
            subjectTag = "બંધારણ (Constitution)",
            category = "Revision",
            timeSlot = TodoTimeSlot.MORNING,
            priority = TodoPriority.HIGH,
            energyLevel = TodoEnergyLevel.HIGH_FOCUS,
            estimatedMinutes = 45
        ),
        TodoRoutineTemplate(
            id = "tpl_short_notes",
            titleGu = "શોર્ટ નોટ્સ",
            titleHi = "शॉर्ट नोट्स",
            titleEn = "Short Notes",
            subjectTag = "General Studies",
            category = "Notes",
            timeSlot = TodoTimeSlot.NIGHT,
            priority = TodoPriority.LOW,
            energyLevel = TodoEnergyLevel.LIGHT,
            estimatedMinutes = 20
        )
    )

    val categories: List<String> = listOf("Reading", "MCQ", "Revision", "Mock Test", "Notes")
}

object TodoLogic {
    const val MAX_TOP_THREE = 3

    fun nextRepeatEpochDay(currentDueDay: Long, rule: TodoRepeatRule): Long? = when (rule) {
        TodoRepeatRule.NONE -> null
        TodoRepeatRule.DAILY -> currentDueDay + 1L
        TodoRepeatRule.WEEKLY -> currentDueDay + 7L
        TodoRepeatRule.MONTHLY -> currentDueDay + 30L
    }

    fun canPinTopThree(items: List<TodoItemEntity>, todayEpochDay: Long, candidateId: String?): Boolean {
        val currentPinned = items.count {
            it.isTopThree && !it.isCompleted &&
                it.horizonEnum == TodoHorizon.DAILY &&
                it.dueDateEpochDay == todayEpochDay &&
                it.id != candidateId
        }
        return currentPinned < MAX_TOP_THREE
    }

    fun scheduledHour(scheduledTime: String, fallbackSlot: TodoTimeSlot): Int {
        val parsed = scheduledTime.trim().split(":").firstOrNull()?.toIntOrNull()
        if (parsed != null && parsed in 0..23) return parsed
        return when (fallbackSlot) {
            TodoTimeSlot.MORNING -> 7
            TodoTimeSlot.AFTERNOON -> 14
            TodoTimeSlot.EVENING -> 18
            TodoTimeSlot.NIGHT -> 21
            TodoTimeSlot.ANYTIME -> 10
        }
    }

    fun shouldPromptRecallBridge(category: String): Boolean {
        val c = category.trim().lowercase()
        return c == "reading" || c == "revision" || c == "notes"
    }

    fun parseAiLinesToTasks(rawBody: String): List<String> {
        return rawBody.lines()
            .map { it.trim() }
            .filter { line ->
                line.startsWith("-") || line.startsWith("*") || line.startsWith("•") ||
                    Regex("""^\d+[\.)]\s+""").containsMatchIn(line)
            }
            .map { line ->
                line.replaceFirst(Regex("""^[-*•]\s*|\d+[\.)]\s*"""), "")
                    .replace("**", "")
                    .trim()
            }
            .filter { it.length in 3..140 }
            .distinct()
            .take(8)
    }
}
