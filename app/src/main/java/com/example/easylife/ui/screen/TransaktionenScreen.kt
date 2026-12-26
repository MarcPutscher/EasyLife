package com.example.easylife.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.example.easylife.ui.viewmodel.TransaktionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaktionenScreen(
    viewModel: TransaktionViewModel = viewModel()
) {
    val lazyPagingItems = viewModel.transaktionenPager.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "EasyLife Haushaltsbuch",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Geladene Einträge: ${lazyPagingItems.itemCount} (Backup DB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                count = lazyPagingItems.itemCount,
                key = lazyPagingItems.itemKey { it.transaktion.id }
            ) { index ->
                val item = lazyPagingItems[index]
                if (item != null) {
                    TransaktionRow(item = item)
                }
            }
        }
    }
}

@Composable
fun TransaktionRow(item: TransaktionWithZweck) {
    val transaktion = item.transaktion
    val zweck = item.zweckEntity

    val betragStr = transaktion.betrag ?: "0,00"
    val isAusgabe = betragStr.startsWith("-")
    val amountColor = if (isAusgabe) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    val categoryText = zweck?.benutzerdefinierterZweck ?: transaktion.zweck ?: "Keine Kategorie"
    val isLinked = !transaktion.auftragsId.isNullOrEmpty() || (transaktion.orderVisibility == true)

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = categoryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
