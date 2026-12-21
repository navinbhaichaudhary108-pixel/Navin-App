package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.life.FinanceTxType
import com.example.core.life.LedgerDirection
import com.example.core.life.LifeDefaults
import com.example.core.life.LifeLogic
import com.example.core.life.LifeUiState
import com.example.core.life.LifeViewModel
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallScheduler
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.life.LifeEmptyStateCard
import com.example.ui.life.lifeCopyFor
import com.example.ui.theme.NavinTheme

@Composable
fun FinanceScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val today = RecallScheduler.todayEpochDay()
    val (curY, curM) = RecallScheduler.epochDayYearMonth(today)

    var tabIndex by remember { mutableIntStateOf(0) } // 0=Tx, 1=Goals, 2=Ledger, 3=Bills/Inv
    var showAddTx by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddLedger by remember { mutableStateOf(false) }
    var showAddBill by remember { mutableStateOf(false) }
    var showAddInv by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    val monthTx = remember(lifeState.financeTx, curY, curM) {
        lifeState.financeTx.filter {
            val (y, m) = RecallScheduler.epochDayYearMonth(it.dateEpochDay)
            y == curY && m == curM
        }
    }
    val monthIncome = monthTx.filter { it.typeEnum == FinanceTxType.INCOME }.sumOf { it.amount }
    val monthExpense = monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE }.sumOf { it.amount }
    val overBudget = monthExpense > lifeState.monthlyBudget
    val catTotals = remember(monthTx) {
        monthTx.filter { it.typeEnum == FinanceTxType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (tabIndex) {
                        0 -> showAddTx = true
                        1 -> showAddGoal = true
                        2 -> showAddLedger = true
                        else -> showAddBill = true
                    }
                },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("finance_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.financeTitle,
                subtitle = "${RecallScheduler.formatMonthYear(curY, curM)} • Non-sensitive",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            SecondaryTabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
                listOf("Transactions", "Goals", "Lend/Borrow", "Bills & SIP").forEachIndexed { idx, label ->
                    Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Monthly Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, if (overBudget) Color(0xFFFF8A80) else navinColors.goldAccent)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Income: ${if (monthIncome > 0) LifeLogic.formatRupee(monthIncome) else "---"}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA5D6A7))
                                    Text("Expense: ${if (monthExpense > 0) LifeLogic.formatRupee(monthExpense) else "---"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = navinColors.onNavyBanner)
                                }
                                OutlinedButton(
                                    onClick = { showBudgetDialog = true },
                                    border = BorderStroke(1.dp, navinColors.goldAccent),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = navinColors.goldAccent, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Budget ${LifeLogic.formatRupee(lifeState.monthlyBudget)}", color = navinColors.goldAccent, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            val pct = if (lifeState.monthlyBudget > 0) (monthExpense / lifeState.monthlyBudget).toFloat().coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(
                                progress = { pct },
                                color = if (overBudget) Color(0xFFFF8A80) else navinColors.goldAccent,
                                trackColor = navinColors.onNavyBanner.copy(alpha = 0.2f),
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                            if (overBudget) {
                                Text("⚠ Budget limit exceeded!", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                when (tabIndex) {
                    0 -> {
                        if (catTotals.isNotEmpty()) {
                            item {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Category Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val maxAmt = catTotals.maxOf { it.value }.coerceAtLeast(1.0)
                                        catTotals.forEach { (cat, amt) ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(cat, style = MaterialTheme.typography.labelMedium)
                                                    Text(LifeLogic.formatRupee(amt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                }
                                                LinearProgressIndicator(
                                                    progress = { (amt / maxAmt).toFloat() },
                                                    color = navinColors.goldAccentStrong,
                                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (lifeState.financeTx.isEmpty()) {
                            item { LifeEmptyStateCard("No transactions yet", "Tap '+' to record income or expense with optional receipt.") }
                        } else {
                            items(lifeState.financeTx, key = { it.id }) { tx ->
                                val isExp = tx.typeEnum == FinanceTxType.EXPENSE
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${tx.category} • ${tx.paymentMode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${RecallScheduler.formatShortDate(tx.dateEpochDay)} • ${LifeLogic.displayOrDash(tx.note)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (tx.receiptUri.isNotBlank()) {
                                                Text("📎 Receipt attached", style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong)
                                            }
                                        }
                                        Text(
                                            text = "${if (isExp) "-" else "+"}${LifeLogic.formatRupee(tx.amount)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isExp) MaterialTheme.colorScheme.error else navinColors.successText
                                        )
                                        IconButton(onClick = { lifeViewModel.deleteFinanceTx(tx.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (lifeState.savingsGoals.isEmpty()) {
                            item { LifeEmptyStateCard("No savings goals yet", "Tap '+' to track target ₹ vs saved ₹.") }
                        } else {
                            items(lifeState.savingsGoals, key = { it.id }) { goal ->
                                val pct = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(goal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { lifeViewModel.deleteSavingsGoal(goal.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        Text("${LifeLogic.formatRupee(goal.savedAmount)} / ${LifeLogic.formatRupee(goal.targetAmount)} (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall)
                                        LinearProgressIndicator(progress = { pct }, color = navinColors.goldAccentStrong, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { lifeViewModel.addSavingsContribution(goal, 500.0) }, modifier = Modifier.height(48.dp)) { Text("+₹500") }
                                            OutlinedButton(onClick = { lifeViewModel.addSavingsContribution(goal, 1000.0) }, modifier = Modifier.height(48.dp)) { Text("+₹1000") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (lifeState.ledgerEntries.isEmpty()) {
                            item { LifeEmptyStateCard("Lend / Borrow ledger empty", "Tap '+' to log money given or taken.") }
                        } else {
                            items(lifeState.ledgerEntries, key = { it.id }) { e ->
                                val given = e.directionEnum == LedgerDirection.GIVEN
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, if (e.isSettled) navinColors.successText else navinColors.cardBorder)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${e.personName} • ${if (given) "Given (આપ્યા)" else "Taken (લીધા)"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${LifeLogic.formatRupee(e.amount)} • ${RecallScheduler.formatShortDate(e.dateEpochDay)}", style = MaterialTheme.typography.bodySmall)
                                            if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { lifeViewModel.toggleLedgerSettled(e) }) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Toggle settled", tint = if (e.isSettled) navinColors.successText else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { lifeViewModel.deleteLedgerEntry(e.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Bills & EMI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = { showAddInv = true }, modifier = Modifier.height(48.dp)) { Text("+ Investment") }
                            }
                        }
                        if (lifeState.bills.isEmpty()) {
                            item { LifeEmptyStateCard("No bills or EMIs", "Tap '+' to track Recharge, Electricity, or EMI due dates.") }
                        } else {
                            items(lifeState.bills, key = { it.id }) { b ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${b.title} (${b.billType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${LifeLogic.formatRupee(b.amount)} • Due ${RecallScheduler.formatShortDate(b.dueEpochDay)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { lifeViewModel.toggleBillPaid(b) }) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Mark paid", tint = if (b.isPaid) navinColors.successText else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { lifeViewModel.deleteBill(b.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Text("Investments (IPO / SIP / FD)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        if (lifeState.investments.isEmpty()) {
                            item { Text("No investments recorded (no passwords/bank logins stored).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(lifeState.investments, key = { it.id }) { inv ->
                                val diff = inv.currentValue - inv.investedAmount
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${inv.title} • ${inv.kind}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("Invested: ${LifeLogic.formatRupee(inv.investedAmount)} → Value: ${LifeLogic.formatRupee(inv.currentValue)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text("${if (diff >= 0) "+" else ""}${LifeLogic.formatRupee(diff)}", color = if (diff >= 0) navinColors.successText else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = { lifeViewModel.deleteInvestment(inv.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    // Add Transaction Dialog with Zero-Permission Photo Picker
    if (showAddTx) {
        AddTxDialog(
            onDismiss = { showAddTx = false },
            onSave = { type, amt, cat, mode, note, uri ->
                lifeViewModel.addFinanceTx(type, amt, cat, mode, today, note, uri)
                showAddTx = false
            }
        )
    }

    if (showBudgetDialog) {
        var text by remember { mutableStateOf(lifeState.monthlyBudget.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Set Monthly Budget (₹)") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.filter(Char::isDigit) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { text.toDoubleOrNull()?.let { lifeViewModel.setMonthlyBudget(it) }; showBudgetDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner)) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddGoal = false },
            title = { Text("Add Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("Target ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = saved, onValueChange = { saved = it.filter(Char::isDigit) }, label = { Text("Already saved ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.saveSavingsGoal(title, target.toDoubleOrNull() ?: 0.0, saved.toDoubleOrNull() ?: 0.0); showAddGoal = false }, enabled = title.isNotBlank() && (target.toDoubleOrNull() ?: 0.0) > 0.0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddLedger) {
        var name by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        var dir by remember { mutableStateOf(LedgerDirection.GIVEN) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLedger = false },
            title = { Text("Lend / Borrow Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = dir == LedgerDirection.GIVEN, onClick = { dir = LedgerDirection.GIVEN }, label = { Text("Given (આપ્યા)") })
                        FilterChip(selected = dir == LedgerDirection.TAKEN, onClick = { dir = LedgerDirection.TAKEN }, label = { Text("Taken (લીધા)") })
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Person name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Amount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addLedgerEntry(name, amt.toDoubleOrNull() ?: 0.0, dir, note); showAddLedger = false }, enabled = name.isNotBlank() && (amt.toDoubleOrNull() ?: 0.0) > 0.0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddLedger = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddBill) {
        var title by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Recharge") }
        var daysAhead by remember { mutableStateOf("7") }
        AlertDialog(
            onDismissRequest = { showAddBill = false },
            title = { Text("Add Bill / EMI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter(Char::isDigit) }, label = { Text("Amount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LifeDefaults.billTypes.forEach { bt -> FilterChip(selected = type == bt, onClick = { type = bt }, label = { Text(bt) }) }
                    }
                    OutlinedTextField(value = daysAhead, onValueChange = { daysAhead = it.filter(Char::isDigit) }, label = { Text("Due in days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addBill(title, amt.toDoubleOrNull() ?: 0.0, type, today + (daysAhead.toLongOrNull() ?: 0L), true); showAddBill = false }, enabled = title.isNotBlank() && (amt.toDoubleOrNull() ?: 0.0) > 0.0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddBill = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddInv) {
        var title by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("SIP") }
        var invested by remember { mutableStateOf("") }
        var current by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddInv = false },
            title = { Text("Track Investment (Non-sensitive)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name (e.g. Nifty 50 SIP)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LifeDefaults.investmentKinds.forEach { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) }) }
                    }
                    OutlinedTextField(value = invested, onValueChange = { invested = it.filter(Char::isDigit) }, label = { Text("Invested ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = current, onValueChange = { current = it.filter(Char::isDigit) }, label = { Text("Current Value ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addInvestment(title, kind, invested.toDoubleOrNull() ?: 0.0, current.toDoubleOrNull() ?: (invested.toDoubleOrNull() ?: 0.0), ""); showAddInv = false }, enabled = title.isNotBlank() && (invested.toDoubleOrNull() ?: 0.0) > 0.0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddInv = false }) { Text(copy.cancel) } }
        )
    }
}

@Composable
private fun AddTxDialog(
    onDismiss: () -> Unit,
    onSave: (FinanceTxType, Double, String, String, String, String) -> Unit
) {
    var txType by remember { mutableStateOf(FinanceTxType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Fuel") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var note by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) receiptUri = uri.toString() }

    val categories = if (txType == FinanceTxType.EXPENSE) LifeDefaults.expenseCategories else LifeDefaults.incomeCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Income / Expense") },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = txType == FinanceTxType.EXPENSE, onClick = { txType = FinanceTxType.EXPENSE; category = "Fuel" }, label = { Text("Expense") })
                    FilterChip(selected = txType == FinanceTxType.INCOME, onClick = { txType = FinanceTxType.INCOME; category = "Salary" }, label = { Text("Income") })
                }
                OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Amount ₹ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LifeDefaults.paymentModes.forEach { m -> FilterChip(selected = paymentMode == m, onClick = { paymentMode = m }, label = { Text(m) }) }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (receiptUri.isBlank()) "Attach Receipt Photo" else "Receipt Attached ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(txType, amountText.toDoubleOrNull() ?: 0.0, category, paymentMode, note, receiptUri) },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
