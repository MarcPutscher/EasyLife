package com.example.easylife.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ZweckTypeBadge(isIncome: Boolean) {
    val bgColor = if (isIncome) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
    val textColor = if (isIncome) Color(0xFF1B5E20) else Color(0xFFC62828)
    val label = if (isIncome) "Einnahme" else "Ausgabe"

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionBottomSheet(
    itemToEdit: TransaktionWithZweck?,
    zweckeList: List<ZweckEntity>,
    onDismiss: () -> Unit,
    onAddNewZweck: (name: String, isIncome: Boolean) -> Unit,
    onUpdateZweckCascading: (zweckEntity: ZweckEntity, newName: String, isIncome: Boolean) -> Unit,
    onDeleteZweckCascading: (zweckEntity: ZweckEntity) -> Unit,
    getZweckUsageCount: suspend (zweckName: String) -> Int,
    findComplementaryTransaction: suspend (txId: Int) -> TransaktionWithZweck?,
    onSaveBothTransactions: (primaryId: Int, oldZweck: String?, primaryZweck: String, amount: Double, date: Date, notiz: String?, isBriefumschlag: Boolean, complementaryTxId: Int) -> Unit,
    onDeleteBothTransactions: (primaryId: Int, complementaryTxId: Int) -> Unit,
    onSave: (
        id: Int,
        zweck: String,
        amount: Double,
        date: Date,
        notiz: String?,
        isRecurring: Boolean,
        intervalType: String,
        recurringCount: Int,
        isBriefumschlag: Boolean,
        secondZweck: String?
    ) -> Unit,
    onDelete: (id: Int, orderId: String?, deleteEntireSeries: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val isEditing = itemToEdit != null
    val transaktion = itemToEdit?.transaktion

    var amountText by remember {
        mutableStateOf(
            if (isEditing) {
                val betrag = transaktion?.betrag ?: "0,00"
                betrag.replace("-", "").trim()
            } else ""
        )
    }

    var selectedZweck by remember {
        mutableStateOf(
            itemToEdit?.zweckEntity?.benutzerdefinierterZweck?.substringBefore(':')
                ?: transaktion?.zweck
                ?: zweckeList.firstOrNull()?.benutzerdefinierterZweck?.substringBefore(':')
                ?: ""
        )
    }

    // Determine direction from selected Haupt-Zweck
    val selectedZweckEntity = remember(selectedZweck, zweckeList) {
        zweckeList.find {
            it.benutzerdefinierterZweck?.substringBefore(':')?.equals(selectedZweck, ignoreCase = true) == true
        }
    }
    val isSelectedZweckIncome = selectedZweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true
    val directionColor = if (isSelectedZweckIncome) Color(0xFF2E7D32) else Color(0xFFD32F2F)

    // Komplementärbuchung states
    var createSecondItem by remember { mutableStateOf(false) }
    var selectedSecondZweck by remember {
        mutableStateOf(zweckeList.getOrNull(1)?.benutzerdefinierterZweck?.substringBefore(':') ?: "")
    }

    val selectedSecondZweckEntity = remember(selectedSecondZweck, zweckeList) {
        zweckeList.find {
            it.benutzerdefinierterZweck?.substringBefore(':')?.equals(selectedSecondZweck, ignoreCase = true) == true
        }
    }
    val isSelectedSecondZweckIncome = selectedSecondZweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true

    var notizText by remember {
        mutableStateOf(transaktion?.notiz ?: "")
    }

    var isBriefumschlag by remember {
        mutableStateOf(transaktion?.saldoVisibility == false)
    }

    var selectedDate by remember {
        mutableStateOf(
            if (transaktion?.datum != null && transaktion.datum > 0) {
                DateTimeUtils.ticksToDate(transaktion.datum)
            } else Date()
        )
    }

    // Validation Error Messages
    var amountError by remember { mutableStateOf<String?>(null) }
    var zweckError by remember { mutableStateOf<String?>(null) }
    var secondZweckError by remember { mutableStateOf<String?>(null) }

    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showNewZweckDialog by remember { mutableStateOf(false) }

    // Dialog state for cascading Zweck edit / delete
    var zweckToEdit by remember { mutableStateOf<ZweckEntity?>(null) }
    var zweckToDeleteConfirm by remember { mutableStateOf<Pair<ZweckEntity, Int>?>(null) }

    // Dialog states for Complementary Transaction edit / delete prompt
    var editComplementaryPrompt by remember { mutableStateOf<Pair<TransaktionWithZweck, Double>?>(null) }
    var deleteComplementaryPrompt by remember { mutableStateOf<TransaktionWithZweck?>(null) }

    // Recurring Order states
    var isRecurring by remember {
        mutableStateOf(!transaktion?.auftragsId.isNullOrEmpty())
    }
    var intervalType by remember {
        mutableStateOf(transaktion?.artAnWiederholungen ?: "Jeden Monat")
    }
    var recurringCount by remember {
        mutableIntStateOf(
            transaktion?.anzahlAnWiederholungen?.toIntOrNull() ?: 12
        )
    }

    var zweckDropdownExpanded by remember { mutableStateOf(false) }
    var secondZweckDropdownExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Buchung bearbeiten" else "Neue Buchung erfassen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Direction Indicator Badge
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

            // 1. Betrag Field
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

            // 2. Zweck / Kategorie Dropdown
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExposedDropdownMenuBox(
                    expanded = zweckDropdownExpanded,
                    onExpandedChange = { zweckDropdownExpanded = !zweckDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedZweck,
                        onValueChange = {},
                        readOnly = true, // Nur auswählbar!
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
                                                    zweckToDeleteConfirm = Pair(zweckEntity, 0)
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

                // Label direkt unter dem Haupt-Zweck Kasten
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

            // 3. Komplementärbuchung (sowohl beim Neuanlegen als auch beim Bearbeiten)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Komplementärbuchung", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Switch(
                    checked = createSecondItem,
                    onCheckedChange = {
                        createSecondItem = it
                        if (!it) secondZweckError = null
                    }
                )
            }

            if (createSecondItem) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = secondZweckDropdownExpanded,
                        onExpandedChange = { secondZweckDropdownExpanded = !secondZweckDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedSecondZweck,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Komplementärbuchung auswählen") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = secondZweckDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            singleLine = true,
                            isError = secondZweckError != null,
                            supportingText = secondZweckError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
                        )

                        ExposedDropdownMenu(
                            expanded = secondZweckDropdownExpanded,
                            onDismissRequest = { secondZweckDropdownExpanded = false }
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
                                    secondZweckDropdownExpanded = false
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
                                                        secondZweckDropdownExpanded = false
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
                                                        secondZweckDropdownExpanded = false
                                                        zweckToDeleteConfirm = Pair(zweckEntity, 0)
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
                                        selectedSecondZweck = zweckName
                                        secondZweckError = null
                                        secondZweckDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Label direkt unter dem Komplementärbuchung Kasten
                    if (selectedSecondZweck.isNotBlank()) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "Typ der Komplementärbuchung:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            ZweckTypeBadge(isIncome = isSelectedSecondZweckIncome)
                        }
                    }
                }
            }

            // 4. Datum Selector
            val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN) }
            OutlinedTextField(
                value = dateFormat.format(selectedDate),
                onValueChange = {},
                readOnly = true,
                label = { Text("Datum") },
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

            // 5. Notiz
            OutlinedTextField(
                value = notizText,
                onValueChange = { notizText = it },
                label = { Text("Notiz (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 6. Konto-Auswahl (Hauptkonto vs. Briefumschlag)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "In Briefumschlag buchen",
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = isBriefumschlag,
                    onCheckedChange = { isBriefumschlag = it }
                )
            }

            // 7. Dauerauftrag-Option (nur bei Neuanlage)
            if (!isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Als Dauerauftrag wiederholen",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it }
                    )
                }

                if (isRecurring) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Intervall:", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Jeden Monat", "Jede Woche", "Jeden Tag", "Jedes Jahr").forEach { interval ->
                                FilterChip(
                                    selected = intervalType == interval,
                                    onClick = { intervalType = interval },
                                    label = { Text(interval, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = recurringCount.toString(),
                            onValueChange = { recurringCount = it.toIntOrNull() ?: 1 },
                            label = { Text("Anzahl Wiederholungen") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8. Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditing && transaktion != null) {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val comp = findComplementaryTransaction(transaktion.id)
                                if (comp != null) {
                                    deleteComplementaryPrompt = comp
                                } else {
                                    onDelete(transaktion.id, transaktion.auftragsId, false)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Löschen",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }

                OutlinedButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        // Reset errors
                        amountError = null
                        zweckError = null
                        secondZweckError = null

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

                        if (createSecondItem && selectedSecondZweck.isBlank()) {
                            secondZweckError = "Bitte wähle eine Komplementärbuchung aus."
                            isValid = false
                        }

                        if (isValid && parsedAmount != null) {
                            if (isEditing && transaktion != null) {
                                coroutineScope.launch {
                                    val comp = findComplementaryTransaction(transaktion.id)
                                    if (comp != null) {
                                        editComplementaryPrompt = Pair(comp, parsedAmount)
                                    } else {
                                        onSave(
                                            transaktion.id,
                                            selectedZweck.trim(),
                                            parsedAmount,
                                            selectedDate,
                                            notizText.ifBlank { null },
                                            isRecurring,
                                            intervalType,
                                            recurringCount,
                                            isBriefumschlag,
                                            if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null
                                        )
                                    }
                                }
                            } else {
                                onSave(
                                    0,
                                    selectedZweck.trim(),
                                    parsedAmount,
                                    selectedDate,
                                    notizText.ifBlank { null },
                                    isRecurring,
                                    intervalType,
                                    recurringCount,
                                    isBriefumschlag,
                                    if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null
                                )
                            }
                        }
                    }
                ) {
                    Text("Speichern")
                }
            }
        }
    }

    // Dialog: Complementary Transaction Edit Prompt
    editComplementaryPrompt?.let { (compTxWithZweck, parsedAmount) ->
        val compTx = compTxWithZweck.transaktion
        val compZweck = compTx.zweck ?: "Unbekannt"
        val compBetrag = compTx.betrag ?: "0,00"

        AlertDialog(
            onDismissRequest = { editComplementaryPrompt = null },
            title = { Text("Komplementärbuchung gefunden") },
            text = {
                Text(
                    text = "Zu diesem Eintrag gehört eine verknüpfte Komplementärbuchung ($compZweck, $compBetrag €). Sollen beide Transaktionen entsprechend aktualisiert werden oder nur diese eine?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val oldZweck = itemToEdit?.transaktion?.zweck
                        val primaryId = itemToEdit?.transaktion?.id ?: 0
                        onSaveBothTransactions(
                            primaryId,
                            oldZweck,
                            selectedZweck.trim(),
                            parsedAmount,
                            selectedDate,
                            notizText.ifBlank { null },
                            isBriefumschlag,
                            compTx.id
                        )
                        editComplementaryPrompt = null
                    }
                ) {
                    Text("Beide bearbeiten")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val primaryId = itemToEdit?.transaktion?.id ?: 0
                        val oldZweck = itemToEdit?.transaktion?.zweck
                        onSave(
                            primaryId,
                            selectedZweck.trim(),
                            parsedAmount,
                            selectedDate,
                            notizText.ifBlank { null },
                            isRecurring,
                            intervalType,
                            recurringCount,
                            isBriefumschlag,
                            if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null
                        )
                        editComplementaryPrompt = null
                    }
                ) {
                    Text("Nur diese bearbeiten")
                }
            }
        )
    }

    // Dialog: Complementary Transaction Delete Prompt
    deleteComplementaryPrompt?.let { compTxWithZweck ->
        val compTx = compTxWithZweck.transaktion
        val compZweck = compTx.zweck ?: "Unbekannt"
        val compBetrag = compTx.betrag ?: "0,00"
        val primaryId = itemToEdit?.transaktion?.id ?: 0

        AlertDialog(
            onDismissRequest = { deleteComplementaryPrompt = null },
            title = { Text("Komplementärbuchung mitlöschen?") },
            text = {
                Text(
                    text = "Zu diesem Eintrag gehört eine verknüpfte Komplementärbuchung ($compZweck, $compBetrag €). Möchtest du beide Transaktionen löschen oder nur diese eine?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteBothTransactions(primaryId, compTx.id)
                        deleteComplementaryPrompt = null
                    }
                ) {
                    Text("Beide löschen")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onDelete(primaryId, itemToEdit?.transaktion?.auftragsId, false)
                        deleteComplementaryPrompt = null
                    }
                ) {
                    Text("Nur diese löschen")
                }
            }
        )
    }

    // Dialog: Neuer Zweck hinzufügen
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
                            onAddNewZweck(newZweckName.trim(), newZweckIsIncome)
                            selectedZweck = newZweckName.trim()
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

    // Dialog: Zweck bearbeiten (mit Kaskadierender Warnmeldung)
    zweckToEdit?.let { zweckEntity ->
        var editName by remember {
            mutableStateOf(zweckEntity.benutzerdefinierterZweck?.substringBefore(':') ?: "")
        }
        var editIsIncome by remember {
            mutableStateOf(zweckEntity.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true)
        }

        AlertDialog(
            onDismissRequest = { zweckToEdit = null },
            title = { Text("Zweck bearbeiten") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Achtung: Wenn du diesen Zweck änderst, werden alle verknüpften Transaktionen automatisch angepasst. Fortfahren?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Zweck Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !editIsIncome,
                            onClick = { editIsIncome = false },
                            label = { Text("Ausgaben") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = editIsIncome,
                            onClick = { editIsIncome = true },
                            label = { Text("Einnahmen") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank()) {
                            onUpdateZweckCascading(zweckEntity, editName.trim(), editIsIncome)
                            selectedZweck = editName.trim()
                            zweckToEdit = null
                        }
                    }
                ) {
                    Text("Bestätigen & Anpassen")
                }
            },
            dismissButton = {
                TextButton(onClick = { zweckToEdit = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Dialog: Zweck kaskadierend löschen (mit Warnung vor gelöschten Transaktionen)
    zweckToDeleteConfirm?.let { (zweckEntity, _) ->
        val zweckName = zweckEntity.benutzerdefinierterZweck?.substringBefore(':') ?: ""

        AlertDialog(
            onDismissRequest = { zweckToDeleteConfirm = null },
            title = { Text("Zweck löschen") },
            text = {
                Text(
                    text = "Warnung: Wenn du den Zweck '$zweckName' löschst, werden auch alle dazugehörigen Transaktionen gelöscht! Möchtest du wirklich fortfahren?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteZweckCascading(zweckEntity)
                        zweckToDeleteConfirm = null
                    }
                ) {
                    Text("Ja, Zweck & Transaktionen löschen")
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
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.time
        )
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
