package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.util.ContractReminderMetadata
import com.example.easylife.data.util.ContractReminderPrefs
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.FixedCostsCalculator
import com.example.easylife.data.util.FixedCostsFilter
import com.example.easylife.data.util.FixedCostsSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

data class FixedCostsUiState(
    val isLoading: Boolean = true,
    val summary: FixedCostsSummary? = null,
    val selectedFilter: FixedCostsFilter = FixedCostsFilter.ALL,
    val reminders: Map<String, ContractReminderMetadata> = emptyMap()
)

class FixedCostsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(FixedCostsUiState())
    val uiState: StateFlow<FixedCostsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadFixedCosts()
    }

    fun loadFixedCosts() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val existing = _uiState.value.summary
            if (existing == null) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            val (summary, reminders) = withContext(Dispatchers.IO) {
                val dao = EasyLifeDatabase.getDatabase(appContext).transaktionDao()
                val recurring = dao.getActiveRecurringTransactions()
                val todayCutoff = DateTimeUtils.getTodayEndTicks()
                val saldo = dao.getSaldoValues(todayCutoff).mainSaldo ?: 0.0
                val calc = FixedCostsCalculator.calculate(
                    recurringTransactions = recurring,
                    currentMainSaldo = saldo
                )
                val rem = ContractReminderPrefs.loadAll(appContext)
                calc to rem
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                summary = summary,
                reminders = reminders
            )
        }
    }

    fun setFilter(filter: FixedCostsFilter) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
    }

    fun saveReminder(orderPrefix: String, cancelDateText: String, note: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                ContractReminderPrefs.upsert(
                    appContext,
                    ContractReminderMetadata(orderPrefix, cancelDateText, note)
                )
                ContractReminderPrefs.loadAll(appContext)
            }
            _uiState.value = _uiState.value.copy(reminders = updated)
        }
    }

    fun removeReminder(orderPrefix: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                ContractReminderPrefs.remove(appContext, orderPrefix)
                ContractReminderPrefs.loadAll(appContext)
            }
            _uiState.value = _uiState.value.copy(reminders = updated)
        }
    }
}
