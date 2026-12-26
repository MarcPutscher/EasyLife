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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.ui.viewmodel.AccountFilter
import com.example.easylife.ui.viewmodel.SaldoUiState
import com.example.easylife.ui.viewmodel.TransaktionViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaktionenScreen(
    viewModel: TransaktionViewModel = viewModel()
) {
    val lazyPagingItems = viewModel.transaktionenPager.collectAsLazyPagingItems()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsState()
    val saldoUiState by viewModel.saldoUiState.collectAsState()
    val zweckeList by viewModel.zweckeList.collectAsState()

    val isBottomSheetOpen by viewModel.isBottomSheetOpen.collectAsState()
    val editingTransaction by viewModel.editingTransaction.collectAsState()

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
                            onClick = { viewModel.openEditBottomSheet(item) }
                        )
                    }
                }
            }
        }

        // 5. Material 3 BottomSheet for Create / Edit
        if (isBottomSheetOpen) {
            EditTransactionBottomSheet(
                itemToEdit = editingTransaction,
                zweckeList = zweckeList,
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
                onSave = { id, zweck, amount, date, notiz, isRecurring, intervalType, recurringCount, isBriefumschlag, secondZweck ->
                    viewModel.saveTransaction(
                        id = id,
                        zweck = zweck,
                        amount = amount,
                        date = date,
                        notiz = notiz,
                        isRecurring = isRecurring,
                        intervalType = intervalType,
                        recurringCount = recurringCount,
                        isBriefumschlag = isBriefumschlag,
                        secondZweck = secondZweck
                    )
                },
                onDelete = { id, orderId, deleteEntireSeries ->
                    viewModel.softDeleteTransaction(id, orderId, deleteEntireSeries)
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
                        fontWeight = FontWeight.SemiBold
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
