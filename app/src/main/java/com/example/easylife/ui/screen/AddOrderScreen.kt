package com.example.easylife.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.ui.viewmodel.AddOrderViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrderScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddOrderViewModel = viewModel()
) {
    val zweckeList by viewModel.zweckeList.collectAsState()

    var amountText by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }

    var selectedZweck by remember {
        mutableStateOf(zweckeList.firstOrNull()?.benutzerdefinierterZweck?.substringBefore(':') ?: "")
    }
    var zweckError by remember { mutableStateOf<String?>(null) }

    val selectedZweckEntity = remember(selectedZweck, zweckeList) {
        zweckeList.find {
            it.benutzerdefinierterZweck?.substringBefore(':')?.equals(selectedZweck, ignoreCase = true) == true
        }
    }
    val isSelectedZweckIncome = selectedZweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true
    val directionColor = if (isSelectedZweckIncome) Color(0xFF2E7D32) else Color(0xFFD32F2F)

    var notizText by remember { mutableStateOf("") }
    var isBriefumschlag by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(Date()) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    var intervalCategory by remember { mutableStateOf("Jeden Monat") } // "Jeden Monat", "Jede Woche", "Jeden Tag", "Jedes Jahr", "Spezielle Tage", "Spezielle Wochen", "Spezielle Monate", "Spezielle Jahre"
    var count by remember { mutableIntStateOf(12) }

    // Custom Speziell States
    val selectedDaysMap = remember { mutableStateMapOf("Mo" to false, "Di" to false, "Mi" to false, "Do" to false, "Fr" to false, "Sa" to false, "So" to false) }
    var selectedWeekOption by remember { mutableStateOf("derselbe Tag in jeder Woche") }
    val selectedMonthsMap = remember { mutableStateMapOf("Jan" to false, "Feb" to false, "Mär" to false, "Apr" to false, "Mai" to false, "Jun" to false, "Jul" to false, "Aug" to false, "Sep" to false, "Okt" to false, "Nov" to false, "Dez" to false) }
    var selectedYearOption by remember { mutableStateOf("derselbe Tag in jedem Jahr") }

    var zweckDropdownExpanded by remember { mutableStateOf(false) }
    var showNewZweckDialog by remember { mutableStateOf(false) }
    var zweckToEdit by remember { mutableStateOf<ZweckEntity?>(null) }
    var zweckToDeleteConfirm by remember { mutableStateOf<ZweckEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dauerauftrag anlegen") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dauerauftrag Konfiguration",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = if (isSelectedZweckIncome) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (isSelectedZweckIncome) "Einnahme (+)" else "Ausgabe (-)",
                        color = directionColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 1. Betrag (€)
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    amountError = null
                },
                label = { Text("Betrag (€)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (amountError != null) MaterialTheme.colorScheme.error else directionColor,
                    focusedLabelColor = if (amountError != null) MaterialTheme.colorScheme.error else directionColor
                )
            )

            // 2. Zweck / Kategorie
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExposedDropdownMenuBox(
                    expanded = zweckDropdownExpanded,
                    onExpandedChange = { zweckDropdownExpanded = !zweckDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedZweck,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zweck / Kategorie") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zweckDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        singleLine = true,
                        isError = zweckError != null,
                        supportingText = zweckError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
                    )

                    ExposedDropdownMenu(
                        expanded = zweckDropdownExpanded,
                        onDismissRequest = { zweckDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("+ Neuer Zweck hinzufügen", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            },
                            onClick = {
                                zweckDropdownExpanded = false
                                showNewZweckDialog = true
                            }
                        )

                        HorizontalDivider()

                        zweckeList.forEach { zweckEntity ->
                            val zweckName = zweckEntity.benutzerdefinierterZweck?.substringBefore(':') ?: ""
                            val isItemIncome = zweckEntity.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(text = zweckName)
                                            ZweckTypeBadge(isIncome = isItemIncome)
                                        }

                                        Row {
                                            IconButton(
                                                onClick = {
                                                    zweckDropdownExpanded = false
                                                    zweckToEdit = zweckEntity
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Zweck bearbeiten",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    zweckDropdownExpanded = false
                                                    zweckToDeleteConfirm = zweckEntity
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Zweck löschen",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    selectedZweck = zweckName
                                    zweckError = null
                                    zweckDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedZweck.isNotBlank()) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "Typ des gewählten Zwecks:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        ZweckTypeBadge(isIncome = isSelectedZweckIncome)
                    }
                }
            }

            // 3. Intervall / Wiederholung Auswahl (Schnellwahl & Benutzerdefiniert)
            Text("Wiederholungs-Regel wählen:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            // Schnellwahl Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Schnellwahl:", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Jeden Monat", "Jede Woche", "Jeden Tag", "Jedes Jahr").forEach { item ->
                        FilterChip(
                            selected = intervalCategory == item,
                            onClick = { intervalCategory = item },
                            label = { Text(item, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                Text("Benutzerdefinierte Regeln:", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Spezielle Tage", "Spezielle Wochen", "Spezielle Monate", "Spezielle Jahre").forEach { item ->
                        FilterChip(
                            selected = intervalCategory == item,
                            onClick = { intervalCategory = item },
                            label = { Text(item, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }
            }

            // Render Custom Rule builder depending on intervalCategory
            when (intervalCategory) {
                "Spezielle Tage" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tage auswählen (z. B. Mo , Mi , Fr):", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEach { day ->
                                FilterChip(
                                    selected = selectedDaysMap[day] == true,
                                    onClick = { selectedDaysMap[day] = !(selectedDaysMap[day] ?: false) },
                                    label = { Text(day, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                        }
                    }
                }

                "Spezielle Wochen" -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Wochen-Intervall:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        listOf(
                            "derselbe Tag in jeder Woche",
                            "derselbe Tag in jeder zweiten Woche",
                            "derselbe Tag in jeder dritten Woche",
                            "derselbe Tag in jeder vierten Woche"
                        ).forEach { option ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedWeekOption = option }
                            ) {
                                RadioButton(
                                    selected = selectedWeekOption == option,
                                    onClick = { selectedWeekOption = option }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(option, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                "Spezielle Monate" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Monate auswählen (z. B. Jan , Apr , Jul , Okt):", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        val monthsList = listOf("Jan", "Feb", "Mär", "Apr", "Mai", "Jun", "Jul", "Aug", "Sep", "Okt", "Nov", "Dez")
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                monthsList.take(6).forEach { month ->
                                    FilterChip(
                                        selected = selectedMonthsMap[month] == true,
                                        onClick = { selectedMonthsMap[month] = !(selectedMonthsMap[month] ?: false) },
                                        label = { Text(month, style = MaterialTheme.typography.bodySmall) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                monthsList.drop(6).forEach { month ->
                                    FilterChip(
                                        selected = selectedMonthsMap[month] == true,
                                        onClick = { selectedMonthsMap[month] = !(selectedMonthsMap[month] ?: false) },
                                        label = { Text(month, style = MaterialTheme.typography.bodySmall) }
                                    )
                                }
                            }
                        }
                    }
                }

                "Spezielle Jahre" -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Jahres-Intervall:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        listOf(
                            "derselbe Tag in jedem Jahr",
                            "derselbe Tag in jedem zweitem Jahr",
                            "derselbe Tag in jedem drittem Jahr",
                            "derselbe Tag in jedem viertem Jahr",
                            "derselbe Tag in jedem fünftem Jahr"
                        ).forEach { option ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedYearOption = option }
                            ) {
                                RadioButton(
                                    selected = selectedYearOption == option,
                                    onClick = { selectedYearOption = option }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(option, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // 4. Start Datum
            val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN) }
            OutlinedTextField(
                value = dateFormat.format(selectedDate),
                onValueChange = {},
                readOnly = true,
                label = { Text("Startdatum") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Datum wählen",
                        modifier = Modifier.clickable { showDatePickerDialog = true }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePickerDialog = true }
            )

            // 5. Anzahl der Wiederholungen
            OutlinedTextField(
                value = count.toString(),
                onValueChange = { count = it.toIntOrNull() ?: 1 },
                label = { Text("Anzahl der Wiederholungen (z. B. 12)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // 6. Notiz
            OutlinedTextField(
                value = notizText,
                onValueChange = { notizText = it },
                label = { Text("Notiz (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 7. Konto-Auswahl (Hauptkonto vs Briefumschlag)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("In Briefumschlag buchen", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = isBriefumschlag,
                    onCheckedChange = { isBriefumschlag = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Submit Button
            Button(
                onClick = {
                    amountError = null
                    zweckError = null

                    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull()
                    var isValid = true

                    if (amountText.isBlank() || parsedAmount == null) {
                        amountError = "Bitte gib einen Betrag ein."
                        isValid = false
                    } else if (parsedAmount <= 0) {
                        amountError = "Der Betrag muss größer als 0,00 € sein."
                        isValid = false
                    } else if (parsedAmount > 9999999) {
                        amountError = "Der maximale Betrag beträgt 9.999.999,00 €."
                        isValid = false
                    }

                    if (selectedZweck.isBlank()) {
                        zweckError = "Bitte wähle mindestens einen Zweck aus."
                        isValid = false
                    }

                    if (isValid && parsedAmount != null) {
                        // Build Speziell string literal character-for-character
                        val (finalIntervalType, finalSpeziell) = when (intervalCategory) {
                            "Spezielle Tage" -> {
                                val activeDays = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").filter { selectedDaysMap[it] == true }
                                Pair("Spezielle Tage", activeDays.joinToString(" , "))
                            }
                            "Spezielle Wochen" -> Pair("Spezielle Wochen", selectedWeekOption)
                            "Spezielle Monate" -> {
                                val activeMonths = listOf("Jan", "Feb", "Mär", "Apr", "Mai", "Jun", "Jul", "Aug", "Sep", "Okt", "Nov", "Dez").filter { selectedMonthsMap[it] == true }
                                Pair("Spezielle Monate", activeMonths.joinToString(" , "))
                            }
                            "Spezielle Jahre" -> Pair("Spezielle Jahre", selectedYearOption)
                            else -> Pair(intervalCategory, null)
                        }

                        viewModel.createRecurringOrder(
                            zweck = selectedZweck.trim(),
                            amount = parsedAmount,
                            startDate = selectedDate,
                            notiz = notizText.ifBlank { null },
                            intervalType = finalIntervalType,
                            speziell = finalSpeziell,
                            count = count,
                            isBriefumschlag = isBriefumschlag,
                            onComplete = onNavigateBack
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Dauerauftrag erstellen")
            }
        }
    }

    // Dialogs
    if (showNewZweckDialog) {
        var newZweckName by remember { mutableStateOf("") }
        var newZweckIsIncome by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showNewZweckDialog = false },
            title = { Text("Neuen Zweck hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newZweckName,
                        onValueChange = { newZweckName = it },
                        label = { Text("Zweck Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !newZweckIsIncome,
                            onClick = { newZweckIsIncome = false },
                            label = { Text("Ausgaben") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = newZweckIsIncome,
                            onClick = { newZweckIsIncome = true },
                            label = { Text("Einnahmen") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newZweckName.isNotBlank()) {
                            viewModel.addNewZweck(newZweckName.trim(), newZweckIsIncome) { success ->
                                if (success) {
                                    selectedZweck = newZweckName.trim()
                                }
                            }
                            showNewZweckDialog = false
                        }
                    }
                ) {
                    Text("Hinzufügen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewZweckDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    zweckToEdit?.let { zweckEntity ->
        var editName by remember { mutableStateOf(zweckEntity.benutzerdefinierterZweck?.substringBefore(':') ?: "") }
        var editIsIncome by remember { mutableStateOf(zweckEntity.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true) }

        AlertDialog(
            onDismissRequest = { zweckToEdit = null },
            title = { Text("Zweck bearbeiten") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Achtung: Alle verknüpften Transaktionen werden angepasst.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Zweck Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank()) {
                            viewModel.updateZweckCascading(zweckEntity, editName.trim(), editIsIncome) {
                                selectedZweck = editName.trim()
                            }
                            zweckToEdit = null
                        }
                    }
                ) {
                    Text("Bestätigen")
                }
            },
            dismissButton = {
                TextButton(onClick = { zweckToEdit = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    zweckToDeleteConfirm?.let { zweckEntity ->
        val zweckName = zweckEntity.benutzerdefinierterZweck?.substringBefore(':') ?: ""
        AlertDialog(
            onDismissRequest = { zweckToDeleteConfirm = null },
            title = { Text("Zweck löschen") },
            text = { Text("Warnung: Zweck '$zweckName' und verknüpfte Transaktionen löschen?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteZweckCascading(zweckEntity) {}
                        zweckToDeleteConfirm = null
                    }
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { zweckToDeleteConfirm = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate.time)
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            selectedDate = Date(it)
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Abbrechen")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
