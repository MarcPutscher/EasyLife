package com.example.easylife.data.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.BudgetRepository
import com.example.easylife.data.repository.TransaktionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Schema-freie Verwaltung für Backup-Erinnerungen, SAF-Auto-Backup & Budget-Warnungen
 * in `EasyLifePreferences`.
 */
object AutomationSettingsState {
    const val KEY_AUTOMATION_CONFIG_V1 = "Beta_Automation_Config_V1"
    const val KEY_FIRED_BUDGET_ALERTS_V1 = "Beta_Budget_Alerts_Fired_V1"

    private val _config = MutableStateFlow(AutomationConfig())
    val config: StateFlow<AutomationConfig> = _config.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        _config.value = BudgetAlertEvaluator.deserializeConfig(
            prefs.getString(KEY_AUTOMATION_CONFIG_V1, null)
        )
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun updateConfig(context: Context, updated: AutomationConfig) {
        ensureInitialized(context)
        _config.value = updated
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit()
            .putString(KEY_AUTOMATION_CONFIG_V1, BudgetAlertEvaluator.serializeConfig(updated))
            .apply()
    }

    fun getFiredAlertKeys(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val raw = prefs.getString(KEY_FIRED_BUDGET_ALERTS_V1, null).orEmpty()
        return raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun addFiredAlertKeys(context: Context, newKeys: Collection<String>) {
        if (newKeys.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        // Halte maximal die letzten 120 Dedup-Keys, damit Preferences klein bleiben
        val merged = (getFiredAlertKeys(context) + newKeys).toList().takeLast(120)
        prefs.edit()
            .putString(KEY_FIRED_BUDGET_ALERTS_V1, merged.joinToString("\n"))
            .apply()
    }
}

/**
 * Führt lokale Budget-Schwellenprüfungen (80 % / 100 %), Backup-Erinnerungen sowie
 * automatische, WAL-gecheckpointete SAF-Ordner-Backups inkl. Rotation auf `Dispatchers.IO` aus.
 */
object BackupAndBudgetAutomationHelper {
    private const val AUTO_BACKUP_PREFIX = "EasyLife-AutoBackup-"
    private const val BACKUP_REMINDER_NOTIF_ID = 86001
    private const val AUTO_BACKUP_DONE_NOTIF_ID = 86002
    private const val BUDGET_ALERT_NOTIF_BASE_ID = 86100

    /**
     * Prüft nach dem Speichern einer Buchung alle Monats-Budgets auf 80 %- / 100 %-Schwellen
     * und sendet pro Budget & Monat maximal eine lokale Benachrichtigung pro Schwelle.
     */
    suspend fun checkAndNotifyBudgetAlerts(context: Context): List<BudgetAlertEvent> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            AutomationSettingsState.ensureInitialized(appCtx)
            val cfg = AutomationSettingsState.config.value
            if (!cfg.budgetAlertsEnabled) return@withContext emptyList()

            val cal = Calendar.getInstance()
            val year = cal.get(Calendar.YEAR)
            val monthZero = cal.get(Calendar.MONTH)
            val monthOne = monthZero + 1

            val db = EasyLifeDatabase.getDatabase(appCtx)
            val budgets = runCatching {
                BudgetRepository(db).getEvaluatedBudgetsForMonth(year, monthZero)
            }.getOrDefault(emptyList())

            val firedKeys = AutomationSettingsState.getFiredAlertKeys(appCtx)
            val newEvents = BudgetAlertEvaluator.evaluateNewAlerts(
                budgets = budgets,
                config = cfg,
                year = year,
                monthOneBased = monthOne,
                alreadyFiredKeys = firedKeys
            )

            if (newEvents.isNotEmpty()) {
                newEvents.forEach { event ->
                    val notifId = BUDGET_ALERT_NOTIF_BASE_ID + event.budgetId * 2 +
                        if (event.level == BudgetAlertLevel.EXCEEDED_100) 1 else 0
                    NotificationScheduler.showImmediateNotification(
                        context = appCtx,
                        notificationId = notifId,
                        title = event.title,
                        message = event.message
                    )
                }
                AutomationSettingsState.addFiredAlertKeys(appCtx, newEvents.map { it.dedupKey })
            }
            newEvents
        }

    /**
     * Führt einmalig beim App-Start die Prüfung auf fällige Backup-Erinnerung oder
     * automatisches SAF-Ordner-Backup aus.
     */
    suspend fun checkBackupReminderOrAutoBackupOnStartup(context: Context) =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            AutomationSettingsState.ensureInitialized(appCtx)
            val cfg = AutomationSettingsState.config.value
            if (cfg.backupInterval == BackupReminderInterval.OFF) return@withContext

            val now = System.currentTimeMillis()
            val lastBackupMillis = resolveLastKnownBackupMillis(appCtx, cfg)

            if (!BudgetAlertEvaluator.isBackupDue(cfg.backupInterval, lastBackupMillis, now)) {
                return@withContext
            }

            // Wenn ein SAF-Zielordner gewählt ist, direkt automatisch sichern
            if (cfg.autoBackupFolderUri.isNotBlank()) {
                val (ok, msg) = runSafFolderAutoBackup(appCtx)
                if (ok) {
                    NotificationScheduler.showImmediateNotification(
                        context = appCtx,
                        notificationId = AUTO_BACKUP_DONE_NOTIF_ID,
                        title = "EasyLife2 Auto-Backup erstellt",
                        message = msg
                    )
                    return@withContext
                }
            }

            // Ansonsten höfliche Backup-Erinnerung (maximal 1× alle 24 Stunden)
            if (BudgetAlertEvaluator.isBackupReminderDue(cfg, lastBackupMillis, now)) {
                NotificationScheduler.showImmediateNotification(
                    context = appCtx,
                    notificationId = BACKUP_REMINDER_NOTIF_ID,
                    title = "Zeit für dein EasyLife2-Backup",
                    message = "Dein letztes Backup liegt länger als ${cfg.backupInterval.days} Tage zurück. Tipp: In Optionen -> Datensicherung sichern."
                )
                AutomationSettingsState.updateConfig(
                    appCtx,
                    cfg.copy(lastBackupReminderMillis = now)
                )
            }
        }

    /**
     * Schreibt ein WAL-gecheckpointetes `.db`-Backup in den vom Nutzer gewählten SAF-Ordner
     * und behält maximal `autoBackupKeepCount` automatische Sicherungen (Rotation).
     */
    suspend fun runSafFolderAutoBackup(context: Context): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            AutomationSettingsState.ensureInitialized(appCtx)
            val cfg = AutomationSettingsState.config.value
            if (cfg.autoBackupFolderUri.isBlank()) {
                return@withContext false to "Bitte wähle zuerst einen Zielordner aus."
            }

            val treeUri = runCatching { Uri.parse(cfg.autoBackupFolderUri) }.getOrNull()
                ?: return@withContext false to "Ungültige Zielordner-Adresse."

            val parentDocId = runCatching {
                DocumentsContract.getTreeDocumentId(treeUri)
            }.getOrNull() ?: return@withContext false to "Ordner-Berechtigung abgelaufen – bitte Ordner neu wählen."

            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.ROOT).format(Date())
            val fileName = "${AUTO_BACKUP_PREFIX}$stamp.db"

            val targetUri = runCatching {
                DocumentsContract.createDocument(
                    appCtx.contentResolver,
                    parentDocUri,
                    "application/octet-stream",
                    fileName
                )
            }.getOrNull() ?: return@withContext false to "Backup-Datei konnte im gewählten Ordner nicht angelegt werden."

            val db = EasyLifeDatabase.getDatabase(appCtx)
            val exported = TransaktionRepository(db).exportDatabaseBackup(appCtx, targetUri)
            if (!exported) {
                runCatching { DocumentsContract.deleteDocument(appCtx.contentResolver, targetUri) }
                return@withContext false to "Export der Datenbank ist fehlgeschlagen."
            }

            // Rotation: ältere EasyLife-AutoBackup-*.db Dateien oberhalb von autoBackupKeepCount entfernen
            val deletedOld = rotateOldAutoBackups(appCtx, treeUri, parentDocId, cfg.autoBackupKeepCount)

            val nowDate = Date()
            val nowMillis = nowDate.time
            val prefs = appCtx.getSharedPreferences(
                BalanceProfilePreferences.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            prefs.edit()
                .putString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, DatabaseBackupHelper.formatBackupDate(nowDate))
                .putString(DatabaseBackupHelper.KEY_NEXT_BACKUP_DATE, DatabaseBackupHelper.formatNextBackupDate(nowDate))
                .apply()

            AutomationSettingsState.updateConfig(
                appCtx,
                cfg.copy(lastAutoBackupMillis = nowMillis)
            )

            val rotationNote = if (deletedOld > 0) " ($deletedOld alte rotiert)" else ""
            true to "Gespeichert als $fileName$rotationNote."
        }

    /**
     * Berechnet den optionalen Restbudget-Übertrag aus dem Vormonat für alle Budgets.
     */
    suspend fun computeRolloverPreview(context: Context): List<BudgetRolloverResult> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            AutomationSettingsState.ensureInitialized(appCtx)
            val cfg = AutomationSettingsState.config.value

            val prevCal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
            val db = EasyLifeDatabase.getDatabase(appCtx)
            val prevBudgets = runCatching {
                BudgetRepository(db).getEvaluatedBudgetsForMonth(
                    prevCal.get(Calendar.YEAR),
                    prevCal.get(Calendar.MONTH)
                )
            }.getOrDefault(emptyList())

            prevBudgets.map { prev ->
                BudgetAlertEvaluator.calculateRollover(
                    budgetName = prev.name,
                    baseGoal = prev.goal,
                    previousMonthGoal = prev.goal,
                    previousMonthSpent = prev.spent,
                    rolloverEnabled = cfg.budgetRolloverEnabled
                )
            }
        }

    private fun rotateOldAutoBackups(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        keepCount: Int
    ): Int {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val found = mutableListOf<Triple<String, String, Long>>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val modified = cursor.getLong(2)
                    if (name.startsWith(AUTO_BACKUP_PREFIX) && name.endsWith(".db")) {
                        found += Triple(docId, name, modified)
                    }
                }
            }
        }

        if (found.size <= keepCount) return 0
        val toDelete = found
            .sortedWith(compareByDescending<Triple<String, String, Long>> { it.third }.thenByDescending { it.second })
            .drop(keepCount)

        var deleted = 0
        for ((docId, _, _) in toDelete) {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }

    private fun resolveLastKnownBackupMillis(context: Context, cfg: AutomationConfig): Long {
        if (cfg.lastAutoBackupMillis > 0L) return cfg.lastAutoBackupMillis
        val prefs = context.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val rawDate = prefs.getString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, null)
        if (rawDate.isNullOrBlank()) return 0L
        return runCatching {
            SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).parse(rawDate)?.time ?: 0L
        }.getOrDefault(0L)
    }
}
