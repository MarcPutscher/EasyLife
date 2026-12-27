package com.example.easylife.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.CategoryEntity
import com.example.easylife.data.entity.ToDoItemEntity
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.ui.viewmodel.ToDoViewModel
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToDoScreen(
    onNavigateBack: () -> Unit,
    viewModel: ToDoViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ToDoItemEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (uiState.showDeletedView) "To-Do Papierkorb" else "To-Do Liste")
                        Text(
                            text = if (uiState.showDeletedView) {
                                "${uiState.deletedItems.size} gelöschte Aufgaben"
                            } else {
                                "${uiState.openCount} offen · ${uiState.doneCount} erledigt"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    if (!uiState.showDeletedView) {
                        IconButton(onClick = { viewModel.toggleShowCompleted() }) {
                            Icon(
                                imageVector = if (uiState.showCompleted) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (uiState.showCompleted) "Erledigte ausblenden" else "Erledigte anzeigen"
                            )
                        }
                    } else if (uiState.deletedItems.isNotEmpty()) {
                        IconButton(onClick = { viewModel.emptyDeleted() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Papierkorb leeren")
                        }
                    }
                    IconButton(onClick = { viewModel.toggleDeletedView() }) {
                        Icon(
                            imageVector = if (uiState.showDeletedView) Icons.Default.CheckCircle else Icons.Default.Delete,
                            contentDescription = if (uiState.showDeletedView) "Aktive Aufgaben" else "Papierkorb"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!uiState.showDeletedView) {
                FloatingActionButton(
                    onClick = {
                        editingItem = null
                        showEditorDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Neues To-Do")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.showDeletedView) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    placeholder = { Text("Aufgaben durchsuchen...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedCategoryId == null,
                            onClick = { viewModel.selectCategory(null) },
                            label = { Text("Alle") }
                        )
                    }
                    items(uiState.categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = uiState.selectedCategoryId == cat.id,
                            onClick = { viewModel.selectCategory(cat.id) },
                            label = { Text(cat.title ?: "Liste ${cat.id}") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { showAddCategoryDialog = true },
                            label = { Text("+ Liste") }
                        )
                    }
                }
            }

            if (uiState.showDeletedView) {
                if (uiState.deletedItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Der To-Do-Papierkorb ist leer.", color = MaterialTheme.colorScheme.outline)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.deletedItems, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.toDo ?: "Ohne Titel",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!item.note.isNullOrBlank()) {
                                            Text(
                                                text = item.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.outline,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.restore(item) }) {
                                        Icon(Icons.Default.Restore, contentDescription = "Wiederherstellen", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { viewModel.permanentDelete(item) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Endgültig löschen", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (uiState.sections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Keine offenen Aufgaben", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tippe auf '+', um eine neue Aufgabe anzulegen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.sections.forEach { section ->
                        item(key = "header_${section.title}") {
                            Text(
                                text = "${section.title} (${section.items.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (section.title.startsWith("Überfällig")) Color(0xFFC62828) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(section.items, key = { it.id }) { item ->
                            ToDoRowCard(
                                item = item,
                                onToggleDone = { viewModel.toggleDone(item) },
                                onToggleImportant = { viewModel.toggleImportant(item) },
                                onClick = {
                                    editingItem = item
                                    showEditorDialog = true
                                },
                                onDelete = { viewModel.softDelete(item) }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showEditorDialog) {
        ToDoEditorDialog(
            itemToEdit = editingItem,
            categories = uiState.categories,
            defaultCategoryId = uiState.selectedCategoryId ?: 0,
            onDismiss = { showEditorDialog = false },
            onSave = { title, note, reminderDate, isImportant, categoryId ->
                viewModel.saveToDo(editingItem, title, note, reminderDate, isImportant, categoryId)
                showEditorDialog = false
            }
        )
    }

    if (showAddCategoryDialog) {
        var catTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Neue To-Do Liste") },
            text = {
                OutlinedTextField(
                    value = catTitle,
                    onValueChange = { catTitle = it },
                    label = { Text("Name der Liste") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (catTitle.isNotBlank()) {
                            viewModel.createCategory(catTitle)
                            showAddCategoryDialog = false
                        }
                    }
                ) {
                    Text("Erstellen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun ToDoRowCard(
    item: ToDoItemEntity,
    onToggleDone: () -> Unit,
    onToggleImportant: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = item.isDone == true
    val isImportant = item.isImportant == true

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isDone,
                onCheckedChange = { onToggleDone() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.toDo ?: "Ohne Titel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isImportant) FontWeight.Bold else FontWeight.Medium,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isDone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                )

                if (!item.datumanzeige.isNullOrBlank()) {
                    Text(
                        text = item.datumanzeige,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!item.note.isNullOrBlank()) {
                    Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onToggleImportant) {
                Icon(
                    imageVector = if (isImportant) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Wichtig",
                    tint = if (isImportant) Color(0xFFF9A825) else MaterialTheme.colorScheme.outline
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Löschen",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToDoEditorDialog(
    itemToEdit: ToDoItemEntity?,
    categories: List<CategoryEntity>,
    defaultCategoryId: Int,
    onDismiss: () -> Unit,
    onSave: (String, String?, Date?, Boolean, Int) -> Unit
) {
    var title by remember { mutableStateOf(itemToEdit?.toDo ?: "") }
    var note by remember { mutableStateOf(itemToEdit?.note ?: "") }
    var isImportant by remember { mutableStateOf(itemToEdit?.isImportant == true) }
    var selectedCategoryId by remember { mutableIntStateOf(itemToEdit?.categoryId ?: defaultCategoryId) }
    var reminderDate by remember {
        mutableStateOf(
            if ((itemToEdit?.reminder ?: 0L) > 0L) {
                DateTimeUtils.ticksToDate(itemToEdit!!.reminder!!)
            } else null
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (itemToEdit == null) "Neues To-Do" else "To-Do bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("Aufgabe") },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wichtig markieren", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isImportant, onCheckedChange = { isImportant = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reminderDate?.let { DateTimeUtils.formatDatumanzeige(it) } ?: "Datum setzen",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (reminderDate != null) {
                        IconButton(onClick = { reminderDate = null }) {
                            Icon(Icons.Default.Clear, contentDescription = "Datum entfernen")
                        }
                    }
                }

                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == 0,
                                onClick = { selectedCategoryId = 0 },
                                label = { Text("Standard") }
                            )
                        }
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.title ?: "Liste ${cat.id}") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = "Bitte eine Aufgabe eingeben."
                    } else {
                        onSave(title, note.ifBlank { null }, reminderDate, isImportant, selectedCategoryId)
                    }
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = reminderDate?.time ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { reminderDate = Date(it) }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Abbrechen")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
