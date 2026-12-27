package com.example.easylife.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenStylingColor: () -> Unit,
    onOpenCategoriesAndProfiles: (Int) -> Unit = {},
    onOpenToDo: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen (Settings_Page)") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Verwaltung",
                style = MaterialTheme.typography.titleMedium
            )

            Button(
                onClick = onOpenToDo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("To-Do Liste öffnen")
            }

            Button(
                onClick = { onOpenCategoriesAndProfiles(0) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kategorien (Zweck) verwalten")
            }

            Button(
                onClick = { onOpenCategoriesAndProfiles(1) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Bilanzprofile verwalten (7 Eimer)")
            }

            Button(
                onClick = onOpenStylingColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Farbschema-Editor (Styling_Color_Page)")
            }
        }
    }
}
