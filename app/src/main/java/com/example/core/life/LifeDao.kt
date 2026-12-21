package com.example.core.life

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeDao {
    // Habits
    @Query("SELECT * FROM life_habits ORDER BY sortOrder ASC, title ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT COUNT(*) FROM life_habits")
    suspend fun countHabits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(item: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(items: List<HabitEntity>)

    @Query("DELETE FROM life_habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("SELECT * FROM life_habit_logs ORDER BY epochDay DESC")
    fun observeHabitLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Query("SELECT * FROM life_daily_wellness ORDER BY epochDay DESC")
    fun observeDailyWellness(): Flow<List<DailyWellnessEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyWellness(item: DailyWellnessEntity)

    // Finance
    @Query("SELECT * FROM life_finance_tx ORDER BY dateEpochDay DESC, updatedAtMs DESC")
    fun observeFinanceTx(): Flow<List<FinanceTxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinanceTx(item: FinanceTxEntity)

    @Query("DELETE FROM life_finance_tx WHERE id = :id")
    suspend fun deleteFinanceTx(id: String)

    @Query("SELECT * FROM life_savings_goals ORDER BY updatedAtMs DESC")
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsGoal(item: SavingsGoalEntity)

    @Query("DELETE FROM life_savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoal(id: String)

    @Query("SELECT * FROM life_ledger_entries ORDER BY isSettled ASC, dateEpochDay DESC")
    fun observeLedgerEntries(): Flow<List<LedgerEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgerEntry(item: LedgerEntryEntity)

    @Query("DELETE FROM life_ledger_entries WHERE id = :id")
    suspend fun deleteLedgerEntry(id: String)

    @Query("SELECT * FROM life_bills_emi ORDER BY isPaid ASC, dueEpochDay ASC")
    fun observeBills(): Flow<List<BillEmiEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(item: BillEmiEntity)

    @Query("DELETE FROM life_bills_emi WHERE id = :id")
    suspend fun deleteBill(id: String)

    @Query("SELECT * FROM life_investments ORDER BY updatedAtMs DESC")
    fun observeInvestments(): Flow<List<InvestmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvestment(item: InvestmentEntity)

    @Query("DELETE FROM life_investments WHERE id = :id")
    suspend fun deleteInvestment(id: String)

    // Vehicles
    @Query("SELECT * FROM life_vehicles ORDER BY updatedAtMs DESC")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(item: VehicleEntity)

    @Query("DELETE FROM life_vehicles WHERE id = :id")
    suspend fun deleteVehicle(id: String)

    @Query("SELECT * FROM life_fuel_logs ORDER BY dateEpochDay DESC, odometerKm DESC")
    fun observeFuelLogs(): Flow<List<FuelLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFuelLog(item: FuelLogEntity)

    @Query("DELETE FROM life_fuel_logs WHERE id = :id")
    suspend fun deleteFuelLog(id: String)

    @Query("SELECT * FROM life_service_logs ORDER BY dateEpochDay DESC")
    fun observeServiceLogs(): Flow<List<ServiceLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServiceLog(item: ServiceLogEntity)

    @Query("DELETE FROM life_service_logs WHERE id = :id")
    suspend fun deleteServiceLog(id: String)

    // Duty & Leave
    @Query("SELECT * FROM life_leave_balances ORDER BY leaveType ASC")
    fun observeLeaveBalances(): Flow<List<LeaveBalanceEntity>>

    @Query("SELECT COUNT(*) FROM life_leave_balances")
    suspend fun countLeaveBalances(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaveBalance(item: LeaveBalanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaveBalances(items: List<LeaveBalanceEntity>)

    @Query("DELETE FROM life_leave_balances WHERE id = :id")
    suspend fun deleteLeaveBalance(id: String)

    @Query("SELECT * FROM life_field_diary ORDER BY dateEpochDay DESC, updatedAtMs DESC")
    fun observeFieldDiary(): Flow<List<FieldDiaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFieldDiary(item: FieldDiaryEntity)

    @Query("DELETE FROM life_field_diary WHERE id = :id")
    suspend fun deleteFieldDiary(id: String)

    // Calendar Events
    @Query("SELECT * FROM life_events ORDER BY epochDay ASC")
    fun observeLifeEvents(): Flow<List<LifeEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLifeEvent(item: LifeEventEntity)

    @Query("DELETE FROM life_events WHERE id = :id")
    suspend fun deleteLifeEvent(id: String)

    // Vault (Journal, Books, Quotes, Utility)
    @Query("SELECT * FROM life_journal_entries ORDER BY epochDay DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(item: JournalEntryEntity)

    @Query("SELECT * FROM life_books ORDER BY isFinished ASC, updatedAtMs DESC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(item: BookEntity)

    @Query("DELETE FROM life_books WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query("SELECT * FROM life_quotes ORDER BY updatedAtMs DESC")
    fun observeQuotes(): Flow<List<QuoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuote(item: QuoteEntity)

    @Query("DELETE FROM life_quotes WHERE id = :id")
    suspend fun deleteQuote(id: String)

    @Query("SELECT * FROM life_utility_info WHERE id = 'primary_utility' LIMIT 1")
    fun observeUtilityInfo(): Flow<UtilityInfoEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUtilityInfo(item: UtilityInfoEntity)

    // Dirty reads for cloud sync pull/push (direct snapshots)
    @Query("SELECT * FROM life_habits")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM life_habit_logs")
    suspend fun getAllHabitLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM life_daily_wellness")
    suspend fun getAllDailyWellness(): List<DailyWellnessEntity>

    @Query("SELECT * FROM life_finance_tx")
    suspend fun getAllFinanceTx(): List<FinanceTxEntity>

    @Query("SELECT * FROM life_savings_goals")
    suspend fun getAllSavingsGoals(): List<SavingsGoalEntity>

    @Query("SELECT * FROM life_ledger_entries")
    suspend fun getAllLedgerEntries(): List<LedgerEntryEntity>

    @Query("SELECT * FROM life_bills_emi")
    suspend fun getAllBills(): List<BillEmiEntity>

    @Query("SELECT * FROM life_investments")
    suspend fun getAllInvestments(): List<InvestmentEntity>

    @Query("SELECT * FROM life_vehicles")
    suspend fun getAllVehicles(): List<VehicleEntity>

    @Query("SELECT * FROM life_fuel_logs")
    suspend fun getAllFuelLogs(): List<FuelLogEntity>

    @Query("SELECT * FROM life_service_logs")
    suspend fun getAllServiceLogs(): List<ServiceLogEntity>

    @Query("SELECT * FROM life_leave_balances")
    suspend fun getAllLeaveBalances(): List<LeaveBalanceEntity>

    @Query("SELECT * FROM life_field_diary")
    suspend fun getAllFieldDiary(): List<FieldDiaryEntity>

    @Query("SELECT * FROM life_events")
    suspend fun getAllLifeEvents(): List<LifeEventEntity>

    @Query("SELECT * FROM life_journal_entries")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM life_books")
    suspend fun getAllBooks(): List<BookEntity>

    @Query("SELECT * FROM life_quotes")
    suspend fun getAllQuotes(): List<QuoteEntity>

    @Query("SELECT * FROM life_utility_info WHERE id = 'primary_utility' LIMIT 1")
    suspend fun getUtilityInfo(): UtilityInfoEntity?
}
