package com.example.easylife.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.CompareCalculator
import com.example.easylife.data.util.CompareMetricRow
import com.example.easylife.data.util.ComparePeriod
import com.example.easylife.data.util.CompareZweckDiffItem
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.MonthlyTrendPoint
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.viewmodel.CompareInlineDrilldownState
import com.example.easylife.ui.viewmodel.CompareViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    onOpenProfileManager: () -> Unit = {},
    viewModel: CompareViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var pickingPeriodFor by remember { mutableStateOf<Int?>(null) } // 1 = PeriodA, 2 = PeriodB
    var profileMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadComparison()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Vergleich & Statistik",
                actions = {
                    DiscreteModeTopBarAction()
                    if (uiState.profiles.size > 1) {
                        Box {
                            TextButton(onClick = { profileMenuExpanded = true }) {
                                Text("Profil ${uiState.activeProfile?.id ?: "-"}")
                            }
                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false }
                            ) {
                                uiState.profiles.forEach { profile ->
                                    DropdownMenuItem(
                                        text = { Text("Bilanzprofil ${profile.id}") },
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
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (uiState.needsProfileCreation) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Kein Bilanzprofil vorhanden",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Für Vergleiche und Statistiken wird zuerst mindestens ein Bilanzprofil benötigt.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onOpenProfileManager) {
                        Text("Bilanzprofil erstellen")
                    }
                }
            }
            return@Scaffold
        }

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
            // 1. Zeitraum-Auswahl & Richtungs-Toggle (1:1 Compare_Page.xaml)
            item {
                CompareHeaderCard(
                    periodA = uiState.periodA,
                    periodB = uiState.periodB,
                    isSwitched = uiState.isSwitched,
                    onPickPeriodA = { pickingPeriodFor = 1 },
                    onPickPeriodB = { pickingPeriodFor = 2 },
                    onToggleDirection = { viewModel.toggleSwitchDirection() }
                )
            }

            // 2. Jahresverlauf-Balkendiagramm (12 Monate Einnahmen vs. Ausgaben)
            if (uiState.monthlyTrend.isNotEmpty()) {
                item {
                    YearlyBarChartCard(
                        trendYear = uiState.trendYear,
                        availableYears = uiState.availableYears,
                        points = uiState.monthlyTrend,
                        onSelectYear = { viewModel.setTrendYear(it) }
                    )
                }
            }

            // 3. Alle 10 Vergleichskennzahlen inkl. 2-stufigem visuellem Drilldown
            val result = uiState.compareResult
            if (result != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Detailvergleich (${result.periodA.shortLabel} vs. ${result.periodB.shortLabel})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kategorie antippen für Zweck-Anteile → Zweck antippen für Buchungen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(result.rows, key = { it.title }) { row ->
                    val inlineDrilldown = uiState.inlineDrilldown?.takeIf { it.categoryTitle == row.title }
                    CompareMetricRowCard(
                        row = row,
                        periodA = result.periodA,
                        periodB = result.periodB,
                        inlineDrilldown = inlineDrilldown,
                        onToggleCategory = { viewModel.toggleCategoryExpand(row) },
                        onToggleZweck = { zweckName -> viewModel.toggleZweckExpand(zweckName) },
                        onSelectPeriodSlot = { slot -> viewModel.selectDrilldownPeriodSlot(slot) }
                    )
                }
            }
        }
    }

    // Perioden-Auswahl Dialog (Monat oder Ganzes Jahr)
    pickingPeriodFor?.let { slot ->
        val current = if (slot == 1) uiState.periodA else uiState.periodB
        PeriodPickerDialog(
            title = if (slot == 1) "Zeitraum 1 wählen" else "Zeitraum 2 wählen",
            initialPeriod = current,
            availableYears = uiState.availableYears,
            onDismiss = { pickingPeriodFor = null },
            onConfirm = { chosen ->
                if (slot == 1) viewModel.setPeriodA(chosen) else viewModel.setPeriodB(chosen)
                pickingPeriodFor = null
            }
        )
    }
}

@Composable
private fun CompareHeaderCard(
    periodA: ComparePeriod,
    periodB: ComparePeriod,
    isSwitched: Boolean,
    onPickPeriodA: () -> Unit,
    onPickPeriodB: () -> Unit,
    onToggleDirection: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPickPeriodA() }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Zeitraum 1", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1565C0))
                        Text(periodA.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }

                IconButton(onClick = onToggleDirection) {
                    Icon(
                        imageVector = if (isSwitched) Icons.AutoMirrored.Filled.ArrowBack else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Vergleichsrichtung umkehren",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPickPeriodB() }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Zeitraum 2", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6A1B9A))
                        Text(periodB.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (!isSwitched) {
                    "Differenz: ${periodA.shortLabel} − ${periodB.shortLabel} (Tippen zum Ändern)"
                } else {
                    "Differenz: ${periodB.shortLabel} − ${periodA.shortLabel} (Tippen zum Ändern)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun YearlyBarChartCard(
    trendYear: Int,
    availableYears: List<Int>,
    points: List<MonthlyTrendPoint>,
    onSelectYear: (Int) -> Unit
) {
    val maxVal = remember(points) {
        points.maxOfOrNull { max(it.incomeTotal, it.expenseAbsTotal) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val incomeColor = Color(0xFF2E7D32)
    val expenseColor = Color(0xFFC62828)

    val yearListState = rememberLazyListState()
    LaunchedEffect(availableYears, trendYear) {
        val idx = availableYears.indexOf(trendYear)
        if (idx >= 0) {
            yearListState.scrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Jahresverlauf $trendYear (Einnahmen vs. Ausgaben)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            LazyRow(
                state = yearListState,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(availableYears) { year ->
                    FilterChip(
                        selected = year == trendYear,
                        onClick = { onSelectYear(year) },
                        label = { Text(year.toString()) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = incomeColor, label = "Einnahmen")
                LegendDot(color = expenseColor, label = "Ausgaben")
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .padding(top = 8.dp)
            ) {
                val slotWidth = size.width / 12f
                val barWidth = (slotWidth * 0.34f).coerceAtLeast(4f)
                val chartHeight = size.height

                points.forEachIndexed { index, point ->
                    val xCenter = index * slotWidth + slotWidth / 2f
                    val incH = ((point.incomeTotal / maxVal).toFloat().coerceIn(0f, 1f)) * chartHeight
                    val expH = ((point.expenseAbsTotal / maxVal).toFloat().coerceIn(0f, 1f)) * chartHeight

                    if (incH > 1f) {
                        drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset(xCenter - barWidth - 1.5f, chartHeight - incH),
                            size = Size(barWidth, incH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                    if (expH > 1f) {
                        drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset(xCenter + 1.5f, chartHeight - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { point ->
                    Text(
                        text = point.monthShort.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CompareMetricRowCard(
    row: CompareMetricRow,
    periodA: ComparePeriod,
    periodB: ComparePeriod,
    inlineDrilldown: CompareInlineDrilldownState?,
    onToggleCategory: () -> Unit,
    onToggleZweck: (String) -> Unit,
    onSelectPeriodSlot: (Int) -> Unit
) {
    val isExpanded = inlineDrilldown != null
    val diffColor = diffEvaluationColor(row.signedDiff)
    val containerColor = if (row.isSummaryRow) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (row.isSummaryRow) 2.dp else 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Kopf der Kategorie-Karte (antippbar für Stufe 1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleCategory() }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isExpanded) "Einklappen" else "${row.zweckDetails.size} Zwecke",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Einklappen" else "Zwecke anzeigen",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = discreteEuro(row.valueA),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = diffColor.copy(alpha = 0.14f)
                    ) {
                        val signPrefix = when {
                            row.signedDiff > 0.0 -> "+"
                            row.signedDiff < 0.0 -> "−"
                            else -> ""
                        }
                        Text(
                            text = if (LocalDiscreteMode.current) discreteEuro(row.absDiff) else "$signPrefix${BalanceCalculator.formatEuro(row.absDiff)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = diffColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = discreteEuro(row.valueB),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Proportionale Vergleichsbalken für Zeitraum 1 & Zeitraum 2
                ComparisonBarRow(label = periodA.shortLabel, fraction = row.barFractionA, color = Color(0xFF1565C0))
                ComparisonBarRow(label = periodB.shortLabel, fraction = row.barFractionB, color = Color(0xFF6A1B9A))
            }

            // STUFE 1: Visueller Zweck-Vergleich mit Anteilsbalken & Prozentanteil + STUFE 2: Einzeltransaktionen
            AnimatedVisibility(visible = isExpanded) {
                if (inlineDrilldown != null) {
                    CategoryTwoStageDrilldownContent(
                        row = row,
                        periodA = periodA,
                        periodB = periodB,
                        drilldown = inlineDrilldown,
                        onSelectPeriodSlot = onSelectPeriodSlot,
                        onToggleZweck = onToggleZweck
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTwoStageDrilldownContent(
    row: CompareMetricRow,
    periodA: ComparePeriod,
    periodB: ComparePeriod,
    drilldown: CompareInlineDrilldownState,
    onSelectPeriodSlot: (Int) -> Unit,
    onToggleZweck: (String) -> Unit
) {
    val activeSlot = drilldown.selectedPeriodSlot
    val activeColor = if (activeSlot == 0) Color(0xFF1565C0) else Color(0xFF6A1B9A)
    val sortedZwecke = remember(row.zweckDetails, activeSlot) {
        row.zweckDetails.sortedByDescending { item ->
            abs(if (activeSlot == 0) item.valueA else item.valueB)
        }
    }
    val maxZweckAbs = remember(sortedZwecke, activeSlot) {
        sortedZwecke.maxOfOrNull { item ->
            abs(if (activeSlot == 0) item.valueA else item.valueB)
        }?.coerceAtLeast(0.01) ?: 1.0
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider()

        // Zeitraum-Umschalter für Balken-Anteile & aufklappbare Buchungen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeSlot == 0,
                onClick = { onSelectPeriodSlot(0) },
                label = {
                    Text(
                        "${periodA.shortLabel} (${drilldown.transactionsPeriodA.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeSlot == 1,
                onClick = { onSelectPeriodSlot(1) },
                label = {
                    Text(
                        "${periodB.shortLabel} (${drilldown.transactionsPeriodB.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (sortedZwecke.isEmpty()) {
            Text(
                text = "Keine Zwecke mit Buchungen in diesem Zeitraum.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            sortedZwecke.forEach { item ->
                val isZweckExpanded = drilldown.selectedZweckName != null &&
                    CompareCalculator.matchesZweck(item.zweckName, drilldown.selectedZweckName)
                val activeTransactions = if (activeSlot == 0) {
                    drilldown.transactionsPeriodA
                } else {
                    drilldown.transactionsPeriodB
                }.filter { CompareCalculator.matchesZweck(it.zweck, item.zweckName) }

                val otherPeriodCount = if (activeSlot == 0) {
                    drilldown.transactionsPeriodB.count { CompareCalculator.matchesZweck(it.zweck, item.zweckName) }
                } else {
                    drilldown.transactionsPeriodA.count { CompareCalculator.matchesZweck(it.zweck, item.zweckName) }
                }

                ZweckShareDrilldownItem(
                    item = item,
                    activeSlot = activeSlot,
                    maxZweckAbs = maxZweckAbs,
                    barColor = activeColor,
                    isExpanded = isZweckExpanded,
                    isLoadingTx = drilldown.isLoading,
                    transactions = activeTransactions,
                    otherPeriodCount = otherPeriodCount,
                    otherPeriodLabel = if (activeSlot == 0) periodB.shortLabel else periodA.shortLabel,
                    onToggleZweck = { onToggleZweck(item.zweckName) },
                    onSwitchToOtherPeriod = { onSelectPeriodSlot(if (activeSlot == 0) 1 else 0) }
                )
            }
        }
    }
}

@Composable
private fun ZweckShareDrilldownItem(
    item: CompareZweckDiffItem,
    activeSlot: Int,
    maxZweckAbs: Double,
    barColor: Color,
    isExpanded: Boolean,
    isLoadingTx: Boolean,
    transactions: List<TransaktionEntity>,
    otherPeriodCount: Int,
    otherPeriodLabel: String,
    onToggleZweck: () -> Unit,
    onSwitchToOtherPeriod: () -> Unit
) {
    val activeAmount = if (activeSlot == 0) item.valueA else item.valueB
    val activePercent = if (activeSlot == 0) item.sharePercentA else item.sharePercentB
    val targetFraction = (abs(activeAmount) / maxZweckAbs).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(targetValue = targetFraction, label = "zweckBar")

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isExpanded) 2.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Stufe 1: Zweck-Zeile mit Betrag, Prozentanteil & horizontalem Anteilsbalken
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleZweck() }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.zweckName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Buchungen ausblenden" else "Buchungen anzeigen",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = discreteEuro(activeAmount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = barColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = String.format(Locale.GERMANY, "%.1f %%", activePercent),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = barColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Horizontaler Anteilsbalken
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction.coerceAtLeast(0.03f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                    }
                }

                // Kompakte Vergleichs-Differenzzeile
                val diffSign = when {
                    item.signedDiff > 0.0 -> "+"
                    item.signedDiff < 0.0 -> "−"
                    else -> ""
                }
                Text(
                    text = if (LocalDiscreteMode.current) "Vergleichs-Diff: ${discreteEuro(abs(item.signedDiff))}" else "Vergleichs-Diff: $diffSign${BalanceCalculator.formatEuro(abs(item.signedDiff))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = diffEvaluationColor(item.signedDiff)
                )
            }

            // STUFE 2: Direkt darunter aufklappende Einzeltransaktionen dieses Zwecks
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider()
                    if (isLoadingTx) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    } else if (transactions.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Keine Buchungen in diesem Zeitraum.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (otherPeriodCount > 0) {
                                TextButton(onClick = onSwitchToOtherPeriod) {
                                    Text("$otherPeriodLabel ($otherPeriodCount)")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "${transactions.size} Buchung${if (transactions.size == 1) "" else "en"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        transactions.forEach { tx ->
                            CompareDrilldownTxRow(tx = tx)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    fraction: Float,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.width(64.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun PeriodPickerDialog(
    title: String,
    initialPeriod: ComparePeriod,
    availableYears: List<Int>,
    onDismiss: () -> Unit,
    onConfirm: (ComparePeriod) -> Unit
) {
    var chosenYear by remember { mutableIntStateOf(initialPeriod.year) }
    var chosenMonth by remember { mutableStateOf(initialPeriod.monthZeroBased) }
    val yearListState = rememberLazyListState()

    LaunchedEffect(availableYears, chosenYear) {
        val idx = availableYears.indexOf(chosenYear)
        if (idx >= 0) {
            yearListState.scrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jahr", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(
                    state = yearListState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(availableYears) { y ->
                        FilterChip(
                            selected = y == chosenYear,
                            onClick = { chosenYear = y },
                            label = { Text(y.toString()) }
                        )
                    }
                }

                Text("Monat / Ganzes Jahr", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = chosenMonth == null,
                    onClick = { chosenMonth = null },
                    label = { Text("Gesamtes Jahr $chosenYear") }
                )

                val monthChunks = DateTimeUtils.GERMAN_MONTH_NAMES.indices.chunked(3)
                monthChunks.forEach { chunk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chunk.forEach { idx ->
                            FilterChip(
                                selected = chosenMonth == idx,
                                onClick = { chosenMonth = idx },
                                label = { Text(DateTimeUtils.GERMAN_MONTH_NAMES[idx].take(3)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(ComparePeriod(chosenYear, chosenMonth)) }) {
                Text("Übernehmen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
private fun CompareDrilldownTxRow(tx: TransaktionEntity) {
    val betragStr = tx.betrag ?: "0,00"
    val isAusgabe = betragStr.trim().startsWith("-")
    val amountColor = if (isAusgabe) Color(0xFFC62828) else Color(0xFF2E7D32)
    val isBriefumschlag = tx.saldoVisibility == false

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransactionIconBadge(
                zweck = tx.zweck,
                notiz = tx.notiz,
                isExpense = isAusgabe,
                size = 30.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tx.datumanzeige ?: DateTimeUtils.ticksToFormattedString(tx.datum),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isBriefumschlag) {
                        Icon(
                            imageVector = Icons.Default.Mail,
                            contentDescription = "Briefumschlag",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                val note = tx.notiz
                if (!note.isNullOrBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = discreteEuroText("$betragStr €"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

private fun diffEvaluationColor(diff: Double): Color = when {
    diff > 0.0 -> Color(0xFF2E7D32)
    diff < 0.0 -> Color(0xFFC62828)
    else -> Color(0xFF616161)
}
