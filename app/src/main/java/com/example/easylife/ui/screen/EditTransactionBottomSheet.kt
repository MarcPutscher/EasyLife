package com.example.easylife.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.easylife.data.util.PrefilledReceiptDraft
import com.example.easylife.data.util.ReceiptReviewQueueState
import com.example.easylife.data.util.SeriesDirtyFieldUpdater
import com.example.easylife.ui.components.ReceiptScannerButton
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
fun CountPickerDropdown(
    selectedCount: Int,
    onCountSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val allNumbers = remember { (1..356).map { it.toString() } }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = "$selectedCount Mal",
            onValueChange = {},
            readOnly = true,
            label = { Text("Anzahl Wiederholungen (1 - 356)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            allNumbers.forEach { numberStr ->
                DropdownMenuItem(
                    text = { Text("$numberStr mal") },
                    onClick = {
                        onCountSelected(numberStr.toInt())
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionBottomSheet(
    itemToEdit: TransaktionWithZweck?,
    zweckeList: List<ZweckEntity>,
    editMode: Int = 1, // 1 = Single, 2 = Entire Series, 3 = From Here Onwards
    initialReceiptDraft: PrefilledReceiptDraft? = null,
    onReceiptDraftConsumed: () -> Unit = {},
    reviewQueue: ReceiptReviewQueueState = ReceiptReviewQueueState(),
    onStartReviewQueue: (ReceiptReviewQueueState) -> Unit = {},
    onSkipQueueEntry: () -> Unit = {},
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
        speziell: String?,
        recurringCount: Int,
        isBriefumschlag: Boolean,
        secondZweck: String?,
        zweckChanged: Boolean,
        amountChanged: Boolean,
        notizChanged: Boolean,
        briefumschlagChanged: Boolean,
        dateChanged: Boolean,
        scheduleChanged: Boolean,
        endDate: Date?,
        reviveSwitch: Boolean,
        balanceVisibility: Boolean,
        balanceVisibilityChanged: Boolean
    ) -> Unit,
    onDelete: (id: Int, orderId: String?, deleteEntireSeries: Boolean) -> Unit,
    onDeleteSeriesFromDate: ((orderIdPrefix: String, fromTicks: Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val isEditing = itemToEdit != null
    val transaktion = itemToEdit?.transaktion

    // Initial Values Capture for Dirty-Field Tracking
    val initialZweck = remember(itemToEdit) {
        itemToEdit?.zweckEntity?.benutzerdefinierterZweck?.substringBefore(':')
            ?: transaktion?.zweck ?: ""
    }
    val initialAmount = remember(itemToEdit) {
        SeriesDirtyFieldUpdater.parseGermanAmount(transaktion?.betrag)?.let { kotlin.math.abs(it) } ?: 0.0
    }
    val initialNotiz = remember(itemToEdit) { transaktion?.notiz ?: "" }
    val initialIsBriefumschlag = remember(itemToEdit) { transaktion?.saldoVisibility == false }
    val initialIsBalanceVisible = remember(itemToEdit) { transaktion?.balanceVisibility != false }
    val initialDateTicks = remember(itemToEdit) {
        val rawTicks = transaktion?.datum ?: 0L
        if (rawTicks > 0L) DateTimeUtils.dateToTicks(DateTimeUtils.ticksToDate(rawTicks)) else 0L
    }
    val initialIntervalCategory = remember(itemToEdit) { transaktion?.artAnWiederholungen ?: "Jeden Monat" }
    val initialSpeziell = remember(itemToEdit) { transaktion?.speziell ?: "" }
    val initialRecurringCount = remember(itemToEdit) { transaktion?.anzahlAnWiederholungen?.toIntOrNull() ?: 12 }
    val initialHasEndDate = remember(itemToEdit) { transaktion?.auftragsOption == 3 }
    val initialEndDate = remember(itemToEdit) {
        if (transaktion?.auftragsOption == 3 && !transaktion.anzahlAnWiederholungen.isNullOrBlank()) {
            try {
                SimpleDateFormat("EEEE, d.M.yyyy", Locale.GERMAN).parse(transaktion.anzahlAnWiederholungen)
                    ?: Date(System.currentTimeMillis() + 365L * 24 * 3600 * 1000)
            } catch (_: Exception) {
                Date(System.currentTimeMillis() + 365L * 24 * 3600 * 1000)
            }
        } else {
            Date(System.currentTimeMillis() + 365L * 24 * 3600 * 1000)
        }
    }
    val initialEndDateTicks = remember(initialEndDate) { DateTimeUtils.dateToTicks(initialEndDate) }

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

    val selectedZweckEntity = remember(selectedZweck, zweckeList) {
        zweckeList.find {
            it.benutzerdefinierterZweck?.substringBefore(':')?.equals(selectedZweck, ignoreCase = true) == true
        }
    }
    val isSelectedZweckIncome = selectedZweckEntity?.benutzerdefinierterZweck?.endsWith(":Einnahmen", ignoreCase = true) == true
    val directionColor = if (isSelectedZweckIncome) Color(0xFF2E7D32) else Color(0xFFD32F2F)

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

    var notizText by remember { mutableStateOf(transaktion?.notiz ?: "") }
    var isBriefumschlag by remember { mutableStateOf(transaktion?.saldoVisibility == false) }
    var isBalanceVisible by remember { mutableStateOf(transaktion?.balanceVisibility != false) }
    var selectedDate by remember {
        mutableStateOf(
            if (transaktion?.datum != null && transaktion.datum > 0) {
                DateTimeUtils.ticksToDate(transaktion.datum)
            } else Date()
        )
    }

    LaunchedEffect(initialReceiptDraft) {
        val draft = initialReceiptDraft
        if (draft != null && !isEditing) {
            if (!draft.amountText.isNullOrBlank()) {
                amountText = draft.amountText
            }
            if (draft.detectedDate != null) {
                selectedDate = draft.detectedDate
            }
            if (!draft.noteText.isNullOrBlank()) {
                notizText = draft.noteText
            }
            onReceiptDraftConsumed()
        }
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var zweckError by remember { mutableStateOf<String?>(null) }
    var secondZweckError by remember { mutableStateOf<String?>(null) }

    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showEndDatePickerDialog by remember { mutableStateOf(false) }
    var showNewZweckDialog by remember { mutableStateOf(false) }

    var zweckToEdit by remember { mutableStateOf<ZweckEntity?>(null) }
    var zweckToDeleteConfirm by remember { mutableStateOf<Pair<ZweckEntity, Int>?>(null) }

    var editComplementaryPrompt by remember { mutableStateOf<Pair<TransaktionWithZweck, Double>?>(null) }
    var deleteComplementaryPrompt by remember { mutableStateOf<TransaktionWithZweck?>(null) }
    var showSeriesDeletePrompt by remember { mutableStateOf(false) }

    var isRecurring by remember { mutableStateOf(!transaktion?.auftragsId.isNullOrEmpty() || editMode > 1) }

    LaunchedEffect(reviewQueue.currentIndex, reviewQueue.entries) {
        val entry = reviewQueue.currentEntry
        if (entry != null && !isEditing) {
            amountText = entry.amountText ?: ""
            amountError = null
            if (!entry.zweckName.isNullOrBlank()) {
                selectedZweck = entry.zweckName
                zweckError = null
            }
            selectedDate = entry.detectedDate ?: Date()
            notizText = entry.noteText ?: ""
            createSecondItem = false
            isRecurring = false
            isBriefumschlag = false
            isBalanceVisible = true
        }
    }
    var intervalCategory by remember { mutableStateOf(transaktion?.artAnWiederholungen ?: "Jeden Monat") }
    var recurringCount by remember { mutableIntStateOf(transaktion?.anzahlAnWiederholungen?.toIntOrNull() ?: 12) }
    var reviveSwitch by remember { mutableStateOf(false) }

    var hasEndDate by remember { mutableStateOf(transaktion?.auftragsOption == 3) }
    var selectedEndDate by remember { mutableStateOf(initialEndDate) }

    val selectedDaysMap = remember { mutableStateMapOf("Mo" to false, "Di" to false, "Mi" to false, "Do" to false, "Fr" to false, "Sa" to false, "So" to false) }
    var selectedWeekOption by remember { mutableStateOf("derselbe Tag in jeder Woche") }
    val selectedMonthsMap = remember { mutableStateMapOf("Jan" to false, "Feb" to false, "Mär" to false, "Apr" to false, "Mai" to false, "Jun" to false, "Jul" to false, "Aug" to false, "Sep" to false, "Okt" to false, "Nov" to false, "Dez" to false) }
    var selectedYearOption by remember { mutableStateOf("derselbe Tag in jedem Jahr") }

    LaunchedEffect(transaktion?.speziell) {
        val speziell = transaktion?.speziell
        if (!speziell.isNullOrBlank()) {
            if (intervalCategory == "Spezielle Tage") {
                val days = speziell.split(" , ").map { it.trim() }
                days.forEach { day -> if (selectedDaysMap.containsKey(day)) selectedDaysMap[day] = true }
            } else if (intervalCategory == "Spezielle Monate") {
                val months = speziell.split(" , ").map { it.trim() }
                months.forEach { month -> if (selectedMonthsMap.containsKey(month)) selectedMonthsMap[month] = true }
            } else if (intervalCategory == "Spezielle Wochen") {
                selectedWeekOption = speziell
            } else if (intervalCategory == "Spezielle Jahre") {
                selectedYearOption = speziell
            }
        }
    }

    var zweckDropdownExpanded by remember { mutableStateOf(false) }
    var isZweckEditMode by remember { mutableStateOf(false) }

    var secondZweckDropdownExpanded by remember { mutableStateOf(false) }
    var isSecondZweckEditMode by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val headerTitle = when {
                    isEditing && editMode == 2 -> "Auftrag bearbeiten"
                    isEditing && editMode == 3 -> "Auftrag ab hier bearbeiten"
                    isEditing -> "Buchung bearbeiten"
                    else -> "Neue Buchung erfassen"
                }

                Text(
                    text = headerTitle,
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

            // Banner für schrittweise Bon-Prüfung (Queue-Workflow)
            if (reviewQueue.hasActiveEntry && !isEditing) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (reviewQueue.isMultiStep) {
                                    "Bon-Aufteilung: Buchung ${reviewQueue.currentNumber} von ${reviewQueue.totalCount} prüfen"
                                } else {
                                    "Kassenzettel übernommen – kurz prüfen & speichern"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = if (reviewQueue.isMultiStep) {
                                "Sie können hier alles anpassen (z. B. Komplementärbuchung, Sichtbarkeit, Betrag). Nach dem Speichern lädt automatisch die nächste Buchung."
                            } else {
                                "Alle Werte aus dem Bon sind vorausgefüllt und können vor dem Speichern beliebig angepasst werden."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (reviewQueue.isMultiStep) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = onSkipQueueEntry,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Diese Buchung überspringen", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Kompakter Offline-Kassenzettel-Scanner direkt oben im Hinzufügen-Formular
            ReceiptScannerButton(
                defaultZweckHint = selectedZweck,
                onStartReviewQueue = onStartReviewQueue,
                modifier = Modifier.fillMaxWidth()
            )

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExposedDropdownMenuBox(
                    expanded = zweckDropdownExpanded,
                    onExpandedChange = {
                        zweckDropdownExpanded = !zweckDropdownExpanded
                        if (!zweckDropdownExpanded) isZweckEditMode = false
                    },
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
                        onDismissRequest = {
                            zweckDropdownExpanded = false
                            isZweckEditMode = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            zweckDropdownExpanded = false
                                            showNewZweckDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Neuer Zweck", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }

                                    FilterChip(
                                        selected = isZweckEditMode,
                                        onClick = { isZweckEditMode = !isZweckEditMode },
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (isZweckEditMode) "Fertig" else "Verwalten", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    )
                                }
                            },
                            onClick = {}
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

                                        if (isZweckEditMode) {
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
                                    }
                                },
                                onClick = {
                                    selectedZweck = zweckName
                                    zweckError = null
                                    zweckDropdownExpanded = false
                                    isZweckEditMode = false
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

            // 3. Komplementärbuchung
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Komplementärbuchung", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Switch(
                    checked = createSecondItem,
                    onCheckedChange = {
                        createSecondItem = it
                        if (!it) secondZweckError = null
                    }
                )
            }

            if (createSecondItem) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = secondZweckDropdownExpanded,
                        onExpandedChange = {
                            secondZweckDropdownExpanded = !secondZweckDropdownExpanded
                            if (!secondZweckDropdownExpanded) isSecondZweckEditMode = false
                        },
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
                            onDismissRequest = {
                                secondZweckDropdownExpanded = false
                                isSecondZweckEditMode = false
                            }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.clickable {
                                                secondZweckDropdownExpanded = false
                                                showNewZweckDialog = true
                                            }
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Neuer Zweck", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }

                                        FilterChip(
                                            selected = isSecondZweckEditMode,
                                            onClick = { isSecondZweckEditMode = !isSecondZweckEditMode },
                                            label = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (isSecondZweckEditMode) "Fertig" else "Verwalten", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        )
                                    }
                                },
                                onClick = {}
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

                                            if (isSecondZweckEditMode) {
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
                                        }
                                    },
                                    onClick = {
                                        selectedSecondZweck = zweckName
                                        secondZweckError = null
                                        secondZweckDropdownExpanded = false
                                        isSecondZweckEditMode = false
                                    }
                                )
                            }
                        }
                    }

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

            // 5b. Beleg- & Garantie-Archiv direkt an der Buchung (bei Bearbeitung)
            if (isEditing && transaktion != null) {
                TransactionReceiptAttachmentSection(
                    transaktionId = transaktion.id,
                    defaultTitle = notizText.ifBlank { selectedZweck },
                    defaultZweck = selectedZweck,
                    defaultAmountText = amountText.trim().let { if (it.isNotBlank()) "$it €" else "" },
                    purchaseDateMillis = selectedDate.time
                )
            }

            // 6. Konto-Auswahl (Hauptkonto vs. Briefumschlag) & Bilanz-Sichtbarkeit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "In Briefumschlag buchen", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = isBriefumschlag,
                    onCheckedChange = { isBriefumschlag = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "In Bilanz berücksichtigen", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = isBalanceVisible,
                    onCheckedChange = { isBalanceVisible = it }
                )
            }

            // 7. Dauerauftrag-Option
            if (!isEditing || editMode > 1) {
                if (!isEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Als Dauerauftrag wiederholen", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = isRecurring,
                            onCheckedChange = { isRecurring = it }
                        )
                    }
                }

                if (isRecurring) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = "Wiederholungs-Regel wählen:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                            if (isEditing && editMode == 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Auftrag wiederherstellen (Revive)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Switch(
                                        checked = reviveSwitch,
                                        onCheckedChange = { reviveSwitch = it }
                                    )
                                }
                            }

                            // Schnellwahl Chips
                            Text("Schnellwahl:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Jedes Jahr", "Jeden Monat", "Jede Woche", "Jeden Tag").forEach { interval ->
                                    FilterChip(
                                        selected = intervalCategory == interval,
                                        onClick = { intervalCategory = interval },
                                        label = { Text(interval, style = MaterialTheme.typography.bodySmall) }
                                    )
                                }
                            }

                            val explanationText = when (intervalCategory) {
                                "Jedes Jahr" -> "Erstellt jährliche Buchungen am selben Stichtag (z. B. 5 Jahre)."
                                "Jeden Monat" -> "Erstellt monatliche Buchungen am selben Tag (z. B. 12 Monate für 1 Jahr)."
                                "Jede Woche" -> "Erstellt wöchentliche Buchungen am selben Wochentag (z. B. 52 Wochen)."
                                "Jeden Tag" -> "Erstellt tägliche Buchungen ohne Unterbrechung (z. B. 365 Tage)."
                                else -> null
                            }
                            explanationText?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }

                            // Benutzerdefinierte Regeln in 2x2 Raster
                            Text("Benutzerdefinierte Regeln:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = intervalCategory == "Spezielle Jahre",
                                        onClick = { intervalCategory = "Spezielle Jahre" },
                                        label = { Text("Spezielle Jahre", maxLines = 1, style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = intervalCategory == "Spezielle Monate",
                                        onClick = { intervalCategory = "Spezielle Monate" },
                                        label = { Text("Spezielle Monate", maxLines = 1, style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = intervalCategory == "Spezielle Wochen",
                                        onClick = { intervalCategory = "Spezielle Wochen" },
                                        label = { Text("Spezielle Wochen", maxLines = 1, style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = intervalCategory == "Spezielle Tage",
                                        onClick = { intervalCategory = "Spezielle Tage" },
                                        label = { Text("Spezielle Tage", maxLines = 1, style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Custom Rule Sub-builders
                            when (intervalCategory) {
                                "Spezielle Jahre" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Jahres-Intervall:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        listOf("derselbe Tag in jedem Jahr", "derselbe Tag in jedem zweitem Jahr", "derselbe Tag in jedem drittem Jahr", "derselbe Tag in jedem viertem Jahr", "derselbe Tag in jedem fünftem Jahr").forEach { option ->
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { selectedYearOption = option }) {
                                                RadioButton(selected = selectedYearOption == option, onClick = { selectedYearOption = option })
                                                Text(option, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                "Spezielle Monate" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Monate auswählen (z. B. Jan , Apr , Jul , Okt):", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        val monthsList = listOf("Jan", "Feb", "Mär", "Apr", "Mai", "Jun", "Jul", "Aug", "Sep", "Okt", "Nov", "Dez")
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            monthsList.take(6).forEach { month ->
                                                FilterChip(
                                                    selected = selectedMonthsMap[month] == true,
                                                    onClick = { selectedMonthsMap[month] = !(selectedMonthsMap[month] ?: false) },
                                                    label = { Text(month, style = MaterialTheme.typography.bodySmall) }
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                "Spezielle Wochen" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Wochen-Intervall:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        listOf("derselbe Tag in jeder Woche", "derselbe Tag in jeder zweiten Woche", "derselbe Tag in jeder dritten Woche", "derselbe Tag in jeder vierten Woche").forEach { option ->
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { selectedWeekOption = option }) {
                                                RadioButton(selected = selectedWeekOption == option, onClick = { selectedWeekOption = option })
                                                Text(option, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                "Spezielle Tage" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Tage auswählen (z. B. Mo , Mi , Fr):", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            }

                            // Enddatum Option ("Bis zu einem bestimmten Tag")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Bis zu einem bestimmten Tag (Enddatum)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = hasEndDate,
                                    onCheckedChange = { hasEndDate = it }
                                )
                            }

                            if (hasEndDate) {
                                OutlinedTextField(
                                    value = dateFormat.format(selectedEndDate),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Enddatum wählen") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Enddatum wählen",
                                            modifier = Modifier.clickable { showEndDatePickerDialog = true }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showEndDatePickerDialog = true }
                                )
                            } else {
                                // Reiner, nicht-editierbarer Picker (1 bis 356)
                                CountPickerDropdown(
                                    selectedCount = recurringCount,
                                    onCountSelected = { recurringCount = it }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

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
                                if (comp != null && editMode == 1) {
                                    deleteComplementaryPrompt = comp
                                } else if (!transaktion.auftragsId.isNullOrBlank()) {
                                    showSeriesDeletePrompt = true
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

                val submitButtonText = when {
                    isEditing && editMode == 2 -> "Auftrag bearbeiten"
                    isEditing && editMode == 3 -> "Speichern" // Klarer 'Speichern'-Button für EditID = 3
                    !isEditing && reviewQueue.hasNextEntry -> "Speichern & weiter (${reviewQueue.currentNumber}/${reviewQueue.totalCount})"
                    else -> "Speichern"
                }

                Button(
                    onClick = {
                        // Reset errors
                        amountError = null
                        zweckError = null
                        secondZweckError = null

                        val parsedAmount = SeriesDirtyFieldUpdater.parseGermanAmount(amountText)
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

                            // Dirty Field Flags
                            val zweckChanged = selectedZweck.trim() != initialZweck.trim()
                            val amountChanged = Math.abs(parsedAmount - initialAmount) > 0.001
                            val notizChanged = notizText.trim() != initialNotiz.trim()
                            val briefumschlagChanged = isBriefumschlag != initialIsBriefumschlag
                            val balanceVisibilityChanged = isBalanceVisible != initialIsBalanceVisible
                            val dateChanged = if (isEditing) {
                                DateTimeUtils.dateToTicks(selectedDate) != initialDateTicks
                            } else true
                            val endDateChanged = hasEndDate &&
                                DateTimeUtils.dateToTicks(selectedEndDate) != initialEndDateTicks
                            val scheduleChanged = if (isEditing) {
                                finalIntervalType != initialIntervalCategory ||
                                    (finalSpeziell ?: "") != initialSpeziell ||
                                    recurringCount != initialRecurringCount ||
                                    hasEndDate != initialHasEndDate ||
                                    endDateChanged ||
                                    reviveSwitch
                            } else true

                            val effectiveEndDate = if (hasEndDate) selectedEndDate else null

                            if (isEditing && transaktion != null) {
                                coroutineScope.launch {
                                    val comp = findComplementaryTransaction(transaktion.id)
                                    if (comp != null && editMode == 1) {
                                        editComplementaryPrompt = Pair(comp, parsedAmount)
                                    } else {
                                        onSave(
                                            transaktion.id,
                                            selectedZweck.trim(),
                                            parsedAmount,
                                            selectedDate,
                                            notizText.ifBlank { null },
                                            isRecurring,
                                            finalIntervalType,
                                            finalSpeziell,
                                            recurringCount,
                                            isBriefumschlag,
                                            if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null,
                                            zweckChanged,
                                            amountChanged,
                                            notizChanged,
                                            briefumschlagChanged,
                                            dateChanged,
                                            scheduleChanged,
                                            effectiveEndDate,
                                            reviveSwitch,
                                            isBalanceVisible,
                                            balanceVisibilityChanged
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
                                    finalIntervalType,
                                    finalSpeziell,
                                    recurringCount,
                                    isBriefumschlag,
                                    if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null,
                                    true,
                                    true,
                                    true,
                                    true,
                                    true,
                                    true,
                                    effectiveEndDate,
                                    false,
                                    isBalanceVisible,
                                    true
                                )
                            }
                        }
                    }
                ) {
                    Text(submitButtonText)
                }
            }
        }
    }

    // Dialog: Series Delete Options Prompt inside Edit Sheet
    if (showSeriesDeletePrompt && transaktion != null) {
        val orderPrefix = transaktion.auftragsId!!.substringBefore('.')

        AlertDialog(
            onDismissRequest = { showSeriesDeletePrompt = false },
            title = { Text("Dauerauftrag löschen") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            onDelete(transaktion.id, transaktion.auftragsId, false)
                            showSeriesDeletePrompt = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Nur diese Transaktion entfernen")
                    }

                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            onDelete(transaktion.id, transaktion.auftragsId, true)
                            showSeriesDeletePrompt = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Alle mit dieser Auftrag-ID entfernen")
                    }

                    if (onDeleteSeriesFromDate != null) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            onClick = {
                                onDeleteSeriesFromDate(orderPrefix, transaktion.datum ?: 0L)
                                showSeriesDeletePrompt = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alle mit dieser Auftrag-ID ab dieser Transaktion entfernen")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSeriesDeletePrompt = false }) {
                    Text("Abbrechen")
                }
            }
        )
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
                            intervalCategory,
                            null,
                            recurringCount,
                            isBriefumschlag,
                            if (createSecondItem) selectedSecondZweck.trim().ifBlank { null } else null,
                            true,
                            true,
                            true,
                            true,
                            true,
                            true,
                            if (hasEndDate) selectedEndDate else null,
                            false,
                            isBalanceVisible,
                            isBalanceVisible != initialIsBalanceVisible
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

    if (showEndDatePickerDialog) {
        val endDatePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedEndDate.time
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        endDatePickerState.selectedDateMillis?.let {
                            selectedEndDate = Date(it)
                        }
                        showEndDatePickerDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePickerDialog = false }) {
                    Text("Abbrechen")
                }
            }
        ) {
            DatePicker(state = endDatePickerState)
        }
    }
}
