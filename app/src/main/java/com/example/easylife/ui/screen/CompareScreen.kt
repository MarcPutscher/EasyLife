package com.example.easylife.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.CompareMetricRow
import com.example.easylife.data.util.ComparePeriod
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.MonthlyTrendPoint
import com.example.easylife.ui.viewmodel.CompareViewModel
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    onOpenProfileManager: () -> Unit = {},
    viewModel: CompareViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var pickingPeriodFor by remember { mutableStateOf<Int?>(null) } // 1 = PeriodA, 2 = PeriodB
    var detailRow by remember { mutableStateOf<CompareMetricRow?>(null) }
    var profileMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadComparison()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vergleich & Statistik") },
                actions = {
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Zeitraum-Header: Zeitraum 1 <-> Zeitraum 2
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

            if (uiState.needsProfileCreation) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Kein Bilanzprofil gefunden", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Erstelle zuerst ein Bilanzprofil, um Zeiträume zu vergleichen.")
                            Button(onClick = onOpenProfileManager) {
                                Text("Bilanzprofil verwalten")
                            }
                        }
                    }
                }
                return@LazyColumn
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

            // 12-Monats-Balkendiagramm (Jahresübersicht Einnahmen vs. Ausgaben)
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

            // Alle 10 Vergleichskennzahlen (1:1 Compare_Page.xaml + proportionale Balken)
            val result = uiState.compareResult
            if (result != null) {
                item {
                    Text(
                        text = "Detailvergleich (${result.periodA.shortLabel} vs. ${result.periodB.shortLabel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(result.rows) { row ->
                    CompareMetricRowCard(
                        row = row,
                        labelA = result.periodA.shortLabel,
                        labelB = result.periodB.shortLabel,
                        onClick = if (row.zweckDetails.isNotEmpty()) {
                            { detailRow = row }
                        } else null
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

    // Zweck-Detailvergleich Dialog (Port von Compare_PageModel.Detail_Methode)
    detailRow?.let { row ->
        AlertDialog(
            onDismissRequest = { detailRow = null },
            title = { Text("${row.title} – Kategorien") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Zweck", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                        Text(uiState.periodA.shortLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text(uiState.periodB.shortLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text("Diff", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider()
                    row.zweckDetails.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(item.zweckName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
                            Text(BalanceCalculator.formatEuro(item.valueA), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(BalanceCalculator.formatEuro(item.valueB), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(
                                text = BalanceCalculator.formatEuro(item.signedDiff),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = diffEvaluationColor(item.signedDiff),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailRow = null }) {
                    Text("Schließen")
                }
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jahresverlauf $trendYear (Einnahmen vs. Ausgaben)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
    labelA: String,
    labelB: String,
    onClick: (() -> Unit)?
) {
    val diffColor = diffEvaluationColor(row.signedDiff)
    val containerColor = if (row.isSummaryRow) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (row.isSummaryRow) 2.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                if (onClick != null) {
                    Text(
                        text = "Details →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = BalanceCalculator.formatEuro(row.valueA),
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
                        text = "$signPrefix${BalanceCalculator.formatEuro(row.absDiff)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = BalanceCalculator.formatEuro(row.valueB),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            // Proportionale Vergleichsbalken für Zeitraum 1 & Zeitraum 2
            ComparisonBarRow(label = labelA, fraction = row.barFractionA, color = Color(0xFF1565C0))
            ComparisonBarRow(label = labelB, fraction = row.barFractionB, color = Color(0xFF6A1B9A))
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jahr", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

private fun diffEvaluationColor(diff: Double): Color = when {
    diff > 0.0 -> Color(0xFF2E7D32)
    diff < 0.0 -> Color(0xFFC62828)
    else -> Color(0xFF616161)
}
