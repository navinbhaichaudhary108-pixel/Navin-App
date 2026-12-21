package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.life.JournalMood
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
fun VaultScreen(
    lifeState: LifeUiState,
    lifeViewModel: LifeViewModel,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit
) {
    val navinColors = NavinTheme.colors
    val copy = lifeCopyFor(language)
    val today = RecallScheduler.todayEpochDay()

    var tabIndex by remember { mutableIntStateOf(0) } // 0=Journal, 1=Books, 2=Quotes, 3=Utility
    var showAddBook by remember { mutableStateOf(false) }
    var showAddQuote by remember { mutableStateOf(false) }
    var quoteSearch by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tabIndex == 1 || tabIndex == 2) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 1) showAddBook = true else showAddQuote = true },
                    containerColor = navinColors.goldAccent,
                    contentColor = navinColors.navyBanner,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("vault_fab_add")
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add") }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavinDetailTopBar(
                title = copy.vaultTitle,
                subtitle = "Diary • Reading • Non-sensitive Utility",
                language = language,
                onBack = onBack,
                onLanguageClick = onOpenLanguageSheet
            )

            SecondaryTabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
                listOf("Journal", "Books", "Quotes", "Utility").forEachIndexed { idx, label ->
                    Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        item {
                            val existing = lifeState.journalEntries[today]
                            var mood by remember(existing) { mutableStateOf(existing?.moodEnum ?: JournalMood.CALM) }
                            var good by remember(existing) { mutableStateOf(existing?.promptGood.orEmpty()) }
                            var learned by remember(existing) { mutableStateOf(existing?.promptLearned.orEmpty()) }
                            var focus by remember(existing) { mutableStateOf(existing?.promptFocus.orEmpty()) }

                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Daily Journal • ${RecallScheduler.formatFullDate(today)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        JournalMood.entries.forEach { m ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (mood == m) navinColors.goldContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                border = if (mood == m) BorderStroke(1.dp, navinColors.goldAccent) else null,
                                                modifier = Modifier.clickable { mood = m }
                                            ) {
                                                Text("${m.emoji} ${m.wireValue.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                                            }
                                        }
                                    }
                                    OutlinedTextField(value = good, onValueChange = { good = it }, label = { Text("આજે શું સારું થયું?") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = learned, onValueChange = { learned = it }, label = { Text("આજે શું શીખ્યું?") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text("આવતીકાલનું ફોકસ?") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = { lifeViewModel.saveJournal(today, mood, good, learned, focus) },
                                        colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text("Save Today's Journal") }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (lifeState.books.isEmpty()) {
                            item { LifeEmptyStateCard("No books tracked", "Tap '+' to track reading progress (pages read / total pages).") }
                        } else {
                            items(lifeState.books, key = { it.id }) { b ->
                                val pct = if (b.totalPages > 0) (b.currentPage.toFloat() / b.totalPages.toFloat()).coerceIn(0f, 1f) else 0f
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.cardBorder)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(b.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(LifeLogic.displayOrDash(b.author), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { lifeViewModel.deleteBook(b.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error) }
                                        }
                                        Text("${b.currentPage} / ${b.totalPages} pages (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                                        LinearProgressIndicator(progress = { pct }, color = navinColors.goldAccentStrong, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { lifeViewModel.saveBook(b.title, b.author, b.totalPages, b.currentPage + 10, b.id) }, modifier = Modifier.height(48.dp)) { Text("+10 pages") }
                                            OutlinedButton(onClick = { lifeViewModel.saveBook(b.title, b.author, b.totalPages, b.currentPage + 25, b.id) }, modifier = Modifier.height(48.dp)) { Text("+25 pages") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            OutlinedTextField(
                                value = quoteSearch,
                                onValueChange = { quoteSearch = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                placeholder = { Text("Search quotes or tags...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val filtered = lifeState.quotes.filter {
                            val q = quoteSearch.trim().lowercase()
                            q.isEmpty() || it.text.lowercase().contains(q) || it.author.lowercase().contains(q) || it.tag.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item { LifeEmptyStateCard("No quotes saved", "Tap '+' to save favorite quotes and life lessons.") }
                        } else {
                            items(filtered, key = { it.id }) { qt ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.goldAccent.copy(alpha = 0.6f))) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("\"${qt.text}\"", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("— ${LifeLogic.displayOrDash(qt.author)} • #${qt.tag}", style = MaterialTheme.typography.labelSmall, color = navinColors.goldAccentStrong)
                                        }
                                        IconButton(onClick = { lifeViewModel.deleteQuote(qt.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = copy.delete, tint = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            val u = lifeState.utilityInfo
                            var blood by remember(u) { mutableStateOf(u.bloodGroup) }
                            var c1Name by remember(u) { mutableStateOf(u.emergencyContactName1) }
                            var c1Phone by remember(u) { mutableStateOf(u.emergencyContactPhone1) }
                            var c2Name by remember(u) { mutableStateOf(u.emergencyContactName2) }
                            var c2Phone by remember(u) { mutableStateOf(u.emergencyContactPhone2) }
                            var vehNo by remember(u) { mutableStateOf(u.vehicleNumber) }
                            var medNote by remember(u) { mutableStateOf(u.medicalNote) }

                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, navinColors.goldAccent)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Quick Emergency Utility Card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Non-sensitive everyday info only. Never store passwords, PINs, or bank details.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedTextField(value = blood, onValueChange = { blood = it }, label = { Text("Blood Group (e.g. O+)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = vehNo, onValueChange = { vehNo = it }, label = { Text("Primary Vehicle Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = c1Name, onValueChange = { c1Name = it }, label = { Text("Emergency Contact 1 Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = c1Phone, onValueChange = { c1Phone = it }, label = { Text("Emergency Contact 1 Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = c2Name, onValueChange = { c2Name = it }, label = { Text("Emergency Contact 2 Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = c2Phone, onValueChange = { c2Phone = it }, label = { Text("Emergency Contact 2 Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = medNote, onValueChange = { medNote = it }, label = { Text("Allergy / Medical Note (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            lifeViewModel.saveUtilityInfo(
                                                u.copy(
                                                    bloodGroup = blood,
                                                    vehicleNumber = vehNo,
                                                    emergencyContactName1 = c1Name,
                                                    emergencyContactPhone1 = c1Phone,
                                                    emergencyContactName2 = c2Name,
                                                    emergencyContactPhone2 = c2Phone,
                                                    medicalNote = medNote
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = navinColors.navyBanner),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text("Save Utility Card") }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddBook) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var pages by remember { mutableStateOf("250") }
        AlertDialog(
            onDismissRequest = { showAddBook = false },
            title = { Text("Add Personal Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pages, onValueChange = { pages = it.filter(Char::isDigit) }, label = { Text("Total Pages *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.saveBook(title, author, pages.toIntOrNull() ?: 100, 0); showAddBook = false }, enabled = title.isNotBlank() && (pages.toIntOrNull() ?: 0) > 0) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddBook = false }) { Text(copy.cancel) } }
        )
    }

    if (showAddQuote) {
        var text by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("Wisdom") }
        AlertDialog(
            onDismissRequest = { showAddQuote = false },
            title = { Text("Save Quote / Life Lesson") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Quote *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author / Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { lifeViewModel.addQuote(text, author, tag); showAddQuote = false }, enabled = text.isNotBlank()) { Text(copy.save) }
            },
            dismissButton = { TextButton(onClick = { showAddQuote = false }) { Text(copy.cancel) } }
        )
    }
}
