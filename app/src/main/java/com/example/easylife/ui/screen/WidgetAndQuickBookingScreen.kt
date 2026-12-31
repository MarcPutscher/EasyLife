package com.example.easylife.ui.screen

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.BudgetRepository
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.EvaluatedBudget
import com.example.easylife.data.util.QuickBookingTemplate
import com.example.easylife.data.util.QuickBookingTemplateState
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.WidgetSaldoMode
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.widget.EasyLifeAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetAndQuickBookingScreen(
    onNavigateBack: () -> Unit,
    onApplyTemplateToHome: (QuickBookingTemplate) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        QuickBookingTemplateState.ensureInitialized(context)
    }

    val templates by QuickBookingTemplateState.templates.collectAsState()
    val widgetConfig by QuickBookingTemplateState.widgetConfig.collectAsState()

    var mainSaldo by remember { mutableDoubleStateOf(0.0) }
    var letterSaldo by remember { mutableDoubleStateOf(0.0) }
    var evaluatedBudgets by remember { mutableStateOf<List<EvaluatedBudget>>(emptyList()) }
    var availableZwecke by remember { mutableStateOf<List<String>>(emptyList()) }

    var editingTemplate by remember { mutableStateOf<QuickBookingTemplate?>(null) }
    var isCreatingTemplate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val db = EasyLifeDatabase.getDatabase(context)
            val saldo = runCatching {
                TransaktionRepository(db).getSaldoValues(DateTimeUtils.getTodayEndTicks())
            }.getOrNull()
            mainSaldo = saldo?.mainSaldo ?: 0.0
            letterSaldo = saldo?.letterSaldo ?: 0.0
            val cal = Calendar.getInstance()
            evaluatedBudgets = runCatching {
                BudgetRepository(db).getEvaluatedBudgetsForMonth(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH)
                )
            }.getOrDefault(emptyList())
            availableZwecke = runCatching {
                db.zweckDao().getActiveZwecke()
                    .mapNotNull { it.benutzerdefinierterZweck?.substringBefore(':')?.trim()?.takeIf { n -> n.isNotEmpty() } }
                    .distinct()
            }.getOrDefault(emptyList())
        }
    }

    val previewSaldo = when (widgetConfig.saldoMode) {
        WidgetSaldoMode.MAIN_ONLY -> mainSaldo
        WidgetSaldoMode.BRIEFUMSCHLAG -> letterSaldo
        WidgetSaldoMode.TOTAL -> mainSaldo + letterSaldo
    }
    val previewBudget = remember(evaluatedBudgets, widgetConfig.preferredBudgetName) {
        evaluatedBudgets.firstOrNull {
            widgetConfig.preferredBudgetName.isNotBlank() &&
                it.name.equals(widgetConfig.preferredBudgetName, ignoreCase = true)
        } ?: evaluatedBudgets.firstOrNull { it.isMonthBudget } ?: evaluatedBudgets.firstOrNull()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Widget & 1-Tipp",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            EasyLifeAppWidgetProvider.requestRefresh(context)
                            scope.launch {
                                snackbarHostState.showSnackbar("Startbildschirm-Widget wird aktualisiert.")
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Widget aktualisieren")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    isCreatingTemplate = true
                    editingTemplate = QuickBookingTemplate(
                        id = "",
                        label = "",
                        zweck = availableZwecke.firstOrNull().orEmpty(),
                        amountText = "",
                        notiz = ""
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Neue Schnellbuchung")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live-Vorschau des Startbildschirm-Widgets
            item(key = "widget_preview", contentType = "preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Startbildschirm-Widget (Vorschau)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "EasyLife2 · ${widgetConfig.saldoMode.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            val effectiveWidgetDiscrete = widgetConfig.discreteMode || LocalDiscreteMode.current
                            Text(
                                text = QuickBookingTemplateState.formatAmountForWidget(
                                    previewSaldo,
                                    effectiveWidgetDiscrete
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )

                            if (previewBudget != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Budget: ${previewBudget.name} (${previewBudget.percentInt} %)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (effectiveWidgetDiscrete) "•••,•• €"
                                        else "Noch ${QuickBookingTemplateState.formatAmountForWidget(previewBudget.remaining, false)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { previewBudget.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("+ Buchung", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("Bon scannen", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (templates.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    templates.take(3).forEach { tpl ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            val labelText = if (!effectiveWidgetDiscrete && tpl.amountText.isNotBlank()) {
                                                "⚡ ${tpl.label} · ${tpl.amountText}€"
                                            } else {
                                                "⚡ ${tpl.label}"
                                            }
                                            Text(
                                                text = labelText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val mgr = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, EasyLifeAppWidgetProvider::class.java)
                                val supported = mgr.isRequestPinAppWidgetSupported
                                if (supported) {
                                    val requested = runCatching {
                                        mgr.requestPinAppWidget(provider, null, null)
                                    }.getOrDefault(false)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (requested) "Bitte Widget-Platzierung auf dem Startbildschirm bestätigen."
                                            else "Widget kann über langes Tippen auf dem Startbildschirm hinzugefügt werden."
                                        )
                                    }
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Bitte füge „EasyLife2“ über langes Tippen auf deinen Startbildschirm -> Widgets hinzu."
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auf Startbildschirm")
                        }
                    }
                }
            }

            // 2. Widget- & Schnellleisten-Optionen
            item(key = "widget_settings", contentType = "settings") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Widget-Einstellungen",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Angezeigter Kontostand",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetSaldoMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = widgetConfig.saldoMode == mode,
                                    onClick = {
                                        QuickBookingTemplateState.updateWidgetConfig(
                                            context,
                                            widgetConfig.copy(saldoMode = mode)
                                        )
                                        EasyLifeAppWidgetProvider.requestRefresh(context)
                                    },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        if (evaluatedBudgets.isNotEmpty()) {
                            Text(
                                text = "Budget im Widget",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = widgetConfig.preferredBudgetName.isBlank(),
                                    onClick = {
                                        QuickBookingTemplateState.updateWidgetConfig(
                                            context,
                                            widgetConfig.copy(preferredBudgetName = "")
                                        )
                                        EasyLifeAppWidgetProvider.requestRefresh(context)
                                    },
                                    label = { Text("Automatisch") }
                                )
                                evaluatedBudgets.forEach { b ->
                                    FilterChip(
                                        selected = widgetConfig.preferredBudgetName.equals(b.name, ignoreCase = true),
                                        onClick = {
                                            QuickBookingTemplateState.updateWidgetConfig(
                                                context,
                                                widgetConfig.copy(preferredBudgetName = b.name)
                                            )
                                            EasyLifeAppWidgetProvider.requestRefresh(context)
                                        },
                                        label = { Text(b.name) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Diskret-Modus im Widget",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Zeigt •••,•• € statt echter Beträge auf dem Startbildschirm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = widgetConfig.discreteMode,
                                onCheckedChange = { checked ->
                                    QuickBookingTemplateState.updateWidgetConfig(
                                        context,
                                        widgetConfig.copy(discreteMode = checked)
                                    )
                                    EasyLifeAppWidgetProvider.requestRefresh(context)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1-Tipp-Leiste auf der Startseite",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Zeigt deine Vorlagen als Schnell-Chips direkt über der Buchungsliste",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = widgetConfig.showQuickBarOnHome,
                                onCheckedChange = { checked ->
                                    QuickBookingTemplateState.updateWidgetConfig(
                                        context,
                                        widgetConfig.copy(showQuickBarOnHome = checked)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 3. 1-Tipp-Schnellbuchungen (Vorlagen)
            item(key = "templates_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "1-Tipp-Schnellbuchungen (${templates.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (templates.isEmpty()) {
                        TextButton(
                            onClick = {
                                QuickBookingTemplateState.starterPresets().forEach { preset ->
                                    QuickBookingTemplateState.upsertTemplate(context, preset)
                                }
                                EasyLifeAppWidgetProvider.requestRefresh(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar("3 Beispiel-Vorlagen hinzugefügt & Widget aktualisiert.")
                                }
                            }
                        ) {
                            Text("Beispiele laden")
                        }
                    }
                }
            }

            if (templates.isEmpty()) {
                item(key = "templates_empty", contentType = "empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Noch keine Schnellbuchungen angelegt",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Lege häufige Ausgaben wie Bäcker, Kantine oder Tanken an — mit 1 Tipp öffnet sich das vorausgefüllte Buchungsformular.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = templates,
                    key = { it.id },
                    contentType = { "template_card" }
                ) { template ->
                    QuickTemplateCard(
                        template = template,
                        onRun = {
                            SharedReceiptBridge.startReviewQueue(
                                QuickBookingTemplateState.toReviewQueue(template)
                            )
                            onApplyTemplateToHome(template)
                        },
                        onEdit = {
                            isCreatingTemplate = false
                            editingTemplate = template
                        },
                        onDelete = {
                            QuickBookingTemplateState.deleteTemplate(context, template.id)
                            EasyLifeAppWidgetProvider.requestRefresh(context)
                            scope.launch {
                                snackbarHostState.showSnackbar("Vorlage „${template.label}“ entfernt.")
                            }
                        }
                    )
                }
            }
        }
    }

    editingTemplate?.let { current ->
        QuickTemplateEditorDialog(
            initial = current,
            isNew = isCreatingTemplate,
            availableZwecke = availableZwecke,
            onDismiss = { editingTemplate = null },
            onSave = { saved ->
                QuickBookingTemplateState.upsertTemplate(context, saved)
                EasyLifeAppWidgetProvider.requestRefresh(context)
                editingTemplate = null
                scope.launch {
                    snackbarHostState.showSnackbar("Vorlage „${saved.label}“ gespeichert & Widget aktualisiert.")
                }
            }
        )
    }
}

@Composable
private fun QuickTemplateCard(
    template: QuickBookingTemplate,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRun),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TransactionIconBadge(
                zweck = template.zweck.ifBlank { template.label },
                notiz = template.notiz.ifBlank { template.label },
                isExpense = template.isExpense,
                size = 42.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val maskedTemplateAmount = discreteEuroText("${template.amountText} €")
                val subtitle = buildString {
                    if (template.zweck.isNotBlank()) append(template.zweck)
                    if (template.amountText.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(maskedTemplateAmount)
                    }
                    if (template.isBriefumschlag) {
                        if (isNotEmpty()) append(" • ")
                        append("Briefumschlag")
                    }
                }
                Text(
                    text = subtitle.ifBlank { "Tippen zum Vorausfüllen" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onRun) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "Jetzt vorausfüllen",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Bearbeiten")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Löschen",
                    tint = Color(0xFFC62828)
                )
            }
        }
    }
}

@Composable
private fun QuickTemplateEditorDialog(
    initial: QuickBookingTemplate,
    isNew: Boolean,
    availableZwecke: List<String>,
    onDismiss: () -> Unit,
    onSave: (QuickBookingTemplate) -> Unit
) {
    var label by remember { mutableStateOf(initial.label) }
    var zweck by remember { mutableStateOf(initial.zweck) }
    var amount by remember { mutableStateOf(initial.amountText) }
    var notiz by remember { mutableStateOf(initial.notiz) }
    var isExpense by remember { mutableStateOf(initial.isExpense) }
    var isBriefumschlag by remember { mutableStateOf(initial.isBriefumschlag) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNew) "Neue Schnellbuchung" else "Schnellbuchung bearbeiten",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name (z. B. Bäcker, Kantine, Tanken)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = zweck,
                    onValueChange = { zweck = it },
                    label = { Text("Zweck / Kategorie") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (availableZwecke.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableZwecke.take(10).forEach { z ->
                            FilterChip(
                                selected = zweck.equals(z, ignoreCase = true),
                                onClick = { zweck = z },
                                label = { Text(z) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Betrag in € (z. B. 3,50)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notiz,
                    onValueChange = { notiz = it },
                    label = { Text("Notiz (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ausgabe", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isExpense, onCheckedChange = { isExpense = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Briefumschlag", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isBriefumschlag, onCheckedChange = { isBriefumschlag = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = label.isNotBlank() || zweck.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            label = label,
                            zweck = zweck,
                            amountText = amount,
                            notiz = notiz,
                            isExpense = isExpense,
                            isBriefumschlag = isBriefumschlag
                        )
                    )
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
