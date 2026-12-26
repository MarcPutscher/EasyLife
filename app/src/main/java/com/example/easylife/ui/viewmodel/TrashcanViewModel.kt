package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.repository.TrashcanBundledItems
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

    private val _uiState = MutableStateFlow(TrashcanUiState())
    val uiState: StateFlow<TrashcanUiState> = _uiState.asStateFlow()

    init {
        val database = EasyLifeDatabase.getDatabase(application)
        repository = TransaktionRepository(database)
        loadTrashcanItems()
    }

    fun loadTrashcanItems() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val bundled = repository.getTrashcanBundledItems()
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
