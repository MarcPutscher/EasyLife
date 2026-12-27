package com.example.easylife.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.repository.BalanceProfileRepository
import com.example.easylife.data.util.BalanceCalculationResult
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.DateTimeUtils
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

    private val database = EasyLifeDatabase.getDatabase(application)
    private val transaktionDao = database.transaktionDao()
    private val balanceProfileRepository = BalanceProfileRepository(application, database)

    private val _uiState = MutableStateFlow(BalanceUiState())
    val uiState: StateFlow<BalanceUiState> = _uiState.asStateFlow()

    init {
        loadBalance()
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

            val calculation = if (activeProfile != null) {
                withContext(Dispatchers.IO) {
                    val (startTicks, endTicks) = DateTimeUtils.periodBoundsTicks(
                        current.selectedYear,
                        current.selectedMonthZeroBased
                    )
                    val aggregates = transaktionDao.getBalanceAggregatesInRange(startTicks, endTicks)
                    BalanceCalculator.calculate(activeProfile, aggregates)
                }
            } else {
                null
            }

            _uiState.value = _uiState.value.copy(
                availableYears = years,
                profiles = allProfiles,
                activeProfile = activeProfile,
                unassignedReasonsCount = changeCheck.unassignedReasons.size,
                needsProfileCreation = changeCheck.needsProfileCreation,
                result = calculation,
                expandedZweck = null,
                expandedZweckDetails = emptyList(),
                isLoading = false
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
