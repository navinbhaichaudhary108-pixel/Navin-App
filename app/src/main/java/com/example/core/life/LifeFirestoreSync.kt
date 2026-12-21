package com.example.core.life

import android.content.Context
import com.example.core.firebase.FirebaseProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

/**
 * Private per-user offline-first Firestore sync for Navin App's Life OS.
 * Stores serialized non-sensitive records under /users/{uid}/life_records/{docId}.
 * NEVER stores passwords, PINs, or sensitive bank credentials.
 */
class LifeFirestoreSync(private val context: Context) {

    private fun firestoreOrNull(): FirebaseFirestore? {
        return runCatching { FirebaseProvider.firestore(context) }.getOrNull()
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "rec_${System.currentTimeMillis()}" }
    }

    suspend fun pushRecord(userId: String, recordType: String, docId: String, payload: JSONObject): Boolean {
        if (userId.isBlank()) return false
        val db = firestoreOrNull() ?: return false
        val jsonStr = payload.toString()
        if (jsonStr.length > 8000) return false
        return runCatching {
            val safeDocId = sanitizeId(docId)
            val data = hashMapOf<String, Any>(
                "userId" to userId,
                "recordType" to recordType,
                "payloadJson" to jsonStr,
                "updatedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("life_records").document(safeDocId)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteRecord(userId: String, docId: String) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            db.collection("users").document(userId)
                .collection("life_records").document(sanitizeId(docId))
                .delete()
                .await()
        }
    }

    suspend fun pullAll(userId: String, dao: LifeDao) {
        if (userId.isBlank()) return
        val db = firestoreOrNull() ?: return
        runCatching {
            val snap = db.collection("users").document(userId)
                .collection("life_records")
                .get()
                .await()

            for (doc in snap.documents) {
                val type = doc.getString("recordType") ?: continue
                val rawJson = doc.getString("payloadJson") ?: continue
                val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: continue
                when (type) {
                    "habit" -> dao.upsertHabit(
                        HabitEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            iconKey = obj.optString("iconKey", "check"),
                            targetPerDay = obj.optInt("targetPerDay", 1),
                            isDefault = obj.optBoolean("isDefault", false),
                            sortOrder = obj.optInt("sortOrder", 0),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "habit_log" -> dao.upsertHabitLog(
                        HabitLogEntity(
                            habitId = obj.optString("habitId"),
                            epochDay = obj.optLong("epochDay"),
                            completed = obj.optBoolean("completed", true),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "wellness" -> dao.upsertDailyWellness(
                        DailyWellnessEntity(
                            epochDay = obj.optLong("epochDay"),
                            waterGlasses = obj.optInt("waterGlasses"),
                            sleepHours = obj.optDouble("sleepHours", 0.0).toFloat(),
                            stepsOrMinutes = obj.optInt("stepsOrMinutes"),
                            digitalDetoxDone = obj.optBoolean("digitalDetoxDone"),
                            noJunkDone = obj.optBoolean("noJunkDone"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "finance_tx" -> dao.upsertFinanceTx(
                        FinanceTxEntity(
                            id = obj.optString("id"),
                            txType = obj.optString("txType", "expense"),
                            amount = obj.optDouble("amount"),
                            category = obj.optString("category", "Other"),
                            paymentMode = obj.optString("paymentMode", "UPI"),
                            dateEpochDay = obj.optLong("dateEpochDay"),
                            note = obj.optString("note"),
                            receiptUri = "",
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "savings_goal" -> dao.upsertSavingsGoal(
                        SavingsGoalEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            targetAmount = obj.optDouble("targetAmount"),
                            savedAmount = obj.optDouble("savedAmount"),
                            targetEpochDay = obj.optLong("targetEpochDay"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "ledger" -> dao.upsertLedgerEntry(
                        LedgerEntryEntity(
                            id = obj.optString("id"),
                            personName = obj.optString("personName"),
                            amount = obj.optDouble("amount"),
                            direction = obj.optString("direction", "given"),
                            dateEpochDay = obj.optLong("dateEpochDay"),
                            note = obj.optString("note"),
                            isSettled = obj.optBoolean("isSettled"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "bill" -> dao.upsertBill(
                        BillEmiEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            amount = obj.optDouble("amount"),
                            billType = obj.optString("billType", "Bill"),
                            dueEpochDay = obj.optLong("dueEpochDay"),
                            isRecurringMonthly = obj.optBoolean("isRecurringMonthly", true),
                            isPaid = obj.optBoolean("isPaid"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "investment" -> dao.upsertInvestment(
                        InvestmentEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            kind = obj.optString("kind", "SIP"),
                            investedAmount = obj.optDouble("investedAmount"),
                            currentValue = obj.optDouble("currentValue"),
                            note = obj.optString("note"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "vehicle" -> dao.upsertVehicle(
                        VehicleEntity(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            vehicleNumber = obj.optString("vehicleNumber"),
                            vehicleType = obj.optString("vehicleType", "Bike"),
                            insuranceDueEpochDay = obj.optLong("insuranceDueEpochDay"),
                            pucDueEpochDay = obj.optLong("pucDueEpochDay"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "fuel" -> dao.upsertFuelLog(
                        FuelLogEntity(
                            id = obj.optString("id"),
                            vehicleId = obj.optString("vehicleId"),
                            dateEpochDay = obj.optLong("dateEpochDay"),
                            liters = obj.optDouble("liters"),
                            costAmount = obj.optDouble("costAmount"),
                            odometerKm = obj.optDouble("odometerKm"),
                            note = obj.optString("note"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "service" -> dao.upsertServiceLog(
                        ServiceLogEntity(
                            id = obj.optString("id"),
                            vehicleId = obj.optString("vehicleId"),
                            dateEpochDay = obj.optLong("dateEpochDay"),
                            serviceTitle = obj.optString("serviceTitle"),
                            costAmount = obj.optDouble("costAmount"),
                            odometerKm = obj.optDouble("odometerKm"),
                            nextServiceKm = obj.optDouble("nextServiceKm"),
                            note = obj.optString("note"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "leave" -> dao.upsertLeaveBalance(
                        LeaveBalanceEntity(
                            id = obj.optString("id"),
                            leaveType = obj.optString("leaveType"),
                            totalAllowed = obj.optInt("totalAllowed"),
                            usedCount = obj.optInt("usedCount"),
                            note = obj.optString("note"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "field_diary" -> dao.upsertFieldDiary(
                        FieldDiaryEntity(
                            id = obj.optString("id"),
                            dateEpochDay = obj.optLong("dateEpochDay"),
                            location = obj.optString("location"),
                            activityNote = obj.optString("activityNote"),
                            isLeaveDay = obj.optBoolean("isLeaveDay"),
                            leaveType = obj.optString("leaveType"),
                            photoUri = "",
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "event" -> dao.upsertLifeEvent(
                        LifeEventEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            epochDay = obj.optLong("epochDay"),
                            eventType = obj.optString("eventType", "personal"),
                            reminderEnabled = obj.optBoolean("reminderEnabled"),
                            reminderTime = obj.optString("reminderTime", "08:00"),
                            note = obj.optString("note"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "journal" -> dao.upsertJournalEntry(
                        JournalEntryEntity(
                            epochDay = obj.optLong("epochDay"),
                            mood = obj.optString("mood", "calm"),
                            promptGood = obj.optString("promptGood"),
                            promptLearned = obj.optString("promptLearned"),
                            promptFocus = obj.optString("promptFocus"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "book" -> dao.upsertBook(
                        BookEntity(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            author = obj.optString("author"),
                            totalPages = obj.optInt("totalPages"),
                            currentPage = obj.optInt("currentPage"),
                            isFinished = obj.optBoolean("isFinished"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "quote" -> dao.upsertQuote(
                        QuoteEntity(
                            id = obj.optString("id"),
                            text = obj.optString("text"),
                            author = obj.optString("author"),
                            tag = obj.optString("tag", "Life"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                    "utility" -> dao.upsertUtilityInfo(
                        UtilityInfoEntity(
                            id = "primary_utility",
                            bloodGroup = obj.optString("bloodGroup"),
                            emergencyContactName1 = obj.optString("emergencyContactName1"),
                            emergencyContactPhone1 = obj.optString("emergencyContactPhone1"),
                            emergencyContactName2 = obj.optString("emergencyContactName2"),
                            emergencyContactPhone2 = obj.optString("emergencyContactPhone2"),
                            vehicleNumber = obj.optString("vehicleNumber"),
                            medicalNote = obj.optString("medicalNote"),
                            updatedAtMs = obj.optLong("updatedAtMs"),
                            dirty = false
                        )
                    )
                }
            }
        }
    }
}
