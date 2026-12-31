package com.example.easylife.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.util.CustomIconStorage
import com.example.easylife.data.util.CustomSavedIcon
import com.example.easylife.data.util.CustomTransactionIconRule
import com.example.easylife.data.util.IconRuleTarget
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.data.util.TransactionIconType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Vollständige Verwaltung aller benutzerdefinierten Transaktions-Icons & Zuordnungsregeln:
 * - Eigene Regeln anlegen, bearbeiten & löschen (Stichwort, Zweck/Notiz, 200+ Offline-Icons, Wunschfarbe)
 * - Schnell-Anpassung beliebter Standard-Zuordnungen (z. B. Kaufland, Tiere, Einkauf, Tanken, Miete)
 * - Änderungen greifen sofort live auf der Startseite, im Papierkorb und im Vergleich.
 */
@Composable
fun TransactionIconRulesManagerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        TransactionIconRuleState.ensureInitialized(context)
        CustomIconStorage.ensureInitialized(context)
    }

    val customRules by TransactionIconRuleState.rules.collectAsState()
    var availableZwecke by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<CustomTransactionIconRule?>(null) }
    var prefilledNewRule by remember { mutableStateOf<CustomTransactionIconRule?>(null) }
    var showDefaultsSection by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        availableZwecke = withContext(Dispatchers.IO) {
            EasyLifeDatabase.getDatabase(context).zweckDao().getActiveZwecke()
                .mapNotNull { it.benutzerdefinierterZweck?.substringBefore(':')?.trim()?.takeIf { n -> n.isNotEmpty() } }
                .distinct()
                .sorted()
        }
    }

    val quickDefaultPresets = remember {
        listOf(
            Triple("Kaufland", TransactionIconType.BRAND_KAUFLAND.key, IconRuleTarget.BOTH),
            Triple("REWE", TransactionIconType.BRAND_REWE.key, IconRuleTarget.BOTH),
            Triple("LIDL", TransactionIconType.BRAND_LIDL.key, IconRuleTarget.BOTH),
            Triple("ALDI", TransactionIconType.BRAND_ALDI.key, IconRuleTarget.BOTH),
            Triple("EDEKA", TransactionIconType.BRAND_EDEKA.key, IconRuleTarget.BOTH),
            Triple("dm", TransactionIconType.BRAND_DM.key, IconRuleTarget.BOTH),
            Triple("Rossmann", TransactionIconType.BRAND_ROSSMANN.key, IconRuleTarget.BOTH),
            Triple("Amazon", TransactionIconType.BRAND_AMAZON.key, IconRuleTarget.BOTH),
            Triple("OTTO", TransactionIconType.BRAND_OTTO.key, IconRuleTarget.BOTH),
            Triple("Zalando", TransactionIconType.BRAND_ZALANDO.key, IconRuleTarget.BOTH),
            Triple("H&M", TransactionIconType.BRAND_HM.key, IconRuleTarget.BOTH),
            Triple("IKEA", TransactionIconType.BRAND_IKEA.key, IconRuleTarget.BOTH),
            Triple("OBI", TransactionIconType.BRAND_OBI.key, IconRuleTarget.BOTH),
            Triple("MediaMarkt", TransactionIconType.BRAND_MEDIAMARKT.key, IconRuleTarget.BOTH),
            Triple("Tiere", TransactionIconType.TOPIC_CAT_PETS.key, IconRuleTarget.ZWECK_ONLY),
            Triple("Einkauf", TransactionIconType.TOPIC_GROCERIES.key, IconRuleTarget.ZWECK_ONLY),
            Triple("Tanken", TransactionIconType.TOPIC_FUEL.key, IconRuleTarget.ZWECK_ONLY),
            Triple("Miete", TransactionIconType.TOPIC_HOME_RENT.key, IconRuleTarget.ZWECK_ONLY),
            Triple("Gehalt", TransactionIconType.TOPIC_SALARY_INCOME.key, IconRuleTarget.ZWECK_ONLY),
            Triple("Deutsche Post", TransactionIconType.BRAND_DEUTSCHE_POST.key, IconRuleTarget.BOTH),
            Triple("Apotheke", TransactionIconType.BRAND_APOTHEKE.key, IconRuleTarget.BOTH),
            Triple("Bäckerei", TransactionIconType.TOPIC_BAKERY_CAFE.key, IconRuleTarget.BOTH)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Transaktions-Icons & Regeln", fontWeight = FontWeight.Bold)
                Text(
                    text = "${TransactionIconCatalog.allIcons.size} Offline-Icons · ${customRules.size} eigene Regel(n)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ordnen Sie beliebigen Zwecken oder Notiz-Stichwörtern ein eigenes Icon aus über 200 Offline-Icons inkl. Wunschfarbe zu. Eigene Regeln haben immer Vorrang vor den Standard-Icons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { showCreateEditor = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Neue Icon-Regel hinzufügen")
                }

                if (customRules.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Noch keine eigenen Regeln angelegt. Alle Buchungen nutzen aktuell die automatische Offline-Erkennung (z. B. Kaufland → Kaufland-Icon, Tiere → Katze).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(customRules, key = { it.id }) { rule ->
                            val iconLabel = CustomIconStorage.findMetaByKey(rule.iconKey)?.label
                                ?: TransactionIconCatalog.findByKey(rule.iconKey)?.label
                                ?: rule.iconKey
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingRule = rule }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TransactionIconBadgeByKey(
                                        iconKey = rule.iconKey,
                                        customColorHex = rule.colorHex,
                                        size = 38.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val terms = rule.keywordsList
                                        Text(
                                            text = if (terms.isNotEmpty()) terms.joinToString(" · ") else rule.keyword,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val countPrefix = if (terms.size > 1) "${terms.size} Begriffe · " else ""
                                        Text(
                                            text = "$countPrefix$iconLabel · ${rule.target.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingRule = rule },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Bearbeiten",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { TransactionIconRuleState.deleteRule(context, rule.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Löschen",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Standard-Zuordnungen auf Wunsch schnell überschreiben (Icon oder Farbe ändern)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDefaultsSection = !showDefaultsSection },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Standard-Icons anpassen (Schnellwahl)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showDefaultsSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = showDefaultsSection) {
                            LazyRow(
                                modifier = Modifier.padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(quickDefaultPresets) { (kw, iconKey, target) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.clickable {
                                            val existing = customRules.firstOrNull { rule ->
                                                rule.keywordsList.any { it.equals(kw, ignoreCase = true) }
                                            }
                                            if (existing != null) {
                                                editingRule = existing
                                            } else {
                                                prefilledNewRule = CustomTransactionIconRule(
                                                    id = UUID.randomUUID().toString(),
                                                    keyword = kw,
                                                    iconKey = iconKey,
                                                    colorHex = null,
                                                    target = target
                                                )
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TransactionIconBadgeByKey(iconKey = iconKey, size = 24.dp)
                                            Text(
                                                text = kw,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (customRules.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { TransactionIconRuleState.deleteAll(context) }) {
                            Text("Alle eigenen Regeln löschen", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Schließen")
            }
        }
    )

    if (showCreateEditor) {
        EditTransactionIconRuleDialog(
            initialRule = null,
            isExistingRule = false,
            availableZwecke = availableZwecke,
            onDismiss = { showCreateEditor = false },
            onSave = { newRule ->
                TransactionIconRuleState.upsertRule(context, newRule)
                showCreateEditor = false
            }
        )
    }

    val prefill = prefilledNewRule
    if (prefill != null) {
        EditTransactionIconRuleDialog(
            initialRule = prefill,
            isExistingRule = false,
            availableZwecke = availableZwecke,
            onDismiss = { prefilledNewRule = null },
            onSave = { newRule ->
                TransactionIconRuleState.upsertRule(context, newRule)
                prefilledNewRule = null
            }
        )
    }

    val targetRule = editingRule
    if (targetRule != null) {
        EditTransactionIconRuleDialog(
            initialRule = targetRule,
            isExistingRule = true,
            availableZwecke = availableZwecke,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                TransactionIconRuleState.upsertRule(context, updated)
                editingRule = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTransactionIconRuleDialog(
    initialRule: CustomTransactionIconRule?,
    isExistingRule: Boolean,
    availableZwecke: List<String>,
    onDismiss: () -> Unit,
    onSave: (CustomTransactionIconRule) -> Unit
) {
    var selectedKeywords by remember(initialRule) {
        mutableStateOf(TransactionIconRuleState.parseKeywords(initialRule?.keyword))
    }
    var keywordInput by remember(initialRule) { mutableStateOf("") }
    var selectedIconKey by remember(initialRule) {
        mutableStateOf(initialRule?.iconKey ?: TransactionIconType.TOPIC_GROCERIES.key)
    }
    var selectedColorHex by remember(initialRule) { mutableStateOf(initialRule?.colorHex) }
    var hexInputText by remember(initialRule) { mutableStateOf(initialRule?.colorHex ?: "") }
    var selectedTarget by remember(initialRule) { mutableStateOf(initialRule?.target ?: IconRuleTarget.BOTH) }
    var showIconPicker by remember { mutableStateOf(false) }
    var keywordError by remember { mutableStateOf<String?>(null) }

    fun addKeywordsFromText(raw: String) {
        val parsed = TransactionIconRuleState.parseKeywords(raw)
        if (parsed.isEmpty()) {
            if (raw.trim().isNotEmpty()) {
                keywordError = "Jedes Stichwort braucht mindestens 2 Zeichen."
            }
            return
        }
        val merged = selectedKeywords.toMutableList()
        for (term in parsed) {
            if (merged.none { it.equals(term, ignoreCase = true) }) {
                merged.add(term)
            }
        }
        selectedKeywords = merged
        keywordInput = ""
        keywordError = null
    }

    fun toggleKeyword(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val exists = selectedKeywords.any { it.equals(clean, ignoreCase = true) }
        selectedKeywords = if (exists) {
            selectedKeywords.filterNot { it.equals(clean, ignoreCase = true) }
        } else {
            selectedKeywords + clean
        }
        keywordError = null
    }

    val context = LocalContext.current
    val customSavedIcons by CustomIconStorage.icons.collectAsState()
    val selectedCustomMeta = remember(selectedIconKey, customSavedIcons) {
        customSavedIcons.firstOrNull { it.key == selectedIconKey }
    }
    val selectedEntry = remember(selectedIconKey) { TransactionIconCatalog.findByKey(selectedIconKey) }
    val normalizedHex = remember(hexInputText) {
        if (hexInputText.isBlank()) null else TransactionIconRuleState.normalizeHexColor(hexInputText)
    }
    val isHexInvalid = hexInputText.isNotBlank() && normalizedHex == null
    var editingCustomBitmap by remember { mutableStateOf<Triple<Bitmap, String, String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isExistingRule) "Icon-Regel bearbeiten" else "Neue Icon-Regel",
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
                // Live-Vorschau + Button zur 500+ Icon-Auswahl inkl. eigener Bilder & Web-Suche
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showIconPicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TransactionIconBadgeByKey(
                            iconKey = selectedIconKey,
                            customColorHex = selectedColorHex,
                            size = 52.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedCustomMeta?.label ?: selectedEntry?.label ?: "Icon",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tippen zum Ändern (${TransactionIconCatalog.allIcons.size + customSavedIcons.size} Icons, Galerie & Web)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (selectedCustomMeta != null) {
                            IconButton(
                                onClick = {
                                    val bmp = CustomIconStorage.loadEditableBitmap(context, selectedCustomMeta.key)
                                    if (bmp != null) {
                                        editingCustomBitmap = Triple(bmp, selectedCustomMeta.label, selectedCustomMeta.key)
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Eigenes Bild-Format bearbeiten",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Mehrere Zwecke oder Stichwörter hinzufügen
                OutlinedTextField(
                    value = keywordInput,
                    onValueChange = { input ->
                        // Komma oder Semikolon übernimmt das Stichwort direkt als Chip
                        if (input.contains(',') || input.contains(';')) {
                            val parts = input.split(',', ';')
                            val completed = parts.dropLast(1).joinToString(",")
                            if (completed.isNotBlank()) {
                                addKeywordsFromText(completed)
                            }
                            keywordInput = parts.last()
                        } else {
                            keywordInput = input
                            keywordError = null
                        }
                    },
                    label = { Text("Zweck oder Stichwort hinzufügen") },
                    placeholder = { Text("z. B. Bäcker, Kamps, BackWerk") },
                    singleLine = true,
                    isError = keywordError != null,
                    supportingText = {
                        Text(
                            text = keywordError ?: "Mehrere Begriffe möglich – mit '+' oder Komma hinzufügen.",
                            color = if (keywordError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    trailingIcon = {
                        if (keywordInput.isNotBlank()) {
                            IconButton(onClick = { addKeywordsFromText(keywordInput) }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Stichwort hinzufügen",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { addKeywordsFromText(keywordInput) }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Bereits gewählte Zwecke & Stichwörter als entfernbare Chips
                if (selectedKeywords.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Zugeordnete Zwecke & Stichwörter (${selectedKeywords.size}):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            selectedKeywords.forEach { term ->
                                InputChip(
                                    selected = true,
                                    onClick = { toggleKeyword(term) },
                                    label = {
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "$term entfernen",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Mehrfachauswahl aus vorhandenen Zwecken der Datenbank
                if (availableZwecke.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Vorhandene Zwecke hinzufügen (mehrere wählbar):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableZwecke) { zweck ->
                                val isChosen = selectedKeywords.any { it.equals(zweck, ignoreCase = true) }
                                FilterChip(
                                    selected = isChosen,
                                    onClick = { toggleKeyword(zweck) },
                                    label = { Text(zweck, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (isChosen) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }

                // Zielbereich (Zweck & Notiz / Nur Zweck / Nur Notiz)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Wo soll die Regel gelten?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IconRuleTarget.entries) { target ->
                            FilterChip(
                                selected = selectedTarget == target,
                                onClick = { selectedTarget = target },
                                label = { Text(target.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Farbauswahl (Farbkreis + Helligkeit + 24 kuratierte Farben + Hex-Eingabe)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Icon-Farbe (Farbkreis & Vorlagen)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        FilterChip(
                            selected = selectedColorHex == null,
                            onClick = {
                                selectedColorHex = null
                                hexInputText = ""
                            },
                            label = { Text("Standardfarbe", style = MaterialTheme.typography.labelSmall) }
                        )
                    }

                    // Interaktiver HSV-Farbkreis zum freien Picken + Helligkeits-Regler
                    IconColorWheelPicker(
                        selectedHex = selectedColorHex ?: selectedEntry?.defaultColorHex ?: "#2E7D32",
                        onColorPicked = { pickedHex ->
                            selectedColorHex = pickedHex
                            hexInputText = pickedHex
                        }
                    )

                    // 24 Farbkreise in 3 sauberen Reihen à 8
                    TransactionIconCatalog.presetColors.chunked(8).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowColors.forEach { (name, hex) ->
                                val parsedColor = TransactionIconCatalog.parseColorOrNull(hex) ?: Color.Gray
                                val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                Color.Black.copy(alpha = 0.18f)
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedColorHex = hex
                                            hexInputText = hex
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = name,
                                            tint = if (parsedColor.luminance() > 0.55f) Color.Black else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = hexInputText,
                        onValueChange = { input ->
                            hexInputText = input
                            val valid = TransactionIconRuleState.normalizeHexColor(input)
                            if (valid != null) {
                                selectedColorHex = valid
                            } else if (input.isBlank()) {
                                selectedColorHex = null
                            }
                        },
                        label = { Text("Eigener Farbcode (optional, z. B. #E65100)") },
                        singleLine = true,
                        isError = isHexInvalid,
                        supportingText = if (isHexInvalid) {
                            { Text("Bitte gültigen 6-stelligen Hex-Farbcode eingeben (z. B. #2E7D32).") }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isHexInvalid,
                onClick = {
                    val combinedKeywords = selectedKeywords + TransactionIconRuleState.parseKeywords(keywordInput)
                    val formatted = TransactionIconRuleState.formatKeywords(combinedKeywords)
                    if (formatted.isEmpty()) {
                        keywordError = "Bitte mindestens einen Zweck oder ein Stichwort (ab 2 Zeichen) hinzufügen."
                        return@Button
                    }
                    onSave(
                        CustomTransactionIconRule(
                            id = initialRule?.id ?: UUID.randomUUID().toString(),
                            keyword = formatted,
                            iconKey = selectedIconKey,
                            colorHex = selectedColorHex,
                            target = selectedTarget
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

    if (showIconPicker) {
        IconPickerDialog(
            selectedIconKey = selectedIconKey,
            previewColorHex = selectedColorHex,
            suggestedSearchQuery = selectedKeywords.firstOrNull() ?: keywordInput.trim(),
            onDismiss = { showIconPicker = false },
            onSelectIcon = { chosenKey ->
                selectedIconKey = chosenKey
                showIconPicker = false
            }
        )
    }

    val directEdit = editingCustomBitmap
    if (directEdit != null) {
        CustomIconCropEditorDialog(
            sourceBitmap = directEdit.first,
            initialLabel = directEdit.second,
            existingKey = directEdit.third,
            onDismiss = { editingCustomBitmap = null },
            onSaved = { saved ->
                selectedIconKey = saved.key
                editingCustomBitmap = null
            }
        )
    }
}

private enum class IconPickerFilterMode { ALL, CUSTOM, CATEGORY }

/**
 * Durchsuchbare & kategorisierte Auswahl über alle 515+ Offline-Icons (Marken, Behörden & Vektoren)
 * PLUS eigene Bilder aus der Galerie oder direkt aus der In-App-Web-Logo-Suche inkl. Format-Editor.
 */
@Composable
private fun IconPickerDialog(
    selectedIconKey: String,
    previewColorHex: String?,
    suggestedSearchQuery: String = "",
    onDismiss: () -> Unit,
    onSelectIcon: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val customSavedIcons by CustomIconStorage.icons.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(IconPickerFilterMode.ALL) }
    var selectedCategory by remember { mutableStateOf<IconCatalogCategory?>(null) }

    var showWebSearchDialog by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Triple<Bitmap, String, String?>?>(null) }
    var imageErrorMessage by remember { mutableStateOf<String?>(null) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    CustomIconStorage.decodeBitmapFromUri(context, uri)
                }
                if (bmp != null) {
                    imageErrorMessage = null
                    pendingCropBitmap = Triple(
                        bmp,
                        suggestedSearchQuery.ifBlank { "Eigenes Icon" },
                        null
                    )
                } else {
                    imageErrorMessage = "Das gewählte Bild konnte nicht geladen werden."
                }
            }
        }
    }

    val filteredCustomIcons = remember(customSavedIcons, searchQuery, filterMode) {
        if (filterMode == IconPickerFilterMode.CATEGORY) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase(Locale.GERMAN)
            if (q.isEmpty()) customSavedIcons
            else customSavedIcons.filter { it.label.lowercase(Locale.GERMAN).contains(q) }
        }
    }

    val filteredCatalogIcons = remember(searchQuery, filterMode, selectedCategory) {
        when (filterMode) {
            IconPickerFilterMode.CUSTOM -> emptyList()
            IconPickerFilterMode.ALL -> TransactionIconCatalog.search(searchQuery, null)
            IconPickerFilterMode.CATEGORY -> TransactionIconCatalog.search(searchQuery, selectedCategory)
        }
    }

    val totalCount = TransactionIconCatalog.allIcons.size + customSavedIcons.size
    val shownCount = filteredCustomIcons.size + filteredCatalogIcons.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Icon wählen", fontWeight = FontWeight.Bold)
                Text(
                    text = "$shownCount von $totalCount Offline-Icons (inkl. ${customSavedIcons.size} eigene)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Eigene Bilder aus Galerie oder direkt per Web-Logo-Suche hinzufügen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            imageErrorMessage = null
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aus Galerie", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            imageErrorMessage = null
                            showWebSearchDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Im Web suchen", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }

                if (imageErrorMessage != null) {
                    Text(
                        text = imageErrorMessage ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Suchen (z. B. Katze, Kaufland, Finanzamt...)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotBlank()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filterMode == IconPickerFilterMode.ALL,
                            onClick = {
                                filterMode = IconPickerFilterMode.ALL
                                selectedCategory = null
                            },
                            label = { Text("Alle ($totalCount)", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterMode == IconPickerFilterMode.CUSTOM,
                            onClick = {
                                filterMode = if (filterMode == IconPickerFilterMode.CUSTOM) {
                                    IconPickerFilterMode.ALL
                                } else {
                                    IconPickerFilterMode.CUSTOM
                                }
                                selectedCategory = null
                            },
                            label = { Text("Eigene (${customSavedIcons.size})", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(IconCatalogCategory.entries) { cat ->
                        FilterChip(
                            selected = filterMode == IconPickerFilterMode.CATEGORY && selectedCategory == cat,
                            onClick = {
                                if (filterMode == IconPickerFilterMode.CATEGORY && selectedCategory == cat) {
                                    filterMode = IconPickerFilterMode.ALL
                                    selectedCategory = null
                                } else {
                                    filterMode = IconPickerFilterMode.CATEGORY
                                    selectedCategory = cat
                                }
                            },
                            label = { Text(cat.title, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (shownCount == 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (filterMode == IconPickerFilterMode.CUSTOM) {
                                "Noch keine eigenen Bilder gespeichert. Tippe oben auf „Aus Galerie“ oder „Im Web suchen“, um dein erstes eigenes Icon hinzuzufügen."
                            } else {
                                "Kein passendes Icon gefunden. Tipp: Über „Im Web suchen“ kannst du jedes Logo direkt herunterladen und zuschneiden."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 68.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filteredCustomIcons, key = { it.key }) { custom ->
                            val isSelected = custom.key == selectedIconKey
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f)
                                },
                                border = if (isSelected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                modifier = Modifier.clickable { onSelectIcon(custom.key) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    TransactionIconBadgeByKey(
                                        iconKey = custom.key,
                                        customColorHex = previewColorHex,
                                        size = 38.dp
                                    )
                                    Text(
                                        text = custom.label,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Format bearbeiten",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable {
                                                    val bmp = CustomIconStorage.loadEditableBitmap(context, custom.key)
                                                    if (bmp != null) {
                                                        pendingCropBitmap = Triple(bmp, custom.label, custom.key)
                                                    }
                                                }
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eigenes Icon löschen",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable {
                                                    CustomIconStorage.deleteCustomIcon(context, custom.key)
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredCatalogIcons, key = { it.key }) { entry ->
                            val isSelected = entry.key == selectedIconKey
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                                },
                                border = if (isSelected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else null,
                                modifier = Modifier.clickable { onSelectIcon(entry.key) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TransactionIconBadgeByKey(
                                        iconKey = entry.key,
                                        customColorHex = previewColorHex,
                                        size = 38.dp
                                    )
                                    Text(
                                        text = entry.label,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
        }
    )

    if (showWebSearchDialog) {
        WebIconSearchDialog(
            initialQuery = searchQuery.ifBlank { suggestedSearchQuery },
            onDismiss = { showWebSearchDialog = false },
            onBitmapPicked = { bitmap, suggestedTitle ->
                showWebSearchDialog = false
                pendingCropBitmap = Triple(bitmap, suggestedTitle, null)
            }
        )
    }

    val cropTarget = pendingCropBitmap
    if (cropTarget != null) {
        CustomIconCropEditorDialog(
            sourceBitmap = cropTarget.first,
            initialLabel = cropTarget.second,
            existingKey = cropTarget.third,
            onDismiss = { pendingCropBitmap = null },
            onSaved = { saved: CustomSavedIcon ->
                pendingCropBitmap = null
                onSelectIcon(saved.key)
            }
        )
    }
}

/**
 * Interaktiver runder HSV-Farbkreis (Farbton = Winkel, Sättigung = Abstand vom Zentrum)
 * inkl. Helligkeits-Regler – 100 % offline, flüssig per Tipp oder Ziehen bedienbar.
 */
@Composable
private fun IconColorWheelPicker(
    selectedHex: String,
    onColorPicked: (String) -> Unit
) {
    val initialHsv = remember(selectedHex) { hexToHsv(selectedHex) }
    var hue by remember(selectedHex) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(selectedHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(selectedHex) { mutableFloatStateOf(initialHsv[2]) }

    fun updateFromPoint(offset: Offset, sizePx: Float) {
        val radius = sizePx / 2f
        if (radius <= 1f) return
        val dx = offset.x - radius
        val dy = offset.y - radius
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val clampedSat = (dist / radius).coerceIn(0f, 1f)
        var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        if (angleDeg < 0f) angleDeg += 360f
        hue = angleDeg
        saturation = clampedSat
        onColorPicked(hsvToHex(hue, saturation, value))
    }

    val wheelColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .pointerInput(value) {
                    detectTapGestures { offset ->
                        updateFromPoint(offset, size.width.toFloat())
                    }
                }
                .pointerInput(value) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateFromPoint(change.position, size.width.toFloat())
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val r = size.minDimension / 2f
                val center = Offset(r, r)

                // 1. 360°-Farbton-Kreis (Hue)
                drawCircle(
                    brush = Brush.sweepGradient(colors = wheelColors, center = center),
                    radius = r,
                    center = center
                )
                // 2. Radiale Sättigung (Mitte = Weiß, Rand = volle Farbe)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                // 3. Helligkeits-Abdunklung (Value)
                if (value < 1f) {
                    drawCircle(
                        color = Color.Black.copy(alpha = (1f - value).coerceIn(0f, 0.85f)),
                        radius = r,
                        center = center
                    )
                }
                // 4. Dezenter Außenrand
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.5f)
                )

                // 5. Aktueller Auswahlpunkt im Farbkreis
                val rad = hue * PI / 180.0
                val thumbX = center.x + (cos(rad) * saturation * r).toFloat()
                val thumbY = center.y + (sin(rad) * saturation * r).toFloat()
                val currentColor = TransactionIconCatalog.parseColorOrNull(hsvToHex(hue, saturation, value))
                    ?: Color.White
                drawCircle(color = Color.White, radius = 12f, center = Offset(thumbX, thumbY))
                drawCircle(color = currentColor, radius = 9f, center = Offset(thumbX, thumbY))
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = 12f,
                    center = Offset(thumbX, thumbY),
                    style = Stroke(width = 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Helligkeit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = value,
                onValueChange = { nextV ->
                    value = nextV
                    onColorPicked(hsvToHex(hue, saturation, value))
                },
                valueRange = 0.15f..1f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun hexToHsv(hex: String): FloatArray {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return floatArrayOf(120f, 0.7f, 0.6f)
    val r = (clean.substring(0, 2).toIntOrNull(16) ?: 46) / 255f
    val g = (clean.substring(2, 4).toIntOrNull(16) ?: 125) / 255f
    val b = (clean.substring(4, 6).toIntOrNull(16) ?: 50) / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    val h = when {
        delta < 1e-5f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (maxC < 1e-5f) 0f else delta / maxC
    val v = maxC.coerceIn(0.15f, 1f)
    return floatArrayOf(h, s, v)
}

private fun hsvToHex(h: Float, s: Float, v: Float): String {
    val c = v * s
    val x = c * (1f - kotlin.math.abs(((h / 60f) % 2f) - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}
