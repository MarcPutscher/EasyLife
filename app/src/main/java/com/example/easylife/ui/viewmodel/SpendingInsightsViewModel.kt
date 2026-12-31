package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.util.InsightsPeriodMode
import com.example.easylife.data.util.SpendingInsightsCalculator
import com.example.easylife.data.util.SpendingInsightsResult
import com.example.easylife.ui.components.TransactionIconCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class SpendingInsightsUiState(
    val isLoading: Boolean = true,
    val periodMode: InsightsPeriodMode = InsightsPeriodMode.CURRENT_MONTH,
    val result: SpendingInsightsResult? = null
)

class SpendingInsightsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(SpendingInsightsUiState())
    val uiState: StateFlow<SpendingInsightsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadInsights(InsightsPeriodMode.CURRENT_MONTH)
    }

    fun selectPeriod(mode: InsightsPeriodMode) {
        _uiState.value = _uiState.value.copy(periodMode = mode)
        loadInsights(mode)
    }

    fun loadInsights(mode: InsightsPeriodMode = _uiState.value.periodMode) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_uiState.value.result == null) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            val calculated = withContext(Dispatchers.IO) {
                val dao = EasyLifeDatabase.getDatabase(appContext).transaktionDao()
                val nowMs = System.currentTimeMillis()
                val (startTicks, endTicks) = SpendingInsightsCalculator.periodRangeTicks(mode, nowMs)
                val (baseStart, baseEnd) = SpendingInsightsCalculator.baselineSixMonthsTicks(nowMs)

                val periodTxs = dao.getBalanceTransactionsInRange(startTicks, endTicks)
                val baselineTxs = dao.getBalanceTransactionsInRange(baseStart, baseEnd)

                val divisor = when (mode) {
                    InsightsPeriodMode.CURRENT_MONTH, InsightsPeriodMode.LAST_MONTH -> 1.0
                    InsightsPeriodMode.LAST_6_MONTHS -> 6.0
                    InsightsPeriodMode.CURRENT_YEAR -> (Calendar.getInstance().get(Calendar.MONTH) + 1).toDouble()
                }
                SpendingInsightsCalculator.calculate(
                    periodTransactions = periodTxs,
                    baselineSixMonthTransactions = baselineTxs,
                    brandDisplayNameLookup = { type ->
                        TransactionIconCatalog.findByKey(type.key)?.label
                    },
                    periodMonthDivisor = divisor
                )
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                periodMode = mode,
                result = calculated
            )
        }
    }
}
