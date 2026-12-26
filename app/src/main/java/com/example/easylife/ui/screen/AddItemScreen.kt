package com.example.easylife.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.ui.viewmodel.AddItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    onNavigateBack: () -> Unit,
    onOpenAddOrder: (transaktionId: String?, orderId: String?) -> Unit,
    viewModel: AddItemViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Neue Transaktion anlegen (Add_Item_Page)") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Platzhalter: Formular zum Erfassen einer neuen Transaktion",
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = "TransaktionID: ${viewModel.transaktionId ?: "keine (neu)"}")
            Text(text = "OrderID: ${viewModel.orderId ?: "keine (neu)"}")

            OutlinedTextField(
                value = "",
                onValueChange = {},
                label = { Text("Betrag (€)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = "",
                onValueChange = {},
                label = { Text("Zweck / Kategorie") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onOpenAddOrder(viewModel.transaktionId, viewModel.orderId)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Dauerauftrag konfigurieren (Add_Order_Page)")
            }
        }
    }
}
