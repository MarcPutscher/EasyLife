package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.entity.ZweckEntity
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
import java.util.Date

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

    private val _zweckeList = MutableStateFlow<List<ZweckEntity>>(emptyList())
    val zweckeList: StateFlow<List<ZweckEntity>> = _zweckeList.asStateFlow()

    val isBottomSheetOpen = MutableStateFlow(false)
    val editingTransaction = MutableStateFlow<TransaktionWithZweck?>(null)

    val transaktionenPager: Flow<PagingData<TransaktionWithZweck>>

    init {
        val database = EasyLifeDatabase.getDatabase(application)
        repository = TransaktionRepository(database)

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
            loadZwecke()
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

    fun openCreateBottomSheet() {
        editingTransaction.value = null
        isBottomSheetOpen.value = true
    }

    fun openEditBottomSheet(item: TransaktionWithZweck) {
        editingTransaction.value = item
        isBottomSheetOpen.value = true
    }

    fun closeBottomSheet() {
        isBottomSheetOpen.value = false
        editingTransaction.value = null
    }

    fun addNewZweck(name: String, isIncome: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.addZweck(name, isIncome)
            if (success) {
                loadZwecke()
            }
            onResult(success)
        }
    }

    fun updateZweckCascading(
        zweckEntity: ZweckEntity,
        newName: String,
        isIncome: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val count = repository.updateZweckCascading(zweckEntity, newName, isIncome)
            loadZwecke()
            refreshSaldo()
            onResult(count >= 0)
        }
    }

    fun deleteZweckCascading(zweckEntity: ZweckEntity, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.softDeleteZweckCascading(zweckEntity)
            loadZwecke()
            refreshSaldo()
            onResult(count)
        }
    }

    suspend fun getZweckUsageCount(zweckName: String): Int {
        return repository.getZweckUsageCount(zweckName)
    }

    suspend fun findComplementaryTransaction(txId: Int): TransaktionWithZweck? {
        return repository.findComplementaryTransaction(txId)
    }

    fun saveBothTransactions(
        primaryId: Int,
        oldZweck: String?,
        primaryZweck: String,
        amount: Double,
        date: Date,
        notiz: String?,
        isBriefumschlag: Boolean,
        complementaryTxId: Int
    ) {
        viewModelScope.launch {
            repository.saveBothTransactions(
                primaryId = primaryId,
                oldZweck = oldZweck,
                primaryZweck = primaryZweck,
                amount = amount,
                date = date,
                notiz = notiz,
                saldoVisibility = !isBriefumschlag,
                complementaryTxId = complementaryTxId
            )
            closeBottomSheet()
            refreshSaldo()
            loadZwecke()
        }
    }

    fun softDeleteBothTransactions(primaryId: Int, complementaryTxId: Int) {
        viewModelScope.launch {
            repository.softDeleteBothTransactions(primaryId, complementaryTxId)
            closeBottomSheet()
            refreshSaldo()
        }
    }

    fun saveTransaction(
        id: Int = 0,
        zweck: String,
        amount: Double,
        date: Date,
        notiz: String?,
        isRecurring: Boolean = false,
        intervalType: String = "Jeden Monat",
        recurringCount: Int = 12,
        isBriefumschlag: Boolean = false,
        secondZweck: String? = null
    ) {
        viewModelScope.launch {
            val oldZweck = editingTransaction.value?.transaktion?.zweck
            if (isRecurring && id == 0) {
                repository.createRecurringOrder(
                    zweck = zweck,
                    amount = amount,
                    startDate = date,
                    notiz = notiz,
                    intervalType = intervalType,
                    count = recurringCount,
                    saldoVisibility = !isBriefumschlag
                )
            } else {
                repository.saveSingleTransaction(
                    id = id,
                    oldZweck = oldZweck,
                    zweck = zweck,
                    amount = amount,
                    date = date,
                    notiz = notiz,
                    saldoVisibility = !isBriefumschlag,
                    secondZweck = secondZweck
                )
            }
            closeBottomSheet()
            refreshSaldo()
            loadZwecke()
        }
    }

    fun softDeleteTransaction(id: Int, orderId: String? = null, deleteEntireSeries: Boolean = false) {
        viewModelScope.launch {
            if (deleteEntireSeries && !orderId.isNullOrEmpty()) {
                val orderPrefix = orderId.substringBefore('.')
                repository.softDeleteOrderSeries(orderPrefix)
            } else {
                repository.softDeleteTransaction(id)
            }
            closeBottomSheet()
            refreshSaldo()
        }
    }

    private suspend fun loadZwecke() {
        _zweckeList.value = repository.getAllZwecke()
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
