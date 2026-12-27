package com.example.easylife.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.DatabaseBackupHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

data class SettingsUiState(
    val lastBackupDate: String = "",
    val nextBackupDate: String = "",
    val restoredBackupDate: String = "",
    val moreDetailTransaction: Boolean = false,
    val moreDetailChart: Boolean = false,
    val transactionCount: Int = 0,
    val zweckCount: Int = 0,
    val balanceProfileCount: Int = 0,
    val toDoCount: Int = 0,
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
            val stats = withContext(Dispatchers.IO) {
                val db = EasyLifeDatabase.getDatabase(appContext)
                val txCount = db.transaktionDao().getActiveCount()
                val zCount = db.zweckDao().getActiveZwecke().size
                val bpCount = db.helperBalanceDao().getCount()
                val tdCount = db.toDoDao().getAllToDos().count { it.isRemoved != true }
                val dbFile = appContext.getDatabasePath(EasyLifeDatabase.DATABASE_NAME)
                val sizeKb = if (dbFile.exists()) dbFile.length() / 1024L else 0L
                DbStats(txCount, zCount, bpCount, tdCount, sizeKb)
            }

            _uiState.value = _uiState.value.copy(
                lastBackupDate = prefs.getString(DatabaseBackupHelper.KEY_LAST_BACKUP_DATE, "") ?: "",
                nextBackupDate = prefs.getString(DatabaseBackupHelper.KEY_NEXT_BACKUP_DATE, "") ?: "",
                restoredBackupDate = prefs.getString(DatabaseBackupHelper.KEY_RESTORED_BACKUP_DATE, "") ?: "",
                moreDetailTransaction = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, false),
                moreDetailChart = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_CHART, false),
                transactionCount = stats.txCount,
                zweckCount = stats.zweckCount,
                balanceProfileCount = stats.balanceProfileCount,
                toDoCount = stats.toDoCount,
                databaseSizeKb = stats.sizeKb
            )
        }
    }

    private data class DbStats(
        val txCount: Int,
        val zweckCount: Int,
        val balanceProfileCount: Int,
        val toDoCount: Int,
        val sizeKb: Long
    )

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
}
