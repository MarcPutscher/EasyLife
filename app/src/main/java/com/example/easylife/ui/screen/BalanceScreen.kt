package com.example.easylife.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.BalanceBucketSummary
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.BalancePdfExporter
import com.example.easylife.data.util.BalanceZweckItem
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.data.util.SeriesDirtyFieldUpdater
import com.example.easylife.ui.viewmodel.BalanceViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceScreen(
    onOpenProfileManager: () -> Unit = {},
    viewModel: BalanceViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var profileMenuExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdfToUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadBalance()
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Bilanz",
                subtitle = "· ${uiState.periodTitle}",
                actions = {
                    IconButton(onClick = { viewModel.toggleChartsMode() }) {
                        Icon(
                            imageVector = if (uiState.isChartsMode) Icons.Default.TableRows else Icons.Default.BarChart,
                            contentDescription = if (uiState.isChartsMode) "Tabellenansicht" else "Diagrammansicht"
                        )
                    }
                    IconButton(
                        onClick = {
                            val calc = uiState.result
                            if (calc == null || calc.isEmpty) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Es kann keine PDF erstellt werden, wenn die Bilanz leer ist.")
                                }
                            } else {
                                pdfExportLauncher.launch(BalancePdfExporter.buildPdfFileName(uiState.periodTitle))
                            }
                        }
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Als PDF exportieren")
                    }
                    if (uiState.profiles.size > 1) {
                        Box {
                            TextButton(onClick = { profileMenuExpanded = true }) {
                                Text("P${uiState.activeProfile?.id ?: "-"}")
                            }
                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false }
                            ) {
                                uiState.profiles.forEach { profile ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Bilanzprofil ${profile.id}" +
                                                    if (profile.id == uiState.activeProfile?.id) " (Aktiv)" else ""
                                            )
                                        },
                                        onClick = {
                                            profileMenuExpanded = false
                                            viewModel.selectProfile(profile.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onOpenProfileManager) {
                        Icon(Icons.Default.Tune, contentDescription = "Bilanzprofile verwalten")
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = FloatingBottomBarOverlayOffset)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = FloatingBottomBarListPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Zeitraum-Steuerung (Monat/Jahr)
            item {
                PeriodSelectorCard(
                    selectedYear = uiState.selectedYear,
                    selectedMonthZeroBased = uiState.selectedMonthZeroBased,
                    availableYears = uiState.availableYears,
                    onShiftPeriod = { viewModel.shiftPeriod(it) },
                    onSelectYear = { viewModel.selectYear(it) },
                    onSelectMonth = { viewModel.selectMonth(it) }
                )
            }

            // Warnung bei fehlendem Profil oder nicht zugeordneten Kategorien
            if (uiState.needsProfileCreation || uiState.unassignedReasonsCount > 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.needsProfileCreation) {
                                        "Kein Bilanzprofil vorhanden"
                                    } else {
                                        "${uiState.unassignedReasonsCount} Kategorie(n) noch nicht zugeordnet"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Ordne Kategorien den 7 Bilanz-Eimern zu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            TextButton(onClick = onOpenProfileManager) {
                                Text("Zuordnen")
                            }
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                return@LazyColumn
            }

            val calc = uiState.result
            if (calc == null || calc.isEmpty) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Keine Bilanzbuchungen für ${uiState.periodTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Wähle einen anderen Monat oder das Gesamtjahr.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            if (uiState.needsProfileCreation) {
                                Button(onClick = onOpenProfileManager) {
                                    Text("Bilanzprofil erstellen")
                                }
                            }
                        }
                    }
                }
                return@LazyColumn
            }

            // Zusammenfassungs-Karte: Gesamt-Restgeld + 3 Rest-Werte
            item {
                BalanceSummaryHeaderCard(
                    gesamtRestgeld = calc.gesamtRestgeld,
                    restKonto = calc.restKonto,
                    restBar = calc.restBar,
                    restBriefumschlag = calc.restBriefumschlag,
                    totalCount = calc.totalTransactionCount
                )
            }

            if (uiState.isChartsMode) {
                // Diagramm-Ansicht (1:1 Port von Balance_Page.xaml Charts_State: Chart 1 & Chart 2)
                item {
                    BalanceChart1Card(
                        items = uiState.chart1Items,
                        gesamtRestgeld = calc.gesamtRestgeld
                    )
                }

                item {
                    BalanceChart2Card(
                        availableReasons = uiState.availableChartReasons,
                        selectedReason = uiState.selectedChartReason,
                        transactions = uiState.chart2Transactions,
                        sum = uiState.chart2Sum,
                        onSelectReason = { viewModel.selectChartReason(it) }
                    )
                }
            } else {
                // Tabellen-Ansicht
                if (calc.outcomeAccount.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.outcomeAccount,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.incomeAccount.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.incomeAccount,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.showRestKonto) {
                    item {
                        GroupRestRowCard(label = "Rest Konto", amount = calc.restKonto)
                    }
                }

                if (calc.outcomeCash.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.outcomeCash,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.incomeCash.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.incomeCash,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.showRestBar) {
                    item {
                        GroupRestRowCard(label = "Rest Bar", amount = calc.restBar)
                    }
                }

                if (calc.letterOutcome.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.letterOutcome,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.letterIncome.isVisible) {
                    item {
                        BucketDetailCard(
                            summary = calc.letterIncome,
                            expandedZweck = uiState.expandedZweck,
                            expandedDetails = uiState.expandedZweckDetails,
                            onToggleZweck = { viewModel.toggleZweckDetails(it) }
                        )
                    }
                }
                if (calc.showRestBriefumschlag) {
                    item {
                        GroupRestRowCard(
                            label = "Rest Briefumschlag (separat)",
                            amount = calc.restBriefumschlag
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceChart1Card(
    items: List<BalanceZweckItem>,
    gesamtRestgeld: Double
) {
    val maxAbs = remember(items) {
        items.maxOfOrNull { abs(it.sum) }?.coerceAtLeast(1.0) ?: 1.0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Gesamter Zeitraum",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            items.sortedByDescending { abs(it.sum) }.forEach { item ->
                val frac = (abs(item.sum) / maxAbs).toFloat().coerceIn(0.03f, 1f)
                val barColor = amountEvaluationColor(item.sum)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.zweckName} (${item.count})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(BalanceCalculator.formatEuro(item.sum), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = barColor)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(barColor)
                        )
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kategorien: ${items.size}", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = "Summe: ${BalanceCalculator.formatEuro(gesamtRestgeld)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountEvaluationColor(gesamtRestgeld)
                )
            }
        }
    }
}

@Composable
private fun BalanceChart2Card(
    availableReasons: List<String>,
    selectedReason: String?,
    transactions: List<TransaktionEntity>,
    sum: Double,
    onSelectReason: (String) -> Unit
) {
    val maxAbs = remember(transactions) {
        transactions.maxOfOrNull { abs(SeriesDirtyFieldUpdater.parseGermanAmount(it.betrag) ?: 0.0) }
            ?.coerceAtLeast(1.0) ?: 1.0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Spezieller Zweck",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(availableReasons) { reason ->
                    FilterChip(
                        selected = reason == selectedReason,
                        onClick = { onSelectReason(reason) },
                        label = { Text(reason) }
                    )
                }
            }

            if (transactions.isEmpty()) {
                Text("Keine Buchungen für diesen Zweck.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            } else {
                transactions.forEach { tx ->
                    val amount = SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: 0.0
                    val frac = (abs(amount) / maxAbs).toFloat().coerceIn(0.03f, 1f)
                    val color = amountEvaluationColor(amount)
                    val dateLabel = DateTimeUtils.ticksToFormattedString(tx.datum).ifBlank { tx.datumanzeige ?: "" }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dateLabel + if (!tx.notiz.isNullOrBlank()) " · ${tx.notiz}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = BalanceCalculator.formatEuro(amount),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Anzahl: ${transactions.size}", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = "Summe: ${BalanceCalculator.formatEuro(sum)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountEvaluationColor(sum)
                )
            }
        }
    }
}

@Composable
private fun PeriodSelectorCard(
    selectedYear: Int,
    selectedMonthZeroBased: Int?,
    availableYears: List<Int>,
    onShiftPeriod: (Int) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val yearListState = rememberLazyListState()
    val monthListState = rememberLazyListState()

    LaunchedEffect(expanded, availableYears, selectedYear) {
        if (expanded) {
            val idx = availableYears.indexOf(selectedYear)
            if (idx >= 0) {
                yearListState.scrollToItem((idx - 1).coerceAtLeast(0))
            }
        }
    }

    LaunchedEffect(expanded, selectedMonthZeroBased) {
        if (expanded) {
            val target = if (selectedMonthZeroBased != null) selectedMonthZeroBased + 1 else 0
            monthListState.scrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onShiftPeriod(-1) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Vorheriger Zeitraum")
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { expanded = !expanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedMonthZeroBased != null) {
                            "${DateTimeUtils.GERMAN_MONTH_NAMES[selectedMonthZeroBased]} $selectedYear"
                        } else {
                            "Gesamtjahr $selectedYear"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Einklappen" else "Ausklappen",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { onShiftPeriod(1) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nächster Zeitraum")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider()
                    LazyRow(
                        state = yearListState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableYears) { year ->
                            FilterChip(
                                selected = year == selectedYear,
                                onClick = { onSelectYear(year) },
                                label = { Text(year.toString()) }
                            )
                        }
                    }

                    LazyRow(
                        state = monthListState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedMonthZeroBased == null,
                                onClick = { onSelectMonth(null) },
                                label = { Text("Ganzes Jahr") }
                            )
                        }
                        items(DateTimeUtils.GERMAN_MONTH_NAMES.indices.toList()) { idx ->
                            FilterChip(
                                selected = selectedMonthZeroBased == idx,
                                onClick = { onSelectMonth(idx) },
                                label = { Text(DateTimeUtils.GERMAN_MONTH_NAMES[idx].take(3)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceSummaryHeaderCard(
    gesamtRestgeld: Double,
    restKonto: Double,
    restBar: Double,
    restBriefumschlag: Double,
    totalCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Restgeld (Konto + Bar)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$totalCount Buchungen ausgewertet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
                Text(
                    text = BalanceCalculator.formatEuro(gesamtRestgeld),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountEvaluationColor(gesamtRestgeld)
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniBalanceMetric(label = "Rest Konto", amount = restKonto, modifier = Modifier.weight(1f))
                MiniBalanceMetric(label = "Rest Bar", amount = restBar, modifier = Modifier.weight(1f))
                MiniBalanceMetric(label = "Briefumschlag", amount = restBriefumschlag, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniBalanceMetric(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        )
        Text(
            text = BalanceCalculator.formatEuro(amount),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = amountEvaluationColor(amount)
        )
    }
}

@Composable
private fun BucketDetailCard(
    summary: BalanceBucketSummary,
    expandedZweck: String?,
    expandedDetails: List<TransaktionEntity>,
    onToggleZweck: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = summary.bucket.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Anzahl / Summe",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            summary.items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleZweck(item.zweckName) }
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.zweckName,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${item.count}x",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(44.dp)
                        )
                        Text(
                            text = BalanceCalculator.formatEuro(item.sum),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = amountEvaluationColor(item.sum),
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(105.dp)
                        )
                    }

                    if (expandedZweck == item.zweckName && expandedDetails.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                expandedDetails.forEach { tx ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = (tx.datumanzeige ?: DateTimeUtils.ticksToFormattedString(tx.datum)) +
                                                if (!tx.notiz.isNullOrBlank()) " – ${tx.notiz}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${tx.betrag ?: "0,00"} €",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.5.dp)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.totalLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = BalanceCalculator.formatEuro(summary.total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountEvaluationColor(summary.total)
                )
            }
        }
    }
}

@Composable
private fun GroupRestRowCard(
    label: String,
    amount: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label :",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = BalanceCalculator.formatEuro(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountEvaluationColor(amount)
            )
        }
    }
}

private fun amountEvaluationColor(value: Double): Color = when {
    value > 0.0 -> Color(0xFF2E7D32)
    value < 0.0 -> Color(0xFFC62828)
    else -> Color(0xFF616161)
}
