package com.example.easylife.ui.screen

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.util.ContractReminderMetadata
import com.example.easylife.data.util.CustomTransactionIconRule
import com.example.easylife.data.util.FixedCostContract
import com.example.easylife.data.util.FixedCostsCalculator
import com.example.easylife.data.util.FixedCostsFilter
import com.example.easylife.data.util.FixedCostsSummary
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.viewmodel.FixedCostsViewModel

@Composable
fun FixedCostsScreen(
    onNavigateBack: () -> Unit,
    onEditOrder: (transaktionId: Int, orderPrefix: String) -> Unit,
    viewModel: FixedCostsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val iconRules by TransactionIconRuleState.rules.collectAsState()
    var reminderDialogContract by remember { mutableStateOf<FixedCostContract?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadFixedCosts()
    }

    val summary = uiState.summary
    val filteredContracts = remember(summary, uiState.selectedFilter) {
        val all = summary?.contracts.orEmpty()
        when (uiState.selectedFilter) {
            FixedCostsFilter.ALL -> all
            FixedCostsFilter.EXPENSES -> all.filter { it.isExpense }
            FixedCostsFilter.INCOME -> all.filter { !it.isExpense }
            FixedCostsFilter.DUE_THIS_MONTH -> all.filter { it.remainingThisMonthAbs > 0.0 }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Fixkosten & Verträge",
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
        if (uiState.isLoading && summary == null) {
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
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summary != null) {
                    item(key = "hero_summary", contentType = "hero") {
                        FixedCostsHeroCard(summary = summary)
                    }
                }

                item(key = "filter_bar", contentType = "filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FixedCostsFilter.entries) { filter ->
                            FilterChip(
                                selected = uiState.selectedFilter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }

                if (filteredContracts.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = if (summary?.contracts.isNullOrEmpty()) {
                                    "Noch keine aktiven Daueraufträge gefunden. Sobald du wiederkehrende Buchungen (z. B. Miete, Internet, Strom, Netflix) anlegst, erscheinen sie hier automatisch mit Monats- & Jahreskosten."
                                } else {
                                    "Keine Verträge für den gewählten Filter vorhanden."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    val groupedByInterval = filteredContracts.groupBy { it.interval }
                        .toSortedMap(compareBy { it.sortRank })

                    groupedByInterval.forEach { (interval, groupItems) ->
                        val groupMonthlySum = groupItems.sumOf {
                            if (it.isExpense) -it.monthlyEquivalentAbs else it.monthlyEquivalentAbs
                        }
                        item(key = "header_${interval.name}", contentType = "header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${interval.label} (${groupItems.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${discreteEuroText(FixedCostsCalculator.formatEuro(groupMonthlySum))} / Monat",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(
                            items = groupItems,
                            key = { "contract_${it.orderPrefix}" },
                            contentType = { "contract_card" }
                        ) { contract ->
                            FixedCostContractCard(
                                contract = contract,
                                reminder = uiState.reminders[contract.orderPrefix],
                                iconRules = iconRules,
                                onEditOrder = { onEditOrder(contract.sampleTransactionId, contract.orderPrefix) },
                                onEditReminder = { reminderDialogContract = contract }
                            )
                        }
                    }
                }
            }
        }
    }

    val remTarget = reminderDialogContract
    if (remTarget != null) {
        val existing = uiState.reminders[remTarget.orderPrefix]
        ContractReminderDialog(
            contract = remTarget,
            existing = existing,
            onDismiss = { reminderDialogContract = null },
            onSave = { dateText, note ->
                viewModel.saveReminder(remTarget.orderPrefix, dateText, note)
                reminderDialogContract = null
            },
            onDelete = {
                viewModel.removeReminder(remTarget.orderPrefix)
                reminderDialogContract = null
            }
        )
    }
}

@Composable
private fun FixedCostsHeroCard(summary: FixedCostsSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fixkosten / Monat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = discreteEuroText("-${FixedCostsCalculator.formatEuro(summary.monthlyFixedExpenses)}"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFD32F2F)
                    )
                    Text(
                        text = "${discreteEuroText(FixedCostsCalculator.formatEuro(summary.yearlyFixedExpenses))} / Jahr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (summary.monthlyFixedIncome > 0.0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Feste Einnahmen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = discreteEuroText("+${FixedCostsCalculator.formatEuro(summary.monthlyFixedIncome)}"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                        Text(
                            text = "${discreteEuroText(FixedCostsCalculator.formatEuro(summary.yearlyFixedIncome))} / Jahr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            // Prognose: Frei verfügbar bis Monatsende
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Frei verfügbar bis Monatsende",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = discreteEuroText(FixedCostsCalculator.formatEuro(summary.freeUntilMonthEnd)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (summary.freeUntilMonthEnd >= 0.0) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                        )
                    }
                    Text(
                        text = "≈ ${discreteEuroText(FixedCostsCalculator.formatEuro(summary.dailyFreeBudget))} pro Tag (noch ${summary.daysLeftInMonth} Tage) · Offen diesen Monat: ${discreteEuroText("-${FixedCostsCalculator.formatEuro(summary.remainingExpensesThisMonth)}")}" +
                            if (summary.remainingIncomeThisMonth > 0.0) " / ${discreteEuroText("+${FixedCostsCalculator.formatEuro(summary.remainingIncomeThisMonth)}")}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FixedCostContractCard(
    contract: FixedCostContract,
    reminder: ContractReminderMetadata?,
    iconRules: List<CustomTransactionIconRule>,
    onEditOrder: () -> Unit,
    onEditReminder: () -> Unit
) {
    val amountColor = if (contract.isExpense) Color(0xFFD32F2F) else Color(0xFF2E7D32)
    val sign = if (contract.isExpense) "-" else "+"

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                TransactionIconBadge(
                    zweck = contract.zweck,
                    notiz = contract.notiz,
                    isExpense = contract.isExpense,
                    size = 40.dp,
                    customRules = iconRules
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contract.notiz.ifBlank { contract.zweck },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        if (contract.notiz.isNotBlank()) {
                            append(contract.zweck)
                            append(" · ")
                        }
                        append(contract.interval.label)
                        if (contract.nextDueDateFormatted != null) {
                            append(" · Nächster: ")
                            append(contract.nextDueDateFormatted)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = discreteEuroText("$sign${FixedCostsCalculator.formatEuro(contract.singleAmountAbs)}"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    if (contract.interval != com.example.easylife.data.util.ContractInterval.MONTHLY) {
                        Text(
                            text = "≈ ${discreteEuroText(FixedCostsCalculator.formatEuro(contract.monthlyEquivalentAbs))}/Mon.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (reminder != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                if (reminder.cancelDateText.isNotBlank()) {
                                    append("Frist: ${reminder.cancelDateText}")
                                    if (reminder.note.isNotBlank()) append(" · ")
                                }
                                append(reminder.note)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEditReminder,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (reminder != null) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (reminder != null) "Frist ändern" else "Kündigungs-Notiz",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                TextButton(
                    onClick = onEditOrder,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auftrag öffnen", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ContractReminderDialog(
    contract: FixedCostContract,
    existing: ContractReminderMetadata?,
    onDismiss: () -> Unit,
    onSave: (cancelDateText: String, note: String) -> Unit,
    onDelete: () -> Unit
) {
    var dateText by remember(existing) { mutableStateOf(existing?.cancelDateText ?: "") }
    var noteText by remember(existing) { mutableStateOf(existing?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kündigungs- & Vertragsnotiz", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = contract.notiz.ifBlank { contract.zweck },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Kündigungsfrist / Stichtag (optional)") },
                    placeholder = { Text("z. B. 30.11.2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Notiz (z. B. 1 Monat Kündigungsfrist, Tarif prüfen)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(dateText, noteText) }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existing != null) {
                    TextButton(onClick = onDelete) {
                        Text("Löschen", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
            }
        }
    )
}
