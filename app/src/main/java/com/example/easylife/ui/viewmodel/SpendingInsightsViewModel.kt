package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.CategoryTimelineForecast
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
    val result: SpendingInsightsResult? = null,
    val selectedTrendZweck: String? = null,
    val preferMonthlyInSingleMonth: Boolean = true,
    val timelineForecast: CategoryTimelineForecast? = null
)

class SpendingInsightsViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(SpendingInsightsUiState())
    val uiState: StateFlow<SpendingInsightsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var cachedPeriodTxs: List<TransaktionEntity> = emptyList()
    private var cachedBaselineTxs: List<TransaktionEntity> = emptyList()
    private var cachedNowMs: Long = System.currentTimeMillis()

    init {
        loadInsights(InsightsPeriodMode.CURRENT_MONTH)
    }

    fun selectPeriod(mode: InsightsPeriodMode) {
        _uiState.value = _uiState.value.copy(periodMode = mode)
        loadInsights(mode)
    }

    fun selectTrendZweck(zweck: String?) {
        val current = _uiState.value
        val forecast = computeForecast(
            mode = current.periodMode,
            zweck = zweck,
            preferMonthly = current.preferMonthlyInSingleMonth
        )
        _uiState.value = current.copy(
            selectedTrendZweck = zweck,
            timelineForecast = forecast
        )
    }

    fun setPreferMonthlyInSingleMonth(preferMonthly: Boolean) {
        val current = _uiState.value
        val forecast = computeForecast(
            mode = current.periodMode,
            zweck = current.selectedTrendZweck,
            preferMonthly = preferMonthly
        )
        _uiState.value = current.copy(
            preferMonthlyInSingleMonth = preferMonthly,
            timelineForecast = forecast
        )
    }

    fun buildForecastForZweck(zweck: String): CategoryTimelineForecast {
        val current = _uiState.value
        return computeForecast(
            mode = current.periodMode,
            zweck = zweck,
            preferMonthly = current.preferMonthlyInSingleMonth
        )
    }

    private fun computeForecast(
        mode: InsightsPeriodMode,
        zweck: String?,
        preferMonthly: Boolean
    ): CategoryTimelineForecast {
        return SpendingInsightsCalculator.buildCategoryTimelineForecast(
            periodMode = mode,
            periodTransactions = cachedPeriodTxs,
            baselineSixMonthTransactions = cachedBaselineTxs,
            selectedZweck = zweck,
            preferMonthlyInSingleMonth = preferMonthly,
            forecastSteps = 2,
            nowMillis = cachedNowMs
        )
    }

    fun loadInsights(mode: InsightsPeriodMode = _uiState.value.periodMode) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_uiState.value.result == null) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            val loaded = withContext(Dispatchers.IO) {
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
                val calc = SpendingInsightsCalculator.calculate(
                    periodTransactions = periodTxs,
                    baselineSixMonthTransactions = baselineTxs,
                    brandDisplayNameLookup = { type ->
                        TransactionIconCatalog.findByKey(type.key)?.label
                    },
                    periodMonthDivisor = divisor
                )
                Triple(calc, periodTxs to baselineTxs, nowMs)
            }

            val (calculated, txPair, nowMs) = loaded
            cachedPeriodTxs = txPair.first
            cachedBaselineTxs = txPair.second
            cachedNowMs = nowMs

            val keepZweck = _uiState.value.selectedTrendZweck?.takeIf { z ->
                calculated.availableExpenseZwecke.any { it.equals(z, ignoreCase = true) }
            }
            val forecast = computeForecast(
                mode = mode,
                zweck = keepZweck,
                preferMonthly = _uiState.value.preferMonthlyInSingleMonth
            )

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                periodMode = mode,
                result = calculated,
                selectedTrendZweck = keepZweck,
                timelineForecast = forecast
            )
        }
    }
}
