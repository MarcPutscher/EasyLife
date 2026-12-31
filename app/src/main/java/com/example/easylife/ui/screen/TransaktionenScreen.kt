package com.example.easylife.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.easylife.data.entity.TransaktionWithZweck
import com.example.easylife.data.util.BackupAndBudgetAutomationHelper
import com.example.easylife.data.util.BudgetHealth
import com.example.easylife.data.util.CustomTransactionIconRule
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.GroupingMode
import com.example.easylife.data.util.HomeViewPeriod
import com.example.easylife.data.util.QuickBookingTemplateState
import com.example.easylife.data.util.SearchFilterConfig
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.data.util.WidgetLaunchAction
import com.example.easylife.data.util.WidgetLaunchBridge
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.viewmodel.AccountFilter
import com.example.easylife.ui.viewmodel.SaldoUiState
import com.example.easylife.ui.viewmodel.TransaktionViewModel
import com.example.easylife.widget.EasyLifeAppWidgetProvider
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaktionenScreen(
    viewModel: TransaktionViewModel = viewModel()
) {
    val lazyPagingItems = viewModel.transaktionenPager.collectAsLazyPagingItems()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsState()
    val viewPeriod by viewModel.viewPeriod.collectAsState()
    val groupingMode by viewModel.groupingMode.collectAsState()
    val searchFilterConfig by viewModel.searchFilterConfig.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState(initial = emptyList())
    val calculatorState by viewModel.calculatorState.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val showMoreDetails by viewModel.showMoreDetails.collectAsState()
    val showExtraInfo by ExtraInfoState.showExtraInfo.collectAsState()
    val iconRules by TransactionIconRuleState.rules.collectAsState()
    val availableYears by viewModel.availableYears.collectAsState()
    val saldoUiState by viewModel.saldoUiState.collectAsState()
    val zweckeList by viewModel.zweckeList.collectAsState()

    val isBottomSheetOpen by viewModel.isBottomSheetOpen.collectAsState()
    val editingTransaction by viewModel.editingTransaction.collectAsState()
    val pendingReceiptDraft by SharedReceiptBridge.pendingDraft.collectAsState()
    val reviewQueue by SharedReceiptBridge.reviewQueue.collectAsState()
    val splitSavedMessage by SharedReceiptBridge.splitSavedMessage.collectAsState()
    val quickTemplates by QuickBookingTemplateState.templates.collectAsState()
    val widgetConfig by QuickBookingTemplateState.widgetConfig.collectAsState()
    val pendingWidgetAction by WidgetLaunchBridge.pendingAction.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(pendingReceiptDraft) {
        if (pendingReceiptDraft != null) {
            viewModel.openCreateBottomSheet()
        }
    }

    LaunchedEffect(reviewQueue.hasActiveEntry) {
        if (reviewQueue.hasActiveEntry) {
            viewModel.openCreateBottomSheet()
        }
    }

    LaunchedEffect(pendingWidgetAction) {
        when (val action = pendingWidgetAction) {
            WidgetLaunchAction.OpenAddBooking,
            WidgetLaunchAction.OpenReceiptScanner -> {
                WidgetLaunchBridge.consume()
                viewModel.openCreateBottomSheet()
            }
            is WidgetLaunchAction.ApplyQuickTemplate -> {
                WidgetLaunchBridge.consume()
                QuickBookingTemplateState.findById(action.templateId)?.let { tpl ->
                    SharedReceiptBridge.startReviewQueue(QuickBookingTemplateState.toReviewQueue(tpl))
                } ?: viewModel.openCreateBottomSheet()
            }
            null -> Unit
        }
    }

    val showSeriesActionSheet by viewModel.showSeriesActionSheet.collectAsState()
    val isFirstOrOnlyInSeries by viewModel.isFirstOrOnlyInSeries.collectAsState()
    val showTimespaneDialog by viewModel.showTimespaneDialog.collectAsState()
    val editMode by viewModel.editMode.collectAsState()
    val selectedSeriesItem by viewModel.selectedSeriesItem.collectAsState()

    var showSaldoDatePicker by remember { mutableStateOf(false) }
    var showPeriodPickerDialog by remember { mutableStateOf(false) }
    var showSearchFilterDialog by remember { mutableStateOf(false) }
    var showCalculatorListDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var isPeriodAndBudgetExpanded by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(splitSavedMessage) {
        val msg = splitSavedMessage
        if (msg != null) {
            SharedReceiptBridge.consumeSplitSavedMessage()
            viewModel.refreshAfterExternalChange()
            snackbarHostState.showSnackbar(msg)
        }
    }
    val hasActiveFilterOrOption = selectedAccountFilter != AccountFilter.ALL ||
        groupingMode == GroupingMode.BY_ZWECK ||
        searchFilterConfig.isFilterActive ||
        calculatorState.isEnabled

    LaunchedEffect(Unit) {
        viewModel.reloadPreferences()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = FloatingBottomBarOverlayOffset)
            )
        },
        topBar = {
            EasyLifeTopBar(
                title = "EasyLife",
                subtitle = if (showExtraInfo) "· ${lazyPagingItems.itemCount} Einträge" else null,
                actions = {
                    DiscreteModeTopBarAction(modifier = Modifier.size(36.dp))
                    IconButton(
                        onClick = { isSearchExpanded = !isSearchExpanded },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Suche ein-/ausblenden",
                            modifier = Modifier.size(20.dp),
                            tint = if (isSearchExpanded || searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOptionsMenu = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Filter & Werkzeuge",
                                modifier = Modifier.size(20.dp),
                                tint = if (hasActiveFilterOrOption) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            Text(
                                text = "Konto filtern",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            AccountFilter.entries.forEach { filter ->
                                DropdownMenuItem(
                                    text = { Text(filter.label) },
                                    trailingIcon = if (selectedAccountFilter == filter) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        viewModel.onAccountFilterSelected(filter)
                                        showOptionsMenu = false
                                    }
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            DropdownMenuItem(
                                text = { Text("Gruppierung: ${groupingMode.label}") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null) },
                                onClick = {
                                    viewModel.toggleGroupingMode()
                                    showOptionsMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Budgets verwalten") },
                                leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    showBudgetDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (calculatorState.isEnabled) "Summenrechner ausblenden" else "Summenrechner aktivieren"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                                onClick = {
                                    viewModel.toggleCalculatorMode()
                                    showOptionsMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Suchfilter (7 Schalter)") },
                                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    showSearchFilterDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openCreateBottomSheet() },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = FloatingBottomBarOverlayOffset)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Neue Buchung erfassen"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Kompakter Kopfbereich: Stand, Zeitraum & Budget (Suche & Rechner einklappbar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Kompakter Stand (Kontostand + Briefumschlag auf Tipp + Stichtag)
                SaldoHeaderCard(
                    saldoUiState = saldoUiState,
                    onToggleLetterSaldo = { viewModel.toggleLetterSaldoVisibility() },
                    onChangeSaldoDateClick = { showSaldoDatePicker = true },
                    onResetSaldoDate = { viewModel.resetSaldoDateToToday() }
                )

                // 2. Ausklappbare Datums- & Budget-Leiste (standardmäßig kompakt eingeklappt)
                val currentMonthPeriod = remember { HomeViewPeriod.currentMonth() }
                val periodShortLabel = when (val p = viewPeriod) {
                    is HomeViewPeriod.Month -> "${DateTimeUtils.GERMAN_MONTH_NAMES[p.monthZeroBased].take(3)} ${p.year}"
                    is HomeViewPeriod.Year -> "Jahr ${p.year}"
                    HomeViewPeriod.All -> "Alle Zeiträume"
                }
                val primaryBudget = budgets.firstOrNull()
                val primaryBudgetColor = when (primaryBudget?.health) {
                    BudgetHealth.OK -> Color(0xFF2E7D32)
                    BudgetHealth.WARNING -> Color(0xFFEF6C00)
                    BudgetHealth.EXCEEDED -> Color(0xFFC62828)
                    null -> MaterialTheme.colorScheme.primary
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPeriodAndBudgetExpanded = !isPeriodAndBudgetExpanded }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = periodShortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (viewPeriod != currentMonthPeriod) {
                                    Text(
                                        text = "· Heute",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { viewModel.selectCurrentMonth() }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (primaryBudget != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = primaryBudgetColor.copy(alpha = 0.14f)
                                    ) {
                                        val extraCount = if (budgets.size > 1) " +${budgets.size - 1}" else ""
                                        Text(
                                            text = "${primaryBudget.name}: ${primaryBudget.percentInt}%$extraCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryBudgetColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Zeitraum",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isPeriodAndBudgetExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isPeriodAndBudgetExpanded) {
                                        "Datum und Budget einklappen"
                                    } else {
                                        "Datum und Budget ausklappen"
                                    },
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isPeriodAndBudgetExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Linke Seite: Kompakte Datums-/Zeitraum-Steuerung
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(if (budgets.isNotEmpty()) 0.92f else 1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (viewPeriod !is HomeViewPeriod.All) {
                                            IconButton(
                                                onClick = { viewModel.shiftPeriod(-1) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                    contentDescription = "Vorheriger Zeitraum",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { showPeriodPickerDialog = true }
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarToday,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = when (val p = viewPeriod) {
                                                    is HomeViewPeriod.Month -> "${DateTimeUtils.GERMAN_MONTH_NAMES[p.monthZeroBased].take(3)} ${p.year}"
                                                    is HomeViewPeriod.Year -> "${p.year}"
                                                    HomeViewPeriod.All -> "Alle"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (viewPeriod !is HomeViewPeriod.All) {
                                            IconButton(
                                                onClick = { viewModel.shiftPeriod(1) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Nächster Zeitraum",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (viewPeriod != currentMonthPeriod) {
                                        Text(
                                            text = "Heute",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clickable { viewModel.selectCurrentMonth() }
                                                .padding(bottom = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Rechte Seite: Wischbare Budgets (HorizontalPager + Seitenindikator)
                            if (budgets.isNotEmpty()) {
                                SwipeableBudgetPagerCard(
                                    budgets = budgets,
                                    onClick = { showBudgetDialog = true },
                                    modifier = Modifier.weight(1.08f)
                                )
                            }
                        }
                    }
                }

                // Aktive Filter-Chips nur einblenden, wenn ein Filter/Gruppierung aktiv ist
                if (selectedAccountFilter != AccountFilter.ALL || groupingMode == GroupingMode.BY_ZWECK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedAccountFilter != AccountFilter.ALL) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.onAccountFilterSelected(AccountFilter.ALL) },
                                label = { Text(selectedAccountFilter.label, style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Filter entfernen", modifier = Modifier.size(14.dp))
                                },
                                modifier = Modifier.height(26.dp)
                            )
                        }
                        if (groupingMode == GroupingMode.BY_ZWECK) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.toggleGroupingMode() },
                                label = { Text("Gruppe: Zweck", style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Gruppierung zurücksetzen", modifier = Modifier.size(14.dp))
                                },
                                modifier = Modifier.height(26.dp)
                            )
                        }
                    }
                }

                // 4. Einklappbare Suche + Suchvorschläge (nur bei Bedarf sichtbar)
                AnimatedVisibility(visible = isSearchExpanded || searchQuery.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChanged(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    if (searchFilterConfig.quersuche) {
                                        "Quersuche über alle Zeiträume..."
                                    } else {
                                        "Suche nach Zweck, Notiz, Betrag..."
                                    }
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Suchen") },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { viewModel.saveSearchSuggestion(searchQuery) }) {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkAdd,
                                                contentDescription = "Suchbegriff merken"
                                            )
                                        }
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Löschen")
                                        }
                                    }
                                    IconButton(onClick = { showSearchFilterDialog = true }) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = "Suchfilter",
                                            tint = if (searchFilterConfig.isFilterActive) {
                                                Color(0xFF2E7D32)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { viewModel.saveSearchSuggestion(searchQuery) }
                            ),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )

                        val matchingSuggestions = remember(suggestions, searchQuery) {
                            if (searchQuery.isBlank()) {
                                suggestions.take(8)
                            } else {
                                suggestions.filter {
                                    it.suggestionValue?.contains(searchQuery.trim(), ignoreCase = true) == true
                                }.take(8)
                            }
                        }
                        if (matchingSuggestions.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(matchingSuggestions, key = { it.id }) { suggestion ->
                                    val label = suggestion.suggestionValue ?: ""
                                    if (label.isNotBlank()) {
                                        InputChip(
                                            selected = searchQuery.equals(label, ignoreCase = true),
                                            onClick = { viewModel.onSearchQueryChanged(label) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Vorschlag entfernen",
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable { viewModel.deleteSearchSuggestion(suggestion.id) }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4b. Kompakte 1-Tipp-Schnellbuchungs-Leiste (nur wenn Vorlagen existieren & aktiviert)
                if (widgetConfig.showQuickBarOnHome && quickTemplates.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = quickTemplates,
                            key = { "quick_${it.id}" }
                        ) { tpl ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.clickable {
                                    SharedReceiptBridge.startReviewQueue(
                                        QuickBookingTemplateState.toReviewQueue(tpl)
                                    )
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TransactionIconBadge(
                                        zweck = tpl.zweck.ifBlank { tpl.label },
                                        notiz = tpl.notiz.ifBlank { tpl.label },
                                        isExpense = tpl.isExpense,
                                        customRules = iconRules,
                                        size = 20.dp
                                    )
                                    Text(
                                        text = if (tpl.amountText.isNotBlank()) "${tpl.label} · ${discreteEuroText("${tpl.amountText} €")}" else tpl.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Summenrechner-Leiste (nur wenn über Menü aktiviert)
                AnimatedVisibility(visible = calculatorState.isEnabled) {
                    val calcColor = when {
                        calculatorState.totalSum > 0.0 -> Color(0xFF2E7D32)
                        calculatorState.totalSum < 0.0 -> Color(0xFFD32F2F)
                        else -> Color(0xFF616161)
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showCalculatorListDialog = true }
                            ) {
                                Text(
                                    text = "Rechensumme (${calculatorState.items.size} Einträge · Liste →)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = discreteEuroText(String.format(Locale.GERMANY, "%.2f €", calculatorState.totalSum)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = calcColor
                                )
                            }
                            IconButton(
                                onClick = { viewModel.calculatorRemoveLast() },
                                enabled = calculatorState.items.isNotEmpty()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Letzten entfernen")
                            }
                            IconButton(
                                onClick = { viewModel.calculatorClear() },
                                enabled = calculatorState.items.isNotEmpty()
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Rechenliste leeren")
                            }
                        }
                    }
                }
            }

            // 4. Transaktionsliste mit Gruppen-Überschriften (Datum oder Zweck)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = FloatingBottomBarListPadding + 72.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = lazyPagingItems.itemCount,
                    key = lazyPagingItems.itemKey { it.transaktion.id },
                    contentType = { "transaktion_row" }
                ) { index ->
                    val item = lazyPagingItems[index]
                    if (item != null) {
                        val currentGroupKey = if (groupingMode == GroupingMode.BY_ZWECK) {
                            item.transaktion.zweck ?: "Ohne Zweck"
                        } else {
                            item.transaktion.datumanzeige ?: DateTimeUtils.ticksToFormattedString(item.transaktion.datum)
                        }
                        val prevItem = if (index > 0) lazyPagingItems.peek(index - 1) else null
                        val prevGroupKey = if (prevItem != null) {
                            if (groupingMode == GroupingMode.BY_ZWECK) {
                                prevItem.transaktion.zweck ?: "Ohne Zweck"
                            } else {
                                prevItem.transaktion.datumanzeige ?: DateTimeUtils.ticksToFormattedString(prevItem.transaktion.datum)
                            }
                        } else null

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (currentGroupKey.isNotBlank() && currentGroupKey != prevGroupKey) {
                                Text(
                                    text = currentGroupKey,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = if (index > 0) 6.dp else 0.dp, start = 4.dp)
                                )
                            }
                            TransaktionRow(
                                item = item,
                                showMoreDetails = showMoreDetails,
                                calculatorModeEnabled = calculatorState.isEnabled,
                                isInCalculator = calculatorState.contains(item.transaktion.id),
                                iconRules = iconRules,
                                onCalculatorAdd = { viewModel.calculatorAdd(item.transaktion) },
                                onCalculatorRemove = { viewModel.calculatorRemove(item.transaktion.id) },
                                onClick = { viewModel.onTransactionClicked(item) }
                            )
                        }
                    }
                }
            }
        }

        // Saldo-Stichtag DatePickerDialog (Port von Change_Saldo_Date_Popup)
        if (showSaldoDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = saldoUiState.saldoDateMillis
            )
            DatePickerDialog(
                onDismissRequest = { showSaldoDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                viewModel.setSaldoDate(Date(millis))
                            }
                            showSaldoDatePicker = false
                        }
                    ) {
                        Text("Übernehmen")
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = {
                                viewModel.resetSaldoDateToToday()
                                showSaldoDatePicker = false
                            }
                        ) {
                            Text("Heute")
                        }
                        TextButton(onClick = { showSaldoDatePicker = false }) {
                            Text("Abbrechen")
                        }
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }

        // Zeitraum-Auswahl Dialog (Port von New_Viewtime_Popup)
        if (showPeriodPickerDialog) {
            HomePeriodPickerDialog(
                currentPeriod = viewPeriod,
                availableYears = availableYears,
                onDismiss = { showPeriodPickerDialog = false },
                onSelect = { chosen ->
                    viewModel.selectPeriod(chosen)
                    showPeriodPickerDialog = false
                }
            )
        }

        // 7-Schalter-Suchfilter Dialog (1:1 Port von Filter_Popup.xaml)
        if (showSearchFilterDialog) {
            SearchFilterDialog(
                current = searchFilterConfig,
                onDismiss = { showSearchFilterDialog = false },
                onApply = { updated ->
                    viewModel.updateSearchFilterConfig(updated)
                    showSearchFilterDialog = false
                }
            )
        }

        // Rechenliste Dialog (1:1 Port von CalculateListe_Popup)
        if (showCalculatorListDialog) {
            AlertDialog(
                onDismissRequest = { showCalculatorListDialog = false },
                title = { Text("Rechenliste (${calculatorState.items.size})") },
                text = {
                    if (calculatorState.items.isEmpty()) {
                        Text("Noch keine Transaktionen in der Rechenliste.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            calculatorState.items.forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.zweck ?: "Ohne Zweck", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(tx.datumanzeige ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    }
                                    Text(discreteEuroText("${tx.betrag ?: "0,00"} €"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = { viewModel.calculatorRemove(tx.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Entfernen", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Summe:", fontWeight = FontWeight.Bold)
                                Text(
                                    text = discreteEuroText(String.format(Locale.GERMANY, "%.2f €", calculatorState.totalSum)),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCalculatorListDialog = false }) {
                        Text("Schließen")
                    }
                },
                dismissButton = {
                    if (calculatorState.items.isNotEmpty()) {
                        TextButton(onClick = { viewModel.calculatorClear() }) {
                            Text("Alle entfernen")
                        }
                    }
                }
            )
        }

        // Budget-Verwaltungsdialog (1:1 Port von Budget_Popup)
        if (showBudgetDialog) {
            BudgetManagementDialog(
                monthLabel = viewModel.currentBudgetMonthLabel(),
                budgets = budgets,
                expenseZwecke = zweckeList,
                onDismiss = { showBudgetDialog = false },
                onCreateBudget = { name, goal, excluded ->
                    viewModel.createBudget(name, goal, excluded) { ok ->
                        if (!ok) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Budget '$name' existiert bereits oder Betrag ist ungültig.")
                            }
                        }
                    }
                },
                onUpdateBudget = { entity, goal, excluded ->
                    viewModel.updateBudget(entity, goal, excluded)
                },
                onDeleteBudget = { id ->
                    viewModel.deleteBudget(id)
                }
            )
        }

        // 5. ActionSheet Dialog for Recurring Order Options
        if (showSeriesActionSheet) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissSeriesActionSheet() },
                title = { Text("Transaktion bearbeiten") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.selectEditMode(1) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Diese Transaktion bearbeiten")
                        }

                        Button(
                            onClick = { viewModel.selectEditMode(2) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alle mit dieser Auftrags-ID bearbeiten")
                        }

                        if (isFirstOrOnlyInSeries == false) {
                            Button(
                                onClick = { viewModel.selectEditMode(3) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Alle mit dieser Auftrags-ID ab dieser Transaktion bearbeiten")
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.selectTimespaneShift() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alle mit dieser Auftrags-ID um eine bestimmte Zeit versetzen")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissSeriesActionSheet() }) {
                        Text("Abbrechen")
                    }
                }
            )
        }

        // 6. Timespane Dialog with positive AND negative quick choices & live preview
        if (showTimespaneDialog) {
            var shiftDays by remember { mutableIntStateOf(7) }

            val itemToShift = selectedSeriesItem
            val currentAnchorDate = remember(itemToShift) {
                val ticks = itemToShift?.transaktion?.datum ?: 0L
                if (ticks > 0) DateTimeUtils.ticksToDate(ticks) else Date()
            }
            val targetDate = remember(currentAnchorDate, shiftDays) {
                Date(currentAnchorDate.time + (shiftDays * 86_400_000L))
            }

            AlertDialog(
                onDismissRequest = { viewModel.dismissTimespaneDialog() },
                title = { Text("Zeitversatz für Dauerauftrag") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Wähle den Zeitversatz in Tagen nach vorne (+) oder hinten (-):", style = MaterialTheme.typography.bodyMedium)

                        OutlinedTextField(
                            value = shiftDays.toString(),
                            onValueChange = { shiftDays = it.toIntOrNull() ?: 0 },
                            label = { Text("Anzahl Tage (+/-)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Live Preview
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Verschiebung: ${if (shiftDays >= 0) "+$shiftDays" else "$shiftDays"} Tage",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Neues Datum: ${DateTimeUtils.formatDatumanzeige(targetDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // Positive & Negative Quick Choice Buttons
                        Text("Schnellwahl (Negativ & Positiv):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(-30, -14, -7, -1).forEach { days ->
                                    FilterChip(
                                        selected = shiftDays == days,
                                        onClick = { shiftDays = days },
                                        label = { Text("$days d", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(1, 7, 14, 30).forEach { days ->
                                    FilterChip(
                                        selected = shiftDays == days,
                                        onClick = { shiftDays = days },
                                        label = { Text("+$days d", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.executeTimespaneShift(shiftDays) }
                    ) {
                        Text("Serie versetzen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissTimespaneDialog() }) {
                        Text("Abbrechen")
                    }
                }
            )
        }

        // 7. Material 3 BottomSheet for Create / Edit
        if (isBottomSheetOpen) {
            EditTransactionBottomSheet(
                itemToEdit = editingTransaction,
                zweckeList = zweckeList,
                editMode = editMode,
                initialReceiptDraft = pendingReceiptDraft,
                onReceiptDraftConsumed = { SharedReceiptBridge.consumePrefilledDraft() },
                reviewQueue = reviewQueue,
                onStartReviewQueue = { queue ->
                    SharedReceiptBridge.startReviewQueue(queue)
                },
                onSkipQueueEntry = {
                    val skippedNum = reviewQueue.currentNumber
                    val totalNum = reviewQueue.totalCount
                    val next = SharedReceiptBridge.advanceReviewQueue()
                    if (!next.hasActiveEntry) {
                        viewModel.closeBottomSheet()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Buchung $skippedNum von $totalNum übersprungen – Prüfung abgeschlossen.")
                        }
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Buchung $skippedNum übersprungen – weiter mit Buchung ${next.currentNumber} von $totalNum.")
                        }
                    }
                },
                onDismiss = {
                    SharedReceiptBridge.clearReviewQueue()
                    SharedReceiptBridge.consumePrefilledDraft()
                    viewModel.closeBottomSheet()
                },
                onAddNewZweck = { name, isIncome ->
                    viewModel.addNewZweck(name, isIncome) { success ->
                        if (!success) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Zweck existiert bereits oder ist ungültig.")
                            }
                        }
                    }
                },
                onUpdateZweckCascading = { zweckEntity, newName, isIncome ->
                    viewModel.updateZweckCascading(zweckEntity, newName, isIncome) { success ->
                        if (!success) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Zweck Name ungültig oder doppelt.")
                            }
                        }
                    }
                },
                onDeleteZweckCascading = { zweckEntity ->
                    viewModel.deleteZweckCascading(zweckEntity) { deletedCount ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Zweck und $deletedCount Transaktionen gelöscht.")
                        }
                    }
                },
                getZweckUsageCount = { zweckName ->
                    viewModel.getZweckUsageCount(zweckName)
                },
                findComplementaryTransaction = { txId ->
                    viewModel.findComplementaryTransaction(txId)
                },
                onSaveBothTransactions = { primaryId, oldZweck, primaryZweck, amount, date, notiz, isBriefumschlag, complementaryTxId ->
                    viewModel.saveBothTransactions(primaryId, oldZweck, primaryZweck, amount, date, notiz, isBriefumschlag, complementaryTxId)
                },
                onDeleteBothTransactions = { primaryId, complementaryTxId ->
                    viewModel.softDeleteBothTransactions(primaryId, complementaryTxId)
                },
                onSave = { id, zweck, amount, date, notiz, isRecurring, intervalType, speziell, recurringCount, isBriefumschlag, secondZweck, zweckChanged, amountChanged, notizChanged, briefumschlagChanged, dateChanged, scheduleChanged, endDate, reviveSwitch, balanceVisibility, balanceVisibilityChanged ->
                    val queueActive = reviewQueue.hasActiveEntry && id == 0
                    val hasMoreInQueue = queueActive && reviewQueue.hasNextEntry
                    val savedNumber = reviewQueue.currentNumber
                    val totalInQueue = reviewQueue.totalCount

                    viewModel.saveTransaction(
                        id = id,
                        zweck = zweck,
                        amount = amount,
                        date = date,
                        notiz = notiz,
                        isRecurring = isRecurring,
                        intervalType = intervalType,
                        speziell = speziell,
                        recurringCount = recurringCount,
                        isBriefumschlag = isBriefumschlag,
                        secondZweck = secondZweck,
                        zweckChanged = zweckChanged,
                        amountChanged = amountChanged,
                        notizChanged = notizChanged,
                        briefumschlagChanged = briefumschlagChanged,
                        dateChanged = dateChanged,
                        scheduleChanged = scheduleChanged,
                        endDate = endDate,
                        reviveSwitch = reviveSwitch,
                        balanceVisibility = balanceVisibility,
                        balanceVisibilityChanged = balanceVisibilityChanged,
                        keepBottomSheetOpen = hasMoreInQueue,
                        onSaved = {
                            EasyLifeAppWidgetProvider.requestRefresh(context)
                            coroutineScope.launch {
                                BackupAndBudgetAutomationHelper.checkAndNotifyBudgetAlerts(context)
                            }
                            if (queueActive) {
                                val nextQueue = SharedReceiptBridge.advanceReviewQueue()
                                if (nextQueue.hasActiveEntry) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Buchung $savedNumber von $totalInQueue gespeichert – weiter mit Buchung ${nextQueue.currentNumber}."
                                        )
                                    }
                                } else if (totalInQueue > 1) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Alle $totalInQueue Bon-Buchungen geprüft und gespeichert!"
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                onDelete = { id, orderId, deleteEntireSeries ->
                    viewModel.softDeleteTransaction(id, orderId, deleteEntireSeries)
                    EasyLifeAppWidgetProvider.requestRefresh(context)
                },
                onDeleteSeriesFromDate = { orderPrefix, fromTicks ->
                    viewModel.softDeleteOrderSeriesFromDate(orderPrefix, fromTicks)
                }
            )
        }
    }
}

@Composable
fun SaldoHeaderCard(
    saldoUiState: SaldoUiState,
    onToggleLetterSaldo: () -> Unit,
    onChangeSaldoDateClick: () -> Unit = {},
    onResetSaldoDate: () -> Unit = {}
) {
    val mainSaldoColor = if (saldoUiState.mainSaldo < 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleLetterSaldo() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stand",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = saldoUiState.saldoDateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (saldoUiState.isCustomSaldoDate) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (saldoUiState.isCustomSaldoDate) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clickable { onChangeSaldoDateClick() }
                        )
                        IconButton(
                            onClick = onChangeSaldoDateClick,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Saldo-Stichtag ändern",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (saldoUiState.isCustomSaldoDate) {
                            Text(
                                text = "Heute",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onResetSaldoDate() }
                            )
                        }
                    }
                }

                Text(
                    text = discreteEuroText(String.format(Locale.GERMANY, "%.2f €", saldoUiState.mainSaldo)),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = mainSaldoColor
                )
            }

            AnimatedVisibility(
                visible = saldoUiState.isLetterSaldoVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Mail,
                                contentDescription = "Briefumschlag",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stand des Briefumschlages",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        val letterColor = if (saldoUiState.letterSaldo < 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                        Text(
                            text = discreteEuroText(String.format(Locale.GERMANY, "%.2f €", saldoUiState.letterSaldo)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = letterColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransaktionRow(
    item: TransaktionWithZweck,
    showMoreDetails: Boolean = false,
    calculatorModeEnabled: Boolean = false,
    isInCalculator: Boolean = false,
    iconRules: List<CustomTransactionIconRule>? = null,
    onCalculatorAdd: () -> Unit = {},
    onCalculatorRemove: () -> Unit = {},
    onClick: () -> Unit
) {
    val transaktion = item.transaktion
    val zweck = item.zweckEntity

    val betragStr = transaktion.betrag ?: "0,00"
    val isAusgabe = betragStr.startsWith("-")
    val amountColor = if (isAusgabe) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    val categoryText = zweck?.benutzerdefinierterZweck ?: transaktion.zweck ?: "Keine Kategorie"
    val isLinked = !transaktion.auftragsId.isNullOrEmpty() || (transaktion.orderVisibility == true)
    val isBriefumschlag = transaktion.saldoVisibility == false

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (calculatorModeEnabled && isInCalculator) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (calculatorModeEnabled) {
                    IconButton(
                        onClick = { if (isInCalculator) onCalculatorRemove() else onCalculatorAdd() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isInCalculator) Icons.Default.Remove else Icons.Default.Add,
                            contentDescription = if (isInCalculator) "Aus Rechner entfernen" else "Zum Rechner hinzufügen",
                            tint = if (isInCalculator) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                TransactionIconBadge(
                    zweck = transaktion.zweck,
                    notiz = transaktion.notiz,
                    isExpense = isAusgabe,
                    size = 40.dp,
                    customRules = iconRules
                )
                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = transaktion.zweck ?: "Ohne Zweck",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isLinked) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = "Dauerauftrag / Verknüpft",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (isBriefumschlag) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Mail,
                                contentDescription = "Briefumschlag",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = categoryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!transaktion.notiz.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Notiz: ${transaktion.notiz}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = if (showMoreDetails) 4 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!transaktion.datumanzeige.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = transaktion.datumanzeige!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Text(
                    text = discreteEuroText("$betragStr €"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            if (showMoreDetails) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val saldoLabel = if (isBriefumschlag) "Briefumschlag" else "Hauptkonto"
                    val bilanzLabel = if (transaktion.balanceVisibility == false) "Nein" else "Ja"
                    Text(
                        text = "ID: #${transaktion.id} · Konto: $saldoLabel · In Bilanz: $bilanzLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!transaktion.auftragsId.isNullOrBlank()) {
                        val intervalInfo = listOfNotNull(
                            transaktion.artAnWiederholungen?.takeIf { it.isNotBlank() },
                            transaktion.speziell?.takeIf { it.isNotBlank() },
                            transaktion.anzahlAnWiederholungen?.takeIf { it.isNotBlank() }?.let { "Wdh: $it" }
                        ).joinToString(" · ")
                        Text(
                            text = "Auftrag: ${transaktion.auftragsId}" + if (intervalInfo.isNotBlank()) " ($intervalInfo)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePeriodPickerDialog(
    currentPeriod: HomeViewPeriod,
    availableYears: List<Int>,
    onDismiss: () -> Unit,
    onSelect: (HomeViewPeriod) -> Unit
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val defaultYear = when (currentPeriod) {
        is HomeViewPeriod.Year -> currentPeriod.year
        is HomeViewPeriod.Month -> currentPeriod.year
        HomeViewPeriod.All -> currentYear
    }
    var selectedYear by remember { mutableIntStateOf(defaultYear) }
    val yearListState = rememberLazyListState()

    LaunchedEffect(availableYears, selectedYear) {
        val targetIndex = availableYears.indexOf(selectedYear)
            .takeIf { it >= 0 }
            ?: availableYears.indexOf(currentYear).takeIf { it >= 0 }
            ?: 0
        yearListState.scrollToItem((targetIndex - 1).coerceAtLeast(0))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zeitraum wählen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val thisMonth = remember { HomeViewPeriod.currentMonth() }
                    FilterChip(
                        selected = currentPeriod == thisMonth,
                        onClick = { onSelect(thisMonth) },
                        label = { Text("Aktueller Monat") }
                    )
                    FilterChip(
                        selected = currentPeriod is HomeViewPeriod.All,
                        onClick = { onSelect(HomeViewPeriod.All) },
                        label = { Text("Alle Zeiträume") }
                    )
                }

                Text("Jahr", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(
                    state = yearListState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(availableYears) { y ->
                        FilterChip(
                            selected = y == selectedYear,
                            onClick = { selectedYear = y },
                            label = { Text(y.toString()) }
                        )
                    }
                }

                FilterChip(
                    selected = currentPeriod is HomeViewPeriod.Year && currentPeriod.year == selectedYear,
                    onClick = { onSelect(HomeViewPeriod.Year(selectedYear)) },
                    label = { Text("Ganzes Jahr $selectedYear") }
                )

                Text("Monat in $selectedYear", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                DateTimeUtils.GERMAN_MONTH_NAMES.indices.chunked(3).forEach { chunk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chunk.forEach { mIdx ->
                            val isSelected = currentPeriod is HomeViewPeriod.Month &&
                                currentPeriod.year == selectedYear &&
                                currentPeriod.monthZeroBased == mIdx
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelect(HomeViewPeriod.Month(selectedYear, mIdx)) },
                                label = { Text(DateTimeUtils.GERMAN_MONTH_NAMES[mIdx].take(3)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Schließen")
            }
        }
    )
}

@Composable
private fun SearchFilterDialog(
    current: SearchFilterConfig,
    onDismiss: () -> Unit,
    onApply: (SearchFilterConfig) -> Unit
) {
    var config by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Suchfilter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterSwitchRow("Betrag", config.searchBetrag) { config = config.copy(searchBetrag = it) }
                FilterSwitchRow("Notiz", config.searchNotiz) { config = config.copy(searchNotiz = it) }
                FilterSwitchRow("Zweck", config.searchZweck) { config = config.copy(searchZweck = it) }
                FilterSwitchRow("Datum", config.searchDatum) { config = config.copy(searchDatum = it) }
                FilterSwitchRow("Transaktions-ID", config.searchTransaktionId) { config = config.copy(searchTransaktionId = it) }
                FilterSwitchRow("Auftrags-ID", config.searchAuftragsId) { config = config.copy(searchAuftragsId = it) }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                FilterSwitchRow("Quersuche (alle Zeiträume)", config.quersuche) { config = config.copy(quersuche = it) }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(config) }) {
                Text("Übernehmen")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onApply(SearchFilterConfig()) }) {
                    Text("Zurücksetzen")
                }
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
            }
        }
    )
}

@Composable
private fun FilterSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
