package com.example.easylife.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.util.CustomTransactionIconRule
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.viewmodel.TrashcanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashcanScreen(
    viewModel: TrashcanViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val iconRules by TransactionIconRuleState.rules.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showEmptyTrashPrompt by remember { mutableStateOf(false) }
    var itemToDeletePrompt by remember { mutableStateOf<TransaktionWithZweck?>(null) }
    var itemToRevivePrompt by remember { mutableStateOf<TransaktionWithZweck?>(null) }

    // Always reload trashcan items on screen launch/appearance
    LaunchedEffect(Unit) {
        viewModel.loadTrashcanItems()
    }

    val filteredSingleItems = remember(uiState.singleItems, searchQuery) {
        if (searchQuery.isBlank()) uiState.singleItems
        else uiState.singleItems.filter { item ->
            val query = searchQuery.lowercase().trim()
            item.transaktion.zweck?.lowercase()?.contains(query) == true ||
            item.transaktion.notiz?.lowercase()?.contains(query) == true ||
            item.transaktion.betrag?.contains(query) == true ||
            item.transaktion.datumanzeige?.lowercase()?.contains(query) == true
        }
    }

    val filteredSeriesItems = remember(uiState.seriesItems, searchQuery) {
        if (searchQuery.isBlank()) uiState.seriesItems
        else uiState.seriesItems.filter { item ->
            val query = searchQuery.lowercase().trim()
            item.transaktion.zweck?.lowercase()?.contains(query) == true ||
            item.transaktion.notiz?.lowercase()?.contains(query) == true ||
            item.transaktion.betrag?.contains(query) == true ||
            item.transaktion.datumanzeige?.lowercase()?.contains(query) == true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Papierkorb",
                actions = {
                    DiscreteModeTopBarAction()
                    if (uiState.singleItems.isNotEmpty() || uiState.seriesItems.isNotEmpty()) {
                        IconButton(onClick = { showEmptyTrashPrompt = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = "Papierkorb leeren",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar in Trashcan
            if (uiState.singleItems.isNotEmpty() || uiState.seriesItems.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Papierkorb durchsuchen...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Suchen") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Löschen")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            val isEmpty = filteredSingleItems.isEmpty() && filteredSeriesItems.isEmpty()

            if (isEmpty) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "Keine Ergebnisse im Papierkorb gefunden." else "Der Papierkorb ist leer.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = FloatingBottomBarListPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Group 1: Einzelne Transaktionen
                    if (filteredSingleItems.isNotEmpty()) {
                        item(key = "header_single", contentType = "header") {
                            Text(
                                text = "Einzelne Transaktionen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(
                            items = filteredSingleItems,
                            key = { "single_${it.transaktion.id}" },
                            contentType = { "trashcan_item" }
                        ) { item ->
                            TrashcanItemRow(
                                item = item,
                                iconRules = iconRules,
                                onRevive = { itemToRevivePrompt = item },
                                onDeletePermanent = { itemToDeletePrompt = item }
                            )
                        }
                    }

                    // Group 2: Transaktionen mit Auftrag (Bündel)
                    if (filteredSeriesItems.isNotEmpty()) {
                        item(key = "header_series", contentType = "header") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Transaktionen mit Auftrag (Bündel)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(
                            items = filteredSeriesItems,
                            key = { "series_${it.transaktion.id}" },
                            contentType = { "trashcan_item" }
                        ) { item ->
                            TrashcanItemRow(
                                item = item,
                                isSeries = true,
                                iconRules = iconRules,
                                onRevive = { itemToRevivePrompt = item },
                                onDeletePermanent = { itemToDeletePrompt = item }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Empty Trashcan Prompt
    if (showEmptyTrashPrompt) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashPrompt = false },
            title = { Text("Papierkorb leeren") },
            text = { Text("Wollen Sie wirklich alle Transaktionen im Papierkorb endgültig entfernen?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.emptyTrashcan()
                        showEmptyTrashPrompt = false
                    }
                ) {
                    Text("Alle endgültig löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashPrompt = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Dialog: Revive Item Prompt
    itemToRevivePrompt?.let { item ->
        val isSeries = !item.transaktion.auftragsId.isNullOrEmpty()
        val textMsg = if (isSeries) {
            "Wollen Sie wirklich alle Transaktionen mit diesem Auftrag wiederherstellen?"
        } else {
            "Wollen Sie wirklich diese Transaktion wiederherstellen?"
        }

        AlertDialog(
            onDismissRequest = { itemToRevivePrompt = null },
            title = { Text("Wiederherstellen") },
            text = { Text(textMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reviveItem(item)
                        itemToRevivePrompt = null
                    }
                ) {
                    Text("Wiederherstellen")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToRevivePrompt = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Dialog: Delete Permanent Prompt
    itemToDeletePrompt?.let { item ->
        val isSeries = !item.transaktion.auftragsId.isNullOrEmpty()
        val textMsg = if (isSeries) {
            "Wollen Sie wirklich alle verknüpften Transaktionen dieses Auftrags endgültig aus der Datenbank löschen?"
        } else {
            "Wollen Sie wirklich diese Transaktion endgültig aus der Datenbank löschen?"
        }

        AlertDialog(
            onDismissRequest = { itemToDeletePrompt = null },
            title = { Text("Endgültig löschen") },
            text = { Text(textMsg) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.permanentDeleteItem(item)
                        itemToDeletePrompt = null
                    }
                ) {
                    Text("Endgültig löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeletePrompt = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
fun TrashcanItemRow(
    item: TransaktionWithZweck,
    isSeries: Boolean = false,
    iconRules: List<CustomTransactionIconRule>? = null,
    onRevive: () -> Unit,
    onDeletePermanent: () -> Unit
) {
    val transaktion = item.transaktion
    val betragStr = transaktion.betrag ?: "0,00"
    val isAusgabe = betragStr.startsWith("-")
    val amountColor = if (isAusgabe) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransactionIconBadge(
                zweck = transaktion.zweck,
                notiz = transaktion.notiz,
                isExpense = isAusgabe,
                size = 36.dp,
                customRules = iconRules
            )
            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = transaktion.zweck ?: "Ohne Zweck",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSeries) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Dauerauftrag Bündel",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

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

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = discreteEuroText("$betragStr €"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row {
                IconButton(onClick = onRevive) {
                    Icon(
                        imageVector = Icons.Default.RestoreFromTrash,
                        contentDescription = "Wiederherstellen",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDeletePermanent) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Endgültig löschen",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
