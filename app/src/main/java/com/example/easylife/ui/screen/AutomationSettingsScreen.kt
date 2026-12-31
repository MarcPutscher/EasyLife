package com.example.easylife.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.util.AutomationSettingsState
import com.example.easylife.data.util.BackupAndBudgetAutomationHelper
import com.example.easylife.data.util.BackupReminderInterval
import com.example.easylife.data.util.BudgetRolloverResult
import com.example.easylife.data.util.NotificationScheduler
import com.example.easylife.ui.components.EasyLifeTopBar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        AutomationSettingsState.ensureInitialized(context)
    }

    val config by AutomationSettingsState.config.collectAsState()
    var isBackingUp by remember { mutableStateOf(false) }
    var rolloverPreview by remember { mutableStateOf<List<BudgetRolloverResult>>(emptyList()) }
    val notificationsEnabled = remember { NotificationScheduler.areNotificationsEnabled(context) }

    LaunchedEffect(config.budgetRolloverEnabled) {
        rolloverPreview = BackupAndBudgetAutomationHelper.computeRolloverPreview(context)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            AutomationSettingsState.updateConfig(
                context,
                config.copy(autoBackupFolderUri = treeUri.toString())
            )
            scope.launch {
                snackbarHostState.showSnackbar("Auto-Backup-Zielordner dauerhaft gespeichert.")
            }
        }
    }

    val dateTimeFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Backup & Budget-Warnung",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!notificationsEnabled) {
                item(key = "notif_hint") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Hinweis: Benachrichtigungen sind auf Systemebene deaktiviert. Bitte aktiviere sie in den Optionen oder Android-Einstellungen, damit Erinnerungen & Warnungen ankommen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // 1. Automatische Backup-Erinnerung & SAF-Ordner-Backup
            item(key = "backup_automation") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Backup-Erinnerung & Auto-Ordner",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Erinnerungs- & Sicherungs-Intervall",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackupReminderInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = config.backupInterval == interval,
                                    onClick = {
                                        AutomationSettingsState.updateConfig(
                                            context,
                                            config.copy(backupInterval = interval)
                                        )
                                    },
                                    label = { Text(interval.label) }
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Optionales automatisches Ordner-Backup (SAF)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (config.autoBackupFolderUri.isBlank()) {
                                "Kein Zielordner gewählt. Ohne Ordner erinnert dich EasyLife2 per Benachrichtigung."
                            } else {
                                "Zielordner aktiv: ${Uri.decode(config.autoBackupFolderUri).substringAfterLast(':')}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (config.lastAutoBackupMillis > 0L) {
                            Text(
                                text = "Letztes Auto-Backup: ${dateTimeFormatter.format(Date(config.lastAutoBackupMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (config.autoBackupFolderUri.isBlank()) "Ordner wählen" else "Ändern")
                            }
                            if (config.autoBackupFolderUri.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        AutomationSettingsState.updateConfig(
                                            context,
                                            config.copy(autoBackupFolderUri = "")
                                        )
                                    }
                                ) {
                                    Text("Entfernen")
                                }
                            }
                        }

                        if (config.autoBackupFolderUri.isNotBlank()) {
                            Text(
                                text = "Backup-Rotation (älteste automatisch löschen)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(3, 5, 10).forEach { count ->
                                    FilterChip(
                                        selected = config.autoBackupKeepCount == count,
                                        onClick = {
                                            AutomationSettingsState.updateConfig(
                                                context,
                                                config.copy(autoBackupKeepCount = count)
                                            )
                                        },
                                        label = { Text("Letzte $count") }
                                    )
                                }
                            }

                            Button(
                                enabled = !isBackingUp,
                                onClick = {
                                    isBackingUp = true
                                    scope.launch {
                                        val (_, msg) = BackupAndBudgetAutomationHelper.runSafFolderAutoBackup(context)
                                        isBackingUp = false
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBackingUp) "Sichere Datenbank..." else "Jetzt ins Auto-Backup sichern")
                            }
                        }
                    }
                }
            }

            // 2. Intelligente Budget-Warnungen (80 % & 100 %)
            item(key = "budget_alerts") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Intelligente Budget-Warnungen",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Pro Budget & Monat maximal 1× pro Schwelle – kein Spam.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.budgetAlertsEnabled,
                                onCheckedChange = { checked ->
                                    AutomationSettingsState.updateConfig(
                                        context,
                                        config.copy(budgetAlertsEnabled = checked)
                                    )
                                }
                            )
                        }

                        if (config.budgetAlertsEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Vorwarnung ab 80 % Auslastung", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = config.warnAt80Percent,
                                    onCheckedChange = { checked ->
                                        AutomationSettingsState.updateConfig(
                                            context,
                                            config.copy(warnAt80Percent = checked)
                                        )
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Warnung ab 100 % (überschritten)", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = config.warnAt100Percent,
                                    onCheckedChange = { checked ->
                                        AutomationSettingsState.updateConfig(
                                            context,
                                            config.copy(warnAt100Percent = checked)
                                        )
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val triggered = BackupAndBudgetAutomationHelper.checkAndNotifyBudgetAlerts(context)
                                        snackbarHostState.showSnackbar(
                                            if (triggered.isEmpty()) "Alle Budgets geprüft – keine neue Schwellen-Warnung fällig."
                                            else "${triggered.size} Budget-Warnung(en) ausgelöst."
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Budgets jetzt prüfen")
                            }
                        }
                    }
                }
            }

            // 3. Optionaler Budget-Übertrag (Rollover)
            item(key = "budget_rollover") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Autorenew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Restbudget-Übertrag (Rollover)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Nimmt unverbrauchtes positives Vormonats-Restbudget in den aktuellen Monat mit.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.budgetRolloverEnabled,
                                onCheckedChange = { checked ->
                                    AutomationSettingsState.updateConfig(
                                        context,
                                        config.copy(budgetRolloverEnabled = checked)
                                    )
                                }
                            )
                        }

                        if (rolloverPreview.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Vorschau aus dem Vormonat",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            rolloverPreview.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.budgetName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Basis ${discreteEuro(row.baseGoal)} + Übertrag ${discreteEuro(row.rolloverAmount)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = discreteEuro(row.effectiveGoal),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
