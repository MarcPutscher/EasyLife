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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.ui.viewmodel.EditItemWithOrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemWithOrderScreen(
    onNavigateBack: () -> Unit,
    onOpenEditOrder: (transaktionId: Int, orderId: Int, editId: Int) -> Unit,
    viewModel: EditItemWithOrderViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Serienbuchung bearbeiten (Edit_Item_With_Order_Page)") },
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
                text = "Platzhalter: Serienbuchung bearbeiten (Modus EditID = ${viewModel.editId})",
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = "Transaktion ID: ${viewModel.transaktionId}")
            Text(text = "Order ID: ${viewModel.orderId}")
            Text(text = "EditID (1=nur diese, 2=alle, 3=ab dieser): ${viewModel.editId}")

            Button(
                onClick = {
                    onOpenEditOrder(viewModel.transaktionId, viewModel.orderId, viewModel.editId)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Auftragsregeln bearbeiten (Edit_Order_Page)")
            }

            Button(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Speichern")
            }
        }
    }
}
