package com.example.easylife.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.entity.BudgetEntity
import com.example.easylife.data.entity.ZweckEntity
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.BudgetConverter
import com.example.easylife.data.util.BudgetHealth
import com.example.easylife.data.util.EvaluatedBudget
import com.example.easylife.data.util.SeriesDirtyFieldUpdater

@Composable
fun SwipeableBudgetPagerCard(
    budgets: List<EvaluatedBudget>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (budgets.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { budgets.size })

    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val budget = budgets[page]
                val barColor = budgetHealthColor(budget.health)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = budget.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${budget.percentInt}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = barColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { budget.progressFraction },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                    )
                    Text(
                        text = if (budget.remaining >= 0) {
                            "Rest: ${BalanceCalculator.formatEuro(budget.remaining)}"
                        } else {
                            "Über: ${BalanceCalculator.formatEuro(-budget.remaining)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = barColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (budgets.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(budgets.size) { index ->
                        val isCurrent = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(if (isCurrent) 6.dp else 4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetProgressStripCard(
    primaryBudget: EvaluatedBudget,
    totalBudgetCount: Int,
    monthLabel: String,
    onClick: () -> Unit
) {
    val barColor = budgetHealthColor(primaryBudget.health)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget '${primaryBudget.name}' ($monthLabel)" +
                        if (totalBudgetCount > 1) " · +${totalBudgetCount - 1}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${primaryBudget.percentInt}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
            LinearProgressIndicator(
                progress = { primaryBudget.progressFraction },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ausgegeben: ${BalanceCalculator.formatEuro(primaryBudget.spent)} / ${BalanceCalculator.formatEuro(primaryBudget.goal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (primaryBudget.remaining >= 0) {
                        "Rest: ${BalanceCalculator.formatEuro(primaryBudget.remaining)}"
                    } else {
                        "Überzogen: ${BalanceCalculator.formatEuro(-primaryBudget.remaining)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor
                )
            }
        }
    }
}

@Composable
fun BudgetManagementDialog(
    monthLabel: String,
    budgets: List<EvaluatedBudget>,
    expenseZwecke: List<ZweckEntity>,
    onDismiss: () -> Unit,
    onCreateBudget: (String, Double, List<String>) -> Unit,
    onUpdateBudget: (BudgetEntity, Double, List<String>) -> Unit,
    onDeleteBudget: (Int) -> Unit
) {
    var showCreateEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<EvaluatedBudget?>(null) }

    val availableExpenseNames = remember(expenseZwecke) {
        expenseZwecke
            .filter { it.benutzerdefinierterZweck?.endsWith(":Ausgaben", ignoreCase = true) == true }
            .mapNotNull { it.benutzerdefinierterZweck?.substringBefore(':')?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Budgets ($monthLabel)")
                    Text(
                        text = "${budgets.size} aktive Budgets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = { showCreateEditor = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Neues Budget")
                }
            }
        },
        text = {
            if (budgets.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Noch kein Budget angelegt. Tippe auf '+', um ein Monats- oder Kategorie-Budget zu erstellen.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(budgets, key = { it.entity.id }) { item ->
                        val barColor = budgetHealthColor(item.health)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (item.isMonthBudget) "Monats-Budget (Gesamt)" else item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { editingBudget = item },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Bearbeiten", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteBudget(item.entity.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { item.progressFraction },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${BalanceCalculator.formatEuro(item.spent)} / ${BalanceCalculator.formatEuro(item.goal)} (${item.percentInt}%)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        text = if (item.remaining >= 0) {
                                            "Rest: ${BalanceCalculator.formatEuro(item.remaining)}"
                                        } else {
                                            "Über: ${BalanceCalculator.formatEuro(-item.remaining)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = barColor
                                    )
                                }

                                if (item.isMonthBudget && item.excludedReasons.isNotEmpty()) {
                                    Text(
                                        text = "Ausgeschlossen: ${item.excludedReasons.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Schließen")
            }
        },
        dismissButton = {
            TextButton(onClick = { showCreateEditor = true }) {
                Text("+ Budget")
            }
        }
    )

    if (showCreateEditor) {
        val existingNames = budgets.map { it.name.lowercase() }.toSet()
        val candidates = buildList {
            if (!existingNames.contains(BudgetConverter.MONTH_BUDGET_NAME.lowercase())) {
                add(BudgetConverter.MONTH_BUDGET_NAME)
            }
            availableExpenseNames.filterNot { existingNames.contains(it.lowercase()) }.forEach { add(it) }
        }
        BudgetEditorDialog(
            title = "Neues Budget",
            initialName = candidates.firstOrNull() ?: BudgetConverter.MONTH_BUDGET_NAME,
            nameOptions = candidates,
            isNameEditable = true,
            initialGoal = "",
            initialExcluded = emptyList(),
            allExpenseNames = availableExpenseNames,
            onDismiss = { showCreateEditor = false },
            onSave = { name, goal, excluded ->
                onCreateBudget(name, goal, excluded)
                showCreateEditor = false
            }
        )
    }

    editingBudget?.let { target ->
        BudgetEditorDialog(
            title = "Budget '${target.name}' bearbeiten",
            initialName = target.name,
            nameOptions = listOf(target.name),
            isNameEditable = false,
            initialGoal = SeriesDirtyFieldUpdater.formatGermanAmount(target.goal),
            initialExcluded = target.excludedReasons,
            allExpenseNames = availableExpenseNames,
            onDismiss = { editingBudget = null },
            onSave = { _, goal, excluded ->
                onUpdateBudget(target.entity, goal, excluded)
                editingBudget = null
            }
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    title: String,
    initialName: String,
    nameOptions: List<String>,
    isNameEditable: Boolean,
    initialGoal: String,
    initialExcluded: List<String>,
    allExpenseNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Double, List<String>) -> Unit
) {
    var selectedName by remember { mutableStateOf(initialName) }
    var goalText by remember { mutableStateOf(initialGoal) }
    var goalError by remember { mutableStateOf<String?>(null) }
    val excludedReasons = remember { mutableStateListOf<String>().apply { addAll(initialExcluded) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isNameEditable && nameOptions.isNotEmpty()) {
                    Text("Kategorie / Monats-Budget wählen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(nameOptions) { opt ->
                            FilterChip(
                                selected = selectedName == opt,
                                onClick = { selectedName = opt },
                                label = { Text(opt) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = goalText,
                    onValueChange = {
                        goalText = it
                        goalError = null
                    },
                    label = { Text("Monats-Limit (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = goalError != null,
                    supportingText = goalError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedName.equals(BudgetConverter.MONTH_BUDGET_NAME, ignoreCase = true) && allExpenseNames.isNotEmpty()) {
                    Text(
                        text = "Ausgeschlossene Zwecke (optional):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        items(allExpenseNames) { reason ->
                            val isExcluded = excludedReasons.contains(reason)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isExcluded) excludedReasons.remove(reason) else excludedReasons.add(reason)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isExcluded,
                                    onCheckedChange = {
                                        if (it) {
                                            if (!excludedReasons.contains(reason)) excludedReasons.add(reason)
                                        } else {
                                            excludedReasons.remove(reason)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(reason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = SeriesDirtyFieldUpdater.parseGermanAmount(goalText)
                    if (parsed == null || parsed <= 0.0) {
                        goalError = "Bitte gültigen Betrag > 0 € eingeben."
                    } else {
                        onSave(selectedName, parsed, excludedReasons.toList())
                    }
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

private fun budgetHealthColor(health: BudgetHealth): Color = when (health) {
    BudgetHealth.OK -> Color(0xFF2E7D32)
    BudgetHealth.WARNING -> Color(0xFFEF6C00)
    BudgetHealth.EXCEEDED -> Color(0xFFC62828)
}
