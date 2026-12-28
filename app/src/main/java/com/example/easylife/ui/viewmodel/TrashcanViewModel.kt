package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.database.SQLException
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.repository.TransaktionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    init {
        loadTrashcanItems()
    }

    fun loadTrashcanItems() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val bundled = try {
                repository.getTrashcanBundledItems()
            } catch (_: IllegalStateException) {
                // Falls die Datenbank exakt während eines laufenden Ladevorgangs durch Backup-Import ersetzt wurde: einmal neu versuchen
                repository.getTrashcanBundledItems()
            } catch (_: SQLException) {
                repository.getTrashcanBundledItems()
            }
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
            loadTrashcanItems()
        }
    }

    fun permanentDeleteItem(item: TransaktionWithZweck) {
        viewModelScope.launch {
            repository.permanentDeleteTransaction(item.transaktion.id, item.transaktion.auftragsId)
            loadTrashcanItems()
        }
    }

    fun emptyTrashcan() {
        viewModelScope.launch {
            repository.emptyTrashcan()
            loadTrashcanItems()
        }
    }
}
