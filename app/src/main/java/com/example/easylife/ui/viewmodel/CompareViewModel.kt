package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.CompareCalculator
import com.example.easylife.data.util.CompareMetricRow
import com.example.easylife.data.util.ComparePeriod
import com.example.easylife.data.util.CompareResult
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.MonthlyTrendPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class CompareInlineDrilldownState(
    val categoryTitle: String,
    val selectedZweckName: String? = null,
    val selectedPeriodSlot: Int = 0, // 0 = Period A, 1 = Period B
    val transactionsPeriodA: List<TransaktionEntity> = emptyList(),
    val transactionsPeriodB: List<TransaktionEntity> = emptyList(),
    val isLoading: Boolean = false
)

data class CompareUiState(
    val periodA: ComparePeriod = defaultCurrentPeriod(),
    val periodB: ComparePeriod = defaultPreviousPeriod(),
    val trendYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val availableYears: List<Int> = listOf(Calendar.getInstance().get(Calendar.YEAR)),
    val isSwitched: Boolean = false,
    val profiles: List<Balanceprofile> = emptyList(),
    val activeProfile: Balanceprofile? = null,
    val needsProfileCreation: Boolean = false,
    val unassignedReasonsCount: Int = 0,
    val compareResult: CompareResult? = null,
    val monthlyTrend: List<MonthlyTrendPoint> = emptyList(),
    val inlineDrilldown: CompareInlineDrilldownState? = null,
    val isLoading: Boolean = true
)

private fun defaultCurrentPeriod(): ComparePeriod {
    val now = Calendar.getInstance()
    return ComparePeriod(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
}

private fun defaultPreviousPeriod(): ComparePeriod {
    val prev = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
    return ComparePeriod(prev.get(Calendar.YEAR), prev.get(Calendar.MONTH))
}

class CompareViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database: EasyLifeDatabase
        get() = EasyLifeDatabase.getDatabase(appContext)
    private val transaktionDao
        get() = database.transaktionDao()
    private val balanceProfileRepository
        get() = BalanceProfileRepository(appContext, database)

    private val _uiState = MutableStateFlow(CompareUiState())
    val uiState: StateFlow<CompareUiState> = _uiState.asStateFlow()

    private var loadJob: kotlinx.coroutines.Job? = null
    private var hasLoadedOnce = false
    private var lastLoadTimestampMs = 0L

    init {
        loadComparison(force = true)
    }

    fun loadComparison(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && lastLoadTimestampMs > 0L && (now - lastLoadTimestampMs) < 350L) return
        lastLoadTimestampMs = now

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val state = _uiState.value
            // Bei Tab-Wechsel alte Daten sofort anzeigen und lautlos im Hintergrund aktualisieren
            if (!hasLoadedOnce && state.compareResult == null) {
                _uiState.value = state.copy(isLoading = true)
            }

            val (years, changeCheck, allProfiles) = withContext(Dispatchers.IO) {
                val range = transaktionDao.getBalanceDateRange()
                val nowYear = Calendar.getInstance().get(Calendar.YEAR)
                val computedYears = if (range.minTicks != null && range.maxTicks != null && range.minTicks > 0 && range.maxTicks >= range.minTicks) {
                    val minCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(range.minTicks) }
                    val maxCal = Calendar.getInstance().apply { time = DateTimeUtils.ticksToDate(range.maxTicks) }
                    val minY = minOf(minCal.get(Calendar.YEAR), nowYear)
                    val maxY = maxOf(maxCal.get(Calendar.YEAR), nowYear)
                    (minY..maxY).toList()
                } else {
                    listOf(nowYear)
                }
                Triple(computedYears, balanceProfileRepository.checkForChanges(), balanceProfileRepository.getAllProfiles())
            }
            val activeProfile = changeCheck.activeProfile

            if (activeProfile == null) {
                _uiState.value = state.copy(
                    availableYears = years,
                    profiles = allProfiles,
                    activeProfile = null,
                    needsProfileCreation = true,
                    unassignedReasonsCount = changeCheck.unassignedReasons.size,
                    compareResult = null,
                    monthlyTrend = emptyList(),
                    inlineDrilldown = null,
                    isLoading = false
                )
                return@launch
            }

            val (compResult, trendList) = withContext(Dispatchers.IO) {
                val (startA, endA) = DateTimeUtils.periodBoundsTicks(state.periodA.year, state.periodA.monthZeroBased)
                val (startB, endB) = DateTimeUtils.periodBoundsTicks(state.periodB.year, state.periodB.monthZeroBased)

                val aggA = transaktionDao.getBalanceAggregatesInRange(startA, endA)
                val aggB = transaktionDao.getBalanceAggregatesInRange(startB, endB)

                val calcA = BalanceCalculator.calculate(activeProfile, aggA)
                val calcB = BalanceCalculator.calculate(activeProfile, aggB)
                val compared = CompareCalculator.compare(
                    periodA = state.periodA,
                    resultA = calcA,
                    periodB = state.periodB,
                    resultB = calcB,
                    isSwitched = state.isSwitched
                )

                val trend = (0..11).map { monthIdx ->
                    val (mStart, mEnd) = DateTimeUtils.periodBoundsTicks(state.trendYear, monthIdx)
                    val mAgg = transaktionDao.getBalanceAggregatesInRange(mStart, mEnd)
                    val mCalc = BalanceCalculator.calculate(activeProfile, mAgg)
                    CompareCalculator.toMonthlyTrendPoint(monthIdx, mCalc)
                }

                Pair(compared, trend)
            }

            hasLoadedOnce = true
            _uiState.value = state.copy(
                availableYears = years,
                profiles = allProfiles,
                activeProfile = activeProfile,
                needsProfileCreation = false,
                unassignedReasonsCount = changeCheck.unassignedReasons.size,
                compareResult = compResult,
                monthlyTrend = trendList,
                inlineDrilldown = null,
                isLoading = false
            )
        }
    }

    /**
     * Stufe 1: Klappt den visuellen Zweck-Vergleich einer Bilanz-Kategorie auf/zu
     * und lädt einmalig die zugehörigen Einzeltransaktionen beider Zeiträume.
     */
    fun toggleCategoryExpand(row: CompareMetricRow) {
        val state = _uiState.value
        val current = state.inlineDrilldown
        if (current != null && current.categoryTitle == row.title) {
            _uiState.value = state.copy(inlineDrilldown = null)
            return
        }

        val profile = state.activeProfile ?: return
        val allowedZwecke = CompareCalculator.resolveNormalizedZweckeForRow(profile, row)

        _uiState.value = state.copy(
            inlineDrilldown = CompareInlineDrilldownState(
                categoryTitle = row.title,
                selectedZweckName = null,
                selectedPeriodSlot = 0,
                isLoading = true
            )
        )

        viewModelScope.launch {
            val (txA, txB) = withContext(Dispatchers.IO) {
                val (startA, endA) = DateTimeUtils.periodBoundsTicks(state.periodA.year, state.periodA.monthZeroBased)
                val (startB, endB) = DateTimeUtils.periodBoundsTicks(state.periodB.year, state.periodB.monthZeroBased)

                val allA = transaktionDao.getBalanceTransactionsInRange(startA, endA)
                val allB = transaktionDao.getBalanceTransactionsInRange(startB, endB)

                val filteredA = allA.filter { tx ->
                    val norm = CompareCalculator.normalizeZweckName(tx.zweck)
                    norm.isNotEmpty() && allowedZwecke.any { it.equals(norm, ignoreCase = true) }
                }
                val filteredB = allB.filter { tx ->
                    val norm = CompareCalculator.normalizeZweckName(tx.zweck)
                    norm.isNotEmpty() && allowedZwecke.any { it.equals(norm, ignoreCase = true) }
                }
                Pair(filteredA, filteredB)
            }

            val latest = _uiState.value.inlineDrilldown
            if (latest != null && latest.categoryTitle == row.title) {
                val preferredSlot = if (txA.isEmpty() && txB.isNotEmpty()) 1 else latest.selectedPeriodSlot
                _uiState.value = _uiState.value.copy(
                    inlineDrilldown = latest.copy(
                        selectedPeriodSlot = preferredSlot,
                        transactionsPeriodA = txA,
                        transactionsPeriodB = txB,
                        isLoading = false
                    )
                )
            }
        }
    }

    /**
     * Stufe 2: Klappt die Einzeltransaktionen für einen einzelnen Zweck direkt darunter auf/zu.
     */
    fun toggleZweckExpand(zweckName: String) {
        val current = _uiState.value.inlineDrilldown ?: return
        val normalized = CompareCalculator.normalizeZweckName(zweckName)
        val nextZweck = if (current.selectedZweckName.equals(normalized, ignoreCase = true)) {
            null
        } else {
            normalized
        }
        _uiState.value = _uiState.value.copy(
            inlineDrilldown = current.copy(selectedZweckName = nextZweck)
        )
    }

    fun selectDrilldownPeriodSlot(slot: Int) {
        val current = _uiState.value.inlineDrilldown ?: return
        _uiState.value = _uiState.value.copy(
            inlineDrilldown = current.copy(selectedPeriodSlot = slot.coerceIn(0, 1))
        )
    }

    fun setPeriodA(period: ComparePeriod) {
        _uiState.value = _uiState.value.copy(periodA = period)
        loadComparison(force = true)
    }

    fun setPeriodB(period: ComparePeriod) {
        _uiState.value = _uiState.value.copy(periodB = period)
        loadComparison(force = true)
    }

    fun setTrendYear(year: Int) {
        _uiState.value = _uiState.value.copy(trendYear = year)
        loadComparison(force = true)
    }

    fun toggleSwitchDirection() {
        _uiState.value = _uiState.value.copy(isSwitched = !_uiState.value.isSwitched)
        loadComparison(force = true)
    }

    fun selectProfile(profileId: Int) {
        balanceProfileRepository.setSelectedProfileId(profileId)
        loadComparison(force = true)
    }
}
