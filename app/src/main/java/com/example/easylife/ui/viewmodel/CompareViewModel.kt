package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.util.BalanceBucket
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

data class CompareDrilldownState(
    val title: String,
    val row: CompareMetricRow,
    val selectedZweckFilter: String? = null,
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
    val drilldown: CompareDrilldownState? = null,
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

    private val database = EasyLifeDatabase.getDatabase(application)
    private val transaktionDao = database.transaktionDao()
    private val balanceProfileRepository = BalanceProfileRepository(application, database)

    private val _uiState = MutableStateFlow(CompareUiState())
    val uiState: StateFlow<CompareUiState> = _uiState.asStateFlow()

    init {
        loadComparison()
    }

    fun loadComparison() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val state = _uiState.value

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

            if (activeProfile == null) {
                _uiState.value = state.copy(
                    availableYears = years,
                    profiles = allProfiles,
                    activeProfile = null,
                    needsProfileCreation = true,
                    unassignedReasonsCount = changeCheck.unassignedReasons.size,
                    compareResult = null,
                    monthlyTrend = emptyList(),
                    drilldown = null,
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

            _uiState.value = state.copy(
                availableYears = years,
                profiles = allProfiles,
                activeProfile = activeProfile,
                needsProfileCreation = false,
                unassignedReasonsCount = changeCheck.unassignedReasons.size,
                compareResult = compResult,
                monthlyTrend = trendList,
                drilldown = null,
                isLoading = false
            )
        }
    }

    fun openDrilldown(row: CompareMetricRow, initialZweckFilter: String? = null) {
        val state = _uiState.value
        val profile = state.activeProfile ?: return
        val allowedZwecke = resolveZweckeForRow(profile, row)

        _uiState.value = state.copy(
            drilldown = CompareDrilldownState(
                title = initialZweckFilter ?: row.title,
                row = row,
                selectedZweckFilter = initialZweckFilter,
                isLoading = true
            )
        )

        viewModelScope.launch {
            val (txA, txB) = withContext(Dispatchers.IO) {
                val (startA, endA) = DateTimeUtils.periodBoundsTicks(state.periodA.year, state.periodA.monthZeroBased)
                val (startB, endB) = DateTimeUtils.periodBoundsTicks(state.periodB.year, state.periodB.monthZeroBased)

                val allA = transaktionDao.getBalanceTransactionsInRange(startA, endA)
                val allB = transaktionDao.getBalanceTransactionsInRange(startB, endB)

                val filteredA = allA.filter { tx -> tx.zweck != null && tx.zweck in allowedZwecke }
                val filteredB = allB.filter { tx -> tx.zweck != null && tx.zweck in allowedZwecke }
                Pair(filteredA, filteredB)
            }

            val currentDrilldown = _uiState.value.drilldown
            if (currentDrilldown != null && currentDrilldown.row.title == row.title) {
                _uiState.value = _uiState.value.copy(
                    drilldown = currentDrilldown.copy(
                        transactionsPeriodA = txA,
                        transactionsPeriodB = txB,
                        isLoading = false
                    )
                )
            }
        }
    }

    fun selectDrilldownZweckFilter(zweckName: String?) {
        val current = _uiState.value.drilldown ?: return
        _uiState.value = _uiState.value.copy(
            drilldown = current.copy(
                title = zweckName ?: current.row.title,
                selectedZweckFilter = zweckName
            )
        )
    }

    fun closeDrilldown() {
        _uiState.value = _uiState.value.copy(drilldown = null)
    }

    private fun resolveZweckeForRow(profile: Balanceprofile, row: CompareMetricRow): Set<String> {
        row.bucket?.let { bucket ->
            return profile.reasonsForBucket(bucket).toSet()
        }
        return when (row.title) {
            "Rest Konto" -> (profile.reasonsForBucket(BalanceBucket.OUTCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.INCOME_ACCOUNT)).toSet()
            "Rest Bar" -> (profile.reasonsForBucket(BalanceBucket.OUTCOME_CASH) +
                profile.reasonsForBucket(BalanceBucket.INCOME_CASH)).toSet()
            "Rest Briefumschlag" -> (profile.reasonsForBucket(BalanceBucket.LETTER_OUTCOME) +
                profile.reasonsForBucket(BalanceBucket.LETTER_INCOME)).toSet()
            else -> (profile.reasonsForBucket(BalanceBucket.OUTCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.INCOME_ACCOUNT) +
                profile.reasonsForBucket(BalanceBucket.OUTCOME_CASH) +
                profile.reasonsForBucket(BalanceBucket.INCOME_CASH)).toSet()
        }
    }

    fun setPeriodA(period: ComparePeriod) {
        _uiState.value = _uiState.value.copy(periodA = period)
        loadComparison()
    }

    fun setPeriodB(period: ComparePeriod) {
        _uiState.value = _uiState.value.copy(periodB = period)
        loadComparison()
    }

    fun setTrendYear(year: Int) {
        _uiState.value = _uiState.value.copy(trendYear = year)
        loadComparison()
    }

    fun toggleSwitchDirection() {
        _uiState.value = _uiState.value.copy(isSwitched = !_uiState.value.isSwitched)
        loadComparison()
    }

    fun selectProfile(profileId: Int) {
        balanceProfileRepository.setSelectedProfileId(profileId)
        loadComparison()
    }
}
