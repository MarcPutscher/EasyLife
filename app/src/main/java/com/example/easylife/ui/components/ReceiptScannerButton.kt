package com.example.easylife.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.entity.ReceiptItemRuleEntity
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.IncomingReceiptPayload
import com.example.easylife.data.util.PrefilledReceiptDraft
import com.example.easylife.data.util.ReceiptParseResult
import com.example.easylife.data.util.ReceiptParser
import com.example.easylife.data.util.ReceiptScannerHelper
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.SplitReceiptCalculator
import com.example.easylife.data.util.SplitReceiptGroup
import com.example.easylife.data.util.SplitReceiptItemSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * Kompakter Einstiegs-Button "Kassenzettel scannen" inkl. Quellenauswahl
 * (Kamera, Galerie oder PDF/Datei), Offline-OCR über Google ML Kit und
 * interaktivem Split-Bon- & Lern-Regel-Dialog.
 */
@Composable
fun ReceiptScannerButton(
    onApplyScanResult: (amountText: String?, detectedDate: Date?, noteText: String?) -> Unit,
    onSplitReceiptSaved: ((savedCount: Int, summaryMessage: String) -> Unit)? = null,
    defaultZweckHint: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showSourceDialog by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var parsedResult by remember { mutableStateOf<ReceiptParseResult?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processImageUri(uri: Uri) {
        isScanning = true
        scanError = null
        ReceiptScannerHelper.scanReceiptUri(
            context = context,
            imageUri = uri,
            onResult = { result ->
                isScanning = false
                if (result.rawText.isBlank()) {
                    scanError = "Auf dem Bild wurde kein lesbarer Text erkannt. Bitte achten Sie auf gutes Licht und ein scharfes Bild."
                } else {
                    parsedResult = result
                }
            },
            onError = { errorMsg ->
                isScanning = false
                scanError = errorMsg
            }
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            processImageUri(uri)
        }
    }

    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processImageUri(uri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            processImageUri(uri)
        }
    }

    OutlinedButton(
        onClick = { showSourceDialog = true },
        enabled = !isScanning,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (isScanning) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kassenzettel wird gelesen...",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Kassenzettel scannen",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    // 1. Quellenauswahl-Dialog: Kamera, Galerie oder PDF/Datei
    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Kassenzettel scannen",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Wählen Sie aus, wie der Kassenbon eingelesen werden soll. Die Texterkennung läuft komplett offline direkt auf Ihrem Gerät.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            showSourceDialog = false
                            try {
                                val uri = ReceiptScannerHelper.createTempReceiptUri(context)
                                pendingCameraUri = uri
                                takePictureLauncher.launch(uri)
                            } catch (_: Exception) {
                                scanError = "Die Kamera konnte nicht gestartet werden."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Foto aufnehmen")
                    }

                    OutlinedButton(
                        onClick = {
                            showSourceDialog = false
                            pickVisualMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Aus Galerie wählen")
                    }

                    OutlinedButton(
                        onClick = {
                            showSourceDialog = false
                            openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PDF oder Datei wählen")
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tipp: Digitale Kassenbons (z. B. aus der Kaufland-App) können Sie auch direkt dort über 'Teilen → EasyLife' einlesen!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSourceDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // 2. Fehler-Dialog
    if (scanError != null) {
        AlertDialog(
            onDismissRequest = { scanError = null },
            title = { Text("Hinweis zum Scan", fontWeight = FontWeight.Bold) },
            text = { Text(scanError ?: "") },
            confirmButton = {
                Button(onClick = {
                    scanError = null
                    showSourceDialog = true
                }) {
                    Text("Erneut versuchen")
                }
            },
            dismissButton = {
                TextButton(onClick = { scanError = null }) {
                    Text("Schließen")
                }
            }
        )
    }

    // 3. Interaktiver Split-Bon- & Vorschau-Dialog
    val currentResult = parsedResult
    if (currentResult != null) {
        ReceiptPreviewConfirmDialog(
            result = currentResult,
            defaultZweckHint = defaultZweckHint,
            allowApplyToSingleForm = true,
            onDismiss = { parsedResult = null },
            onConfirmSimple = { editedAmount, dateToApply, editedNote ->
                parsedResult = null
                onApplyScanResult(
                    editedAmount.takeIf { it.isNotBlank() },
                    dateToApply,
                    editedNote.takeIf { it.isNotBlank() }
                )
            },
            onConfirmSplitSave = { groups, rulesToSave, dateToSave ->
                parsedResult = null
                coroutineScope.launch {
                    val repo = TransaktionRepository(EasyLifeDatabase.getDatabase(context))
                    val savedCount = repo.saveSplitReceipt(
                        groups = groups,
                        rulesToSave = rulesToSave,
                        date = dateToSave
                    )
                    val zweckSummary = groups.joinToString(", ") { it.zweckName }
                    val ruleSuffix = if (rulesToSave.isNotEmpty()) {
                        " · ${rulesToSave.size} Zuordnung(en) gemerkt"
                    } else ""
                    val msg = if (savedCount == 1) {
                        "1 Buchung gespeichert ($zweckSummary)$ruleSuffix"
                    } else {
                        "$savedCount getrennte Buchungen gespeichert ($zweckSummary)$ruleSuffix"
                    }
                    SharedReceiptBridge.notifySplitReceiptSaved(msg)
                    onSplitReceiptSaved?.invoke(savedCount, msg)
                }
            }
        )
    }
}

/**
 * Globales Overlay für Kassenbons (Bilder, PDFs oder Text), die aus einer anderen App
 * (z. B. Kaufland, LIDL Plus, REWE, Galerie oder Dateien) an EasyLife geteilt wurden.
 */
@Composable
fun IncomingSharedReceiptOverlay(
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val incomingPayload by SharedReceiptBridge.incomingReceipt.collectAsState()

    var isScanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var parsedResult by remember { mutableStateOf<ReceiptParseResult?>(null) }

    LaunchedEffect(incomingPayload) {
        val payload = incomingPayload ?: return@LaunchedEffect
        SharedReceiptBridge.consumeIncoming()
        scanError = null
        parsedResult = null
        isScanning = true

        when (payload) {
            is IncomingReceiptPayload.MediaUri -> {
                ReceiptScannerHelper.scanReceiptUri(
                    context = context,
                    imageUri = payload.uri,
                    mimeTypeHint = payload.mimeType,
                    onResult = { result ->
                        isScanning = false
                        if (result.rawText.isBlank()) {
                            scanError = "In der geteilten Datei wurde kein lesbarer Text erkannt."
                        } else {
                            parsedResult = result
                        }
                    },
                    onError = { err ->
                        isScanning = false
                        scanError = err
                    }
                )
            }

            is IncomingReceiptPayload.PlainText -> {
                ReceiptScannerHelper.scanReceiptText(payload.text) { result ->
                    isScanning = false
                    parsedResult = result
                }
            }
        }
    }

    if (isScanning) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Digitaler Kassenbon", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    Text("Geteilter Kassenbon wird offline ausgelesen...")
                }
            },
            confirmButton = {}
        )
    }

    if (scanError != null) {
        AlertDialog(
            onDismissRequest = { scanError = null },
            title = { Text("Hinweis zum Kassenbon", fontWeight = FontWeight.Bold) },
            text = { Text(scanError ?: "") },
            confirmButton = {
                Button(onClick = { scanError = null }) {
                    Text("OK")
                }
            }
        )
    }

    val currentResult = parsedResult
    if (currentResult != null) {
        ReceiptPreviewConfirmDialog(
            result = currentResult,
            defaultZweckHint = null,
            allowApplyToSingleForm = true,
            onDismiss = { parsedResult = null },
            onConfirmSimple = { editedAmount, dateToApply, editedNote ->
                parsedResult = null
                SharedReceiptBridge.submitPrefilledDraft(
                    PrefilledReceiptDraft(
                        amountText = editedAmount.takeIf { it.isNotBlank() },
                        detectedDate = dateToApply,
                        noteText = editedNote.takeIf { it.isNotBlank() }
                    )
                )
                onNavigateToHome()
            },
            onConfirmSplitSave = { groups, rulesToSave, dateToSave ->
                parsedResult = null
                coroutineScope.launch {
                    val repo = TransaktionRepository(EasyLifeDatabase.getDatabase(context))
                    val savedCount = repo.saveSplitReceipt(
                        groups = groups,
                        rulesToSave = rulesToSave,
                        date = dateToSave
                    )
                    val zweckSummary = groups.joinToString(", ") { it.zweckName }
                    val ruleSuffix = if (rulesToSave.isNotEmpty()) {
                        " · ${rulesToSave.size} Zuordnung(en) gemerkt"
                    } else ""
                    val msg = if (savedCount == 1) {
                        "1 Buchung gespeichert ($zweckSummary)$ruleSuffix"
                    } else {
                        "$savedCount getrennte Buchungen gespeichert ($zweckSummary)$ruleSuffix"
                    }
                    SharedReceiptBridge.notifySplitReceiptSaved(msg)
                    onNavigateToHome()
                }
            }
        )
    }
}

/**
 * Interaktiver Split-Bon-Dialog:
 * - Zeigt erkannte Artikel mit Checkbox, Menge, Preis, Zweck-Auswahl & "Für zukünftige Bons merken"
 * - Ordnet Artikel mit gespeicherten Lern-Regeln automatisch ihrem gelernten Zweck zu (z. B. Katzenstreu -> Tiere)
 * - Ermöglicht atomares Aufteilen & Speichern in separate Zweck-Buchungen
 * - Fällt bei Bons ohne Einzelpositionen sauber auf das kompakte Gesamtbetrag-Formular zurück
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreviewConfirmDialog(
    result: ReceiptParseResult,
    defaultZweckHint: String? = null,
    allowApplyToSingleForm: Boolean = true,
    onDismiss: () -> Unit,
    onConfirmSimple: (editedAmount: String, dateToApply: Date?, editedNote: String) -> Unit,
    onConfirmSplitSave: (groups: List<SplitReceiptGroup>, rulesToSave: List<ReceiptItemRuleEntity>, dateToSave: Date) -> Unit
) {
    val context = LocalContext.current

    var availableZwecke by remember { mutableStateOf<List<String>>(emptyList()) }
    var learnedRules by remember { mutableStateOf<List<ReceiptItemRuleEntity>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }
    var showRulesManager by remember { mutableStateOf(false) }

    var defaultZweck by remember { mutableStateOf(defaultZweckHint ?: "") }
    var defaultZweckExpanded by remember { mutableStateOf(false) }

    var itemSelections by remember(result) { mutableStateOf<List<SplitReceiptItemSelection>>(emptyList()) }
    var itemBeingEdited by remember { mutableStateOf<SplitReceiptItemSelection?>(null) }

    // Fallback-Felder für Bons ohne erkannte Einzelartikel
    var editedAmount by remember(result) { mutableStateOf(result.formattedAmount ?: "") }
    var editedNote by remember(result) { mutableStateOf(result.suggestedNote) }
    var applyDetectedDate by remember(result) { mutableStateOf(result.detectedDate != null) }
    var showRawText by remember { mutableStateOf(false) }

    // Zwecke & gespeicherte Lern-Regeln laden und Artikel-Auswahl initialisieren
    LaunchedEffect(result, showRulesManager) {
        val (loadedZwecke, loadedRules) = withContext(Dispatchers.IO) {
            val db = EasyLifeDatabase.getDatabase(context)
            val rawZwecke = db.zweckDao().getActiveZwecke()
            val names = rawZwecke.mapNotNull {
                it.benutzerdefinierterZweck?.substringBefore(':')?.trim()?.takeIf { n -> n.isNotEmpty() }
            }.distinct()
            val rules = db.receiptItemRuleDao().getAllRules()
            names to rules
        }
        availableZwecke = loadedZwecke
        learnedRules = loadedRules

        val initialDefault = when {
            !defaultZweck.isBlank() && loadedZwecke.any { it.equals(defaultZweck, ignoreCase = true) } ->
                loadedZwecke.first { it.equals(defaultZweck, ignoreCase = true) }
            !defaultZweckHint.isNullOrBlank() && loadedZwecke.any { it.equals(defaultZweckHint, ignoreCase = true) } ->
                loadedZwecke.first { it.equals(defaultZweckHint, ignoreCase = true) }
            loadedZwecke.any { it.equals("Einkauf", ignoreCase = true) } ->
                loadedZwecke.first { it.equals("Einkauf", ignoreCase = true) }
            loadedZwecke.isNotEmpty() -> loadedZwecke.first()
            else -> "Einkauf"
        }
        defaultZweck = initialDefault

        if (!isLoaded && result.lineItems.isNotEmpty()) {
            itemSelections = SplitReceiptCalculator.buildInitialSelections(
                lineItems = result.lineItems,
                defaultZweck = initialDefault,
                rules = loadedRules,
                availableZweckNames = loadedZwecke
            )
        }
        isLoaded = true
    }

    val hasLineItems = result.lineItems.isNotEmpty() && itemSelections.isNotEmpty()
    val groupedPreview = remember(itemSelections, result.merchantName) {
        SplitReceiptCalculator.groupSelectedItemsByZweck(itemSelections, result.merchantName)
    }
    val selectedTotal = remember(itemSelections) {
        SplitReceiptCalculator.calculateSelectedTotal(itemSelections)
    }
    val selectedCount = remember(itemSelections) { itemSelections.count { it.isSelected } }
    val rulesToRemember = remember(itemSelections) {
        SplitReceiptCalculator.collectRulesToRemember(itemSelections)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (hasLineItems) "Split-Bon prüfen" else "Erkannte Daten prüfen",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showRulesManager = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Gelernte Artikel-Regeln verwalten",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!result.merchantName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Händler: ${result.merchantName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (learnedRules.isNotEmpty()) {
                                Text(
                                    text = "${learnedRules.size} Lern-Regel(n)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Datum-Übernahme
                if (result.detectedDate != null && !result.formattedDate.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { applyDetectedDate = !applyDetectedDate }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = applyDetectedDate,
                                onCheckedChange = { applyDetectedDate = it }
                            )
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Datum übernehmen: ${result.formattedDate}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Abhaken, um das heutige Datum zu behalten",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (hasLineItems) {
                    // Haupt-Zweck des Bons
                    ExposedDropdownMenuBox(
                        expanded = defaultZweckExpanded,
                        onExpandedChange = { defaultZweckExpanded = !defaultZweckExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = defaultZweck,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Haupt-Zweck für diesen Bon") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = defaultZweckExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = defaultZweckExpanded,
                            onDismissRequest = { defaultZweckExpanded = false }
                        ) {
                            availableZwecke.forEach { zweck ->
                                DropdownMenuItem(
                                    text = { Text(zweck) },
                                    onClick = {
                                        defaultZweck = zweck
                                        itemSelections = SplitReceiptCalculator.applyDefaultZweckChange(
                                            items = itemSelections,
                                            newDefaultZweck = zweck
                                        )
                                        defaultZweckExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Live-Zusammenfassung & Zweck-Gruppen-Vorschau
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$selectedCount von ${itemSelections.size} Artikeln gewählt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${ReceiptParser.formatGermanAmount(selectedTotal)} €",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (groupedPreview.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(groupedPreview) { group ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "${group.zweckName}: ${group.formattedAmount} €",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interaktive Artikel-Liste
                    Text(
                        text = "Artikel auswählen & Zweck anpassen",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemSelections.forEachIndexed { idx, item ->
                            SplitReceiptItemRow(
                                item = item,
                                availableZwecke = availableZwecke,
                                onToggleSelected = { checked ->
                                    itemSelections = itemSelections.toMutableList().apply {
                                        this[idx] = item.copy(isSelected = checked)
                                    }
                                },
                                onSelectZweck = { chosenZweck ->
                                    itemSelections = itemSelections.toMutableList().apply {
                                        this[idx] = SplitReceiptCalculator.assignItemZweck(
                                            item = item,
                                            newZweck = chosenZweck,
                                            defaultZweck = defaultZweck
                                        )
                                    }
                                },
                                onToggleRemember = { remember ->
                                    itemSelections = itemSelections.toMutableList().apply {
                                        this[idx] = item.copy(rememberRule = remember)
                                    }
                                },
                                onEditItem = { itemBeingEdited = item }
                            )
                        }
                    }
                } else {
                    // Fallback-Modus für Bons ohne erkannte Einzelartikel
                    Text(
                        text = "Sie können alle Felder vor der Übernahme noch anpassen. Danach wählen Sie im Formular nur noch den passenden Zweck aus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = editedAmount,
                        onValueChange = { editedAmount = it },
                        label = { Text("Erkannter Betrag (€)") },
                        placeholder = { Text("z. B. 12,49") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        supportingText = if (result.totalAmount == null) {
                            { Text("Kein Gesamtbetrag eindeutig erkannt – bitte kurz prüfen.") }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editedNote,
                        onValueChange = { editedNote = it },
                        label = { Text("Notiz-Vorschlag") },
                        placeholder = { Text("z. B. Einkauf bei REWE: Milch, Brot") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Optionaler Roh-Text-Blick zum Gegenprüfen
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRawText = !showRawText }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showRawText) "Erkannten Text ausblenden" else "Erkannten Text anzeigen",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showRawText) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimatedVisibility(visible = showRawText) {
                            Column {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = result.rawText.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasLineItems) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (allowApplyToSingleForm && groupedPreview.size == 1 && rulesToRemember.isEmpty()) {
                        TextButton(
                            onClick = {
                                val single = groupedPreview.first()
                                onConfirmSimple(
                                    single.formattedAmount,
                                    if (applyDetectedDate) result.detectedDate else null,
                                    single.generatedNote
                                )
                            }
                        ) {
                            Text("Ins Formular")
                        }
                    }
                    Button(
                        enabled = groupedPreview.isNotEmpty(),
                        onClick = {
                            val finalDate = if (applyDetectedDate && result.detectedDate != null) {
                                result.detectedDate
                            } else {
                                Date()
                            }
                            onConfirmSplitSave(groupedPreview, rulesToRemember, finalDate)
                        }
                    ) {
                        val label = when {
                            groupedPreview.size > 1 -> "${groupedPreview.size} Buchungen speichern"
                            else -> "Speichern"
                        }
                        Text(label)
                    }
                }
            } else {
                Button(
                    onClick = {
                        onConfirmSimple(
                            editedAmount.trim(),
                            if (applyDetectedDate) result.detectedDate else null,
                            editedNote.trim()
                        )
                    }
                ) {
                    Text("Übernehmen")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )

    // Artikel-Menge & Preis schnell nachbearbeiten
    val editingItem = itemBeingEdited
    if (editingItem != null) {
        EditReceiptItemDialog(
            item = editingItem,
            onDismiss = { itemBeingEdited = null },
            onSave = { updatedName, updatedQty, updatedPrice ->
                val idx = itemSelections.indexOfFirst { it.id == editingItem.id }
                if (idx >= 0) {
                    itemSelections = itemSelections.toMutableList().apply {
                        this[idx] = editingItem.copy(
                            name = updatedName,
                            quantity = updatedQty,
                            totalPrice = updatedPrice
                        )
                    }
                }
                itemBeingEdited = null
            }
        )
    }

    // Lern-Regel-Verwaltung direkt über das Zahnrad-Icon im Dialog
    if (showRulesManager) {
        ReceiptRulesManagerDialog(
            onDismiss = { showRulesManager = false }
        )
    }
}

@Composable
private fun SplitReceiptItemRow(
    item: SplitReceiptItemSelection,
    availableZwecke: List<String>,
    onToggleSelected: (Boolean) -> Unit,
    onSelectZweck: (String) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onEditItem: () -> Unit
) {
    var zweckMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (item.isSelected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isSelected && item.isCustomZweck) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.isSelected,
                    onCheckedChange = onToggleSelected,
                    modifier = Modifier.size(34.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onEditItem() }
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.name}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (item.isSelected) TextDecoration.None else TextDecoration.LineThrough,
                            color = if (item.isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Menge oder Preis anpassen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val priceColor = if (item.totalPrice < 0.0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                        Text(
                            text = "${ReceiptParser.formatSignedGermanAmount(item.totalPrice)} €",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = priceColor
                        )
                        if (item.matchedRuleKeyword != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Gelernt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Zweck-Auswahl pro Artikel
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.isCustomZweck) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.clickable(enabled = item.isSelected) {
                            zweckMenuExpanded = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.assignedZweck.ifBlank { "Zweck" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isCustomZweck) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = zweckMenuExpanded,
                        onDismissRequest = { zweckMenuExpanded = false }
                    ) {
                        availableZwecke.forEach { zweck ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = zweck,
                                        fontWeight = if (zweck.equals(item.assignedZweck, ignoreCase = true)) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                },
                                onClick = {
                                    zweckMenuExpanded = false
                                    onSelectZweck(zweck)
                                }
                            )
                        }
                    }
                }
            }

            // "Für zukünftige Bons merken"-Option erscheint, sobald der Zweck manuell vom Hauptzweck abweicht
            AnimatedVisibility(visible = item.isSelected && item.isCustomZweck && item.matchedRuleKeyword == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleRemember(!item.rememberRule) }
                        .padding(start = 28.dp, end = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.rememberRule,
                        onCheckedChange = onToggleRemember,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Für zukünftige Bons merken (${SplitReceiptCalculator.extractRuleKeyword(item.name)} → ${item.assignedZweck})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun EditReceiptItemDialog(
    item: SplitReceiptItemSelection,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: Int, totalPrice: Double) -> Unit
) {
    var nameText by remember(item) { mutableStateOf(item.name) }
    var quantity by remember(item) { mutableStateOf(item.quantity) }
    var priceText by remember(item) { mutableStateOf(ReceiptParser.formatSignedGermanAmount(item.totalPrice)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Artikel anpassen", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Artikelname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Menge", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Default.Remove, contentDescription = "Weniger")
                        }
                        Text(
                            text = "${quantity}x",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { if (quantity < 999) quantity++ }) {
                            Icon(Icons.Default.Add, contentDescription = "Mehr")
                        }
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Gesamtpreis dieser Zeile (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = ReceiptParser.parseFlexibleAmount(priceText) ?: item.totalPrice
                    onSave(nameText.trim().ifBlank { item.name }, quantity, parsed)
                }
            ) {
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

/**
 * Kompakte Übersicht aller gelernten Artikel-Zweck-Regeln (erreichbar über das Zahnrad-Icon
 * im Split-Bon-Dialog sowie in den Einstellungen unter "Verwaltung & Module").
 */
@Composable
fun ReceiptRulesManagerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val rulesFlow = remember(context) {
        EasyLifeDatabase.getDatabase(context).receiptItemRuleDao().getAllRulesFlow()
    }
    val rules by rulesFlow.collectAsState(initial = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Gelernte Kassenzettel-Regeln", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Diese Artikel ordnet EasyLife beim Scannen künftiger Kassenzettel automatisch dem gespeicherten Zweck zu:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (rules.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Noch keine Regeln gespeichert. Wenn Sie beim Scannen eines Bons für einen Artikel einen eigenen Zweck wählen und 'Für zukünftige Bons merken' anhaken, erscheint die Regel hier.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(rules, key = { it.keyword }) { rule ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.keyword,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "→ ${rule.zweckName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch(Dispatchers.IO) {
                                                EasyLifeDatabase.getDatabase(context)
                                                    .receiptItemRuleDao()
                                                    .deleteByKeyword(rule.keyword)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Regel löschen",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    EasyLifeDatabase.getDatabase(context)
                                        .receiptItemRuleDao()
                                        .deleteAll()
                                }
                            }
                        ) {
                            Text("Alle Regeln löschen", color = MaterialTheme.colorScheme.error)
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
}
