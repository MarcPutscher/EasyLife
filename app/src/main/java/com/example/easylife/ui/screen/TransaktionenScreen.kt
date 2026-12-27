package com.example.easylife.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.ui.viewmodel.AccountFilter
import com.example.easylife.ui.viewmodel.SaldoUiState
import com.example.easylife.ui.viewmodel.TransaktionViewModel
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaktionenScreen(
    onOpenToDo: () -> Unit = {},
    viewModel: TransaktionViewModel = viewModel()
) {
    val lazyPagingItems = viewModel.transaktionenPager.collectAsLazyPagingItems()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsState()
    val saldoUiState by viewModel.saldoUiState.collectAsState()
    val zweckeList by viewModel.zweckeList.collectAsState()

    val isBottomSheetOpen by viewModel.isBottomSheetOpen.collectAsState()
    val editingTransaction by viewModel.editingTransaction.collectAsState()

    val showSeriesActionSheet by viewModel.showSeriesActionSheet.collectAsState()
    val isFirstOrOnlyInSeries by viewModel.isFirstOrOnlyInSeries.collectAsState()
    val showTimespaneDialog by viewModel.showTimespaneDialog.collectAsState()
    val editMode by viewModel.editMode.collectAsState()
    val selectedSeriesItem by viewModel.selectedSeriesItem.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "EasyLife Haushaltsbuch",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Geladene Einträge: ${lazyPagingItems.itemCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenToDo) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = "To-Do Liste öffnen"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openCreateBottomSheet() },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Neue Buchung erfassen"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Suche & Filter-Kapsel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Suche nach Zweck, Notiz, Betrag...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Suchen") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Löschen")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                // 2. Konten-Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedAccountFilter == filter,
                            onClick = { viewModel.onAccountFilterSelected(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }

                // 3. Saldo-Kapsel (Kontostand)
                SaldoHeaderCard(
                    saldoUiState = saldoUiState,
                    onToggleLetterSaldo = { viewModel.toggleLetterSaldoVisibility() }
                )
            }

            // 4. Transaktionsliste
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = lazyPagingItems.itemCount,
                    key = lazyPagingItems.itemKey { it.transaktion.id }
                ) { index ->
                    val item = lazyPagingItems[index]
                    if (item != null) {
                        TransaktionRow(
                            item = item,
                            onClick = { viewModel.onTransactionClicked(item) }
                        )
                    }
                }
            }
        }

        // 5. ActionSheet Dialog for Recurring Order Options
        if (showSeriesActionSheet) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissSeriesActionSheet() },
                title = { Text("Transaktion bearbeiten") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.selectEditMode(1) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Diese Transaktion bearbeiten")
                        }

                        Button(
                            onClick = { viewModel.selectEditMode(2) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alle mit dieser Auftrags-ID bearbeiten")
                        }

                        if (isFirstOrOnlyInSeries == false) {
                            Button(
                                onClick = { viewModel.selectEditMode(3) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Alle mit dieser Auftrags-ID ab dieser Transaktion bearbeiten")
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.selectTimespaneShift() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alle mit dieser Auftrags-ID um eine bestimmte Zeit versetzen")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissSeriesActionSheet() }) {
                        Text("Abbrechen")
                    }
                }
            )
        }

        // 6. Timespane Dialog with positive AND negative quick choices & live preview
        if (showTimespaneDialog) {
            var shiftDays by remember { mutableIntStateOf(7) }

            val itemToShift = selectedSeriesItem
            val currentAnchorDate = remember(itemToShift) {
                val ticks = itemToShift?.transaktion?.datum ?: 0L
                if (ticks > 0) DateTimeUtils.ticksToDate(ticks) else Date()
            }
            val targetDate = remember(currentAnchorDate, shiftDays) {
                Date(currentAnchorDate.time + (shiftDays * 86_400_000L))
            }

            AlertDialog(
                onDismissRequest = { viewModel.dismissTimespaneDialog() },
                title = { Text("Zeitversatz für Dauerauftrag") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Wähle den Zeitversatz in Tagen nach vorne (+) oder hinten (-):", style = MaterialTheme.typography.bodyMedium)

                        OutlinedTextField(
                            value = shiftDays.toString(),
                            onValueChange = { shiftDays = it.toIntOrNull() ?: 0 },
                            label = { Text("Anzahl Tage (+/-)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Live Preview
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Verschiebung: ${if (shiftDays >= 0) "+$shiftDays" else "$shiftDays"} Tage",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Neues Datum: ${DateTimeUtils.formatDatumanzeige(targetDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // Positive & Negative Quick Choice Buttons
                        Text("Schnellwahl (Negativ & Positiv):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(-30, -14, -7, -1).forEach { days ->
                                    FilterChip(
                                        selected = shiftDays == days,
                                        onClick = { shiftDays = days },
                                        label = { Text("$days d", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(1, 7, 14, 30).forEach { days ->
                                    FilterChip(
                                        selected = shiftDays == days,
                                        onClick = { shiftDays = days },
                                        label = { Text("+$days d", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.executeTimespaneShift(shiftDays) }
                    ) {
                        Text("Serie versetzen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissTimespaneDialog() }) {
                        Text("Abbrechen")
                    }
                }
            )
        }

        // 7. Material 3 BottomSheet for Create / Edit
        if (isBottomSheetOpen) {
            EditTransactionBottomSheet(
                itemToEdit = editingTransaction,
                zweckeList = zweckeList,
                editMode = editMode,
                onDismiss = { viewModel.closeBottomSheet() },
                onAddNewZweck = { name, isIncome ->
                    viewModel.addNewZweck(name, isIncome) { success ->
                        if (!success) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Zweck existiert bereits oder ist ungültig.")
                            }
                        }
                    }
                },
                onUpdateZweckCascading = { zweckEntity, newName, isIncome ->
                    viewModel.updateZweckCascading(zweckEntity, newName, isIncome) { success ->
                        if (!success) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Zweck Name ungültig oder doppelt.")
                            }
                        }
                    }
                },
                onDeleteZweckCascading = { zweckEntity ->
                    viewModel.deleteZweckCascading(zweckEntity) { deletedCount ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Zweck und $deletedCount Transaktionen gelöscht.")
                        }
                    }
                },
                getZweckUsageCount = { zweckName ->
                    viewModel.getZweckUsageCount(zweckName)
                },
                findComplementaryTransaction = { txId ->
                    viewModel.findComplementaryTransaction(txId)
                },
                onSaveBothTransactions = { primaryId, oldZweck, primaryZweck, amount, date, notiz, isBriefumschlag, complementaryTxId ->
                    viewModel.saveBothTransactions(primaryId, oldZweck, primaryZweck, amount, date, notiz, isBriefumschlag, complementaryTxId)
                },
                onDeleteBothTransactions = { primaryId, complementaryTxId ->
                    viewModel.softDeleteBothTransactions(primaryId, complementaryTxId)
                },
                onSave = { id, zweck, amount, date, notiz, isRecurring, intervalType, speziell, recurringCount, isBriefumschlag, secondZweck, zweckChanged, amountChanged, notizChanged, briefumschlagChanged, dateChanged, scheduleChanged ->
                    viewModel.saveTransaction(
                        id = id,
                        zweck = zweck,
                        amount = amount,
                        date = date,
                        notiz = notiz,
                        isRecurring = isRecurring,
                        intervalType = intervalType,
                        speziell = speziell,
                        recurringCount = recurringCount,
                        isBriefumschlag = isBriefumschlag,
                        secondZweck = secondZweck,
                        zweckChanged = zweckChanged,
                        amountChanged = amountChanged,
                        notizChanged = notizChanged,
                        briefumschlagChanged = briefumschlagChanged,
                        dateChanged = dateChanged,
                        scheduleChanged = scheduleChanged
                    )
                },
                onDelete = { id, orderId, deleteEntireSeries ->
                    viewModel.softDeleteTransaction(id, orderId, deleteEntireSeries)
                },
                onDeleteSeriesFromDate = { orderPrefix, fromTicks ->
                    viewModel.softDeleteOrderSeriesFromDate(orderPrefix, fromTicks)
                }
            )
        }
    }
}

@Composable
fun SaldoHeaderCard(
    saldoUiState: SaldoUiState,
    onToggleLetterSaldo: () -> Unit
) {
    val mainSaldoColor = if (saldoUiState.mainSaldo < 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleLetterSaldo() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Aktueller Kontostand (Stand)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = saldoUiState.saldoDateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = String.format(Locale.GERMANY, "%.2f €", saldoUiState.mainSaldo),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = mainSaldoColor
                )
            }

            AnimatedVisibility(
                visible = saldoUiState.isLetterSaldoVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Mail,
                                contentDescription = "Briefumschlag",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stand des Briefumschlages",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        val letterColor = if (saldoUiState.letterSaldo < 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                        Text(
                            text = String.format(Locale.GERMANY, "%.2f €", saldoUiState.letterSaldo),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = letterColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransaktionRow(
    item: TransaktionWithZweck,
    onClick: () -> Unit
) {
    val transaktion = item.transaktion
    val zweck = item.zweckEntity

    val betragStr = transaktion.betrag ?: "0,00"
    val isAusgabe = betragStr.startsWith("-")
    val amountColor = if (isAusgabe) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    val categoryText = zweck?.benutzerdefinierterZweck ?: transaktion.zweck ?: "Keine Kategorie"
    val isLinked = !transaktion.auftragsId.isNullOrEmpty() || (transaktion.orderVisibility == true)
    val isBriefumschlag = transaktion.saldoVisibility == false

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = transaktion.zweck ?: "Ohne Zweck",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (isLinked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Dauerauftrag / Verknüpft",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (isBriefumschlag) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Mail,
                            contentDescription = "Briefumschlag",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = categoryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!transaktion.notiz.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Notiz: ${transaktion.notiz}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!transaktion.datumanzeige.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = transaktion.datumanzeige!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Text(
                text = "$betragStr €",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}
