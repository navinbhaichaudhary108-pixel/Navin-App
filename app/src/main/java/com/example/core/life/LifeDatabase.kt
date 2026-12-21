package com.example.core.life

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        DailyWellnessEntity::class,
        FinanceTxEntity::class,
        SavingsGoalEntity::class,
        LedgerEntryEntity::class,
        BillEmiEntity::class,
        InvestmentEntity::class,
        VehicleEntity::class,
        FuelLogEntity::class,
        ServiceLogEntity::class,
        LeaveBalanceEntity::class,
        FieldDiaryEntity::class,
        LifeEventEntity::class,
        JournalEntryEntity::class,
        BookEntity::class,
        QuoteEntity::class,
        UtilityInfoEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun lifeDao(): LifeDao

    companion object {
        @Volatile
        private var INSTANCE: LifeDatabase? = null

        fun getInstance(context: Context): LifeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeDatabase::class.java,
                    "navin_life_os.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureStarterData(dao: LifeDao) {
            val now = System.currentTimeMillis()
            if (dao.countHabits() == 0) {
                dao.upsertHabits(
                    listOf(
                        HabitEntity(id = "hab_wake", title = "વહેલા ઉઠવું (Wake up early)", iconKey = "sunny", isDefault = true, sortOrder = 0, updatedAtMs = now, dirty = false),
                        HabitEntity(id = "hab_yoga", title = "યોગ / કસરત (Yoga / Exercise)", iconKey = "fitness", isDefault = true, sortOrder = 1, updatedAtMs = now, dirty = false),
                        HabitEntity(id = "hab_walk", title = "ચાલવું / દોડવું (Walk / Run)", iconKey = "directions_walk", isDefault = true, sortOrder = 2, updatedAtMs = now, dirty = false),
                        HabitEntity(id = "hab_detox", title = "ડિજિટલ ડિટોક્સ / નો જંક", iconKey = "shield", isDefault = true, sortOrder = 3, updatedAtMs = now, dirty = false)
                    )
                )
            }
            if (dao.countLeaveBalances() == 0) {
                dao.upsertLeaveBalances(
                    listOf(
                        LeaveBalanceEntity(id = "lv_cl", leaveType = "CL", totalAllowed = 12, usedCount = 0, note = "Casual Leave", updatedAtMs = now, dirty = false),
                        LeaveBalanceEntity(id = "lv_el", leaveType = "EL", totalAllowed = 30, usedCount = 0, note = "Earned Leave", updatedAtMs = now, dirty = false),
                        LeaveBalanceEntity(id = "lv_hpl", leaveType = "HPL", totalAllowed = 20, usedCount = 0, note = "Half Pay Leave", updatedAtMs = now, dirty = false)
                    )
                )
            }
        }
    }
}
