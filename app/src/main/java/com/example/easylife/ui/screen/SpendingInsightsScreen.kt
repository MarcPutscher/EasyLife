package com.example.easylife.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.entity.TransaktionEntity
import com.example.easylife.data.util.CategoryTimelineForecast
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.FixedCostsCalculator
import com.example.easylife.data.util.InsightsPeriodMode
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.components.TransactionIconBadgeByKey
import com.example.easylife.ui.viewmodel.SpendingInsightsViewModel
import java.util.Locale
import kotlin.math.abs

@Composable
fun SpendingInsightsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SpendingInsightsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val iconRules by TransactionIconRuleState.rules.collectAsState()
    var drilldownTitle by remember { mutableStateOf<String?>(null) }
    var drilldownItems by remember { mutableStateOf<List<TransaktionEntity>>(emptyList()) }
    var drilldownForecast by remember { mutableStateOf<CategoryTimelineForecast?>(null) }

    val result = uiState.result

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Top-Händler & Insights",
                subtitle = "Beta",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    DiscreteModeTopBarAction()
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && result == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "period_chips", contentType = "filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InsightsPeriodMode.entries) { mode ->
                            FilterChip(
                                selected = uiState.periodMode == mode,
                                onClick = { viewModel.selectPeriod(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }

                if (result == null || result.transactionCount == 0) {
                    item(key = "empty_insights", contentType = "empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = "Für den gewählten Zeitraum liegen noch keine Ausgaben vor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    // 1. Gesamtsumme-Karte
                    item(key = "summary_header", contentType = "summary") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Ausgaben (${uiState.periodMode.label})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = discreteEuroText(FixedCostsCalculator.formatEuro(result.totalExpenses)),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFD32F2F)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "${result.transactionCount} Buchungen",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1b. Interaktives Zweck-Trend & Zukunfts-Prognose Balkendiagramm (wie Wochentags-Chart + graue Prognosebalken)
                    uiState.timelineForecast?.let { forecast ->
                        item(key = "trend_forecast_chart", contentType = "forecast_chart") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Verlauf & Zukunfts-Prognose",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${forecast.zweckName} · ${forecast.subtitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (uiState.periodMode == InsightsPeriodMode.CURRENT_MONTH ||
                                            uiState.periodMode == InsightsPeriodMode.LAST_MONTH
                                        ) {
                                            FilterChip(
                                                selected = uiState.preferMonthlyInSingleMonth,
                                                onClick = {
                                                    viewModel.setPreferMonthlyInSingleMonth(!uiState.preferMonthlyInSingleMonth)
                                                },
                                                label = {
                                                    Text(
                                                        if (uiState.preferMonthlyInSingleMonth) "Monate" else "Wochen",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    // Zweck-Auswahl-Chips (Alle oder beliebiger Zweck)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item(key = "zweck_all") {
                                            FilterChip(
                                                selected = uiState.selectedTrendZweck == null,
                                                onClick = { viewModel.selectTrendZweck(null) },
                                                label = { Text("Alle", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        items(
                                            items = result.availableExpenseZwecke,
                                            key = { "zweck_chip_$it" }
                                        ) { zweck ->
                                            FilterChip(
                                                selected = uiState.selectedTrendZweck.equals(zweck, ignoreCase = true),
                                                onClick = { viewModel.selectTrendZweck(zweck) },
                                                label = { Text(zweck, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    CategoryForecastBarChart(forecast = forecast)
                                }
                            }
                        }
                    }

                    // 2. Top-Händler mit echten Offline-Logos
                    item(key = "merchants_header", contentType = "section_header") {
                        Text(
                            text = "Top-Händler & Kategorien (antippen für Details)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(
                        items = result.topMerchants,
                        key = { "merchant_${it.key}" },
                        contentType = { "merchant_row" }
                    ) { merchant ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    drilldownTitle = "${merchant.displayName} (${merchant.visitCount}×)"
                                    drilldownItems = merchant.transactions
                                    drilldownForecast = null
                                },
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TransactionIconBadgeByKey(
                                        iconKey = merchant.iconKey,
                                        size = 40.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = merchant.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${merchant.visitCount}× · Ø ${discreteEuroText(FixedCostsCalculator.formatEuro(merchant.averageSpent))} · ${String.format(Locale.GERMAN, "%.1f", merchant.sharePercent)} %",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = discreteEuroText(FixedCostsCalculator.formatEuro(merchant.totalSpent)),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFD32F2F)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (merchant.sharePercent / 100f).coerceIn(0.02f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }

                    // 3. Trends gegen den eigenen 6-Monats-Schnitt
                    if (result.categoryTrends.isNotEmpty()) {
                        item(key = "trends_header", contentType = "section_header") {
                            Text(
                                text = "Trends vs. 6-Monats-Durchschnitt",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        items(
                            items = result.categoryTrends,
                            key = { "trend_${it.zweckName}" },
                            contentType = { "trend_row" }
                        ) { trend ->
                            val badgeColor = if (trend.isHigher) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                            val sign = if (trend.isHigher) "+" else ""
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        drilldownTitle = "Trend: ${trend.zweckName}"
                                        drilldownItems = trend.transactions
                                        drilldownForecast = viewModel.buildForecastForZweck(trend.zweckName)
                                    },
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TransactionIconBadge(
                                        zweck = trend.zweckName,
                                        notiz = null,
                                        isExpense = true,
                                        size = 36.dp,
                                        customRules = iconRules
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = trend.zweckName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${discreteEuroText(FixedCostsCalculator.formatEuro(trend.currentAmount))}/Mon. vs. Ø ${discreteEuroText(FixedCostsCalculator.formatEuro(trend.baselineMonthlyAvg))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (trend.isHigher) {
                                                    Icons.AutoMirrored.Filled.TrendingUp
                                                } else {
                                                    Icons.AutoMirrored.Filled.TrendingDown
                                                },
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$sign${String.format(Locale.GERMAN, "%.0f", trend.deltaPercent)} %",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Wochentags-Ausgabenverteilung (Mo - So)
                    item(key = "weekday_chart", contentType = "chart") {
                        val maxDayAmount = result.weekdayDistribution.maxOfOrNull { it.totalSpent }?.coerceAtLeast(1.0) ?: 1.0
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Ausgaben nach Wochentag",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    result.weekdayDistribution.forEach { bar ->
                                        val ratio = (bar.totalSpent / maxDayAmount).toFloat().coerceIn(0.04f, 1f)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (LocalDiscreteMode.current) "•••" else if (bar.totalSpent >= 1.0) "${bar.totalSpent.toInt()}€" else "0€",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(22.dp)
                                                    .height((72f * ratio).dp)
                                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                    .background(
                                                        if (bar.totalSpent >= maxDayAmount * 0.99) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                        }
                                                    )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = bar.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Drilldown-Dialog mit Trend-Prognose-Diagramm & Einzelbuchungen
    if (drilldownTitle != null) {
        AlertDialog(
            onDismissRequest = {
                drilldownTitle = null
                drilldownForecast = null
            },
            title = { Text(drilldownTitle ?: "", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    drilldownForecast?.let { fc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                CategoryForecastBarChart(forecast = fc, compact = true)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(drilldownItems, key = { it.id }) { tx ->
                            val amt = com.example.easylife.data.util.SeriesDirtyFieldUpdater.parseGermanAmount(tx.betrag) ?: 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TransactionIconBadge(
                                    zweck = tx.zweck,
                                    notiz = tx.notiz,
                                    isExpense = amt < 0.0,
                                    size = 32.dp,
                                    customRules = iconRules
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.notiz?.takeIf { it.isNotBlank() } ?: tx.zweck ?: "Buchung",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tx.datumanzeige ?: DateTimeUtils.ticksToFormattedString(tx.datum),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = discreteEuroText(FixedCostsCalculator.formatEuro(abs(amt))),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        drilldownTitle = null
                        drilldownForecast = null
                    }
                ) {
                    Text("Schließen")
                }
            }
        )
    }
}

/**
 * Balkendiagramm im Stil von „Ausgaben nach Wochentag“:
 * Farbige Balken zeigen den bisherigen Verlauf, graue umrandete Balken (*) zeigen
 * die berechnete Zukunfts-Prognose für den ausgewählten Zweck.
 */
@Composable
private fun CategoryForecastBarChart(
    forecast: CategoryTimelineForecast,
    compact: Boolean = false
) {
    val isDiscrete = LocalDiscreteMode.current
    val maxAmount = forecast.bars.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
    val chartHeight = if (compact) 104.dp else 128.dp
    val maxBarHeightPx = if (compact) 58f else 76f
    val forecastGray = Color(0xFF9E9E9E)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            forecast.bars.forEach { bar ->
                val ratio = if (bar.amount <= 0.0) 0.04f else (bar.amount / maxAmount).toFloat().coerceIn(0.06f, 1f)
                val barShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                val amountLabel = when {
                    isDiscrete -> "•••"
                    bar.amount >= 1000.0 -> String.format(Locale.GERMAN, "%.1fk", bar.amount / 1000.0)
                    bar.amount >= 1.0 -> "${bar.amount.toInt()}€"
                    else -> "0€"
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (bar.isForecast && !isDiscrete) "~$amountLabel" else amountLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bar.isForecast) forecastGray else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (bar.isForecast) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(if (forecast.bars.size >= 8) 18.dp else 22.dp)
                            .height((maxBarHeightPx * ratio).dp)
                            .clip(barShape)
                            .background(
                                when {
                                    bar.isForecast -> forecastGray.copy(alpha = 0.42f)
                                    bar.amount >= maxAmount * 0.99 -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                }
                            )
                            .then(
                                if (bar.isForecast) {
                                    Modifier.border(
                                        BorderStroke(1.dp, forecastGray.copy(alpha = 0.85f)),
                                        barShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bar.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (bar.isForecast) FontWeight.SemiBold else FontWeight.Bold,
                        color = if (bar.isForecast) forecastGray else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // Legende + berechnete Trend-Zusammenfassung
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                    )
                    Text(
                        text = "Bisher",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(forecastGray.copy(alpha = 0.45f))
                            .border(1.dp, forecastGray, RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "Zukunft (Prognose*)",
                        style = MaterialTheme.typography.labelSmall,
                        color = forecastGray,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val trendColor = when {
            forecast.isRising -> Color(0xFFD32F2F)
            forecast.isFalling -> Color(0xFF2E7D32)
            else -> MaterialTheme.colorScheme.primary
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = trendColor.copy(alpha = 0.11f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isDiscrete) "Trend-Verlauf aktiv" else forecast.trendDirectionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = trendColor,
                    modifier = Modifier.weight(1f)
                )
                if (!isDiscrete && forecast.nextForecastAmount > 0.0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Nächster Schritt: ~${FixedCostsCalculator.formatEuro(forecast.nextForecastAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
