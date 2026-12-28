package com.example.easylife.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.DatabaseBackupHelper
import com.example.easylife.data.util.DatabaseDataChecker
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.GroupingMode
import com.example.easylife.data.util.HomeViewPeriod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AccountFilter(val code: Int, val label: String) {
    ALL(0, "Alle"),
    MAIN(1, "Hauptkonto"),
    LETTER(2, "Briefumschlag")
}

data class SaldoUiState(
    val mainSaldo: Double = 0.0,
    val letterSaldo: Double = 0.0,
    val isLetterSaldoVisible: Boolean = false,
    val saldoDateText: String = "Stand bis heute",
    val isCustomSaldoDate: Boolean = false,
    val saldoDateMillis: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransaktionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository: TransaktionRepository
        get() = TransaktionRepository(EasyLifeDatabase.getDatabase(appContext))
    private val budgetRepository: com.example.easylife.data.repository.BudgetRepository
        get() = com.example.easylife.data.repository.BudgetRepository(EasyLifeDatabase.getDatabase(appContext))
    private val prefs = appContext.getSharedPreferences(BalanceProfilePreferences.PREFS_NAME, Context.MODE_PRIVATE)

    val searchQuery = MutableStateFlow("")
    val selectedAccountFilter = MutableStateFlow(AccountFilter.ALL)
    val viewPeriod = MutableStateFlow<HomeViewPeriod>(HomeViewPeriod.currentMonth())
    val groupingMode = MutableStateFlow(GroupingMode.BY_DATE)
    val searchFilterConfig = MutableStateFlow(com.example.easylife.data.util.SearchFilterConfig.loadFrom(prefs))
    val showMoreDetails = MutableStateFlow(prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, false))
    val availableYears = MutableStateFlow(listOf(Calendar.getInstance().get(Calendar.YEAR)))

    private val isLetterSaldoVisible = MutableStateFlow(false)
    private val selectedSaldoDate = MutableStateFlow(loadInitialSaldoDate())

    private val _saldoUiState = MutableStateFlow(SaldoUiState())
    val saldoUiState: StateFlow<SaldoUiState> = _saldoUiState.asStateFlow()

    private val _zweckeList = MutableStateFlow<List<ZweckEntity>>(emptyList())
    val zweckeList: StateFlow<List<ZweckEntity>> = _zweckeList.asStateFlow()

    private val _budgets = MutableStateFlow<List<com.example.easylife.data.util.EvaluatedBudget>>(emptyList())
    val budgets: StateFlow<List<com.example.easylife.data.util.EvaluatedBudget>> = _budgets.asStateFlow()

    private val _calculatorState = MutableStateFlow(com.example.easylife.data.util.CalculatorUiState())
    val calculatorState: StateFlow<com.example.easylife.data.util.CalculatorUiState> = _calculatorState.asStateFlow()

    val isBottomSheetOpen = MutableStateFlow(false)
    val editingTransaction = MutableStateFlow<TransaktionWithZweck?>(null)

    val showSeriesActionSheet = MutableStateFlow(false)
    val selectedSeriesItem = MutableStateFlow<TransaktionWithZweck?>(null)
    val isFirstOrOnlyInSeries = MutableStateFlow(true)
    val editMode = MutableStateFlow(1) // 1 = Single, 2 = Entire Series, 3 = From Here Onwards
    val showTimespaneDialog = MutableStateFlow(false)

    val suggestions: Flow<List<com.example.easylife.data.entity.SuggestionEntity>>
    val transaktionenPager: Flow<PagingData<TransaktionWithZweck>>

    private data class QueryParams(
        val query: String,
        val accountFilter: AccountFilter,
        val period: HomeViewPeriod,
        val groupingMode: GroupingMode,
        val filterConfig: com.example.easylife.data.util.SearchFilterConfig
    )

    init {
        suggestions = EasyLifeDatabase.databaseVersion.flatMapLatest {
            repository.observeSuggestions()
        }

        val queryParamsFlow = combine(
            searchQuery,
            selectedAccountFilter,
            viewPeriod,
            groupingMode,
            searchFilterConfig
        ) { query, filter, period, grouping, filterCfg ->
            QueryParams(query, filter, period, grouping, filterCfg)
        }

        transaktionenPager = combine(
            queryParamsFlow,
            EasyLifeDatabase.databaseVersion
        ) { params, _ ->
            params
        }.flatMapLatest { params ->
            val (startTicks, endTicks) = params.period.toBoundsTicks()
            repository.getFilteredTransaktionenPager(
                searchQuery = if (params.query.isBlank()) null else params.query,
                accountFilter = params.accountFilter.code,
                startTicks = startTicks,
                endTicks = endTicks,
                sortByZweck = params.groupingMode == GroupingMode.BY_ZWECK,
                filterConfig = params.filterConfig
            )
        }.cachedIn(viewModelScope)

        viewModelScope.launch {
            EasyLifeDatabase.databaseVersion.collect { version ->
                val db = EasyLifeDatabase.getDatabase(appContext)
                if (version == 0) {
                    DatabaseDataChecker.runCheck(db)
                }
                refreshSaldo()
                loadZwecke()
                loadAvailableYears()
                refreshBudgets()
            }
        }
    }

    private fun loadInitialSaldoDate(): Date {
        val isChanged = prefs.getBoolean(KEY_IS_SALDO_DATE_CHANGED, false)
        val savedStr = prefs.getString(KEY_SALDO_DATE, null)
        if (isChanged && !savedStr.isNullOrBlank()) {
            try {
                val parsed = SimpleDateFormat("EEEE, d.M.yyyy", Locale.GERMAN).parse(savedStr)
                if (parsed != null) return parsed
            } catch (_: Exception) {
            }
        }
        return Date()
    }

    fun reloadPreferences() {
        showMoreDetails.value = prefs.getBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, false)
        searchFilterConfig.value = com.example.easylife.data.util.SearchFilterConfig.loadFrom(prefs)
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun updateSearchFilterConfig(config: com.example.easylife.data.util.SearchFilterConfig) {
        searchFilterConfig.value = config
        com.example.easylife.data.util.SearchFilterConfig.saveTo(prefs, config)
    }

    fun saveSearchSuggestion(term: String = searchQuery.value) {
        if (term.isBlank()) return
        viewModelScope.launch {
            repository.addSuggestion(term)
        }
    }

    fun deleteSearchSuggestion(id: Int) {
        viewModelScope.launch {
            repository.deleteSuggestion(id)
        }
    }

    fun toggleCalculatorMode() {
        _calculatorState.value = _calculatorState.value.copy(
            isEnabled = !_calculatorState.value.isEnabled
        )
    }

    fun calculatorAdd(tx: com.example.easylife.data.entity.TransaktionEntity) {
        _calculatorState.value = com.example.easylife.data.util.TransactionCalculator.add(_calculatorState.value, tx)
    }

    fun calculatorRemove(txId: Int) {
        _calculatorState.value = com.example.easylife.data.util.TransactionCalculator.remove(_calculatorState.value, txId)
    }

    fun calculatorRemoveLast() {
        _calculatorState.value = com.example.easylife.data.util.TransactionCalculator.removeLast(_calculatorState.value)
    }

    fun calculatorClear() {
        _calculatorState.value = com.example.easylife.data.util.TransactionCalculator.clear(_calculatorState.value)
    }

    fun onAccountFilterSelected(filter: AccountFilter) {
        selectedAccountFilter.value = filter
    }

    fun selectPeriod(period: HomeViewPeriod) {
        viewPeriod.value = period
        viewModelScope.launch { refreshBudgets() }
    }

    fun selectCurrentMonth() {
        selectPeriod(HomeViewPeriod.currentMonth())
    }

    fun shiftPeriod(delta: Int) {
        viewPeriod.value = viewPeriod.value.shift(delta)
        viewModelScope.launch { refreshBudgets() }
    }

    fun currentBudgetMonthYear(): Pair<Int, Int> {
        return when (val p = viewPeriod.value) {
            is HomeViewPeriod.Month -> Pair(p.year, p.monthZeroBased)
            is HomeViewPeriod.Year -> Pair(p.year, Calendar.getInstance().get(Calendar.MONTH))
            HomeViewPeriod.All -> {
                val now = Calendar.getInstance()
                Pair(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
            }
        }
    }

    fun currentBudgetMonthLabel(): String {
        val (y, m) = currentBudgetMonthYear()
        return "${DateTimeUtils.GERMAN_MONTH_NAMES[m]} $y"
    }

    suspend fun refreshBudgets() {
        val (y, m) = currentBudgetMonthYear()
        _budgets.value = budgetRepository.getEvaluatedBudgetsForMonth(y, m)
    }

    fun createBudget(name: String, goal: Double, excludedReasons: List<String>, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = budgetRepository.createBudget(name, goal, excludedReasons)
            refreshBudgets()
            onResult(res is com.example.easylife.data.repository.BudgetSaveResult.Success)
        }
    }

    fun updateBudget(existing: com.example.easylife.data.entity.BudgetEntity, goal: Double, excludedReasons: List<String>) {
        viewModelScope.launch {
            budgetRepository.updateBudget(existing, goal, excludedReasons)
            refreshBudgets()
        }
    }

    fun deleteBudget(id: Int) {
        viewModelScope.launch {
            budgetRepository.deleteBudget(id)
            refreshBudgets()
        }
    }

    fun setGroupingMode(mode: GroupingMode) {
        groupingMode.value = mode
    }

    fun toggleGroupingMode() {
        groupingMode.value = if (groupingMode.value == GroupingMode.BY_DATE) {
            GroupingMode.BY_ZWECK
        } else {
            GroupingMode.BY_DATE
        }
    }

    fun toggleMoreDetails() {
        val next = !showMoreDetails.value
        showMoreDetails.value = next
        prefs.edit().putBoolean(DatabaseBackupHelper.KEY_MORE_DETAIL_TRANSAKTION, next).apply()
    }

    fun setSaldoDate(date: Date) {
        selectedSaldoDate.value = date
        val formatted = DateTimeUtils.formatDatumanzeige(date)
        val isChanged = !DateTimeUtils.isSameCalendarDay(date, Date())
        prefs.edit()
            .putString(KEY_SALDO_DATE, formatted)
            .putBoolean(KEY_IS_SALDO_DATE_CHANGED, isChanged)
            .apply()
        viewModelScope.launch { refreshSaldo() }
    }

    fun resetSaldoDateToToday() {
        setSaldoDate(Date())
    }

    fun toggleLetterSaldoVisibility() {
        isLetterSaldoVisible.value = !isLetterSaldoVisible.value
        _saldoUiState.value = _saldoUiState.value.copy(
            isLetterSaldoVisible = isLetterSaldoVisible.value
        )
    }

    fun openCreateBottomSheet() {
        editingTransaction.value = null
        editMode.value = 1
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

    fun onTransactionClicked(item: TransaktionWithZweck) {
        val auftragsId = item.transaktion.auftragsId
        if (!auftragsId.isNullOrBlank()) {
            val orderPrefix = auftragsId.substringBefore('.')
            viewModelScope.launch {
                val seriesAll = repository.getActiveTransaktionenForOrder(orderPrefix)
                val seriesFromHere = seriesAll.filter { (it.datum ?: 0) >= (item.transaktion.datum ?: 0) }
                val isFirstOrOnly = (seriesAll.size == seriesFromHere.size)

                selectedSeriesItem.value = item
                isFirstOrOnlyInSeries.value = isFirstOrOnly
                showSeriesActionSheet.value = true
            }
        } else {
            editMode.value = 1
            openEditBottomSheet(item)
        }
    }

    fun selectEditMode(mode: Int) {
        showSeriesActionSheet.value = false
        editMode.value = mode
        val item = selectedSeriesItem.value
        if (item != null) {
            openEditBottomSheet(item)
        }
    }

    fun dismissSeriesActionSheet() {
        showSeriesActionSheet.value = false
    }

    fun selectTimespaneShift() {
        showSeriesActionSheet.value = false
        showTimespaneDialog.value = true
    }

    fun dismissTimespaneDialog() {
        showTimespaneDialog.value = false
    }

    fun executeTimespaneShift(timespanDays: Int) {
        val item = selectedSeriesItem.value
        if (item != null && !item.transaktion.auftragsId.isNullOrBlank()) {
            val prefix = item.transaktion.auftragsId!!.substringBefore('.')
            viewModelScope.launch {
                repository.shiftOrderSeriesByDays(prefix, timespanDays)
                showTimespaneDialog.value = false
                selectedSeriesItem.value = null
                refreshSaldo()
            }
        }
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
        speziell: String? = null,
        recurringCount: Int = 12,
        isBriefumschlag: Boolean = false,
        secondZweck: String? = null,
        zweckChanged: Boolean = true,
        amountChanged: Boolean = true,
        notizChanged: Boolean = true,
        briefumschlagChanged: Boolean = true,
        dateChanged: Boolean = true,
        scheduleChanged: Boolean = true,
        endDate: Date? = null,
        reviveSwitch: Boolean = false,
        balanceVisibility: Boolean = true,
        balanceVisibilityChanged: Boolean = false,
        keepBottomSheetOpen: Boolean = false,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val currentMode = editMode.value
            val currentItem = editingTransaction.value
            val orderIdPrefix = currentItem?.transaktion?.auftragsId?.substringBefore('.')

            if (id > 0 && currentMode == 2 && !orderIdPrefix.isNullOrEmpty()) {
                repository.editRecurringOrderEditId2(
                    orderIdPrefix = orderIdPrefix,
                    newZweck = zweck,
                    newAmount = amount,
                    newStartDate = date,
                    newNotiz = notiz,
                    newIntervalType = intervalType,
                    newSpeziell = speziell,
                    targetCount = recurringCount,
                    isBriefumschlag = isBriefumschlag,
                    zweckChanged = zweckChanged,
                    amountChanged = amountChanged,
                    notizChanged = notizChanged,
                    briefumschlagChanged = briefumschlagChanged,
                    reviveSwitch = reviveSwitch,
                    dateChanged = dateChanged,
                    scheduleChanged = scheduleChanged,
                    balanceVisibility = balanceVisibility,
                    balanceVisibilityChanged = balanceVisibilityChanged,
                    endDate = endDate
                )
            } else if (id > 0 && currentMode == 3 && !orderIdPrefix.isNullOrEmpty()) {
                repository.editRecurringOrderEditId3(
                    orderIdPrefix = orderIdPrefix,
                    fromTxId = id,
                    newZweck = zweck,
                    newAmount = amount,
                    newStartDate = date,
                    newNotiz = notiz,
                    newIntervalType = intervalType,
                    newSpeziell = speziell,
                    targetCount = recurringCount,
                    isBriefumschlag = isBriefumschlag,
                    zweckChanged = zweckChanged,
                    amountChanged = amountChanged,
                    notizChanged = notizChanged,
                    briefumschlagChanged = briefumschlagChanged,
                    dateChanged = dateChanged,
                    scheduleChanged = scheduleChanged,
                    balanceVisibility = balanceVisibility,
                    balanceVisibilityChanged = balanceVisibilityChanged,
                    endDate = endDate
                )
            } else if (isRecurring && id == 0) {
                val newOrderId = repository.createRecurringOrder(
                    zweck = zweck,
                    amount = amount,
                    startDate = date,
                    notiz = notiz,
                    intervalType = intervalType,
                    speziell = allgemeinOrSpeziell(intervalType, speziell),
                    count = recurringCount,
                    endDate = endDate,
                    saldoVisibility = !isBriefumschlag,
                    balanceVisibility = balanceVisibility
                )
                runCatching {
                    val db = EasyLifeDatabase.getDatabase(getApplication())
                    val series = db.transaktionDao().getActiveTransaktionenForOrder(newOrderId.toString())
                    val lastTicks = series.maxOfOrNull { it.datum ?: 0L }
                    val lastDate = if (lastTicks != null && lastTicks > 0L) {
                        DateTimeUtils.ticksToDate(lastTicks)
                    } else {
                        date
                    }
                    com.example.easylife.data.repository.NotificationRepository(getApplication(), db)
                        .registerAndScheduleForOrder(
                            orderId = newOrderId.toInt(),
                            zweck = zweck,
                            lastOccurrenceDate = lastDate,
                            amountStr = String.format(java.util.Locale.GERMANY, "%.2f", amount)
                        )
                }
            } else {
                val oldZweck = currentItem?.transaktion?.zweck
                repository.saveSingleTransaction(
                    id = id,
                    oldZweck = oldZweck,
                    zweck = zweck,
                    amount = amount,
                    date = date,
                    notiz = notiz,
                    saldoVisibility = !isBriefumschlag,
                    balanceVisibility = balanceVisibility,
                    secondZweck = secondZweck
                )
            }
            if (!keepBottomSheetOpen) {
                closeBottomSheet()
            }
            refreshSaldo()
            loadZwecke()
            onSaved?.invoke()
        }
    }

    private fun allgemeinOrSpeziell(intervalType: String, speziell: String?): String? {
        return speziell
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

    fun softDeleteOrderSeriesFromDate(orderIdPrefix: String, fromTicks: Long) {
        viewModelScope.launch {
            repository.softDeleteOrderSeries(orderIdPrefix.substringBefore('.'), fromTicks)
            closeBottomSheet()
            refreshSaldo()
        }
    }

    fun refreshAfterExternalChange() {
        viewModelScope.launch {
            loadZwecke()
            loadAvailableYears()
            refreshSaldo()
        }
    }

    private suspend fun loadZwecke() {
        _zweckeList.value = repository.getAllZwecke()
    }

    private suspend fun loadAvailableYears() {
        val (oldest, newest) = repository.getTransactionDateRange()
        val nowYear = Calendar.getInstance().get(Calendar.YEAR)
        val minY = oldest?.let { Calendar.getInstance().apply { time = it }.get(Calendar.YEAR) } ?: nowYear
        val maxY = newest?.let { Calendar.getInstance().apply { time = it }.get(Calendar.YEAR) } ?: nowYear
        val low = minOf(minY, nowYear)
        val high = maxOf(maxY, nowYear)
        availableYears.value = (low..high).toList().reversed()
    }

    private suspend fun refreshSaldo() {
        val targetDate = selectedSaldoDate.value
        val cutoffTicks = DateTimeUtils.dateEndOfDayTicks(targetDate)
        val saldoResult = repository.getSaldoValues(cutoffTicks)
        val isToday = DateTimeUtils.isSameCalendarDay(targetDate, Date())
        val label = if (isToday) {
            "Stand bis heute"
        } else {
            "Stand bis ${DateTimeUtils.formatDatumanzeige(targetDate)}"
        }
        _saldoUiState.value = SaldoUiState(
            mainSaldo = saldoResult.mainSaldo ?: 0.0,
            letterSaldo = saldoResult.letterSaldo ?: 0.0,
            isLetterSaldoVisible = isLetterSaldoVisible.value,
            saldoDateText = label,
            isCustomSaldoDate = !isToday,
            saldoDateMillis = targetDate.time
        )
        refreshBudgets()
    }

    companion object {
        const val KEY_SALDO_DATE = "Saldo_Date"
        const val KEY_IS_SALDO_DATE_CHANGED = "Is_Saldo_Date_Changed"
    }
}
