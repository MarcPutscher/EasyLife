package com.example.easylife.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.BuildConfig
import com.example.easylife.data.util.AppReleaseInfo
import com.example.easylife.data.util.AppUpdateManager
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.UpdateCheckResult
import com.example.easylife.ui.components.AppUpdateAvailableDialog
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.ReceiptRulesManagerDialog
import com.example.easylife.ui.components.TransactionIconRulesManagerDialog
import com.example.easylife.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenStylingColor: () -> Unit,
    onOpenCategoriesAndProfiles: (Int) -> Unit = {},
    onOpenHelpGuide: () -> Unit = {},
    onOpenBetaFeature: (String) -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showImportConfirmDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showMetadataDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshMetadata()
    }

    var showReceiptRulesDialog by remember { mutableStateOf(false) }
    var showIconRulesDialog by remember { mutableStateOf(false) }
    var selectedBetaFeature by remember { mutableStateOf<BetaFeatureSpec?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var foundRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri)
        }
    }

    val inspectBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackup(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMetadata()
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(title = "Einstellungen")
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = FloatingBottomBarOverlayOffset)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = FloatingBottomBarListPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isBusy) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            // 0. Prominenter Einstieg: Interaktive Anleitung & Hilfe-Center
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenHelpGuide() },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Interaktive Anleitung & Hilfe",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interaktive Anleitung & Hilfe",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Echtzeit-Suche, Alltags-Beispiele & Live-Vorschauen zu allen Funktionen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 1. Benachrichtigungen (1:1 Settings_Page.xaml)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Benachrichtigungen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Benachrichtigungen zugelassen:", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = if (uiState.notificationsEnabled) "Ja" else "Nein",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.notificationsEnabled) Color(0xFF2E7D32) else Color(0xFFC62828)
                            )
                        }

                        if (!uiState.notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Benachrichtigungs-Berechtigung anfragen")
                            }
                        }

                        OutlinedButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Anstehende Benachrichtigungen (${uiState.pendingNotifications.size})")
                        }
                    }
                }
            }

            // 2. Datensicherung & Datenbank-Import (SAF CreateDocument + OpenDocument)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Datensicherung & Import",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (uiState.showExtraInfo) {
                            MetadataRow("Aktive Buchungen", uiState.transactionCount.toString())
                            MetadataRow("Aktive Kategorien (Zwecke)", uiState.zweckCount.toString())
                            MetadataRow("Bilanzprofile", uiState.balanceProfileCount.toString())
                            MetadataRow("Datenbankgröße", "${uiState.databaseSizeKb} KB")
                        }
                        if (uiState.lastBackupDate.isNotBlank()) {
                            MetadataRow("Letztes Backup", uiState.lastBackupDate)
                        }
                        if (uiState.nextBackupDate.isNotBlank()) {
                            MetadataRow("Nächstes empfohlenes Backup", uiState.nextBackupDate)
                        }
                        if (uiState.restoredBackupDate.isNotBlank()) {
                            MetadataRow("Zuletzt wiederhergestellt", uiState.restoredBackupDate)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                exportBackupLauncher.launch(DatabaseBackupHelper.buildBackupFileName())
                            },
                            enabled = !uiState.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (uiState.showExtraInfo) {
                                    "Backup exportieren (.db inkl. WAL-Checkpoint)"
                                } else {
                                    "Backup exportieren"
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = { showImportConfirmDialog = true },
                            enabled = !uiState.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Datenbank-Backup importieren (.db)")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { inspectBackupLauncher.launch(arrayOf("*/*")) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup einsehen")
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.prepareShareBackupFile { file ->
                                        if (file != null) {
                                            val shareUri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/octet-stream"
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                putExtra(Intent.EXTRA_SUBJECT, file.name)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(intent, "EasyLife-Backup teilen")
                                            )
                                        }
                                    }
                                },
                                enabled = !uiState.isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup teilen")
                            }
                        }

                        if (uiState.showExtraInfo) {
                            TextButton(
                                onClick = { showMetadataDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Vollständige Metadaten anzeigen")
                            }
                        }
                    }
                }
            }

            // 3. Module & Verwaltung
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Verwaltung & Module",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = { onOpenCategoriesAndProfiles(0) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kategorien (Zweck) verwalten")
                        }

                        OutlinedButton(
                            onClick = { onOpenCategoriesAndProfiles(1) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bilanzprofile verwalten (7 Eimer)")
                        }

                        OutlinedButton(
                            onClick = onOpenStylingColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Benutzerdefinierte Farben / Stylingprofile")
                        }

                        OutlinedButton(
                            onClick = { showReceiptRulesDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gelernte Kassenzettel-Regeln verwalten")
                        }

                        OutlinedButton(
                            onClick = { showIconRulesDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Transaktions-Icons & Regeln verwalten")
                        }
                    }
                }
            }

            // 4. Erweiterte Einstellungen (1:1 Settings_Page.xaml)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Erweiterte Einstellungen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mehr Details bei Transaktionen", modifier = Modifier.weight(1f))
                            Switch(
                                checked = uiState.moreDetailTransaction,
                                onCheckedChange = { viewModel.setMoreDetailTransaction(it) }
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("Zusätzliche Infos")
                                Text(
                                    text = "Zeigt Eintrags- & Themenzähler, Datenbank-Statistiken, Metadaten und erkannten Bon-Text",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.showExtraInfo,
                                onCheckedChange = { viewModel.setShowExtraInfo(it) }
                            )
                        }
                    }
                }
            }

            // 5. Beta-Features (geplante & experimentelle Erweiterungen)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Beta-Features",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "BETA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Geplante neue Funktionen – antippen für Vorschau und geplante Unterfunktionen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        betaFeatureCatalog.forEach { feature ->
                            OutlinedButton(
                                onClick = {
                                    val route = feature.route
                                    if (route != null) {
                                        onOpenBetaFeature(route)
                                    } else {
                                        selectedBetaFeature = feature
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = feature.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = feature.title,
                                    modifier = Modifier.weight(1f)
                                )
                                if (feature.route != null) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "NEU",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 6. App-Updates (1-Klick-Updater gegen GitHub Releases)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "App-Updates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Version v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            enabled = !isCheckingUpdate,
                            onClick = {
                                isCheckingUpdate = true
                                updateStatusText = null
                                coroutineScope.launch {
                                    val result = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
                                    isCheckingUpdate = false
                                    when (result) {
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            foundRelease = result.release
                                        }
                                        is UpdateCheckResult.UpToDate -> {
                                            updateStatusText = "Sie nutzen bereits die neueste Version (v${result.currentVersion})."
                                        }
                                        is UpdateCheckResult.Error -> {
                                            updateStatusText = result.message
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Suche nach Updates...")
                            } else {
                                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Nach App-Updates suchen")
                            }
                        }

                        if (!updateStatusText.isNullOrBlank()) {
                            Text(
                                text = updateStatusText ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    val activeBetaFeature = selectedBetaFeature
    if (activeBetaFeature != null) {
        AlertDialog(
            onDismissRequest = { selectedBetaFeature = null },
            icon = {
                Icon(
                    imageVector = activeBetaFeature.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = activeBetaFeature.title,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Beta-Feature · In Vorbereitung",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = activeBetaFeature.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    Text(
                        text = "Geplante Unterfunktionen:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    activeBetaFeature.subFeatures.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedBetaFeature = null }) {
                    Text("Verstanden")
                }
            }
        )
    }

    if (showImportConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showImportConfirmDialog = false },
            title = { Text("Datenbank wiederherstellen?") },
            text = {
                Text(
                    "Wenn du eine externe EasyLife-Backup-Datei (.db) importierst, werden alle aktuell gespeicherten Daten in der App durch das Backup ersetzt."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showImportConfirmDialog = false
                        importBackupLauncher.launch(arrayOf("*/*"))
                    }
                ) {
                    Text("Backup-Datei wählen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirmDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Dialog: Anstehende Benachrichtigungen (1:1 Settings_PageModel.Notification_Methode)
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Anstehende Benachrichtigungen") },
            text = {
                if (uiState.pendingNotifications.isEmpty()) {
                    Text("Es stehen derzeit keine gespeicherten Benachrichtigungen an.")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.pendingNotifications, key = { it.entityId }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.showExtraInfo) {
                                            "ID:${item.notificationId} | ${item.zweck}"
                                        } else {
                                            item.zweck
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deletePendingNotification(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Benachrichtigung entfernen",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Schließen")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resyncNotifications() }) {
                    Text("Neu synchronisieren")
                }
            }
        )
    }

    // Dialog: Vollständige Metadaten (1:1 Port von MetaData_Popup.xaml)
    if (showMetadataDialog) {
        val m = uiState.metadata
        AlertDialog(
            onDismissRequest = { showMetadataDialog = false },
            title = { Text("Datenbank-Metadaten") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetadataRow("Transaktionen gesamt", m.totalTransactions.toString())
                    MetadataRow("  • Aktiv", m.activeTransactions.toString())
                    MetadataRow("  • Papierkorb", m.trashedTransactions.toString())
                    MetadataRow("  • Dauerauftrag-Buchungen", m.linkedOrderTransactions.toString())
                    MetadataRow("  • Einzelbuchungen", m.singleTransactions.toString())
                    HorizontalDivider()
                    MetadataRow("Daueraufträge (Auftrag)", m.auftragCount.toString())
                    MetadataRow("Zwecke (Aktiv / Gelöscht)", "${m.activeZwecke} / ${m.deletedZwecke}")
                    MetadataRow("Budgets", m.budgetCount.toString())
                    MetadataRow("Bilanzprofile", m.balanceProfileCount.toString())
                    MetadataRow("Stylingprofile", m.stylingProfileCount.toString())
                    MetadataRow("Suchvorschläge", m.suggestionCount.toString())
                    MetadataRow("Benachrichtigungen", m.notificationCount.toString())
                    HorizontalDivider()
                    MetadataRow("Ältester Eintrag", m.oldestEntryText)
                    MetadataRow("Neuester Eintrag", m.newestEntryText)
                    MetadataRow("Datenbankgröße", "${m.databaseSizeKb} KB")
                }
            },
            confirmButton = {
                TextButton(onClick = { showMetadataDialog = false }) {
                    Text("Schließen")
                }
            }
        )
    }

    // Dialog: Backup-Vorschau (1:1 Port von Show_Content_of_Backup_Methode)
    val preview = uiState.previewedBackup
    if (preview != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearBackupPreview() },
            title = { Text("Backup-Vorschau") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = preview.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    MetadataRow("Dateigröße", "${preview.fileSizeKb} KB")
                    HorizontalDivider()
                    MetadataRow(
                        "Transaktionen (Aktiv / Papierkorb)",
                        "${preview.activeTransactions} / ${preview.trashedTransactions}"
                    )
                    MetadataRow(
                        "Saldo Konto & Bar",
                        discreteEuroText(String.format(Locale.GERMANY, "%.2f €", preview.saldoKontoBar))
                    )
                    MetadataRow(
                        "Stand Briefumschlag",
                        discreteEuroText(String.format(Locale.GERMANY, "%.2f €", preview.saldoBriefumschlag))
                    )
                    HorizontalDivider()
                    MetadataRow(
                        "Zwecke (Aktiv / Gelöscht)",
                        "${preview.activeZwecke} / ${preview.deletedZwecke}"
                    )
                    MetadataRow("Bilanzprofile", preview.balanceProfileCount.toString())
                    MetadataRow("Budgets", preview.budgetCount.toString())
                    MetadataRow("Stylingprofile", preview.stylingProfileCount.toString())
                    HorizontalDivider()
                    MetadataRow("Älteste Buchung", preview.oldestDateText)
                    MetadataRow("Neueste Buchung", preview.newestDateText)
                }
            },
            confirmButton = {
                val previewUri = uiState.previewedBackupUri
                if (previewUri != null) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.clearBackupPreview()
                            viewModel.importBackup(previewUri)
                        }
                    ) {
                        Text("Importieren")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearBackupPreview() }) {
                    Text("Schließen")
                }
            }
        )
    }

    if (showReceiptRulesDialog) {
        ReceiptRulesManagerDialog(
            onDismiss = { showReceiptRulesDialog = false }
        )
    }

    if (showIconRulesDialog) {
        TransactionIconRulesManagerDialog(
            onDismiss = { showIconRulesDialog = false }
        )
    }

    val releaseToInstall = foundRelease
    if (releaseToInstall != null) {
        AppUpdateAvailableDialog(
            release = releaseToInstall,
            onDismiss = { foundRelease = null }
        )
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private data class BetaFeatureSpec(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val subFeatures: List<String>,
    val route: String? = null
)

private val betaFeatureCatalog: List<BetaFeatureSpec> = listOf(
    BetaFeatureSpec(
        id = "fixed_costs",
        title = "Fixkosten & Vertrags-Übersicht",
        summary = "Alle laufenden Verträge, Abos & Daueraufträge mit monatlicher und jährlicher Gesamtbelastung im Blick.",
        icon = Icons.Default.Repeat,
        subFeatures = listOf(
            "Automatische Gruppierung aller Daueraufträge nach Rhythmus (monatlich, vierteljährlich, jährlich)",
            "Monatliche Fixkosten inkl. anteiliger Umrechnung von Jahresverträgen",
            "Anzeige mit den 320+ Offline-Firmen- & Behördenlogos",
            "Nächster Fälligkeitstermin & Prognose „Frei verfügbar bis Monatsende“",
            "Optionale Kündigungs- & Verlängerungs-Erinnerung pro Vertrag"
        ),
        route = "beta_fixed_costs"
    ),
    BetaFeatureSpec(
        id = "top_merchants_insights",
        title = "Top-Händler & Ausgaben-Insights",
        summary = "Auswertung deiner häufigsten Geschäfte und automatische Preis- & Ausgaben-Trends gegenüber deinem Durchschnitt.",
        icon = Icons.Default.BarChart,
        subFeatures = listOf(
            "Top-5 / Top-10 Händler des Monats oder Jahres mit echten Firmenlogos",
            "Besuchsanzahl, Gesamtsumme & Durchschnittsbon pro Händler",
            "Automatische Trend-Hinweise im Vergleich zum 3-/6-Monats-Schnitt",
            "Wochentags-Auswertung & Direkt-Drilldown zu allen Einzelbuchungen"
        ),
        route = "beta_spending_insights"
    ),
    BetaFeatureSpec(
        id = "receipt_warranty_archive",
        title = "Beleg- & Garantie-Archiv",
        summary = "Kassenbons & Rechnungen lokal als komprimiertes Foto an Buchungen anhängen und Garantien im Blick behalten.",
        icon = Icons.Default.PhotoLibrary,
        subFeatures = listOf(
            "Optionales Anhängen des gescannten Kassenbon-Fotos (platzsparendes WebP, 100 % offline)",
            "Vollbild-Vorschau mit Zoom & Teilen-Funktion für Reklamation oder Steuer",
            "Garantie-Markierung mit Ablaufdatum & eigener Garantie-Übersicht",
            "Suche nach Händler, Zweck oder Datum inkl. automatischer Aufräum-Logik"
        ),
        route = "beta_receipt_archive"
    ),
    BetaFeatureSpec(
        id = "widget_quick_actions",
        title = "Startbildschirm-Widget & 1-Tipp",
        summary = "Restgeld, wichtigstes Budget und häufige Buchungen direkt vom Android-Startbildschirm aus bedienen.",
        icon = Icons.Default.Widgets,
        subFeatures = listOf(
            "Android-Startbildschirm-Widget mit Restgeld & Budget-Balken",
            "Direkt-Buttons für „+ Buchung“ und „Bon scannen“ vom Startbildschirm",
            "1-Tipp-Schnellbuchungen / Favoriten-Vorlagen (z. B. Bäcker, Kantine, Tanken)",
            "Konfigurierbare Widget-Ansicht inkl. optionalem Diskret-Modus"
        ),
        route = "beta_widget_quick_actions"
    ),
    BetaFeatureSpec(
        id = "privacy_security",
        title = "Privatsphäre & Sicherheit",
        summary = "Schützt deine Finanzdaten per Biometrie/PIN und blendet sensible Euro-Beträge mit einem Tipp aus.",
        icon = Icons.Default.Lock,
        subFeatures = listOf(
            "Fingerabdruck-, Gesichtserkennungs- oder Geräte-PIN-Sperre beim App-Start",
            "Einstellbare Sperr-Verzögerung beim App-Wechsel (sofort / 1 Min / 5 Min)",
            "Diskret-Modus (Auge-Icon in der TopBar) zum Ausblenden aller Beträge (•••,•• €)",
            "Optionaler App-Switcher- & Screenshot-Schutz (FLAG_SECURE)"
        ),
        route = "beta_privacy_security"
    ),
    BetaFeatureSpec(
        id = "auto_backup_budget_alerts",
        title = "Automatische Backup-Erinnerung & Budget-Warnung",
        summary = "Vergiss keine Datensicherung mehr und lass dich rechtzeitig warnen, bevor ein Budget ausgeschöpft ist.",
        icon = Icons.Default.NotificationsActive,
        subFeatures = listOf(
            "Regelmäßige lokale Backup-Erinnerung (wöchentlich / 14-tägig / monatlich)",
            "Optionales automatisches Ordner-Backup (SAF) inkl. Backup-Rotation",
            "Budget-Warnungen per Benachrichtigung bei 80 % (Vorwarnung) und 100 %",
            "Optionaler Restbudget-Übertrag (Rollover) in den Folgemonat"
        ),
        route = "beta_automation_settings"
    )
)

