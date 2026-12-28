package com.example.easylife.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.util.BalanceCalculationResult
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.BalancePdfExporter
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.BalanceZweckItem
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.SeriesDirtyFieldUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class BalanceUiState(
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonthZeroBased: Int? = Calendar.getInstance().get(Calendar.MONTH), // null = gesamtes Jahr
    val availableYears: List<Int> = listOf(Calendar.getInstance().get(Calendar.YEAR)),
    val profiles: List<Balanceprofile> = emptyList(),
    val activeProfile: Balanceprofile? = null,
    val unassignedReasonsCount: Int = 0,
    val needsProfileCreation: Boolean = false,
    val result: BalanceCalculationResult? = null,
    val expandedZweck: String? = null,
    val expandedZweckDetails: List<TransaktionEntity> = emptyList(),
    val isChartsMode: Boolean = false,
    val chart1Items: List<BalanceZweckItem> = emptyList(),
    val availableChartReasons: List<String> = emptyList(),
    val selectedChartReason: String? = null,
    val chart2Transactions: List<TransaktionEntity> = emptyList(),
    val chart2Sum: Double = 0.0,
    val statusMessage: String? = null,
    val isLoading: Boolean = true
) {
    val periodTitle: String
        get() = if (selectedMonthZeroBased != null) {
            "${DateTimeUtils.GERMAN_MONTH_NAMES[selectedMonthZeroBased]} $selectedYear"
        } else {
            "Gesamtjahr $selectedYear"
        }
}

class BalanceViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database: EasyLifeDatabase
        get() = EasyLifeDatabase.getDatabase(appContext)
    private val transaktionDao
        get() = database.transaktionDao()
    private val balanceProfileRepository
        get() = BalanceProfileRepository(appContext, database)
    private val prefs = appContext.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        BalanceUiState(
            isChartsMode = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_CHART, false)
        )
    )
    val uiState: StateFlow<BalanceUiState> = _uiState.asStateFlow()

    init {
        loadBalance()
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun loadBalance() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val current = _uiState.value

            val years = withContext(Dispatchers.IO) {
                val range = transaktionDao.getBalanceDateRange()
                val nowYear = Calendar.getInstance().get(Calendar.YEAR)
                if (range.minTicks != null && range.maxTicks != null && range.minTicks > 0 && range.maxTicks >= range.minTicks) {
                    val minCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(range.minTicks) }
                    val maxCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(range.maxTicks) }
                    val minY = minOf(minCal.get(Calendar.YEAR), nowYear)
                    val maxY = maxOf(maxCal.get(Calendar.YEAR), nowYear)
                    (minY..maxY).toList().reversed()
                } else {
                    listOf(nowYear)
                }
            }

            val changeCheck = balanceProfileRepository.checkForChanges()
            val allProfiles = balanceProfileRepository.getAllProfiles()
            val activeProfile = changeCheck.activeProfile

            val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(
                current.selectedYear,
                current.selectedMonthZeroBased
            )

            val calculation = if (activeProfile != null) {
                withContext(Dispatchers.IO) {
                    val aggregates = transaktionDao.getBalanceAggregatesInRange(startTicks, endTicks)
                    BalanceCalculator.calculate(activeProfile, aggregates)
                }
            } else {
                null
            }

            val chart1 = if (calculation != null) {
                listOf(
                    calculation.outcomeAccount,
                    calculation.incomeAccount,
                    calculation.outcomeCash,
                    calculation.incomeCash,
                    calculation.letterOutcome,
                    calculation.letterIncome
                ).flatMap { it.items }
            } else {
                emptyList()
            }

            val reasonNames = chart1.map { it.zweckName }.distinct()
            val selectedReason = when {
                current.selectedChartReason != null && reasonNames.contains(current.selectedChartReason) -> current.selectedChartReason
                else -> reasonNames.firstOrNull()
            }

            val chart2Tx = if (selectedReason != null) {
                withContext(Dispatchers.IO) {
                    transaktionDao.getBalanceTransactionsForZweckInRange(selectedReason, startTicks, endTicks)
                }
            } else {
                emptyList()
            }
            val chart2Sum = chart2Tx.sumOf { SeriesDirtyFieldUpdater.parseGermanAmount(it.betrag) ?: 0.0 }

            _uiState.value = _uiState.value.copy(
                availableYears = years,
                profiles = allProfiles,
                activeProfile = activeProfile,
                unassignedReasonsCount = changeCheck.unassignedReasons.size,
                needsProfileCreation = changeCheck.needsProfileCreation,
                result = calculation,
                expandedZweck = null,
                expandedZweckDetails = emptyList(),
                chart1Items = chart1,
                availableChartReasons = reasonNames,
                selectedChartReason = selectedReason,
                chart2Transactions = chart2Tx,
                chart2Sum = chart2Sum,
                isLoading = false
            )
        }
    }

    fun toggleChartsMode() {
        val calc = _uiState.value.result
        if (calc == null || calc.isEmpty) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "Es kann kein Diagramm erstellt werden, wenn die Bilanz leer ist."
            )
            return
        }
        _uiState.value = _uiState.value.copy(isChartsMode = !_uiState.value.isChartsMode)
    }

    fun selectChartReason(reason: String) {
        val current = _uiState.value
        viewModelScope.launch {
            val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(
                current.selectedYear,
                current.selectedMonthZeroBased
            )
            val txList = withContext(Dispatchers.IO) {
                transaktionDao.getBalanceTransactionsForZweckInRange(reason, startTicks, endTicks)
            }
            val sum = txList.sumOf { SeriesDirtyFieldUpdater.parseGermanAmount(it.betrag) ?: 0.0 }
            _uiState.value = _uiState.value.copy(
                selectedChartReason = reason,
                chart2Transactions = txList,
                chart2Sum = sum
            )
        }
    }

    fun exportPdfToUri(uri: Uri) {
        val current = _uiState.value
        val calc = current.result
        if (calc == null || calc.isEmpty) {
            _uiState.value = current.copy(
                statusMessage = "Es kann keine PDF erstellt werden, wenn die Bilanz leer ist."
            )
            return
        }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                BalancePdfExporter.exportToUri(appContext, uri, current.periodTitle, calc)
            }
            _uiState.value = _uiState.value.copy(
                statusMessage = if (ok) {
                    "Bilanz-PDF erfolgreich gespeichert."
                } else {
                    "PDF-Export fehlgeschlagen."
                }
            )
        }
    }

    fun selectYear(year: Int) {
        _uiState.value = _uiState.value.copy(selectedYear = year)
        loadBalance()
    }

    fun selectMonth(monthZeroBased: Int?) {
        _uiState.value = _uiState.value.copy(selectedMonthZeroBased = monthZeroBased)
        loadBalance()
    }

    fun shiftPeriod(delta: Int) {
        val current = _uiState.value
        val month = current.selectedMonthZeroBased
        if (month == null) {
            selectYear(current.selectedYear + delta)
        } else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, current.selectedYear)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, delta)
            }
            _uiState.value = current.copy(
                selectedYear = cal.get(Calendar.YEAR),
                selectedMonthZeroBased = cal.get(Calendar.MONTH)
            )
            loadBalance()
        }
    }

    fun selectProfile(profileId: Int) {
        balanceProfileRepository.setSelectedProfileId(profileId)
        loadBalance()
    }

    fun toggleZweckDetails(zweckName: String) {
        val current = _uiState.value
        if (current.expandedZweck == zweckName) {
            _uiState.value = current.copy(expandedZweck = null, expandedZweckDetails = emptyList())
            return
        }
        viewModelScope.launch {
            val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(
                current.selectedYear,
                current.selectedMonthZeroBased
            )
            val details = withContext(Dispatchers.IO) {
                transaktionDao.getBalanceTransactionsForZweckInRange(zweckName, startTicks, endTicks)
            }
            _uiState.value = _uiState.value.copy(
                expandedZweck = zweckName,
                expandedZweckDetails = details
            )
        }
    }
}
