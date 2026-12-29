package com.example.easylife.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.NotificationRepository
import com.example.easylife.data.repository.PendingOrderNotification
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.BackupPreviewInfo
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

data class AppMetadataDetails(
    val totalTransactions: Int = 0,
    val activeTransactions: Int = 0,
    val trashedTransactions: Int = 0,
    val linkedOrderTransactions: Int = 0,
    val singleTransactions: Int = 0,
    val activeZwecke: Int = 0,
    val deletedZwecke: Int = 0,
    val auftragCount: Int = 0,
    val budgetCount: Int = 0,
    val balanceProfileCount: Int = 0,
    val suggestionCount: Int = 0,
    val notificationCount: Int = 0,
    val stylingProfileCount: Int = 0,
    val oldestEntryText: String = "-",
    val newestEntryText: String = "-",
    val databaseSizeKb: Long = 0L
)

data class SettingsUiState(
    val lastBackupDate: String = "",
    val nextBackupDate: String = "",
    val restoredBackupDate: String = "",
    val moreDetailTransaction: Boolean = false,
    val moreDetailChart: Boolean = false,
    val showExtraInfo: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val pendingNotifications: List<PendingOrderNotification> = emptyList(),
    val metadata: AppMetadataDetails = AppMetadataDetails(),
    val previewedBackup: BackupPreviewInfo? = null,
    val previewedBackupUri: Uri? = null,
    val transactionCount: Int = 0,
    val zweckCount: Int = 0,
    val balanceProfileCount: Int = 0,
    val databaseSizeKb: Long = 0L,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = appContext.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshMetadata()
    }

    fun refreshMetadata() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val db = EasyLifeDatabase.getDatabase(appContext)
                val allTx = db.transaktionDao().getAllTransaktionen()
                val activeTx = allTx.filter { it.contentVisibility != false }
                val trashedTx = allTx.size - activeTx.size
                val linkedTx = activeTx.count { !it.auftragsId.isNullOrBlank() }
                val singleTx = activeTx.size - linkedTx

                val activeZwecke = db.zweckDao().getActiveZwecke().size
                val deletedZwecke = db.zweckDao().getDeletedZwecke().size
                val auftragCount = db.auftragDao().getCount()
                val budgetCount = db.budgetDao().getCount()
                val bpCount = db.helperBalanceDao().getCount()
                val suggestionCount = db.suggestionDao().getAll().size
                val notificationCount = db.notificationDao().getCount()
                val stylingProfileCount = db.stylingprofileDao().getCount()

                val oldest = db.transaktionDao().getOldestTransaktion()
                val newest = db.transaktionDao().getNewestTransaktion()
                val oldestText = oldest?.let {
                    "${it.datumanzeige ?: DateTimeUtils.ticksToFormattedString(it.datum)} (${it.zweck ?: "-"})"
                } ?: "-"
                val newestText = newest?.let {
                    "${it.datumanzeige ?: DateTimeUtils.ticksToFormattedString(it.datum)} (${it.zweck ?: "-"})"
                } ?: "-"

                val dbFile = appContext.getDatabasePath(EasyLifeDatabase.DATABASE_NAME)
                val sizeKb = if (dbFile.exists()) dbFile.length() / 1024L else 0L

                val notifRepo = NotificationRepository(appContext, db)
                val pending = notifRepo.getAllPendingNotifications()

                val meta = AppMetadataDetails(
                    totalTransactions = allTx.size,
                    activeTransactions = activeTx.size,
                    trashedTransactions = trashedTx,
                    linkedOrderTransactions = linkedTx,
                    singleTransactions = singleTx,
                    activeZwecke = activeZwecke,
                    deletedZwecke = deletedZwecke,
                    auftragCount = auftragCount,
                    budgetCount = budgetCount,
                    balanceProfileCount = bpCount,
                    suggestionCount = suggestionCount,
                    notificationCount = notificationCount,
                    stylingProfileCount = stylingProfileCount,
                    oldestEntryText = oldestText,
                    newestEntryText = newestText,
                    databaseSizeKb = sizeKb
                )
                Pair(meta, pending)
            }

            val (meta, pending) = loaded
            _uiState.value = _uiState.value.copy(
                lastBackupDate = prefs.getString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, "") ?: "",
                nextBackupDate = prefs.getString(DatabaseBackupHelper.KEY_NEXT_BACKUP_DATE, "") ?: "",
                restoredBackupDate = prefs.getString(DatabaseBackupHelper.KEY_RESTORED_BACKUP_DATE, "") ?: "",
                moreDetailTransaction = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, false),
                moreDetailChart = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_CHART, false),
                showExtraInfo = prefs.getBoolean(ExtraInfoState.KEY_SHOW_EXTRA_INFO, false),
                notificationsEnabled = NotificationScheduler.areNotificationsEnabled(appContext),
                pendingNotifications = pending,
                metadata = meta,
                transactionCount = meta.activeTransactions,
                zweckCount = meta.activeZwecke,
                balanceProfileCount = meta.balanceProfileCount,
                databaseSizeKb = meta.databaseSizeKb
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun setMoreDetailTransaction(enabled: Boolean) {
        prefs.edit().putBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, enabled).apply()
        _uiState.value = _uiState.value.copy(moreDetailTransaction = enabled)
    }

    fun setMoreDetailChart(enabled: Boolean) {
        prefs.edit().putBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_CHART, enabled).apply()
        _uiState.value = _uiState.value.copy(moreDetailChart = enabled)
    }

    fun setShowExtraInfo(enabled: Boolean) {
        ExtraInfoState.setShowExtraInfo(appContext, enabled)
        _uiState.value = _uiState.value.copy(showExtraInfo = enabled)
    }

    fun resyncNotifications() {
        viewModelScope.launch {
            val db = EasyLifeDatabase.getDatabase(appContext)
            val count = NotificationRepository(appContext, db).resyncAllActiveOrderNotifications()
            _uiState.value = _uiState.value.copy(
                statusMessage = "$count Dauerauftrag-Benachrichtigungen aktualisiert."
            )
            refreshMetadata()
        }
    }

    fun deletePendingNotification(item: PendingOrderNotification) {
        viewModelScope.launch {
            val db = EasyLifeDatabase.getDatabase(appContext)
            NotificationRepository(appContext, db).removeNotification(item.entityId, item.notificationId)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Benachrichtigung #${item.notificationId} entfernt."
            )
            refreshMetadata()
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val repo = TransaktionRepository(EasyLifeDatabase.getDatabase(appContext))
            val success = repo.exportDatabaseBackup(appContext, uri)
            if (success) {
                val now = Date()
                val last = DatabaseBackupHelper.formatBackupDate(now)
                val next = DatabaseBackupHelper.formatNextBackupDate(now)
                prefs.edit()
                    .putString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, last)
                    .putString(DatabaseBackupHelper.KEY_NEXT_BACKUP_DATE, next)
                    .apply()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Backup erfolgreich exportiert (inkl. WAL-Checkpoint)."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Backup-Export fehlgeschlagen."
                )
            }
            refreshMetadata()
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val repo = TransaktionRepository(EasyLifeDatabase.getDatabase(appContext))
            val success = repo.importExternalDatabase(appContext, uri)
            if (success) {
                val restoredDate = DatabaseBackupHelper.formatBackupDate(Date())
                prefs.edit()
                    .putString(DatabaseBackupHelper.KEY_RESTORED_BACKUP_DATE, restoredDate)
                    .apply()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Datenbank erfolgreich importiert & neu geladen."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Import fehlgeschlagen: Ungültige SQLite-Backup-Datei."
                )
            }
            refreshMetadata()
        }
    }

    fun inspectBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val info = withContext(Dispatchers.IO) {
                EasyLifeDatabase.inspectExternalBackup(appContext, uri)
            }
            if (info != null) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    previewedBackup = info,
                    previewedBackupUri = uri
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Backup konnte nicht gelesen werden: Keine gültige EasyLife SQLite-Datei."
                )
            }
        }
    }

    fun clearBackupPreview() {
        _uiState.value = _uiState.value.copy(
            previewedBackup = null,
            previewedBackupUri = null
        )
    }

    fun prepareShareBackupFile(onReady: (File?) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val file = withContext(Dispatchers.IO) {
                EasyLifeDatabase.createShareableBackupFile(appContext)
            }
            if (file != null) {
                val now = Date()
                prefs.edit()
                    .putString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, DatabaseBackupHelper.formatBackupDate(now))
                    .putString(DatabaseBackupHelper.KEY_NEXT_BACKUP_DATE, DatabaseBackupHelper.formatNextBackupDate(now))
                    .apply()
                _uiState.value = _uiState.value.copy(isBusy = false)
                refreshMetadata()
            } else {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = "Teilen fehlgeschlagen: Backup-Datei konnte nicht erstellt werden."
                )
            }
            onReady(file)
        }
    }
}
