package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.database.SQLException
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.ReceiptArchiveStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TrashcanUiState(
    val singleItems: List<TransaktionWithZweck> = emptyList(),
    val seriesItems: List<TransaktionWithZweck> = emptyList(),
    val isLoading: Boolean = false
)

class TrashcanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransaktionRepository
        get() = TransaktionRepository(EasyLifeDatabase.getDatabase(getApplication()))

    private val _uiState = MutableStateFlow(TrashcanUiState())
    val uiState: StateFlow<TrashcanUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var hasLoadedOnce = false
    private var lastLoadTimestampMs = 0L

    init {
        loadTrashcanItems()
    }

    fun loadTrashcanItems(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && hasLoadedOnce && loadJob?.isActive == true) return
        if (!force && lastLoadTimestampMs > 0L && (now - lastLoadTimestampMs) < 350L) return
        lastLoadTimestampMs = now

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Nur beim allerersten Laden einen Ladezustand zeigen – bei Tab-Wechsel sofort alte Daten anzeigen
            if (!hasLoadedOnce) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            val bundled = try {
                repository.getTrashcanBundledItems()
            } catch (_: IllegalStateException) {
                // Falls die Datenbank exakt während eines laufenden Ladevorgangs durch Backup-Import ersetzt wurde: einmal neu versuchen
                repository.getTrashcanBundledItems()
            } catch (_: SQLException) {
                repository.getTrashcanBundledItems()
            }
            hasLoadedOnce = true
            _uiState.value = TrashcanUiState(
                singleItems = bundled.singleItems,
                seriesItems = bundled.seriesItems,
                isLoading = false
            )
        }
    }

    fun reviveItem(item: TransaktionWithZweck) {
        viewModelScope.launch {
            repository.reviveTransaction(item.transaktion.id, item.transaktion.auftragsId)
            loadTrashcanItems(force = true)
        }
    }

    fun permanentDeleteItem(item: TransaktionWithZweck) {
        viewModelScope.launch {
            repository.permanentDeleteTransaction(item.transaktion.id, item.transaktion.auftragsId)
            cleanupOrphanedReceiptAttachments()
            loadTrashcanItems(force = true)
        }
    }

    fun emptyTrashcan() {
        viewModelScope.launch {
            repository.emptyTrashcan()
            cleanupOrphanedReceiptAttachments()
            loadTrashcanItems(force = true)
        }
    }

    private suspend fun cleanupOrphanedReceiptAttachments() = withContext(Dispatchers.IO) {
        try {
            val remainingIds = EasyLifeDatabase.getDatabase(getApplication())
                .transaktionDao()
                .getAllTransaktionen()
                .map { it.id }
                .toSet()
            ReceiptArchiveStorage.cleanupOrphanedFiles(getApplication(), remainingIds)
        } catch (_: Exception) {
            // Optionales Aufräumen darf den Löschvorgang niemals abbrechen
        }
    }
}
