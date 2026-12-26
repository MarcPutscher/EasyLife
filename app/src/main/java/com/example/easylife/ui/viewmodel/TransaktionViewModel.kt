package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DatabaseDataChecker
import com.example.easylife.data.util.DateTimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

enum class AccountFilter(val code: Int, val label: String) {
    ALL(0, "Alle"),
    MAIN(1, "Hauptkonto"),
    LETTER(2, "Briefumschlag")
}

data class SaldoUiState(
    val mainSaldo: Double = 0.0,
    val letterSaldo: Double = 0.0,
    val isLetterSaldoVisible: Boolean = false,
    val saldoDateText: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransaktionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransaktionRepository

    val searchQuery = MutableStateFlow("")
    val selectedAccountFilter = MutableStateFlow(AccountFilter.ALL)
    private val isLetterSaldoVisible = MutableStateFlow(false)

    private val _saldoUiState = MutableStateFlow(SaldoUiState())
    val saldoUiState: StateFlow<SaldoUiState> = _saldoUiState.asStateFlow()

    val transaktionenPager: Flow<PagingData<TransaktionWithZweck>>

    init {
        val database = EasyLifeDatabase.getDatabase(application)
        repository = TransaktionRepository(database.transaktionDao())

        transaktionenPager = combine(
            searchQuery,
            selectedAccountFilter
        ) { query, filter ->
            Pair(query, filter)
        }.flatMapLatest { (query, filter) ->
            repository.getFilteredTransaktionenPager(
                searchQuery = if (query.isBlank()) null else query,
                accountFilter = filter.code
            )
        }.cachedIn(viewModelScope)

        viewModelScope.launch {
            DatabaseDataChecker.runCheck(database)
            refreshSaldo()
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onAccountFilterSelected(filter: AccountFilter) {
        selectedAccountFilter.value = filter
    }

    fun toggleLetterSaldoVisibility() {
        isLetterSaldoVisible.value = !isLetterSaldoVisible.value
        _saldoUiState.value = _saldoUiState.value.copy(
            isLetterSaldoVisible = isLetterSaldoVisible.value
        )
    }

    private suspend fun refreshSaldo() {
        val cutoffTicks = DateTimeUtils.getTodayEndTicks()
        val saldoResult = repository.getSaldoValues(cutoffTicks)
        _saldoUiState.value = SaldoUiState(
            mainSaldo = saldoResult.mainSaldo ?: 0.0,
            letterSaldo = saldoResult.letterSaldo ?: 0.0,
            isLetterSaldoVisible = isLetterSaldoVisible.value,
            saldoDateText = "Stand bis heute"
        )
    }
}
