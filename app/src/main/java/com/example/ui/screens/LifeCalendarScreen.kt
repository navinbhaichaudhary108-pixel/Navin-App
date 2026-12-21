package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.life.LifeEventType
import com.example.core.life.LifeUiState
import com.example.core.life.LifeViewModel
import com.example.core.localization.AppLanguage
import com.example.core.recall.RecallItemEntity
import com.example.core.recall.RecallReminderScheduler
import com.example.core.recall.RecallScheduler
import com.example.ui.components.NavinDetailTopBar
import com.example.ui.life.LifeEmptyStateCard
import com.example.ui.life.lifeCopyFor
import com.example.ui.theme.NavinTheme
import java.util.Calendar

private data class UnifiedCalendarItem(
    val epochDay: Long,
    val label: String,
    val tag: String,
    val color: Color,
    val deletableEventId: String? = null
)

@Composable
fun LifeCalendarScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    recallItems: List<RecallItemEntity>,
    examDateEpochDay: Long,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val context = LocalContext.current
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val today = RecallScheduler.todayEpochDay()
    val (initY, initM) = RecallScheduler.epochDayYearMonth(today)

    var viewYear by remember { mutableIntStateOf(initY) }
    var viewMonth by remember { mutableIntStateOf(initM) }
    var selectedDay by remember { mutableLongStateOf(today) }
    var showAddEvent by remember { mutableStateOf(false) }

    val colorExam = Color(0xFFD4AF37)      // Gold
    val colorRecall = Color(0xFF1565C0)    // Blue
    val colorRenewal = Color(0xFFC62828)   // Red
    val colorBill = Color(0xFF6A1B9A)      // Purple
    val colorLeave = Color(0xFFEF6C00)     // Orange
    val colorFamily = Color(0xFF2E7D32)    // Green

    val allDots = remember(lifeState, recallItems, examDateEpochDay) {
        buildList {
            if (examDateEpochDay > 0L) add(UnifiedCalendarItem(examDateEpochDay, "Exam D-Day", "Exam", colorExam))
            recallItems.forEach { add(UnifiedCalendarItem(it.nextDueEpochDay, "Recall: ${it.title}", "Recall", colorRecall)) }
            lifeState.vehicles.forEach { v ->
                if (v.insuranceDueEpochDay > 0L) add(UnifiedCalendarItem(v.insuranceDueEpochDay, "${v.name} Insurance Renewal", "Renewal", colorRenewal))
                if (v.pucDueEpochDay > 0L) add(UnifiedCalendarItem(v.pucDueEpochDay, "${v.name} PUC Renewal", "Renewal", colorRenewal))
            }
            lifeState.bills.filter { !it.isPaid }.forEach { b ->
                add(UnifiedCalendarItem(b.dueEpochDay, "Bill: ${b.title}", "Bill/EMI", colorBill))
            }
            lifeState.fieldDiary.filter { it.isLeaveDay }.forEach { fd ->
                add(UnifiedCalendarItem(fd.dateEpochDay, "Leave: ${fd.leaveType.ifBlank { "Leave" }}", "Duty/Leave", colorLeave))
            }
            lifeState.lifeEvents.forEach { ev ->
                val c = when (ev.typeEnum) {
                    LifeEventType.EXAM -> colorExam
                    LifeEventType.BIRTHDAY, LifeEventType.ANNIVERSARY -> colorFamily
                    LifeEventType.RENEWAL -> colorRenewal
                    LifeEventType.BILL -> colorBill
                    LifeEventType.LEAVE -> colorLeave
                    LifeEventType.PERSONAL -> colorRecall
                }
                add(UnifiedCalendarItem(ev.epochDay, ev.title, ev.typeEnum.wireValue.replaceFirstChar(Char::uppercase), c, ev.id))
            }
        }
    }

    val dotsByDay = remember(allDots) { allDots.groupBy { it.epochDay } }
    val selectedDayItems = dotsByDay[selectedDay].orEmpty()
    val firstDow = RecallScheduler.monthFirstDayOfWeekMonZero(viewYear, viewMonth)
    val daysCount = RecallScheduler.daysInMonth(viewYear, viewMonth)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddEvent = true },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("calendar_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Important Date")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.calendarTitle,
                subtitle = RecallScheduler.formatMonthYear(viewYear, viewMonth),
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Month Switcher + Grid
                item {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    val cal = Calendar.getInstance().apply { clear(); set(viewYear, viewMonth, 1); add(Calendar.MONTH, -1) }
                                    viewYear = cal.get(Calendar.YEAR); viewMonth = cal.get(Calendar.MONTH)
                                }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Prev month") }
                                Text(RecallScheduler.formatMonthYear(viewYear, viewMonth), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(onClick = {
                                    val cal = Calendar.getInstance().apply { clear(); set(viewYear, viewMonth, 1); add(Calendar.MONTH, 1) }
                                    viewYear = cal.get(Calendar.YEAR); viewMonth = cal.get(Calendar.MONTH)
                                }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month") }
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                    Text(d, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                }
                            }
                            val totalCells = firstDow + daysCount
                            val rows = (totalCells + 6) / 7
                            repeat(rows) { r ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    repeat(7) { c ->
                                        val idx = r * 7 + c
                                        val dayNum = idx - firstDow + 1
                                        if (dayNum in 1..daysCount) {
                                            val ep = RecallScheduler.calendarToEpochDay(viewYear, viewMonth, dayNum)
                                            val isSelected = ep == selectedDay
                                            val isToday = ep == today
                                            val dayDots = dotsByDay[ep].orEmpty().map { it.color }.distinct().take(3)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(2.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> navinColors.navyBanner
                                                            isToday -> navinColors.goldContainer
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .clickable { selectedDay = ep },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) navinColors.goldAccent else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (dayDots.isNotEmpty()) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            dayDots.forEach { dotColor ->
                                                                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(dotColor))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Color legend
                item {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Exam" to colorExam, "Recall" to colorRecall, "Renewal" to colorRenewal, "Bill" to colorBill, "Leave" to colorLeave, "Family" to colorFamily).forEach { (lbl, col) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(col))
                                Text(lbl, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                item {
                    Text(RecallScheduler.formatFullDate(selectedDay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (selectedDayItems.isEmpty()) {
                    item { LifeEmptyStateCard("No events on this date", "Tap '+' to add Birthdays, Anniversaries, Renewals or Reminders.") }
                } else {
                    items(selectedDayItems) { item ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, item.color.copy(alpha = 0.6f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(item.color))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.tag, style = MaterialTheme.typography.labelSmall, color = item.color)
                                }
                                item.deletableEventId?.let { delId ->
                                    IconButton(onClick = { lifeViewModel.deleteLifeEvent(delId) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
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

    if (showAddEvent) {
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(LifeEventType.BIRTHDAY) }
        var remind by remember { mutableStateOf(true) }
        var note by remember { mutableStateOf("") }
        val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text("Add Important Date (${RecallScheduler.formatShortDate(selectedDay)})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LifeEventType.entries.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.wireValue.replaceFirstChar(Char::uppercase)) }) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Local reminder notification (08:00)")
                        Switch(checked = remind, onCheckedChange = { checked ->
                            remind = checked
                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !RecallReminderScheduler.hasNotificationPermission(context)) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addLifeEvent(title, selectedDay, type, remind, "08:00", note); showAddEvent = false }, enabled = title.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddEvent = false }) { Text(copy.cancel) } }
        )
    }
}
