package com.example.easylife.ui.screen

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.util.BalanceBucket
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.viewmodel.BalanceProfileViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryAndBalanceProfileScreen(
    initialTab: Int = 0,
    onNavigateBack: () -> Unit,
    viewModel: BalanceProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddZweckDialog by remember { mutableStateOf(false) }
    var editingZweck by remember { mutableStateOf<ZweckEntity?>(null) }
    var deletingZweckWithCount by remember { mutableStateOf<Pair<ZweckEntity, Int>?>(null) }
    var reassignReason by remember { mutableStateOf<Pair<String, BalanceBucket?>?>(null) }
    var deletingProfileId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Kategorien & Bilanzprofile",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(onClick = { showAddZweckDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Neuer Zweck")
                }
            } else {
                FloatingActionButton(onClick = { viewModel.createProfileWithDefaultBuckets() }) {
                    Icon(Icons.Default.Add, contentDescription = "Neues Bilanzprofil")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Kategorien (${uiState.activeZwecke.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Bilanzprofile (${uiState.profiles.size})") }
                )
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (selectedTab == 0) {
                CategoriesTabContent(
                    activeZwecke = uiState.activeZwecke,
                    deletedZwecke = uiState.deletedZwecke,
                    onEdit = { editingZweck = it },
                    onDeleteRequest = { zweck ->
                        scope.launch {
                            val name = zweck.benutzerdefinierterZweck?.substringBefore(':') ?: ""
                            val count = viewModel.getZweckUsageCount(name)
                            deletingZweckWithCount = zweck to count
                        }
                    },
                    onRestore = { viewModel.restoreZweck(it) }
                )
            } else {
                BalanceProfilesTabContent(
                    profiles = uiState.profiles,
                    activeProfile = uiState.activeProfile,
                    unassignedReasons = uiState.unassignedReasons,
                    onSelectProfile = { viewModel.selectProfile(it) },
                    onCreateProfile = { viewModel.createProfileWithDefaultBuckets() },
                    onDeleteProfileRequest = { deletingProfileId = it },
                    onPickBucket = { reason, currentBucket -> reassignReason = reason to currentBucket }
                )
            }
        }
    }

    if (showAddZweckDialog) {
        ZweckEditorDialog(
            title = "Neue Kategorie (Zweck)",
            initialName = "",
            initialIsIncome = false,
            onDismiss = { showAddZweckDialog = false },
            onConfirm = { name, isIncome ->
                viewModel.addZweck(name, isIncome)
                showAddZweckDialog = false
            }
        )
    }

    editingZweck?.let { zweck ->
        val raw = zweck.benutzerdefinierterZweck ?: ""
        ZweckEditorDialog(
            title = "Kategorie bearbeiten",
            initialName = raw.substringBefore(':'),
            initialIsIncome = raw.endsWith(":Einnahmen", ignoreCase = true),
            onDismiss = { editingZweck = null },
            onConfirm = { name, isIncome ->
                viewModel.updateZweck(zweck, name, isIncome)
                editingZweck = null
            }
        )
    }

    deletingZweckWithCount?.let { (zweck, count) ->
        val name = zweck.benutzerdefinierterZweck?.substringBefore(':') ?: ""
        AlertDialog(
            onDismissRequest = { deletingZweckWithCount = null },
            title = { Text("Kategorie löschen?") },
            text = {
                Text(
                    "Soll '$name' gelöscht werden? $count verknüpfte Buchungen werden in den Papierkorb verschoben und der Zweck wird aus allen Bilanzprofilen entfernt."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteZweck(zweck)
                        deletingZweckWithCount = null
                    }
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingZweckWithCount = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    reassignReason?.let { (fullReason, currentBucket) ->
        BucketPickerDialog(
            fullReason = fullReason,
            currentBucket = currentBucket,
            onDismiss = { reassignReason = null },
            onSelectBucket = { bucket ->
                viewModel.assignReasonToBucket(fullReason, bucket)
                reassignReason = null
            }
        )
    }

    deletingProfileId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingProfileId = null },
            title = { Text("Bilanzprofil $id löschen?") },
            text = { Text("Dieses Bilanzprofil wird dauerhaft aus der Datenbank entfernt.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteProfile(id)
                        deletingProfileId = null
                    }
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfileId = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun CategoriesTabContent(
    activeZwecke: List<ZweckEntity>,
    deletedZwecke: List<ZweckEntity>,
    onEdit: (ZweckEntity) -> Unit,
    onDeleteRequest: (ZweckEntity) -> Unit,
    onRestore: (ZweckEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(activeZwecke, key = { it.id }) { zweck ->
            val raw = zweck.benutzerdefinierterZweck ?: ""
            val name = raw.substringBefore(':')
            val isIncome = raw.endsWith(":Einnahmen", ignoreCase = true)

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            ZweckTypeBadge(isIncome = isIncome)
                        }
                        Text(
                            text = "Verwendungen: ${zweck.benutzerdefinierterPrevalence ?: 0}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(onClick = { onEdit(zweck) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Bearbeiten", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onDeleteRequest(zweck) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (deletedZwecke.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Gelöschte Kategorien (${deletedZwecke.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold
                )
            }
            items(deletedZwecke, key = { "del_${it.id}" }) { zweck ->
                val raw = zweck.benutzerdefinierterZweck ?: ""
                val name = raw.substringBefore(':')
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = { onRestore(zweck) }) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wiederherstellen")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun BalanceProfilesTabContent(
    profiles: List<Balanceprofile>,
    activeProfile: Balanceprofile?,
    unassignedReasons: List<String>,
    onSelectProfile: (Int) -> Unit,
    onCreateProfile: () -> Unit,
    onDeleteProfileRequest: (Int) -> Unit,
    onPickBucket: (String, BalanceBucket?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (profiles.isEmpty() || activeProfile == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Noch kein Bilanzprofil vorhanden", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Erstelle ein Bilanzprofil, um Kategorien den 7 Eimern (Konto, Bar, Briefumschlag, Ignorieren) zuzuordnen.")
                        Button(onClick = onCreateProfile) {
                            Text("Standard-Bilanzprofil anlegen")
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Profil-Auswahl (Key "Blanceprofile")
        item {
            Text(
                text = "Aktives Bilanzprofil",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(profiles, key = { it.id }) { profile ->
                    FilterChip(
                        selected = profile.id == activeProfile.id,
                        onClick = { onSelectProfile(profile.id) },
                        label = { Text("Bilanzprofil ${profile.id}") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCreateProfile) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Neues Profil")
                }
                if (profiles.size > 1) {
                    OutlinedButton(
                        onClick = { onDeleteProfileRequest(activeProfile.id) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Profil ${activeProfile.id} löschen")
                    }
                }
            }
        }

        // Check_for_Changes: Nicht zugeordnete Kategorien
        if (unassignedReasons.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Nicht zugeordnete Kategorien (${unassignedReasons.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        unassignedReasons.forEach { reason ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPickBucket(reason, null) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(reason.substringBefore(':'), fontWeight = FontWeight.Medium)
                                    Text("Zuordnen →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Die 7 Eimer des aktiven Bilanzprofils
        items(BalanceBucket.entries) { bucket ->
            val reasons = activeProfile.reasonsForBucket(bucket)
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = bucketAccentColor(bucket)
                        )
                        Text(
                            text = "${reasons.size} Kategorien",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    if (reasons.isEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Keine Kategorien zugeordnet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        reasons.forEachIndexed { idx, fullReason ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPickBucket(fullReason, bucket) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displayName = fullReason.substringBefore(':')
                                val isIncome = fullReason.endsWith(":Einnahmen", ignoreCase = true)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(displayName, style = MaterialTheme.typography.bodyMedium)
                                    ZweckTypeBadge(isIncome = isIncome)
                                }
                                Text(
                                    text = "Ändern",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

private fun bucketAccentColor(bucket: BalanceBucket): Color = when (bucket) {
    BalanceBucket.INCOME_ACCOUNT, BalanceBucket.INCOME_CASH, BalanceBucket.LETTER_INCOME -> Color(0xFF2E7D32)
    BalanceBucket.OUTCOME_ACCOUNT, BalanceBucket.OUTCOME_CASH, BalanceBucket.LETTER_OUTCOME -> Color(0xFFC62828)
    BalanceBucket.IGNORE -> Color(0xFF616161)
}

@Composable
private fun ZweckEditorDialog(
    title: String,
    initialName: String,
    initialIsIncome: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var isIncome by remember { mutableStateOf(initialIsIncome) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Name der Kategorie") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isIncome,
                        onClick = { isIncome = false },
                        label = { Text("Ausgaben") }
                    )
                    FilterChip(
                        selected = isIncome,
                        onClick = { isIncome = true },
                        label = { Text("Einnahmen") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = name.trim()
                if (trimmed.isBlank() || trimmed.contains(":")) {
                    error = "Bitte gültigen Namen ohne ':' eingeben."
                } else {
                    onConfirm(trimmed, isIncome)
                }
            }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
private fun BucketPickerDialog(
    fullReason: String,
    currentBucket: BalanceBucket?,
    onDismiss: () -> Unit,
    onSelectBucket: (BalanceBucket) -> Unit
) {
    val display = fullReason.substringBefore(':')
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$display zuordnen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BalanceBucket.entries.forEach { bucket ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectBucket(bucket) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = bucket == currentBucket,
                            onClick = { onSelectBucket(bucket) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(bucket.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
