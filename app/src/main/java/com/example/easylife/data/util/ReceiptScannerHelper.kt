package com.example.easylife.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Eingehender digitaler Kassenbon aus einer anderen App (z. B. Kaufland, LIDL, REWE, Galerie)
 * via "Teilen -> EasyLife" (ACTION_SEND) oder "Öffnen mit -> EasyLife" (ACTION_VIEW).
 */
sealed class IncomingReceiptPayload {
    data class MediaUri(val uri: Uri, val mimeType: String?) : IncomingReceiptPayload()
    data class PlainText(val text: String) : IncomingReceiptPayload()
}

/**
 * Vom Nutzer im Vorschau-Dialog bestätigte Werte zur automatischen Vorausfüllung
 * des "Neue Buchung erfassen"-Formulars auf der Startseite.
 */
data class PrefilledReceiptDraft(
    val amountText: String?,
    val detectedDate: Date?,
    val noteText: String?
)

/**
 * Reaktive Brücke zwischen MainActivity (Share-/View-Intents), MasterFinancialBookScreen
 * (Vorschau-Dialog) und TransaktionenScreen / EditTransactionBottomSheet (Formular-Vorausfüllung).
 */
object SharedReceiptBridge {
    private val _incomingReceipt = MutableStateFlow<IncomingReceiptPayload?>(null)
    val incomingReceipt: StateFlow<IncomingReceiptPayload?> = _incomingReceipt.asStateFlow()

    private val _pendingDraft = MutableStateFlow<PrefilledReceiptDraft?>(null)
    val pendingDraft: StateFlow<PrefilledReceiptDraft?> = _pendingDraft.asStateFlow()

    private val _reviewQueue = MutableStateFlow(ReceiptReviewQueueState())
    val reviewQueue: StateFlow<ReceiptReviewQueueState> = _reviewQueue.asStateFlow()

    private val _splitSavedMessage = MutableStateFlow<String?>(null)
    val splitSavedMessage: StateFlow<String?> = _splitSavedMessage.asStateFlow()

    fun submitIncoming(payload: IncomingReceiptPayload) {
        _incomingReceipt.value = payload
    }

    fun consumeIncoming() {
        _incomingReceipt.value = null
    }

    fun submitPrefilledDraft(draft: PrefilledReceiptDraft) {
        _pendingDraft.value = draft
    }

    fun consumePrefilledDraft() {
        _pendingDraft.value = null
    }

    fun startReviewQueue(queue: ReceiptReviewQueueState) {
        _reviewQueue.value = queue
    }

    fun advanceReviewQueue(): ReceiptReviewQueueState {
        val next = _reviewQueue.value.advance()
        _reviewQueue.value = next
        return next
    }

    fun clearReviewQueue() {
        _reviewQueue.value = ReceiptReviewQueueState()
    }

    fun notifySplitReceiptSaved(message: String) {
        _splitSavedMessage.value = message
    }

    fun consumeSplitSavedMessage() {
        _splitSavedMessage.value = null
    }
}

/**
 * Kapselt die Offline-Texterkennung (Google ML Kit Text Recognition v2, Latin) für
 * Fotos, Galerie-Bilder UND digitale PDF-Kassenbons (via Android PdfRenderer)
 * sowie die Erstellung und sichere Zwischenspeicherung temporärer Scan-Dateien.
 */
object ReceiptScannerHelper {

    private val backgroundExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun getScanCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "receipt_scans").apply { mkdirs() }
        // Alte temporäre Scans (> 15 Min) aufräumen, damit der Cache klein bleibt
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { old ->
            if (now - old.lastModified() > 15 * 60 * 1000L) {
                old.delete()
            }
        }
        return dir
    }

    /**
     * Erstellt eine temporäre Bilddatei im App-Cache (`receipt_scans/`) und liefert deren
     * FileProvider-URI für `ActivityResultContracts.TakePicture`.
     */
    fun createTempReceiptUri(context: Context): Uri {
        val imageFile = File(getScanCacheDir(context), "receipt_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    /**
     * Kopiert eine aus einer fremden App geteilte Content-URI (z. B. Kaufland-PDF oder Galerie-Bild)
     * sofort in den eigenen App-Cache, solange die temporäre Intent-Leseberechtigung aktiv ist.
     */
    fun copyIncomingUriToCache(context: Context, sourceUri: Uri, mimeTypeHint: String?): Pair<Uri, String?>? {
        return try {
            val resolvedMime = mimeTypeHint
                ?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: context.contentResolver.getType(sourceUri)
            val isPdf = isPdfMimeOrPath(resolvedMime, sourceUri)
            val extension = if (isPdf) "pdf" else "img"
            val targetFile = File(getScanCacheDir(context), "shared_${System.currentTimeMillis()}.$extension")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (targetFile.length() == 0L) {
                targetFile.delete()
                return null
            }

            // Falls der Absender einen generischen MIME-Typ gesendet hat, anhand der PDF-Signatur ("%PDF-") prüfen
            val finalMime = if (isPdf || hasPdfMagicHeader(targetFile)) {
                "application/pdf"
            } else {
                resolvedMime ?: "image/*"
            }
            Uri.fromFile(targetFile) to finalMime
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Führt die On-Device-OCR (komplett offline) auf einem Bild ODER einem PDF-Kassenbon aus
     * und liefert das geparste Ergebnis auf dem Main-Thread zurück.
     */
    fun scanReceiptUri(
        context: Context,
        imageUri: Uri,
        mimeTypeHint: String? = null,
        onResult: (ReceiptParseResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        val resolvedMime = mimeTypeHint
            ?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: try {
                appContext.contentResolver.getType(imageUri)
            } catch (_: Exception) {
                null
            }

        val isPdf = isPdfMimeOrPath(resolvedMime, imageUri) || isPdfUriHeader(appContext, imageUri)
        if (isPdf) {
            scanPdfReceiptUri(appContext, imageUri, onResult, onError)
        } else {
            scanImageReceiptUri(appContext, imageUri, onResult, onError)
        }
    }

    /**
     * Wertet geteilten Klartext (z. B. text/plain aus einer anderen App) direkt offline aus.
     */
    fun scanReceiptText(
        rawText: String,
        onResult: (ReceiptParseResult) -> Unit
    ) {
        onResult(ReceiptParser.parse(rawText))
    }

    private fun scanImageReceiptUri(
        context: Context,
        imageUri: Uri,
        onResult: (ReceiptParseResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val inputImage = try {
            InputImage.fromFilePath(context, imageUri)
        } catch (_: Exception) {
            onError("Das Bild konnte nicht geladen werden. Bitte versuchen Sie es erneut.")
            return
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                try {
                    val orderedText = reconstructReceiptLines(visionText)
                    val parsed = ReceiptParser.parse(orderedText)
                    onResult(parsed)
                } catch (_: Exception) {
                    onError("Der erkannte Text konnte nicht ausgewertet werden.")
                } finally {
                    recognizer.close()
                }
            }
            .addOnFailureListener {
                recognizer.close()
                onError("Texterkennung fehlgeschlagen. Bitte achten Sie auf gutes Licht und ein scharfes Bild.")
            }
    }

    /**
     * Rendert digitale PDF-Kassenbons (z. B. Kaufland, LIDL, REWE, EDEKA) seitenweise
     * offline mit Androids eingebautem PdfRenderer und liest den Text mit ML Kit aus.
     */
    private fun scanPdfReceiptUri(
        context: Context,
        pdfUri: Uri,
        onResult: (ReceiptParseResult) -> Unit,
        onError: (String) -> Unit
    ) {
        backgroundExecutor.execute {
            var tempCopy: File? = null
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            try {
                val localFile = if (pdfUri.scheme == "file" && !pdfUri.path.isNullOrBlank()) {
                    File(pdfUri.path!!)
                } else {
                    val copied = File(getScanCacheDir(context), "pdf_scan_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(pdfUri)?.use { input ->
                        FileOutputStream(copied).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("PDF konnte nicht geöffnet werden")
                    tempCopy = copied
                    copied
                }

                pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)

                val pageCount = min(renderer.pageCount, 3)
                if (pageCount <= 0) {
                    mainHandler.post {
                        onError("Die PDF-Datei enthält keine lesbaren Seiten.")
                    }
                    return@execute
                }

                val pageTexts = mutableListOf<String>()
                for (pageIndex in 0 until pageCount) {
                    renderer.openPage(pageIndex).use { page ->
                        // Scharfe, aber speicherschonende Skalierung (~1400 px Breite, max 2800 px Höhe)
                        val targetWidth = 1400
                        val scale = targetWidth.toFloat() / max(page.width, 1).toFloat()
                        val scaledHeight = (page.height * scale).roundToInt().coerceIn(400, 2800)
                        val scaledWidth = if (page.height * scale > 2800f) {
                            (page.width * (2800f / max(page.height, 1).toFloat())).roundToInt().coerceIn(400, 1400)
                        } else {
                            targetWidth
                        }

                        val bitmap = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.ARGB_8888)
                        try {
                            // Weißer Hintergrund, da PDFs sonst transparent/schwarz gerendert werden können
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val inputImage = InputImage.fromBitmap(bitmap, 0)
                            val visionText = Tasks.await(recognizer.process(inputImage))
                            val ordered = reconstructReceiptLines(visionText)
                            if (ordered.isNotBlank()) {
                                pageTexts.add(ordered)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }

                val combinedText = pageTexts.joinToString("\n")
                val parsed = ReceiptParser.parse(combinedText)
                mainHandler.post { onResult(parsed) }
            } catch (_: Exception) {
                mainHandler.post {
                    onError("Der PDF-Kassenbon konnte nicht gelesen werden. Bitte prüfen Sie, ob die Datei nicht passwortgeschützt ist.")
                }
            } finally {
                try { recognizer.close() } catch (_: Exception) {}
                try { renderer?.close() } catch (_: Exception) {}
                try { pfd?.close() } catch (_: Exception) {}
                try { tempCopy?.delete() } catch (_: Exception) {}
            }
        }
    }

    private fun isPdfMimeOrPath(mimeType: String?, uri: Uri): Boolean {
        if (mimeType?.equals("application/pdf", ignoreCase = true) == true) return true
        val path = uri.toString().lowercase()
        return path.endsWith(".pdf") || path.contains(".pdf?")
    }

    private fun isPdfUriHeader(context: Context, uri: Uri): Boolean {
        return try {
            val header = ByteArray(5)
            val bytesRead = context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
            bytesRead >= 4 &&
                header[0] == '%'.code.toByte() &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'D'.code.toByte() &&
                header[3] == 'F'.code.toByte()
        } catch (_: Exception) {
            false
        }
    }

    private fun hasPdfMagicHeader(file: File): Boolean {
        return try {
            val header = ByteArray(5)
            val bytesRead = file.inputStream().use { it.read(header) }
            bytesRead >= 4 &&
                header[0] == '%'.code.toByte() &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'D'.code.toByte() &&
                header[3] == 'F'.code.toByte()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Ordnet erkannte Textzeilen geometrisch von oben nach unten und führt Elemente auf
     * derselben visuellen Zeile (z. B. "SUMME EUR" links und "34,89" rechts auf dem Kassenbon)
     * von links nach rechts zusammen.
     */
    private fun reconstructReceiptLines(visionText: Text): String {
        val allLines = visionText.textBlocks.flatMap { it.lines }
        if (allLines.isEmpty()) return visionText.text

        val withBox = allLines.filter { it.boundingBox != null }
        if (withBox.isEmpty()) return visionText.text

        val sortedByY = withBox.sortedBy { it.boundingBox!!.centerY() }
        val groupedRows = mutableListOf<MutableList<Text.Line>>()

        for (line in sortedByY) {
            val box = line.boundingBox!!
            val centerY = box.centerY()
            val height = max(box.height(), 12)

            val matchingRow = groupedRows.lastOrNull()?.takeIf { row ->
                val refBox = row.first().boundingBox!!
                val tolerance = max(refBox.height(), height) * 0.6f
                abs(refBox.centerY() - centerY) <= tolerance
            }

            if (matchingRow != null) {
                matchingRow.add(line)
            } else {
                groupedRows.add(mutableListOf(line))
            }
        }

        return groupedRows.joinToString("\n") { row ->
            row.sortedBy { it.boundingBox!!.left }
                .joinToString("  ") { it.text.trim() }
        }
    }
}
