package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
fun DutyLogScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val today = RecallScheduler.todayEpochDay()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDiary by remember { mutableStateOf(false) }
    var showAddLeave by remember { mutableStateOf(false) }

    val filteredDiary = remember(lifeState.fieldDiary, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) lifeState.fieldDiary
        else lifeState.fieldDiary.filter {
            it.location.lowercase().contains(q) || it.activityNote.lowercase().contains(q) || it.leaveType.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDiary = true },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("duty_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Field Diary")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.dutyTitle,
                subtitle = "${lifeState.fieldDiary.size} diary entries",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Leave Balances Section
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Leave Balance Tracker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { showAddLeave = true }, modifier = Modifier.height(48.dp)) { Text("+ Custom") }
                    }
                }
                items(lifeState.leaveBalances, key = { it.id }) { lv ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lv.leaveType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Remaining: ${lv.remaining} / ${lv.totalAllowed} (Used: ${lv.usedCount})", style = MaterialTheme.typography.bodySmall, color = navinColors.goldAccentStrong)
                            }
                            IconButton(onClick = { lifeViewModel.adjustLeaveUsed(lv, -1) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease used")
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = navinColors.goldContainer) {
                                Text("${lv.usedCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = navinColors.onGoldContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            IconButton(onClick = { lifeViewModel.adjustLeaveUsed(lv, 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase used")
                            }
                        }
                    }
                }

                // Field Diary Section + Instant Search
                item {
                    Text("Work & Field Diary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search location or activity...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filteredDiary.isEmpty()) {
                    item { LifeEmptyStateCard("No field entries", "Tap '+' to log daily duty, location, notes & optional photo.") }
                } else {
                    items(filteredDiary, key = { it.id }) { fd ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, if (fd.isLeaveDay) navinColors.goldAccent else navinColors.cardBorder)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${RecallScheduler.formatShortDate(fd.dateEpochDay)} • ${LifeLogic.displayOrDash(fd.location)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(LifeLogic.displayOrDash(fd.activityNote), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (fd.isLeaveDay) {
                                        Text("Leave Day: ${fd.leaveType.ifBlank { "Leave" }}", style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong, fontWeight = FontWeight.Bold)
                                    }
                                    if (fd.photoUri.isNotBlank()) {
                                        Text("📎 Photo attached", style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong)
                                    }
                                }
                                IconButton(onClick = { lifeViewModel.deleteFieldDiary(fd.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddLeave) {
        var name by remember { mutableStateOf("") }
        var total by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showAddLeave = false },
            title = { Text("Add Custom Leave Type") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Leave Name (e.g. RH, ML)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = total, onValueChange = { total = it.filter(Char::isDigit) }, label = { Text("Total Allowed Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addCustomLeave(name, total.toIntOrNull() ?: 10, ""); showAddLeave = false }, enabled = name.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddLeave = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddDiary) {
        var location by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isLeave by remember { mutableStateOf(false) }
        var leaveType by remember { mutableStateOf("CL") }
        var photoUri by remember { mutableStateOf("") }
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) photoUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showAddDiary = false },
            title = { Text("Add Field / Duty Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location / Office") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Activity Note") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isLeave, onCheckedChange = { isLeave = it })
                        Text("Mark as Leave Day")
                    }
                    if (isLeave) {
                        OutlinedTextField(value = leaveType, onValueChange = { leaveType = it }, label = { Text("Leave Type (CL/EL/HPL)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Attach Field Photo" else "Photo Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addFieldDiary(today, location, note, isLeave, leaveType, photoUri); showAddDiary = false }, enabled = location.isNotBlank() || note.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDiary = false }) { Text(copy.cancel) } }
        )
    }
}
