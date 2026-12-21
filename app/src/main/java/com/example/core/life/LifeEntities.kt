package com.example.core.life

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppMode(val wireValue: String) {
    STUDY("study"),
    LIFE("life");

    companion object {
        fun fromWire(value: String?): AppMode =
            entries.firstOrNull { it.wireValue == value } ?: STUDY
    }
}

enum class FinanceTxType(val wireValue: String) {
    EXPENSE("expense"),
    INCOME("income");

    companion object {
        fun fromWire(value: String?): FinanceTxType =
            entries.firstOrNull { it.wireValue == value } ?: EXPENSE
    }
}

enum class LedgerDirection(val wireValue: String) {
    GIVEN("given"),     // I lent money to someone
    TAKEN("taken");     // I borrowed money from someone

    companion object {
        fun fromWire(value: String?): LedgerDirection =
            entries.firstOrNull { it.wireValue == value } ?: GIVEN
    }
}

enum class LifeEventType(val wireValue: String) {
    EXAM("exam"),
    BIRTHDAY("birthday"),
    ANNIVERSARY("anniversary"),
    RENEWAL("renewal"),
    BILL("bill"),
    LEAVE("leave"),
    PERSONAL("personal");

    companion object {
        fun fromWire(value: String?): LifeEventType =
            entries.firstOrNull { it.wireValue == value } ?: PERSONAL
    }
}

enum class JournalMood(val wireValue: String, val emoji: String) {
    GREAT("great", "😊"),
    CALM("calm", "😌"),
    NEUTRAL("neutral", "😐"),
    TIRED("tired", "😔"),
    STRESSED("stressed", "😤");

    companion object {
        fun fromWire(value: String?): JournalMood =
            entries.firstOrNull { it.wireValue == value } ?: CALM
    }
}

// ---- 1. Habits, Health & Daily Wellness ----

@Entity(tableName = "life_habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val iconKey: String = "check",
    val targetPerDay: Int = 1,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_habit_logs", primaryKeys = ["habitId", "epochDay"])
data class HabitLogEntity(
    val habitId: String,
    val epochDay: Long,
    val completed: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_daily_wellness")
data class DailyWellnessEntity(
    @PrimaryKey val epochDay: Long,
    val waterGlasses: Int = 0,
    val sleepHours: Float = 0f,
    val stepsOrMinutes: Int = 0,
    val digitalDetoxDone: Boolean = false,
    val noJunkDone: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

// ---- 2. Complete Money Manager ----

@Entity(tableName = "life_finance_tx")
data class FinanceTxEntity(
    @PrimaryKey val id: String,
    val txType: String = FinanceTxType.EXPENSE.wireValue,
    val amount: Double,
    val category: String, // Fuel, Food, Books/Study, Travel, Recharge, Family, Medical, Salary, Other
    val paymentMode: String = "UPI", // Cash, UPI
    val dateEpochDay: Long,
    val note: String = "",
    val receiptUri: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val typeEnum: FinanceTxType get() = FinanceTxType.fromWire(txType)
}

@Entity(tableName = "life_savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val targetEpochDay: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_ledger_entries")
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val personName: String,
    val amount: Double,
    val direction: String = LedgerDirection.GIVEN.wireValue,
    val dateEpochDay: Long,
    val note: String = "",
    val isSettled: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val directionEnum: LedgerDirection get() = LedgerDirection.fromWire(direction)
}

@Entity(tableName = "life_bills_emi")
data class BillEmiEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val billType: String = "Bill", // Recharge, Electricity, EMI, Subscription, Other
    val dueEpochDay: Long,
    val isRecurringMonthly: Boolean = true,
    val isPaid: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_investments")
data class InvestmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: String = "SIP", // IPO, SIP, FD, Mutual Fund, Other
    val investedAmount: Double,
    val currentValue: Double,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

// ---- 3. Vehicle & Travel Log ----

@Entity(tableName = "life_vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val vehicleNumber: String = "",
    val vehicleType: String = "Bike", // Bike, Car, Scooter
    val insuranceDueEpochDay: Long = 0L,
    val pucDueEpochDay: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_fuel_logs")
data class FuelLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val dateEpochDay: Long,
    val liters: Double,
    val costAmount: Double,
    val odometerKm: Double,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_service_logs")
data class ServiceLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val dateEpochDay: Long,
    val serviceTitle: String,
    val costAmount: Double,
    val odometerKm: Double,
    val nextServiceKm: Double = 0.0,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

// ---- 4. Duty, Leave & Field Log ----

@Entity(tableName = "life_leave_balances")
data class LeaveBalanceEntity(
    @PrimaryKey val id: String,
    val leaveType: String, // CL, EL, HPL, Custom
    val totalAllowed: Int,
    val usedCount: Int = 0,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val remaining: Int get() = (totalAllowed - usedCount).coerceAtLeast(0)
}

@Entity(tableName = "life_field_diary")
data class FieldDiaryEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val location: String,
    val activityNote: String,
    val isLeaveDay: Boolean = false,
    val leaveType: String = "",
    val photoUri: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

// ---- 5. Unified Calendar & Important Dates ----

@Entity(tableName = "life_events")
data class LifeEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val epochDay: Long,
    val eventType: String = LifeEventType.PERSONAL.wireValue,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "08:00",
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val typeEnum: LifeEventType get() = LifeEventType.fromWire(eventType)
}

// ---- 6. Digital Diary, Books, Quotes & Emergency Utility Box ----

@Entity(tableName = "life_journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val epochDay: Long,
    val mood: String = JournalMood.CALM.wireValue,
    val promptGood: String = "",     // આજે શું સારું થયું?
    val promptLearned: String = "",  // આજે શું શીખ્યું?
    val promptFocus: String = "",    // આવતીકાલનું ફોકસ?
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
) {
    val moodEnum: JournalMood get() = JournalMood.fromWire(mood)
}

@Entity(tableName = "life_books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "",
    val totalPages: Int,
    val currentPage: Int = 0,
    val isFinished: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_quotes")
data class QuoteEntity(
    @PrimaryKey val id: String,
    val text: String,
    val author: String = "",
    val tag: String = "Life",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

@Entity(tableName = "life_utility_info")
data class UtilityInfoEntity(
    @PrimaryKey val id: String = "primary_utility",
    val bloodGroup: String = "",
    val emergencyContactName1: String = "",
    val emergencyContactPhone1: String = "",
    val emergencyContactName2: String = "",
    val emergencyContactPhone2: String = "",
    val vehicleNumber: String = "",
    val medicalNote: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val dirty: Boolean = true
)

object LifeDefaults {
    val expenseCategories = listOf(
        "Fuel", "Food", "Books/Study", "Travel", "Recharge", "Family", "Medical", "Other"
    )
    val incomeCategories = listOf(
        "Salary", "Scholarship", "Freelance", "Family", "Other"
    )
    val paymentModes = listOf("UPI", "Cash")
    val billTypes = listOf("Recharge", "Electricity", "EMI", "Subscription", "Other")
    val investmentKinds = listOf("IPO", "SIP", "FD", "Mutual Fund", "Other")
    val vehicleTypes = listOf("Bike", "Car", "Scooter")
}
