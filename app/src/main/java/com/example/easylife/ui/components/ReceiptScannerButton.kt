package com.example.easylife.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.easylife.data.util.IncomingReceiptPayload
import com.example.easylife.data.util.PrefilledReceiptDraft
import com.example.easylife.data.util.ReceiptParseResult
import com.example.easylife.data.util.ReceiptScannerHelper
import com.example.easylife.data.util.SharedReceiptBridge
import java.util.Date

/**
 * Kompakter Einstiegs-Button "Kassenzettel scannen" inkl. Quellenauswahl
 * (System-Kamera via TakePicture oder Galerie via PickVisualMedia), Offline-OCR
 * über Google ML Kit und editierbarem Vorschau- & Übernahme-Dialog.
 */
@Composable
fun ReceiptScannerButton(
    onApplyScanResult: (amountText: String?, detectedDate: Date?, noteText: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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

    // 1. Quellenauswahl-Dialog: Foto aufnehmen vs. Aus Galerie wählen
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

    // 2. Fehler-Dialog (falls Scan fehlschlägt oder kein Text lesbar war)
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

    // 3. Editierbarer Vorschau- & Übernahme-Dialog
    val currentResult = parsedResult
    if (currentResult != null) {
        ReceiptPreviewConfirmDialog(
            result = currentResult,
            onDismiss = { parsedResult = null },
            onConfirm = { editedAmount, dateToApply, editedNote ->
                parsedResult = null
                onApplyScanResult(
                    editedAmount.takeIf { it.isNotBlank() },
                    dateToApply,
                    editedNote.takeIf { it.isNotBlank() }
                )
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
            onDismiss = { parsedResult = null },
            onConfirm = { editedAmount, dateToApply, editedNote ->
                parsedResult = null
                SharedReceiptBridge.submitPrefilledDraft(
                    PrefilledReceiptDraft(
                        amountText = editedAmount.takeIf { it.isNotBlank() },
                        detectedDate = dateToApply,
                        noteText = editedNote.takeIf { it.isNotBlank() }
                    )
                )
                onNavigateToHome()
            }
        )
    }
}

@Composable
fun ReceiptPreviewConfirmDialog(
    result: ReceiptParseResult,
    onDismiss: () -> Unit,
    onConfirm: (editedAmount: String, dateToApply: Date?, editedNote: String) -> Unit
) {
    var editedAmount by remember(result) { mutableStateOf(result.formattedAmount ?: "") }
    var editedNote by remember(result) { mutableStateOf(result.suggestedNote) }
    var applyDetectedDate by remember(result) { mutableStateOf(result.detectedDate != null) }
    var showRawText by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Erkannte Daten prüfen", fontWeight = FontWeight.Bold)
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
                        Text(
                            text = "Erkannter Händler: ${result.merchantName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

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
                                    text = "Haken entfernen, um das heutige Datum zu behalten",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = editedNote,
                    onValueChange = { editedNote = it },
                    label = { Text("Notiz-Vorschlag") },
                    placeholder = { Text("z. B. Einkauf bei REWE: Milch, Brot") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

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
            Button(
                onClick = {
                    onConfirm(
                        editedAmount.trim(),
                        if (applyDetectedDate) result.detectedDate else null,
                        editedNote.trim()
                    )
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
