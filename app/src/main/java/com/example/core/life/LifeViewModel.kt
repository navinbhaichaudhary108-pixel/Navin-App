package com.example.core.life

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.recall.RecallScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

data class LifeUiState(
    val appMode: AppMode = AppMode.STUDY,
    val monthlyBudget: Double = 15_000.0,
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val dailyWellness: Map<Long, DailyWellnessEntity> = emptyMap(),
    val financeTx: List<FinanceTxEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val ledgerEntries: List<LedgerEntryEntity> = emptyList(),
    val bills: List<BillEmiEntity> = emptyList(),
    val investments: List<InvestmentEntity> = emptyList(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val fuelLogs: List<FuelLogEntity> = emptyList(),
    val serviceLogs: List<ServiceLogEntity> = emptyList(),
    val leaveBalances: List<LeaveBalanceEntity> = emptyList(),
    val fieldDiary: List<FieldDiaryEntity> = emptyList(),
    val lifeEvents: List<LifeEventEntity> = emptyList(),
    val journalEntries: Map<Long, JournalEntryEntity> = emptyMap(),
    val books: List<BookEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList(),
    val utilityInfo: UtilityInfoEntity = UtilityInfoEntity(),
    val askAnswer: String? = null,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
)

class LifeViewModel(
    private val appContext: Context,
    private val database: LifeDatabase = LifeDatabase.getInstance(appContext),
    private val sync: LifeFirestoreSync = LifeFirestoreSync(appContext)
) : ViewModel() {

    private val dao = database.lifeDao()
    private val prefs = appContext.getSharedPreferences("navin_life_prefs", Context.MODE_PRIVATE)
    private var currentUserId: String? = null

    private val _uiState = MutableStateFlow(
        LifeUiState(
            appMode = AppMode.fromWire(prefs.getString("app_mode", AppMode.STUDY.wireValue)),
            monthlyBudget = prefs.getFloat("monthly_budget", 15_000f).toDouble()
        )
    )
    val uiState: StateFlow<LifeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            LifeDatabase.ensureStarterData(dao)
        }
        viewModelScope.launch { dao.observeHabits().collect { v -> _uiState.update { it.copy(habits = v) } } }
        viewModelScope.launch { dao.observeHabitLogs().collect { v -> _uiState.update { it.copy(habitLogs = v) } } }
        viewModelScope.launch { dao.observeDailyWellness().collect { v -> _uiState.update { it.copy(dailyWellness = v.associateBy { w -> w.epochDay }) } } }
        viewModelScope.launch { dao.observeFinanceTx().collect { v -> _uiState.update { it.copy(financeTx = v) } } }
        viewModelScope.launch { dao.observeSavingsGoals().collect { v -> _uiState.update { it.copy(savingsGoals = v) } } }
        viewModelScope.launch { dao.observeLedgerEntries().collect { v -> _uiState.update { it.copy(ledgerEntries = v) } } }
        viewModelScope.launch { dao.observeBills().collect { v -> _uiState.update { it.copy(bills = v) } } }
        viewModelScope.launch { dao.observeInvestments().collect { v -> _uiState.update { it.copy(investments = v) } } }
        viewModelScope.launch { dao.observeVehicles().collect { v -> _uiState.update { it.copy(vehicles = v) } } }
        viewModelScope.launch { dao.observeFuelLogs().collect { v -> _uiState.update { it.copy(fuelLogs = v) } } }
        viewModelScope.launch { dao.observeServiceLogs().collect { v -> _uiState.update { it.copy(serviceLogs = v) } } }
        viewModelScope.launch { dao.observeLeaveBalances().collect { v -> _uiState.update { it.copy(leaveBalances = v) } } }
        viewModelScope.launch { dao.observeFieldDiary().collect { v -> _uiState.update { it.copy(fieldDiary = v) } } }
        viewModelScope.launch { dao.observeLifeEvents().collect { v -> _uiState.update { it.copy(lifeEvents = v) } } }
        viewModelScope.launch { dao.observeJournalEntries().collect { v -> _uiState.update { it.copy(journalEntries = v.associateBy { j -> j.epochDay }) } } }
        viewModelScope.launch { dao.observeBooks().collect { v -> _uiState.update { it.copy(books = v) } } }
        viewModelScope.launch { dao.observeQuotes().collect { v -> _uiState.update { it.copy(quotes = v) } } }
        viewModelScope.launch { dao.observeUtilityInfo().collect { v -> if (v != null) _uiState.update { it.copy(utilityInfo = v) } } }
    }

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(14)}"

    private fun pushAsync(recordType: String, docId: String, payload: JSONObject) {
        val uid = currentUserId ?: return
        if (uid.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            sync.pushRecord(uid, recordType, docId, payload)
        }
    }

    private fun deleteRemoteAsync(docId: String) {
        val uid = currentUserId ?: return
        if (uid.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            sync.deleteRecord(uid, docId)
        }
    }

    fun syncWithCloud(userId: String?) {
        currentUserId = userId
        if (userId.isNullOrBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            withContext(Dispatchers.IO) { sync.pullAll(userId, dao) }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun setAppMode(mode: AppMode) {
        prefs.edit().putString("app_mode", mode.wireValue).apply()
        _uiState.update { it.copy(appMode = mode) }
    }

    fun setMonthlyBudget(amount: Double) {
        val clean = amount.coerceIn(500.0, 10_000_000.0)
        prefs.edit().putFloat("monthly_budget", clean.toFloat()).apply()
        _uiState.update { it.copy(monthlyBudget = clean, statusMessage = "Monthly budget updated to ${LifeLogic.formatRupee(clean)}") }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearAskAnswer() {
        _uiState.update { it.copy(askAnswer = null) }
    }

    // ---- Ask My Data ----
    fun runAskMyData(query: String, studyMinutesTotal: Int) {
        val s = _uiState.value
        val answer = LifeLogic.askMyData(
            query = query,
            txList = s.financeTx,
            leaves = s.leaveBalances,
            fuelLogs = s.fuelLogs,
            habits = s.habits,
            habitLogs = s.habitLogs,
            books = s.books,
            studyMinutesTotal = studyMinutesTotal,
            todayEpochDay = RecallScheduler.todayEpochDay()
        )
        _uiState.update { it.copy(askAnswer = answer) }
    }

    // ---- Habits & Wellness ----
    fun addHabit(title: String) {
        val clean = title.trim().take(80)
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val item = HabitEntity(id = newId("hab"), title = clean, sortOrder = _uiState.value.habits.size, updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertHabit(item)
            pushAsync("habit", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("iconKey", item.iconKey)
                put("targetPerDay", item.targetPerDay); put("isDefault", false); put("sortOrder", item.sortOrder); put("updatedAtMs", now)
            })
        }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteHabit(id)
            deleteRemoteAsync(id)
        }
    }

    fun toggleHabitDone(habitId: String, epochDay: Long) {
        val current = _uiState.value.habitLogs.firstOrNull { it.habitId == habitId && it.epochDay == epochDay }?.completed ?: false
        val next = !current
        val now = System.currentTimeMillis()
        val log = HabitLogEntity(habitId = habitId, epochDay = epochDay, completed = next, updatedAtMs = now)
        val docId = "hl_${habitId}_${epochDay}"
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertHabitLog(log)
            pushAsync("habit_log", docId, JSONObject().apply {
                put("habitId", habitId); put("epochDay", epochDay); put("completed", next); put("updatedAtMs", now)
            })
        }
    }

    fun addWaterGlass(epochDay: Long, delta: Int = 1) {
        val cur = _uiState.value.dailyWellness[epochDay] ?: DailyWellnessEntity(epochDay = epochDay)
        val updated = cur.copy(waterGlasses = (cur.waterGlasses + delta).coerceIn(0, 20), updatedAtMs = System.currentTimeMillis())
        saveWellness(updated)
    }

    fun updateSleepHours(epochDay: Long, hours: Float) {
        val cur = _uiState.value.dailyWellness[epochDay] ?: DailyWellnessEntity(epochDay = epochDay)
        saveWellness(cur.copy(sleepHours = hours.coerceIn(0f, 16f), updatedAtMs = System.currentTimeMillis()))
    }

    fun toggleDigitalDetox(epochDay: Long) {
        val cur = _uiState.value.dailyWellness[epochDay] ?: DailyWellnessEntity(epochDay = epochDay)
        saveWellness(cur.copy(digitalDetoxDone = !cur.digitalDetoxDone, updatedAtMs = System.currentTimeMillis()))
    }

    fun toggleNoJunk(epochDay: Long) {
        val cur = _uiState.value.dailyWellness[epochDay] ?: DailyWellnessEntity(epochDay = epochDay)
        saveWellness(cur.copy(noJunkDone = !cur.noJunkDone, updatedAtMs = System.currentTimeMillis()))
    }

    private fun saveWellness(w: DailyWellnessEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertDailyWellness(w)
            pushAsync("wellness", "wl_${w.epochDay}", JSONObject().apply {
                put("epochDay", w.epochDay); put("waterGlasses", w.waterGlasses); put("sleepHours", w.sleepHours.toDouble())
                put("stepsOrMinutes", w.stepsOrMinutes); put("digitalDetoxDone", w.digitalDetoxDone); put("noJunkDone", w.noJunkDone)
                put("updatedAtMs", w.updatedAtMs)
            })
        }
    }

    // ---- Money Manager ----
    fun addFinanceTx(
        txType: FinanceTxType,
        amount: Double,
        category: String,
        paymentMode: String,
        dateEpochDay: Long,
        note: String,
        receiptUri: String = ""
    ) {
        if (amount <= 0.0) return
        val now = System.currentTimeMillis()
        val item = FinanceTxEntity(
            id = newId("tx"),
            txType = txType.wireValue,
            amount = amount,
            category = category.trim().ifBlank { "Other" },
            paymentMode = paymentMode.ifBlank { "UPI" },
            dateEpochDay = dateEpochDay,
            note = note.trim().take(250),
            receiptUri = receiptUri,
            updatedAtMs = now
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertFinanceTx(item)
            pushAsync("finance_tx", item.id, JSONObject().apply {
                put("id", item.id); put("txType", item.txType); put("amount", item.amount); put("category", item.category)
                put("paymentMode", item.paymentMode); put("dateEpochDay", item.dateEpochDay); put("note", item.note); put("updatedAtMs", now)
            })
        }
        _uiState.update { it.copy(statusMessage = "${if (txType == FinanceTxType.EXPENSE) "Expense" else "Income"} ${LifeLogic.formatRupee(amount)} saved") }
    }

    fun deleteFinanceTx(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteFinanceTx(id); deleteRemoteAsync(id) }
    }

    fun saveSavingsGoal(title: String, target: Double, saved: Double, existingId: String? = null) {
        if (title.isBlank() || target <= 0.0) return
        val now = System.currentTimeMillis()
        val item = SavingsGoalEntity(id = existingId ?: newId("sg"), title = title.trim().take(80), targetAmount = target, savedAmount = saved.coerceAtLeast(0.0), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSavingsGoal(item)
            pushAsync("savings_goal", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("targetAmount", item.targetAmount)
                put("savedAmount", item.savedAmount); put("targetEpochDay", item.targetEpochDay); put("updatedAtMs", now)
            })
        }
    }

    fun addSavingsContribution(goal: SavingsGoalEntity, delta: Double) {
        saveSavingsGoal(goal.title, goal.targetAmount, (goal.savedAmount + delta).coerceAtLeast(0.0), goal.id)
    }

    fun deleteSavingsGoal(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteSavingsGoal(id); deleteRemoteAsync(id) }
    }

    fun addLedgerEntry(personName: String, amount: Double, direction: LedgerDirection, note: String, dateEpochDay: Long = RecallScheduler.todayEpochDay()) {
        if (personName.isBlank() || amount <= 0.0) return
        val now = System.currentTimeMillis()
        val item = LedgerEntryEntity(id = newId("ld"), personName = personName.trim().take(60), amount = amount, direction = direction.wireValue, dateEpochDay = dateEpochDay, note = note.trim().take(200), updatedAtMs = now)
        saveLedger(item)
        _uiState.update { it.copy(statusMessage = "Ledger saved for ${item.personName}") }
    }

    fun toggleLedgerSettled(entry: LedgerEntryEntity) {
        saveLedger(entry.copy(isSettled = !entry.isSettled, updatedAtMs = System.currentTimeMillis()))
    }

    private fun saveLedger(item: LedgerEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLedgerEntry(item)
            pushAsync("ledger", item.id, JSONObject().apply {
                put("id", item.id); put("personName", item.personName); put("amount", item.amount)
                put("direction", item.direction); put("dateEpochDay", item.dateEpochDay); put("note", item.note)
                put("isSettled", item.isSettled); put("updatedAtMs", item.updatedAtMs)
            })
        }
    }

    fun deleteLedgerEntry(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteLedgerEntry(id); deleteRemoteAsync(id) }
    }

    fun addBill(title: String, amount: Double, billType: String, dueEpochDay: Long, recurring: Boolean) {
        if (title.isBlank() || amount <= 0.0) return
        val item = BillEmiEntity(id = newId("bl"), title = title.trim().take(80), amount = amount, billType = billType, dueEpochDay = dueEpochDay, isRecurringMonthly = recurring, updatedAtMs = System.currentTimeMillis())
        saveBill(item)
    }

    fun toggleBillPaid(bill: BillEmiEntity) {
        saveBill(bill.copy(isPaid = !bill.isPaid, updatedAtMs = System.currentTimeMillis()))
    }

    private fun saveBill(item: BillEmiEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertBill(item)
            pushAsync("bill", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("amount", item.amount); put("billType", item.billType)
                put("dueEpochDay", item.dueEpochDay); put("isRecurringMonthly", item.isRecurringMonthly); put("isPaid", item.isPaid); put("updatedAtMs", item.updatedAtMs)
            })
        }
    }

    fun deleteBill(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteBill(id); deleteRemoteAsync(id) }
    }

    fun addInvestment(title: String, kind: String, invested: Double, current: Double, note: String) {
        if (title.isBlank() || invested <= 0.0) return
        val now = System.currentTimeMillis()
        val item = InvestmentEntity(id = newId("inv"), title = title.trim().take(80), kind = kind, investedAmount = invested, currentValue = current.coerceAtLeast(0.0), note = note.trim().take(200), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertInvestment(item)
            pushAsync("investment", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("kind", item.kind); put("investedAmount", item.investedAmount)
                put("currentValue", item.currentValue); put("note", item.note); put("updatedAtMs", now)
            })
        }
    }

    fun deleteInvestment(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteInvestment(id); deleteRemoteAsync(id) }
    }

    // ---- Vehicles ----
    fun addOrUpdateVehicle(name: String, number: String, type: String, insuranceDue: Long, pucDue: Long, existingId: String? = null) {
        if (name.isBlank()) return
        val now = System.currentTimeMillis()
        val item = VehicleEntity(id = existingId ?: newId("vh"), name = name.trim().take(60), vehicleNumber = number.trim().take(24), vehicleType = type, insuranceDueEpochDay = insuranceDue, pucDueEpochDay = pucDue, updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertVehicle(item)
            pushAsync("vehicle", item.id, JSONObject().apply {
                put("id", item.id); put("name", item.name); put("vehicleNumber", item.vehicleNumber); put("vehicleType", item.vehicleType)
                put("insuranceDueEpochDay", item.insuranceDueEpochDay); put("pucDueEpochDay", item.pucDueEpochDay); put("updatedAtMs", now)
            })
        }
    }

    fun deleteVehicle(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteVehicle(id); deleteRemoteAsync(id) }
    }

    fun addFuelLog(vehicleId: String, liters: Double, cost: Double, odometer: Double, note: String, dateEpochDay: Long = RecallScheduler.todayEpochDay()) {
        if (vehicleId.isBlank() || liters <= 0.0 || cost <= 0.0) return
        val now = System.currentTimeMillis()
        val item = FuelLogEntity(id = newId("fl"), vehicleId = vehicleId, dateEpochDay = dateEpochDay, liters = liters, costAmount = cost, odometerKm = odometer, note = note.trim().take(200), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertFuelLog(item)
            pushAsync("fuel", item.id, JSONObject().apply {
                put("id", item.id); put("vehicleId", item.vehicleId); put("dateEpochDay", item.dateEpochDay)
                put("liters", item.liters); put("costAmount", item.costAmount); put("odometerKm", item.odometerKm); put("note", item.note); put("updatedAtMs", now)
            })
        }
        _uiState.update { it.copy(statusMessage = "Fuel entry saved (${LifeLogic.formatRupee(cost)})") }
    }

    fun deleteFuelLog(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteFuelLog(id); deleteRemoteAsync(id) }
    }

    fun addServiceLog(vehicleId: String, title: String, cost: Double, odometer: Double, nextKm: Double, note: String, dateEpochDay: Long = RecallScheduler.todayEpochDay()) {
        if (vehicleId.isBlank() || title.isBlank()) return
        val now = System.currentTimeMillis()
        val item = ServiceLogEntity(id = newId("sv"), vehicleId = vehicleId, dateEpochDay = dateEpochDay, serviceTitle = title.trim().take(80), costAmount = cost, odometerKm = odometer, nextServiceKm = nextKm, note = note.trim().take(200), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertServiceLog(item)
            pushAsync("service", item.id, JSONObject().apply {
                put("id", item.id); put("vehicleId", item.vehicleId); put("dateEpochDay", item.dateEpochDay)
                put("serviceTitle", item.serviceTitle); put("costAmount", item.costAmount); put("odometerKm", item.odometerKm)
                put("nextServiceKm", item.nextServiceKm); put("note", item.note); put("updatedAtMs", now)
            })
        }
    }

    fun deleteServiceLog(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteServiceLog(id); deleteRemoteAsync(id) }
    }

    // ---- Duty, Leave & Field Log ----
    fun adjustLeaveUsed(leave: LeaveBalanceEntity, delta: Int) {
        val updated = leave.copy(usedCount = (leave.usedCount + delta).coerceIn(0, leave.totalAllowed), updatedAtMs = System.currentTimeMillis())
        saveLeave(updated)
    }

    fun addCustomLeave(type: String, totalAllowed: Int, note: String) {
        if (type.isBlank() || totalAllowed <= 0) return
        saveLeave(LeaveBalanceEntity(id = newId("lv"), leaveType = type.trim().take(20), totalAllowed = totalAllowed.coerceIn(1, 365), usedCount = 0, note = note.trim().take(120)))
    }

    private fun saveLeave(item: LeaveBalanceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLeaveBalance(item)
            pushAsync("leave", item.id, JSONObject().apply {
                put("id", item.id); put("leaveType", item.leaveType); put("totalAllowed", item.totalAllowed)
                put("usedCount", item.usedCount); put("note", item.note); put("updatedAtMs", item.updatedAtMs)
            })
        }
    }

    fun deleteLeave(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteLeaveBalance(id); deleteRemoteAsync(id) }
    }

    fun addFieldDiary(dateEpochDay: Long, location: String, activityNote: String, isLeaveDay: Boolean, leaveType: String, photoUri: String) {
        if (location.isBlank() && activityNote.isBlank()) return
        val now = System.currentTimeMillis()
        val item = FieldDiaryEntity(id = newId("fd"), dateEpochDay = dateEpochDay, location = location.trim().take(100), activityNote = activityNote.trim().take(1000), isLeaveDay = isLeaveDay, leaveType = leaveType.trim().take(20), photoUri = photoUri, updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertFieldDiary(item)
            pushAsync("field_diary", item.id, JSONObject().apply {
                put("id", item.id); put("dateEpochDay", item.dateEpochDay); put("location", item.location)
                put("activityNote", item.activityNote); put("isLeaveDay", item.isLeaveDay); put("leaveType", item.leaveType); put("updatedAtMs", now)
            })
        }
        _uiState.update { it.copy(statusMessage = "Field diary entry saved") }
    }

    fun deleteFieldDiary(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteFieldDiary(id); deleteRemoteAsync(id) }
    }

    // ---- Calendar Events ----
    fun addLifeEvent(title: String, epochDay: Long, type: LifeEventType, reminderEnabled: Boolean, reminderTime: String, note: String) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        val item = LifeEventEntity(id = newId("ev"), title = title.trim().take(100), epochDay = epochDay, eventType = type.wireValue, reminderEnabled = reminderEnabled, reminderTime = reminderTime.ifBlank { "08:00" }, note = note.trim().take(300), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLifeEvent(item)
            pushAsync("event", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("epochDay", item.epochDay); put("eventType", item.eventType)
                put("reminderEnabled", item.reminderEnabled); put("reminderTime", item.reminderTime); put("note", item.note); put("updatedAtMs", now)
            })
        }
        LifeReminderScheduler.scheduleEvent(appContext, item)
        _uiState.update { it.copy(statusMessage = "Event \"${item.title}\" saved") }
    }

    fun deleteLifeEvent(id: String) {
        LifeReminderScheduler.cancel(appContext, id)
        viewModelScope.launch(Dispatchers.IO) { dao.deleteLifeEvent(id); deleteRemoteAsync(id) }
    }

    // ---- Vault: Journal, Books, Quotes, Utility ----
    fun saveJournal(epochDay: Long, mood: JournalMood, good: String, learned: String, focus: String) {
        val now = System.currentTimeMillis()
        val item = JournalEntryEntity(epochDay = epochDay, mood = mood.wireValue, promptGood = good.trim().take(800), promptLearned = learned.trim().take(800), promptFocus = focus.trim().take(800), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertJournalEntry(item)
            pushAsync("journal", "jr_$epochDay", JSONObject().apply {
                put("epochDay", epochDay); put("mood", item.mood); put("promptGood", item.promptGood)
                put("promptLearned", item.promptLearned); put("promptFocus", item.promptFocus); put("updatedAtMs", now)
            })
        }
        _uiState.update { it.copy(statusMessage = "Journal saved") }
    }

    fun saveBook(title: String, author: String, totalPages: Int, currentPage: Int, existingId: String? = null) {
        if (title.isBlank() || totalPages <= 0) return
        val safeCur = currentPage.coerceIn(0, totalPages)
        val now = System.currentTimeMillis()
        val item = BookEntity(id = existingId ?: newId("bk"), title = title.trim().take(120), author = author.trim().take(80), totalPages = totalPages, currentPage = safeCur, isFinished = safeCur >= totalPages, updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertBook(item)
            pushAsync("book", item.id, JSONObject().apply {
                put("id", item.id); put("title", item.title); put("author", item.author)
                put("totalPages", item.totalPages); put("currentPage", item.currentPage); put("isFinished", item.isFinished); put("updatedAtMs", now)
            })
        }
    }

    fun deleteBook(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteBook(id); deleteRemoteAsync(id) }
    }

    fun addQuote(text: String, author: String, tag: String) {
        if (text.isBlank()) return
        val now = System.currentTimeMillis()
        val item = QuoteEntity(id = newId("qt"), text = text.trim().take(500), author = author.trim().take(80), tag = tag.trim().ifBlank { "Life" }.take(30), updatedAtMs = now)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertQuote(item)
            pushAsync("quote", item.id, JSONObject().apply {
                put("id", item.id); put("text", item.text); put("author", item.author); put("tag", item.tag); put("updatedAtMs", now)
            })
        }
    }

    fun deleteQuote(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteQuote(id); deleteRemoteAsync(id) }
    }

    fun saveUtilityInfo(info: UtilityInfoEntity) {
        val now = System.currentTimeMillis()
        val clean = info.copy(
            id = "primary_utility",
            bloodGroup = info.bloodGroup.trim().take(12),
            emergencyContactName1 = info.emergencyContactName1.trim().take(60),
            emergencyContactPhone1 = info.emergencyContactPhone1.trim().take(24),
            emergencyContactName2 = info.emergencyContactName2.trim().take(60),
            emergencyContactPhone2 = info.emergencyContactPhone2.trim().take(24),
            vehicleNumber = info.vehicleNumber.trim().take(24),
            medicalNote = info.medicalNote.trim().take(300),
            updatedAtMs = now
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUtilityInfo(clean)
            pushAsync("utility", "primary_utility", JSONObject().apply {
                put("bloodGroup", clean.bloodGroup); put("emergencyContactName1", clean.emergencyContactName1)
                put("emergencyContactPhone1", clean.emergencyContactPhone1); put("emergencyContactName2", clean.emergencyContactName2)
                put("emergencyContactPhone2", clean.emergencyContactPhone2); put("vehicleNumber", clean.vehicleNumber)
                put("medicalNote", clean.medicalNote); put("updatedAtMs", now)
            })
        }
        _uiState.update { it.copy(statusMessage = "Quick Utility Card saved") }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LifeViewModel(context.applicationContext) as T
        }
    }
}
