package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
fun VehicleScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val today = RecallScheduler.todayEpochDay()

    var showAddVehicle by remember { mutableStateOf(false) }
    var showAddFuel by remember { mutableStateOf(false) }
    var showAddService by remember { mutableStateOf(false) }
    val selectedVehicle = lifeState.vehicles.firstOrNull()
    val avgMileage = remember(lifeState.fuelLogs) { LifeLogic.computeAverageMileage(lifeState.fuelLogs) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (selectedVehicle == null) showAddVehicle = true else showAddFuel = true },
                containerColor = navinColors.goldAccent,
                contentColor = navinColors.navyBanner,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("vehicle_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Fuel or Vehicle")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.vehicleTitle,
                subtitle = avgMileage?.let { "Avg Mileage: $it km/L" } ?: "Mileage: ---",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Action shortcuts
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddVehicle = true }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Vehicle", maxLines = 1) }
                        OutlinedButton(onClick = { showAddFuel = true }, enabled = selectedVehicle != null, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Fuel", maxLines = 1) }
                        OutlinedButton(onClick = { showAddService = true }, enabled = selectedVehicle != null, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Service", maxLines = 1) }
                    }
                }

                // Mileage Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Average Mileage", style = MaterialTheme.typography.bodySmall, color = navinColors.onNavyBanner.copy(alpha = 0.8f))
                                Text(avgMileage?.let { "$it km/L" } ?: "---", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = navinColors.goldAccent)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Fuel Logs", style = MaterialTheme.typography.bodySmall, color = navinColors.onNavyBanner.copy(alpha = 0.8f))
                                Text("${lifeState.fuelLogs.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = navinColors.onNavyBanner)
                            }
                        }
                    }
                }

                // Vehicles + Renewal Alerts
                item { Text("My Vehicles & Renewals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                if (lifeState.vehicles.isEmpty()) {
                    item { LifeEmptyStateCard("No vehicles added", "Tap '+ Vehicle' to track Insurance, PUC, Fuel & Service.") }
                } else {
                    items(lifeState.vehicles, key = { it.id }) { v ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${v.name} (${v.vehicleType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("No: ${LifeLogic.displayOrDash(v.vehicleNumber)}", style = MaterialTheme.typography.bodySmall)
                                    val insStr = if (v.insuranceDueEpochDay > 0) RecallScheduler.formatShortDate(v.insuranceDueEpochDay) else "---"
                                    val pucStr = if (v.pucDueEpochDay > 0) RecallScheduler.formatShortDate(v.pucDueEpochDay) else "---"
                                    val insSoon = v.insuranceDueEpochDay in 1..(today + 15)
                                    val pucSoon = v.pucDueEpochDay in 1..(today + 15)
                                    Text("Insurance: $insStr ${if (insSoon) "⚠" else ""} • PUC: $pucStr ${if (pucSoon) "⚠" else ""}", style = MaterialTheme.typography.labelSmall, color = if (insSoon || pucSoon) MaterialTheme.colorScheme.error else navinColors.goldAccentStrong)
                                }
                                IconButton(onClick = { lifeViewModel.deleteVehicle(v.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                // Fuel Log
                item { Text("Fuel History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(lifeState.fuelLogs, key = { it.id }) { f ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = navinColors.goldAccentStrong)
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text("${f.liters} L • ${LifeLogic.formatRupee(f.costAmount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Odo: ${f.odometerKm} km • ${RecallScheduler.formatShortDate(f.dateEpochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { lifeViewModel.deleteFuelLog(f.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // Service Log
                item { Text("Service & Oil Change Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(lifeState.serviceLogs, key = { it.id }) { s ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Build, contentDescription = null, tint = navinColors.goldAccentStrong)
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text("${s.serviceTitle} • ${LifeLogic.formatRupee(s.costAmount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Odo: ${s.odometerKm} km • Next: ${if (s.nextServiceKm > 0) "${s.nextServiceKm} km" else "---"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { lifeViewModel.deleteServiceLog(s.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddVehicle) {
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Bike") }
        var insDays by remember { mutableStateOf("180") }
        var pucDays by remember { mutableStateOf("90") }
        AlertDialog(
            onDismissRequest = { showAddVehicle = false },
            title = { Text("Add Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vehicle Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Number Plate (e.g. GJ-01-AB-1234)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LifeDefaults.vehicleTypes.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) }) }
                    }
                    OutlinedTextField(value = insDays, onValueChange = { insDays = it.filter(Char::isDigit) }, label = { Text("Insurance due in days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pucDays, onValueChange = { pucDays = it.filter(Char::isDigit) }, label = { Text("PUC due in days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val insDue = insDays.toLongOrNull()?.let { today + it } ?: 0L
                    val pucDue = pucDays.toLongOrNull()?.let { today + it } ?: 0L
                    lifeViewModel.addOrUpdateVehicle(name, number, type, insDue, pucDue)
                    showAddVehicle = false
                }, enabled = name.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddVehicle = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddFuel && selectedVehicle != null) {
        var liters by remember { mutableStateOf("") }
        var cost by remember { mutableStateOf("") }
        var odo by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFuel = false },
            title = { Text("Add Fuel Entry (${selectedVehicle.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = liters, onValueChange = { liters = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Liters *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Cost ₹ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = odo, onValueChange = { odo = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Odometer km *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    lifeViewModel.addFuelLog(selectedVehicle.id, liters.toDoubleOrNull() ?: 0.0, cost.toDoubleOrNull() ?: 0.0, odo.toDoubleOrNull() ?: 0.0, note)
                    showAddFuel = false
                }, enabled = (liters.toDoubleOrNull() ?: 0.0) > 0.0 && (cost.toDoubleOrNull() ?: 0.0) > 0.0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddFuel = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddService && selectedVehicle != null) {
        var title by remember { mutableStateOf("Oil Change & General Service") }
        var cost by remember { mutableStateOf("") }
        var odo by remember { mutableStateOf("") }
        var nextKm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddService = false },
            title = { Text("Log Service / Oil Change") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit) }, label = { Text("Cost ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = odo, onValueChange = { odo = it.filter(Char::isDigit) }, label = { Text("Current km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nextKm, onValueChange = { nextKm = it.filter(Char::isDigit) }, label = { Text("Next service km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    lifeViewModel.addServiceLog(selectedVehicle.id, title, cost.toDoubleOrNull() ?: 0.0, odo.toDoubleOrNull() ?: 0.0, nextKm.toDoubleOrNull() ?: 0.0, "")
                    showAddService = false
                }, enabled = title.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddService = false }) { Text(copy.cancel) } }
        )
    }
}
