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
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.IncomingReceiptPayload
import com.example.easylife.data.util.ReceiptArchiveStorage
import com.example.easylife.data.util.ReceiptItemConfidence
import com.example.easylife.data.util.ReceiptParseResult
import com.example.easylife.data.util.ReceiptParser
import com.example.easylife.data.util.ReceiptQueueEntry
import com.example.easylife.data.util.ReceiptReviewQueueState
import com.example.easylife.data.util.ReceiptScannerHelper
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.SplitReceiptCalculator
import com.example.easylife.data.util.SplitReceiptItemSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * Kompakter Einstiegs-Button "Kassenzettel scannen" inkl. Quellenauswahl
 * (Kamera, Galerie oder PDF/Datei), Offline-OCR über Google ML Kit und
 * interaktivem Split-Bon-Dialog mit schrittweiser Formular-Prüfung (Queue-Workflow).
 */
@Composable
fun ReceiptScannerButton(
    onStartReviewQueue: (queue: ReceiptReviewQueueState) -> Unit,
    defaultZweckHint: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showSourceDialog by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanProgressText by remember { mutableStateOf("Kassenzettel wird gelesen...") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var parsedResult by remember { mutableStateOf<ReceiptParseResult?>(null) }
    var lastScannedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingScanParts by remember { mutableStateOf<List<Pair<Uri, String>>>(emptyList()) }
    var showMultiPartDialog by remember { mutableStateOf(false) }

    fun processParts(parts: List<Pair<Uri, String>>) {
        if (parts.isEmpty()) return
        lastScannedUri = parts.first().first
        showMultiPartDialog = false
        isScanning = true
        scanError = null
        scanProgressText = if (parts.size > 1) {
            "Lese Teil 1 von ${parts.size}..."
        } else {
            "Kassenzettel wird gelesen..."
        }
        val uriPairs = parts.map { it.first to null as String? }
        ReceiptScannerHelper.scanMultipleReceiptUris(
            context = context,
            items = uriPairs,
            onProgress = { current, total ->
                scanProgressText = if (total > 1) {
                    "Lese Teil $current von $total..."
                } else {
                    "Kassenzettel wird gelesen..."
                }
            },
            onResult = { result ->
                isScanning = false
                pendingScanParts = emptyList()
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
            pendingScanParts = pendingScanParts + (uri to "Foto")
            showMultiPartDialog = true
        }
    }

    val pickMultipleVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val newParts = uris.map { it to "Galerie" }
            if (pendingScanParts.isEmpty() && newParts.size == 1) {
                // Einzelbild aus Galerie wie gewohnt sofort ohne Zwischenschritt auswerten
                processParts(newParts)
            } else {
                pendingScanParts = pendingScanParts + newParts
                showMultiPartDialog = true
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (pendingScanParts.isEmpty()) {
                processParts(listOf(uri to "Datei/PDF"))
            } else {
                pendingScanParts = pendingScanParts + (uri to "Datei/PDF")
                showMultiPartDialog = true
            }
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
                text = scanProgressText,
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

    // 1. Quellenauswahl-Dialog: Kamera, Galerie (1 oder mehrere Fotos) oder PDF/Datei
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
                        text = "Wählen Sie aus, wie der Kassenbon eingelesen werden soll. Lange Kassenzettel können Sie einfach in 2 oder mehr Fotos aufteilen – alles läuft 100 % offline.",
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
                        Text("Foto aufnehmen (auch mehrteilig)")
                    }

                    OutlinedButton(
                        onClick = {
                            showSourceDialog = false
                            pickMultipleVisualMediaLauncher.launch(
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
                        Text("Aus Galerie wählen (1 oder mehrere)")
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
                                text = "Tipp: Digitale Kassenbons (z. B. Kaufland) oder mehrere Bon-Fotos aus Ihrer Galerie können Sie auch direkt über 'Teilen → EasyLife' einlesen!",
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

    // 1b. Mehr-Foto-Sammel-Dialog für lange Kassenzettel (Teil 1, Teil 2, Teil 3 ...)
    if (showMultiPartDialog && pendingScanParts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                showMultiPartDialog = false
                pendingScanParts = emptyList()
            },
            title = {
                Text(
                    text = if (pendingScanParts.size == 1) {
                        "Teil 1 bereit – langer Zettel?"
                    } else {
                        "${pendingScanParts.size} Bon-Teile bereit"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fotografieren Sie lange Kassenzettel einfach in 2–3 Abschnitten von oben nach unten. Überlappende Zeilen erkennt EasyLife automatisch und zählt nichts doppelt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        pendingScanParts.forEachIndexed { idx, (_, sourceLabel) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Teil ${idx + 1} ($sourceLabel)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (pendingScanParts.size > 1) {
                                            IconButton(
                                                enabled = idx > 0,
                                                onClick = {
                                                    val copy = pendingScanParts.toMutableList()
                                                    val tmp = copy[idx - 1]
                                                    copy[idx - 1] = copy[idx]
                                                    copy[idx] = tmp
                                                    pendingScanParts = copy
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Nach oben",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                enabled = idx < pendingScanParts.lastIndex,
                                                onClick = {
                                                    val copy = pendingScanParts.toMutableList()
                                                    val tmp = copy[idx + 1]
                                                    copy[idx + 1] = copy[idx]
                                                    copy[idx] = tmp
                                                    pendingScanParts = copy
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDownward,
                                                    contentDescription = "Nach unten",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val updated = pendingScanParts.toMutableList().apply { removeAt(idx) }
                                                pendingScanParts = updated
                                                if (updated.isEmpty()) showMultiPartDialog = false
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Teil entfernen",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            showMultiPartDialog = false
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
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Weiteres Foto aufnehmen (Teil ${pendingScanParts.size + 1})")
                    }

                    OutlinedButton(
                        onClick = {
                            showMultiPartDialog = false
                            pickMultipleVisualMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Weiteres Bild aus Galerie hinzufügen")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { processParts(pendingScanParts) }
                ) {
                    val btnLabel = if (pendingScanParts.size == 1) {
                        "Jetzt auswerten"
                    } else {
                        "Alle ${pendingScanParts.size} Teile auswerten"
                    }
                    Text(btnLabel)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMultiPartDialog = false
                        pendingScanParts = emptyList()
                    }
                ) {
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

    // 3. Interaktiver Split-Bon-Prüfdialog -> übergibt Prüf-Warteschlange ans reguläre Formular
    val currentResult = parsedResult
    if (currentResult != null) {
        ReceiptPreviewConfirmDialog(
            result = currentResult,
            defaultZweckHint = defaultZweckHint,
            sourceReceiptUri = lastScannedUri,
            onDismiss = { parsedResult = null },
            onConfirmQueue = { queue, rulesToSave ->
                parsedResult = null
                coroutineScope.launch {
                    if (rulesToSave.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            EasyLifeDatabase.getDatabase(context)
                                .receiptItemRuleDao()
                                .upsertRules(rulesToSave)
                        }
                    }
                    onStartReviewQueue(queue)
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
    var scanProgressMessage by remember { mutableStateOf("Geteilter Kassenbon wird offline ausgelesen...") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var parsedResult by remember { mutableStateOf<ReceiptParseResult?>(null) }
    var lastSharedUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(incomingPayload) {
        val payload = incomingPayload ?: return@LaunchedEffect
        SharedReceiptBridge.consumeIncoming()
        scanError = null
        parsedResult = null
        lastSharedUri = when (payload) {
            is IncomingReceiptPayload.MediaUri -> payload.uri
            is IncomingReceiptPayload.MultipleMediaUris -> payload.items.firstOrNull()?.first
            is IncomingReceiptPayload.PlainText -> null
        }
        isScanning = true
        scanProgressMessage = "Geteilter Kassenbon wird offline ausgelesen..."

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

            is IncomingReceiptPayload.MultipleMediaUris -> {
                scanProgressMessage = "Lese Teil 1 von ${payload.items.size}..."
                ReceiptScannerHelper.scanMultipleReceiptUris(
                    context = context,
                    items = payload.items,
                    onProgress = { cur, total ->
                        scanProgressMessage = "Lese Teil $cur von $total..."
                    },
                    onResult = { result ->
                        isScanning = false
                        if (result.rawText.isBlank()) {
                            scanError = "In den geteilten Fotos wurde kein lesbarer Text erkannt."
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
                    Text(scanProgressMessage)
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
            sourceReceiptUri = lastSharedUri,
            onDismiss = { parsedResult = null },
            onConfirmQueue = { queue, rulesToSave ->
                parsedResult = null
                coroutineScope.launch {
                    if (rulesToSave.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            EasyLifeDatabase.getDatabase(context)
                                .receiptItemRuleDao()
                                .upsertRules(rulesToSave)
                        }
                    }
                    SharedReceiptBridge.startReviewQueue(queue)
                    onNavigateToHome()
                }
            }
        )
    }
}

/**
 * Interaktiver Split-Bon-Dialog:
 * - Hauptschalter "Alle Artikel in Notizen übernehmen" + individuelle "In Notiz"-Auswahl pro Artikel
 * - Checkbox, Menge/Preis-Bearbeitung, Zweck-Auswahl & "Für zukünftige Bons merken" pro Artikel
 * - Direkt-Button (Zahnrad) zum Ansehen, Bearbeiten, Neuanlegen und Löschen von Lern-Regeln
 * - Übergibt alle resultierenden Buchungen als Prüf-Warteschlange (Queue) an das reguläre Formular
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreviewConfirmDialog(
    result: ReceiptParseResult,
    defaultZweckHint: String? = null,
    sourceReceiptUri: Uri? = null,
    onDismiss: () -> Unit,
    onConfirmQueue: (queue: ReceiptReviewQueueState, rulesToSave: List<ReceiptItemRuleEntity>) -> Unit
) {
    val context = LocalContext.current
    val dialogScope = rememberCoroutineScope()
    val showExtraInfo by ExtraInfoState.showExtraInfo.collectAsState()
    var saveToArchive by remember(result, sourceReceiptUri) { mutableStateOf(false) }

    var availableZwecke by remember { mutableStateOf<List<String>>(emptyList()) }
    var learnedRules by remember { mutableStateOf<List<ReceiptItemRuleEntity>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }
    var showRulesManager by remember { mutableStateOf(false) }

    var defaultZweck by remember { mutableStateOf(defaultZweckHint ?: "") }
    var defaultZweckExpanded by remember { mutableStateOf(false) }
    var matchedMerchantRule by remember(result) { mutableStateOf<ReceiptItemRuleEntity?>(null) }
    var merchantZweckManuallyChanged by remember(result) { mutableStateOf(false) }
    var rememberMerchantRule by remember(result) { mutableStateOf(false) }

    var itemSelections by remember(result) { mutableStateOf<List<SplitReceiptItemSelection>>(emptyList()) }
    var itemBeingEdited by remember { mutableStateOf<SplitReceiptItemSelection?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showItemList by remember(result) { mutableStateOf(false) }
    var showOnlyWarningItems by remember(result) { mutableStateOf(false) }

    // Direkt bearbeitbarer Endbetrag (startet immer mit dem echten Bon-Endbetrag, falls erkannt)
    var editedAmount by remember(result) { mutableStateOf(result.formattedAmount ?: "") }
    var isTotalManuallyEdited by remember(result) { mutableStateOf(false) }
    var editedNote by remember(result) { mutableStateOf(result.suggestedNote) }
    var applyDetectedDate by remember(result) { mutableStateOf(result.detectedDate != null) }
    var showRawText by remember { mutableStateOf(false) }

    // Zwecke & gespeicherte Lern-Regeln laden (auch nach Schließen des Regel-Editors aktualisieren)
    LaunchedEffect(result, showRulesManager) {
        if (showRulesManager) return@LaunchedEffect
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

        val merchantRule = SplitReceiptCalculator.findMatchingMerchantRule(
            merchantName = result.merchantName,
            rawText = result.rawText,
            rules = loadedRules
        )
        val resolvedMerchantZweck = merchantRule?.zweckName?.let { ruleZweck ->
            if (loadedZwecke.isEmpty()) {
                ruleZweck
            } else {
                loadedZwecke.firstOrNull { it.equals(ruleZweck, ignoreCase = true) }
            }
        }
        matchedMerchantRule = if (resolvedMerchantZweck != null) merchantRule else null

        val initialDefault = when {
            !isLoaded && resolvedMerchantZweck != null -> resolvedMerchantZweck
            isLoaded && !merchantZweckManuallyChanged && resolvedMerchantZweck != null -> resolvedMerchantZweck
            defaultZweck.isNotBlank() && loadedZwecke.any { it.equals(defaultZweck, ignoreCase = true) } ->
                loadedZwecke.first { it.equals(defaultZweck, ignoreCase = true) }
            !defaultZweckHint.isNullOrBlank() && loadedZwecke.any { it.equals(defaultZweckHint, ignoreCase = true) } ->
                loadedZwecke.first { it.equals(defaultZweckHint, ignoreCase = true) }
            loadedZwecke.any { it.equals("Einkauf", ignoreCase = true) } ->
                loadedZwecke.first { it.equals("Einkauf", ignoreCase = true) }
            loadedZwecke.isNotEmpty() -> loadedZwecke.first()
            else -> "Einkauf"
        }
        val previousDefault = defaultZweck
        defaultZweck = initialDefault

        if (!isLoaded && result.lineItems.isNotEmpty()) {
            val initialSelections = SplitReceiptCalculator.buildInitialSelections(
                lineItems = result.lineItems,
                defaultZweck = initialDefault,
                rules = loadedRules,
                availableZweckNames = loadedZwecke,
                includeAllInNote = false
            )
            itemSelections = initialSelections
            if (result.totalAmount == null && editedAmount.isBlank()) {
                val initialItemsTotal = SplitReceiptCalculator.calculateSelectedTotal(initialSelections)
                editedAmount = ReceiptParser.formatGermanAmount(initialItemsTotal)
            }
        } else if (isLoaded && itemSelections.isNotEmpty()) {
            val withDefault = if (!previousDefault.equals(initialDefault, ignoreCase = true)) {
                SplitReceiptCalculator.applyDefaultZweckChange(itemSelections, initialDefault)
            } else {
                itemSelections
            }
            // Neue/geänderte Regeln aus dem Regel-Editor sofort auf noch nicht manuell überschriebene Zeilen anwenden
            itemSelections = SplitReceiptCalculator.reapplyRulesToUneditedItems(
                items = withDefault,
                defaultZweck = initialDefault,
                rules = loadedRules,
                availableZweckNames = loadedZwecke
            )
        }
        isLoaded = true
    }

    val hasLineItems = itemSelections.isNotEmpty()
    val selectedTotal = remember(itemSelections) {
        SplitReceiptCalculator.calculateSelectedTotal(itemSelections)
    }
    val parsedEditedTotal = remember(editedAmount) {
        ReceiptParser.parseFlexibleAmount(editedAmount.replace("€", ""))
    }
    val isEditedTotalInvalid = editedAmount.isNotBlank() && parsedEditedTotal == null
    val effectiveTotal = parsedEditedTotal ?: result.totalAmount ?: selectedTotal
    val baseGroupedPreview = remember(itemSelections, result.merchantName) {
        SplitReceiptCalculator.groupSelectedItemsByZweck(itemSelections, result.merchantName)
    }
    val groupedPreview = remember(baseGroupedPreview, effectiveTotal, defaultZweck, result.merchantName) {
        SplitReceiptCalculator.applyTotalOverride(
            groups = baseGroupedPreview,
            targetTotal = effectiveTotal,
            primaryZweck = defaultZweck.ifBlank { "Einkauf" },
            fallbackMerchantName = result.merchantName
        )
    }
    val missingDiffToReceiptTotal = remember(effectiveTotal, selectedTotal, itemSelections.size) {
        if (itemSelections.isNotEmpty()) {
            val diff = effectiveTotal - selectedTotal
            if (kotlin.math.abs(diff) > 0.01) diff else null
        } else {
            null
        }
    }
    val selectedCount = remember(itemSelections) { itemSelections.count { it.isSelected } }
    val allSelectedInNote = remember(itemSelections) {
        val selected = itemSelections.filter { it.isSelected }
        selected.isNotEmpty() && selected.all { it.includeInNote }
    }
    val rulesToRemember = remember(itemSelections, rememberMerchantRule, result.merchantName, defaultZweck) {
        val itemRules = SplitReceiptCalculator.collectRulesToRemember(itemSelections)
        val merchantName = result.merchantName?.trim()
        val merchantRuleToSave = if (rememberMerchantRule && !merchantName.isNullOrBlank() && defaultZweck.isNotBlank()) {
            SplitReceiptCalculator.buildNormalizedRule(
                rawKeyword = merchantName,
                zweckName = defaultZweck,
                isMerchantRule = true
            )
        } else {
            null
        }
        if (merchantRuleToSave != null) itemRules + merchantRuleToSave else itemRules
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
                            if (showExtraInfo) {
                                Text(
                                    text = "${learnedRules.size} Regel(n)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { showRulesManager = true }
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

                // Haupt-Zweck des Bons (sowohl im Split-Bon- als auch im Fallback-Modus)
                if (availableZwecke.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = defaultZweckExpanded,
                        onExpandedChange = { defaultZweckExpanded = !defaultZweckExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = defaultZweck,
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text(
                                    if (matchedMerchantRule != null && !merchantZweckManuallyChanged) {
                                        "Haupt-Zweck (Händler-Regel erkannt)"
                                    } else {
                                        "Haupt-Zweck für diesen Bon"
                                    }
                                )
                            },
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
                                        merchantZweckManuallyChanged = true
                                        if (!result.merchantName.isNullOrBlank()) {
                                            val differsFromRule = matchedMerchantRule == null ||
                                                !matchedMerchantRule!!.zweckName.equals(zweck, ignoreCase = true)
                                            rememberMerchantRule = differsFromRule
                                        }
                                        if (itemSelections.isNotEmpty()) {
                                            itemSelections = SplitReceiptCalculator.applyDefaultZweckChange(
                                                items = itemSelections,
                                                newDefaultZweck = zweck
                                            )
                                        }
                                        defaultZweckExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    val merchantLabel = result.merchantName?.trim()
                    if (!merchantLabel.isNullOrBlank() && merchantZweckManuallyChanged && defaultZweck.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rememberMerchantRule = !rememberMerchantRule },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rememberMerchantRule,
                                onCheckedChange = { rememberMerchantRule = it },
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Händler '$merchantLabel' für zukünftige Bons merken (→ $defaultZweck)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (hasLineItems) {

                    // Globaler Hauptschalter: Alle Artikel in Notizen übernehmen
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                itemSelections = SplitReceiptCalculator.applyGlobalIncludeInNote(
                                    items = itemSelections,
                                    includeAll = !allSelectedInNote
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = allSelectedInNote,
                                onCheckedChange = { checked ->
                                    itemSelections = SplitReceiptCalculator.applyGlobalIncludeInNote(
                                        items = itemSelections,
                                        includeAll = checked
                                    )
                                }
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Notes,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Alle Artikel in Notizen übernehmen",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Auch einzeln pro Artikel über 'In Notiz' steuerbar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Live-Zusammenfassung, direkt bearbeitbarer Endbetrag & Zweck-Gruppen-Vorschau
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    text = "${ReceiptParser.formatGermanAmount(effectiveTotal)} €",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            OutlinedTextField(
                                value = editedAmount,
                                onValueChange = {
                                    editedAmount = it
                                    isTotalManuallyEdited = true
                                },
                                label = { Text("Endbetrag (€) – direkt bearbeitbar") },
                                placeholder = { Text("z. B. 24,50") },
                                singleLine = true,
                                isError = isEditedTotalInvalid,
                                supportingText = if (isEditedTotalInvalid) {
                                    { Text("Bitte einen gültigen Betrag eingeben (z. B. 24,50).") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (kotlin.math.abs(effectiveTotal - selectedTotal) > 0.01) {
                                val diff = kotlin.math.abs(effectiveTotal - selectedTotal)
                                val formattedItemsSum = ReceiptParser.formatGermanAmount(selectedTotal)
                                val formattedEffective = ReceiptParser.formatGermanAmount(effectiveTotal)
                                val formattedDiff = ReceiptParser.formatGermanAmount(diff)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (!isTotalManuallyEdited && result.totalAmount != null) {
                                                "Hinweis: Nicht alle Artikel wurden erfasst (berechnete Artikel-Summe: $formattedItemsSum €, Abweichung: $formattedDiff €). Es wird trotzdem der Endbetrag ($formattedEffective €) verwendet."
                                            } else {
                                                "Hinweis: Berechnete Artikel-Summe ist $formattedItemsSum € (Abweichung: $formattedDiff €). Es wird dein eingetragener Endbetrag ($formattedEffective €) verwendet."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "Stattdessen Artikel-Summe ($formattedItemsSum €) übernehmen",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable {
                                                editedAmount = formattedItemsSum
                                                isTotalManuallyEdited = false
                                            }
                                        )
                                    }
                                }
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
                                Text(
                                    text = if (groupedPreview.size > 1) {
                                        "Sie prüfen anschließend alle ${groupedPreview.size} Buchungen nacheinander im normalen Formular."
                                    } else {
                                        "Die Daten werden zur finalen Prüfung ins normale Formular übernommen."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Ausklappbare interaktive Artikel-Liste (standardmäßig eingeklappt)
                    val errorItemCount = remember(itemSelections) {
                        itemSelections.count { it.confidence == ReceiptItemConfidence.ERROR }
                    }
                    val unsureItemCount = remember(itemSelections) {
                        itemSelections.count { it.confidence == ReceiptItemConfidence.UNSURE }
                    }
                    val warningItemCount = errorItemCount + unsureItemCount
                    val headerBorderColor = when {
                        errorItemCount > 0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                        unsureItemCount > 0 -> Color(0xFFF57C00).copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(if (warningItemCount > 0) 1.5.dp else 1.dp, headerBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showItemList = !showItemList },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (showItemList) {
                                            "Artikel ausblenden (${itemSelections.size})"
                                        } else {
                                            "Artikel anzeigen & anpassen (${itemSelections.size})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (warningItemCount > 0) {
                                            "Farbig markierte Artikel kurz prüfen & antippen zum Korrigieren"
                                        } else {
                                            "Auswahl, Preise, Notiz, Zweck & fehlende Artikel"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (warningItemCount > 0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (errorItemCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ErrorOutline,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = if (errorItemCount == 1) "1 Problem" else "$errorItemCount Probleme",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onErrorContainer
                                                        )
                                                    }
                                                }
                                            }
                                            if (unsureItemCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFFFB300).copy(alpha = 0.24f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.WarningAmber,
                                                            contentDescription = null,
                                                            tint = Color(0xFFE65100),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = "$unsureItemCount unsicher",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFE65100)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = if (showItemList) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showItemList) "Artikelliste einklappen" else "Artikelliste ausklappen",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = showItemList) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (warningItemCount > 0) {
                                            Arrangement.SpaceBetween
                                        } else {
                                            Arrangement.End
                                        },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (warningItemCount > 0) {
                                            FilterChip(
                                                selected = showOnlyWarningItems,
                                                onClick = { showOnlyWarningItems = !showOnlyWarningItems },
                                                label = {
                                                    Text(
                                                        text = "Nur auffällige ($warningItemCount)",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (errorItemCount > 0) {
                                                            Icons.Default.ErrorOutline
                                                        } else {
                                                            Icons.Default.WarningAmber
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            )
                                        }
                                        TextButton(
                                            onClick = { showAddItemDialog = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Artikel",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    val filterWarningsActive = showOnlyWarningItems && warningItemCount > 0
                                    itemSelections.forEachIndexed { idx, item ->
                                        if (filterWarningsActive && !item.hasRecognitionWarning) {
                                            return@forEachIndexed
                                        }
                                        SplitReceiptItemRow(
                                            item = item,
                                            availableZwecke = availableZwecke,
                                            onToggleSelected = { checked ->
                                                val updatedList = itemSelections.toMutableList().apply {
                                                    this[idx] = item.copy(isSelected = checked)
                                                }
                                                itemSelections = updatedList
                                                if (!isTotalManuallyEdited) {
                                                    val delta = if (checked) item.totalPrice else -item.totalPrice
                                                    val adjusted = (effectiveTotal + delta).coerceAtLeast(0.0)
                                                    editedAmount = ReceiptParser.formatGermanAmount(adjusted)
                                                }
                                            },
                                            onToggleIncludeInNote = { include ->
                                                itemSelections = SplitReceiptCalculator.toggleItemIncludeInNote(
                                                    items = itemSelections,
                                                    itemId = item.id,
                                                    include = include
                                                )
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

                                    OutlinedButton(
                                        onClick = { showAddItemDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Fehlenden Artikel hinzufügen",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Fallback-Modus für Bons ohne erkannte Einzelartikel
                    Text(
                        text = "Sie können alle Felder vor der Übernahme noch anpassen. Danach prüfen und speichern Sie die Buchung wie gewohnt im Formular.",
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

                    OutlinedButton(
                        onClick = { showAddItemDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Artikel manuell hinzufügen",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Optional: Bon-Foto direkt im lokalen Beleg- & Garantie-Archiv speichern
                if (sourceReceiptUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveToArchive = !saveToArchive }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveToArchive,
                            onCheckedChange = { saveToArchive = it }
                        )
                        Column {
                            Text(
                                text = "Foto im Beleg-Archiv speichern",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Platzsparend als lokales WebP (für Garantie & Nachweise)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Optionaler Roh-Text-Blick zum Gegenprüfen (nur bei aktivierten „Zusätzlichen Infos“)
                if (showExtraInfo) {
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
            }
        },
        confirmButton = {
            val archiveIfRequested = {
                val uriToArchive = sourceReceiptUri
                if (saveToArchive && uriToArchive != null) {
                    val archiveTitle = result.merchantName?.takeIf { it.isNotBlank() }
                        ?: defaultZweck.takeIf { it.isNotBlank() }
                        ?: "Kassenbon"
                    val archiveAmount = editedAmount.trim().let { if (it.isNotBlank()) "$it €" else "" }
                    val purchaseMillis = (if (applyDetectedDate) result.detectedDate?.time else null)
                        ?: System.currentTimeMillis()
                    dialogScope.launch(Dispatchers.IO) {
                        ReceiptArchiveStorage.saveReceiptFromUri(
                            context = context,
                            uri = uriToArchive,
                            title = archiveTitle,
                            zweckName = defaultZweck,
                            amountText = archiveAmount,
                            purchaseDateMillis = purchaseMillis,
                            warrantyMonths = 0,
                            note = editedNote.trim()
                        )
                    }
                }
            }

            if (hasLineItems) {
                Button(
                    enabled = groupedPreview.isNotEmpty() && !isEditedTotalInvalid,
                    onClick = {
                        archiveIfRequested()
                        val dateToApply = if (applyDetectedDate) result.detectedDate else null
                        val queue = SplitReceiptCalculator.buildReviewQueue(
                            groups = groupedPreview,
                            detectedDate = dateToApply
                        )
                        onConfirmQueue(queue, rulesToRemember)
                    }
                ) {
                    val label = if (groupedPreview.size > 1) {
                        "${groupedPreview.size} Buchungen prüfen"
                    } else {
                        "Im Formular prüfen"
                    }
                    Text(label)
                }
            } else {
                Button(
                    onClick = {
                        archiveIfRequested()
                        val entry = ReceiptQueueEntry(
                            zweckName = defaultZweck.takeIf { it.isNotBlank() },
                            amountText = editedAmount.trim().takeIf { it.isNotBlank() },
                            detectedDate = if (applyDetectedDate) result.detectedDate else null,
                            noteText = editedNote.trim()
                        )
                        onConfirmQueue(
                            ReceiptReviewQueueState(entries = listOf(entry), currentIndex = 0),
                            rulesToRemember
                        )
                    }
                ) {
                    Text("Im Formular prüfen")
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
                    val oldItemsSum = selectedTotal
                    val updatedList = itemSelections.toMutableList().apply {
                        this[idx] = editingItem.copy(
                            name = updatedName,
                            quantity = updatedQty,
                            totalPrice = updatedPrice,
                            confidence = ReceiptItemConfidence.HIGH,
                            warningReason = null
                        )
                    }
                    itemSelections = updatedList
                    if (!isTotalManuallyEdited &&
                        (result.totalAmount == null || kotlin.math.abs(effectiveTotal - oldItemsSum) <= 0.01)
                    ) {
                        val newItemsSum = SplitReceiptCalculator.calculateSelectedTotal(updatedList)
                        editedAmount = ReceiptParser.formatGermanAmount(newItemsSum)
                    }
                }
                itemBeingEdited = null
            }
        )
    }

    // Fehlenden Artikel manuell zur Liste hinzufügen (aktualisiert Betrag & Gruppen live)
    if (showAddItemDialog) {
        AddReceiptItemDialog(
            defaultZweck = defaultZweck.ifBlank { "Einkauf" },
            availableZwecke = availableZwecke,
            learnedRules = learnedRules,
            suggestedMissingAmount = missingDiffToReceiptTotal,
            onDismiss = { showAddItemDialog = false },
            onAdd = { addedName, addedQty, addedPrice, explicitlyChosenZweck ->
                val wasEmpty = itemSelections.isEmpty()
                val oldItemsSum = selectedTotal
                val updatedList = SplitReceiptCalculator.addManualItem(
                    items = itemSelections,
                    name = addedName,
                    quantity = addedQty,
                    totalPrice = addedPrice,
                    defaultZweck = defaultZweck.ifBlank { "Einkauf" },
                    selectedZweck = explicitlyChosenZweck,
                    rules = learnedRules,
                    availableZweckNames = availableZwecke,
                    includeInNote = itemSelections.any { it.includeInNote }
                )
                itemSelections = updatedList
                if (!isTotalManuallyEdited &&
                    (result.totalAmount == null || kotlin.math.abs(effectiveTotal - oldItemsSum) <= 0.01)
                ) {
                    val newItemsSum = SplitReceiptCalculator.calculateSelectedTotal(updatedList)
                    editedAmount = ReceiptParser.formatGermanAmount(newItemsSum)
                }
                if (wasEmpty) {
                    showItemList = true
                }
                showAddItemDialog = false
            }
        )
    }

    // Lern-Regel-Verwaltung (Ansehen, Bearbeiten, Neu anlegen, Löschen) direkt über das Zahnrad-Icon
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
    onToggleIncludeInNote: (Boolean) -> Unit,
    onSelectZweck: (String) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onEditItem: () -> Unit
) {
    var zweckMenuExpanded by remember { mutableStateOf(false) }

    val rowBackgroundColor = when {
        !item.isSelected -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        item.confidence == ReceiptItemConfidence.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f)
        item.confidence == ReceiptItemConfidence.UNSURE -> Color(0xFFFFB300).copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surface
    }
    val rowBorderColor = when {
        !item.isSelected -> MaterialTheme.colorScheme.outlineVariant
        item.confidence == ReceiptItemConfidence.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.80f)
        item.confidence == ReceiptItemConfidence.UNSURE -> Color(0xFFF57C00).copy(alpha = 0.78f)
        item.isCustomZweck -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val rowBorderWidth = if (item.isSelected && item.hasRecognitionWarning) 1.5.dp else 1.dp

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = rowBackgroundColor,
        border = BorderStroke(width = rowBorderWidth, color = rowBorderColor),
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
                        if (item.hasRecognitionWarning) {
                            Icon(
                                imageVector = if (item.confidence == ReceiptItemConfidence.ERROR) {
                                    Icons.Default.ErrorOutline
                                } else {
                                    Icons.Default.WarningAmber
                                },
                                contentDescription = if (item.confidence == ReceiptItemConfidence.ERROR) {
                                    "Erkennungsproblem"
                                } else {
                                    "Unsichere Erkennung"
                                },
                                tint = if (item.confidence == ReceiptItemConfidence.ERROR) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    Color(0xFFE65100)
                                },
                                modifier = Modifier.size(14.dp)
                            )
                        }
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
                    if (item.hasRecognitionWarning) {
                        val isError = item.confidence == ReceiptItemConfidence.ERROR
                        Text(
                            text = item.warningReason ?: if (isError) {
                                "Erkennungsproblem – zum Korrigieren antippen"
                            } else {
                                "Erkennung unsicher – kurz gegenprüfen"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isError) MaterialTheme.colorScheme.error else Color(0xFFE65100),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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

            // Individuelle "In Notiz"-Auswahl pro Artikel
            AnimatedVisibility(visible = item.isSelected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (item.includeInNote) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        } else {
                            Color.Transparent
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.includeInNote) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.clickable { onToggleIncludeInNote(!item.includeInNote) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Notes,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (item.includeInNote) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (item.includeInNote) "In Notiz ✓" else "Nicht in Notiz",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.includeInNote) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReceiptItemDialog(
    defaultZweck: String,
    availableZwecke: List<String>,
    learnedRules: List<ReceiptItemRuleEntity>,
    suggestedMissingAmount: Double?,
    onDismiss: () -> Unit,
    onAdd: (name: String, quantity: Int, totalPrice: Double, explicitlyChosenZweck: String?) -> Unit
) {
    var nameText by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf(1) }
    var priceText by remember { mutableStateOf("") }
    var zweckExpanded by remember { mutableStateOf(false) }
    var zweckManuallyChosen by remember { mutableStateOf(false) }
    var manualZweck by remember(defaultZweck) { mutableStateOf(defaultZweck) }

    val matchedRule = remember(nameText, learnedRules) {
        SplitReceiptCalculator.findMatchingRule(nameText, learnedRules)
    }
    val resolvedRuleZweck = remember(matchedRule, availableZwecke) {
        matchedRule?.zweckName?.let { ruleZweck ->
            if (availableZwecke.isEmpty()) {
                ruleZweck
            } else {
                availableZwecke.firstOrNull { it.equals(ruleZweck, ignoreCase = true) }
            }
        }
    }
    val displayedZweck = if (zweckManuallyChosen) {
        manualZweck
    } else {
        resolvedRuleZweck ?: defaultZweck
    }

    val parsedPrice = remember(priceText) {
        ReceiptParser.parseFlexibleAmount(priceText.replace("€", ""))
    }
    val isPriceInvalid = priceText.isNotBlank() && parsedPrice == null
    val canConfirm = nameText.trim().isNotEmpty() && parsedPrice != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Artikel hinzufügen", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Artikelname") },
                    placeholder = { Text("z. B. Vollmilch, Brot, Pfand") },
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
                    placeholder = { Text("z. B. 2,49 (oder -0,25 für Rabatt/Pfand)") },
                    singleLine = true,
                    isError = isPriceInvalid,
                    supportingText = if (isPriceInvalid) {
                        { Text("Bitte einen gültigen Betrag eingeben (z. B. 2,49).") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestedMissingAmount != null) {
                    val formattedSuggestion = if (suggestedMissingAmount < 0.0) {
                        ReceiptParser.formatSignedGermanAmount(suggestedMissingAmount)
                    } else {
                        ReceiptParser.formatGermanAmount(suggestedMissingAmount)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { priceText = formattedSuggestion }
                    ) {
                        Text(
                            text = if (suggestedMissingAmount > 0.0) {
                                "Fehlender Betrag zur Bon-Summe: $formattedSuggestion € (tippen zum Übernehmen)"
                            } else {
                                "Differenz zur Bon-Summe: $formattedSuggestion € (tippen zum Übernehmen)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (availableZwecke.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = zweckExpanded,
                        onExpandedChange = { zweckExpanded = !zweckExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = displayedZweck,
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text(
                                    if (!zweckManuallyChosen && resolvedRuleZweck != null) {
                                        "Zweck (Regel erkannt)"
                                    } else {
                                        "Zweck"
                                    }
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = zweckExpanded)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = zweckExpanded,
                            onDismissRequest = { zweckExpanded = false }
                        ) {
                            availableZwecke.forEach { zweck ->
                                DropdownMenuItem(
                                    text = { Text(zweck) },
                                    onClick = {
                                        manualZweck = zweck
                                        zweckManuallyChosen = true
                                        zweckExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canConfirm,
                onClick = {
                    val finalPrice = parsedPrice ?: return@Button
                    onAdd(
                        nameText.trim(),
                        quantity,
                        finalPrice,
                        if (zweckManuallyChosen) manualZweck else null
                    )
                }
            ) {
                Text("Hinzufügen")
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
 * Vollständige Verwaltung aller gelernten Artikel-Zweck-Regeln:
 * Ansehen, manuell neu anlegen, Stichwort & Zweck bearbeiten sowie einzeln/komplett löschen.
 * Erreichbar über das Zahnrad-Icon im Split-Bon-Dialog sowie in den Einstellungen.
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

    var availableZwecke by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCreateRuleDialog by remember { mutableStateOf(false) }
    var ruleToEdit by remember { mutableStateOf<ReceiptItemRuleEntity?>(null) }

    LaunchedEffect(Unit) {
        availableZwecke = withContext(Dispatchers.IO) {
            EasyLifeDatabase.getDatabase(context).zweckDao().getActiveZwecke()
                .mapNotNull { it.benutzerdefinierterZweck?.substringBefore(':')?.trim()?.takeIf { n -> n.isNotEmpty() } }
                .distinct()
        }
    }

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
                    text = "EasyLife ordnet erkannte Händler (gesamter Bon) und einzelne Artikel beim Scannen automatisch dem gespeicherten Zweck zu:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { showCreateRuleDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Neue Regel anlegen")
                }

                if (rules.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Noch keine Regeln gespeichert. Legen Sie oben manuell eine Regel an (z. B. Händler 'Deutsche Post → Sonstiges' oder Artikel 'katzenstreu → Tiere') oder merken Sie Zuordnungen direkt beim Scannen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    val sortedRules = remember(rules) {
                        rules.sortedWith(
                            compareByDescending<ReceiptItemRuleEntity> { SplitReceiptCalculator.isMerchantRule(it) }
                                .thenBy { SplitReceiptCalculator.getDisplayKeyword(it).lowercase() }
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(sortedRules, key = { it.keyword }) { rule ->
                            val isMerchant = SplitReceiptCalculator.isMerchantRule(rule)
                            val displayKeyword = SplitReceiptCalculator.getDisplayKeyword(rule)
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
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (isMerchant) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                }
                                            ) {
                                                Text(
                                                    text = if (isMerchant) "Händler" else "Artikel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isMerchant) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    },
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Text(
                                                text = displayKeyword,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "→ ${rule.zweckName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { ruleToEdit = rule },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Regel bearbeiten",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    EasyLifeDatabase.getDatabase(context)
                                                        .receiptItemRuleDao()
                                                        .deleteByKeyword(rule.keyword)
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Regel löschen",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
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

    if (showCreateRuleDialog) {
        EditReceiptRuleDialog(
            existingRule = null,
            availableZwecke = availableZwecke,
            onDismiss = { showCreateRuleDialog = false },
            onSave = { _, newRule ->
                showCreateRuleDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    EasyLifeDatabase.getDatabase(context)
                        .receiptItemRuleDao()
                        .upsertRule(newRule)
                }
            }
        )
    }

    val editingRule = ruleToEdit
    if (editingRule != null) {
        EditReceiptRuleDialog(
            existingRule = editingRule,
            availableZwecke = availableZwecke,
            onDismiss = { ruleToEdit = null },
            onSave = { oldKeyword, newRule ->
                ruleToEdit = null
                coroutineScope.launch(Dispatchers.IO) {
                    val dao = EasyLifeDatabase.getDatabase(context).receiptItemRuleDao()
                    if (oldKeyword != null) {
                        dao.replaceRule(oldKeyword, newRule)
                    } else {
                        dao.upsertRule(newRule)
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditReceiptRuleDialog(
    existingRule: ReceiptItemRuleEntity?,
    availableZwecke: List<String>,
    onDismiss: () -> Unit,
    onSave: (oldKeyword: String?, newRule: ReceiptItemRuleEntity) -> Unit
) {
    var isMerchantRule by remember(existingRule) {
        mutableStateOf(existingRule?.let { SplitReceiptCalculator.isMerchantRule(it) } ?: false)
    }
    var keywordText by remember(existingRule) {
        mutableStateOf(existingRule?.let { SplitReceiptCalculator.getDisplayKeyword(it) } ?: "")
    }
    var selectedZweck by remember(existingRule, availableZwecke) {
        mutableStateOf(
            existingRule?.zweckName
                ?: availableZwecke.firstOrNull()
                ?: "Einkauf"
        )
    }
    var zweckExpanded by remember { mutableStateOf(false) }
    var keywordError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingRule != null) "Regel bearbeiten" else "Neue Regel anlegen",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isMerchantRule,
                        onClick = { isMerchantRule = false },
                        label = { Text("Artikel") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isMerchantRule,
                        onClick = { isMerchantRule = true },
                        label = { Text("Händler (ganzer Bon)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = if (isMerchantRule) {
                        "Sobald dieser Händler auf einem Kassenzettel erkannt wird, wird der gesamte Bon automatisch diesem Zweck zugeordnet (z. B. Deutsche Post → Sonstiges)."
                    } else {
                        "Sobald ein Artikelname auf dem Kassenzettel dieses Stichwort enthält, wird automatisch der gewählte Zweck vorgeschlagen."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = keywordText,
                    onValueChange = {
                        keywordText = it
                        keywordError = null
                    },
                    label = {
                        Text(
                            if (isMerchantRule) {
                                "Händlername (z. B. Deutsche Post)"
                            } else {
                                "Artikel-Stichwort (z. B. katzenstreu)"
                            }
                        )
                    },
                    singleLine = true,
                    isError = keywordError != null,
                    supportingText = keywordError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = zweckExpanded,
                    onExpandedChange = { zweckExpanded = !zweckExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedZweck,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Zugeordneter Zweck") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zweckExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = zweckExpanded,
                        onDismissRequest = { zweckExpanded = false }
                    ) {
                        availableZwecke.forEach { zweck ->
                            DropdownMenuItem(
                                text = { Text(zweck) },
                                onClick = {
                                    selectedZweck = zweck
                                    zweckExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = SplitReceiptCalculator.buildNormalizedRule(
                        rawKeyword = keywordText,
                        zweckName = selectedZweck,
                        isMerchantRule = isMerchantRule
                    )
                    if (normalized == null) {
                        keywordError = "Bitte mindestens 2 Zeichen eingeben."
                    } else {
                        onSave(existingRule?.keyword, normalized)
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
