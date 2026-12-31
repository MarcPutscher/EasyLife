package com.example.easylife.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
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
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Reines Geometrie-Modell einer erkannten OCR-Textzeile (isoliert testbar ohne Android-Bitmap).
 */
data class OcrLineBox(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val height: Int get() = max(bottom - top, 1)
    val width: Int get() = max(right - left, 1)
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * Eingehender digitaler Kassenbon aus einer anderen App (z. B. Kaufland, LIDL, REWE, Galerie)
 * via "Teilen -> EasyLife" (ACTION_SEND) oder "Öffnen mit -> EasyLife" (ACTION_VIEW).
 */
sealed class IncomingReceiptPayload {
    data class MediaUri(val uri: Uri, val mimeType: String?) : IncomingReceiptPayload()
    data class MultipleMediaUris(val items: List<Pair<Uri, String?>>) : IncomingReceiptPayload()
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

    private val backgroundExecutor by lazy { Executors.newSingleThreadExecutor() }
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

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
     * Scannt mehrere Teil-Fotos (oder PDFs) eines langen Kassenzettels sequenziell offline,
     * fügt alle erkannten Texte mit automatischer Überlappungs-Deduplizierung zusammen
     * und liefert ein einziges vereintes [ReceiptParseResult].
     */
    fun scanMultipleReceiptUris(
        context: Context,
        items: List<Pair<Uri, String?>>,
        onProgress: ((currentPart: Int, totalParts: Int) -> Unit)? = null,
        onResult: (ReceiptParseResult) -> Unit,
        onError: (String) -> Unit
    ) {
        if (items.isEmpty()) {
            onError("Keine Bilder zum Scannen ausgewählt.")
            return
        }
        if (items.size == 1) {
            val single = items.first()
            onProgress?.invoke(1, 1)
            scanReceiptUri(context, single.first, single.second, onResult, onError)
            return
        }

        val appContext = context.applicationContext
        backgroundExecutor.execute {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val partTexts = mutableListOf<String>()
                for ((index, pair) in items.withIndex()) {
                    val (uri, mimeHint) = pair
                    mainHandler.post { onProgress?.invoke(index + 1, items.size) }

                    val resolvedMime = mimeHint
                        ?.takeIf { it.isNotBlank() && it != "*/*" }
                        ?: try {
                            appContext.contentResolver.getType(uri)
                        } catch (_: Exception) {
                            null
                        }

                    val text = if (isPdfMimeOrPath(resolvedMime, uri) || isPdfUriHeader(appContext, uri)) {
                        extractPdfTextSync(appContext, uri, recognizer)
                    } else {
                        extractImageTextSync(appContext, uri, recognizer)
                    }
                    if (text.isNotBlank()) {
                        partTexts.add(text)
                    }
                }

                val mergedText = ReceiptParser.mergeMultiPartReceiptTexts(partTexts)
                val parsed = ReceiptParser.parse(mergedText)
                mainHandler.post { onResult(parsed) }
            } catch (_: Exception) {
                mainHandler.post {
                    onError("Mindestens ein Teil-Foto konnte nicht gelesen werden. Bitte achten Sie auf scharfe Bilder und gutes Licht.")
                }
            } finally {
                try { recognizer.close() } catch (_: Exception) {}
            }
        }
    }

    private fun extractImageTextSync(
        context: Context,
        imageUri: Uri,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): String {
        var fullBitmap: Bitmap? = null
        return try {
            val decoded = decodeOrientedBitmapIfTall(context, imageUri)
            if (decoded != null) {
                fullBitmap = decoded
                runTiledOcrOnBitmap(decoded, recognizer)
            } else {
                val inputImage = InputImage.fromFilePath(context, imageUri)
                val visionText = Tasks.await(recognizer.process(inputImage))
                reconstructReceiptLines(visionText)
            }
        } finally {
            try { fullBitmap?.recycle() } catch (_: Exception) {}
        }
    }

    private fun extractPdfTextSync(
        context: Context,
        pdfUri: Uri,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): String {
        var tempCopy: File? = null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            val localFile = if (pdfUri.scheme == "file" && !pdfUri.path.isNullOrBlank()) {
                File(pdfUri.path!!)
            } else {
                val copied = File(getScanCacheDir(context), "pdf_multi_${System.currentTimeMillis()}.pdf")
                context.contentResolver.openInputStream(pdfUri)?.use { input ->
                    FileOutputStream(copied).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("PDF konnte nicht geöffnet werden")
                tempCopy = copied
                copied
            }

            pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)

            val pageCount = min(renderer.pageCount, 3)
            val pageTexts = mutableListOf<String>()
            for (pageIndex in 0 until pageCount) {
                renderer.openPage(pageIndex).use { page ->
                    val targetWidth = 1200
                    val scale = targetWidth.toFloat() / max(page.width, 1).toFloat()
                    val rawHeight = (page.height * scale).roundToInt()
                    val maxHeight = 9600
                    val scaledHeight = rawHeight.coerceIn(400, maxHeight)
                    val scaledWidth = if (rawHeight > maxHeight) {
                        (page.width * (maxHeight.toFloat() / max(page.height, 1).toFloat())).roundToInt().coerceIn(600, targetWidth)
                    } else {
                        targetWidth
                    }

                    val bitmap = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.RGB_565)
                    try {
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val ordered = runTiledOcrOnBitmap(bitmap, recognizer)
                        if (ordered.isNotBlank()) {
                            pageTexts.add(ordered)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
            pageTexts.joinToString("\n")
        } finally {
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
            try { tempCopy?.delete() } catch (_: Exception) {}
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
        backgroundExecutor.execute {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            var fullBitmap: Bitmap? = null
            try {
                // Prüfen, ob das Bild ein sehr langes Hochformat ist (z. B. langer digitaler Bon / Scroll-Screenshot)
                val decoded = decodeOrientedBitmapIfTall(context, imageUri)
                if (decoded != null) {
                    fullBitmap = decoded
                    val orderedText = runTiledOcrOnBitmap(decoded, recognizer)
                    val parsed = ReceiptParser.parse(orderedText)
                    mainHandler.post { onResult(parsed) }
                } else {
                    val inputImage = InputImage.fromFilePath(context, imageUri)
                    val visionText = Tasks.await(recognizer.process(inputImage))
                    val orderedText = reconstructReceiptLines(visionText)
                    val parsed = ReceiptParser.parse(orderedText)
                    mainHandler.post { onResult(parsed) }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    onError("Texterkennung fehlgeschlagen. Bitte achten Sie auf gutes Licht und ein scharfes Bild.")
                }
            } finally {
                try { fullBitmap?.recycle() } catch (_: Exception) {}
                try { recognizer.close() } catch (_: Exception) {}
            }
        }
    }

    /**
     * Lädt ein Bild nur dann als Bitmap zum Kacheln, wenn es ein hohes Hochformat (Höhe > 1,8x Breite)
     * besitzt – normale Kamera-Fotos laufen direkt über InputImage.fromFilePath.
     */
    private fun decodeOrientedBitmapIfTall(context: Context, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            val rotation = readExifRotation(context, uri)
            val effW = if (rotation == 90 || rotation == 270) rawH else rawW
            val effH = if (rotation == 90 || rotation == 270) rawW else rawH
            if (effH <= effW * 1.8f) return null

            // Schonende Skalierung auf max ~1400 px Breite
            var sampleSize = 1
            while (effW / (sampleSize * 2) >= 1200) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                if (rotated !== bmp) bmp.recycle()
                rotated
            } else {
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Rendert digitale PDF-Kassenbons (z. B. Kaufland 1080x4750, LIDL, REWE, EDEKA) seitenweise
     * offline mit Androids PdfRenderer und kachelt sehr lange Hochformat-Seiten an sauberen
     * Weißzeilen-Lücken, sodass ML Kit niemals die Breite herunterskaliert (gestochen scharfe Ziffern!).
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
                        // Volle Schärfe bei 1200 px Breite (RGB_565 = nur 2 Bytes/Pixel)
                        val targetWidth = 1200
                        val scale = targetWidth.toFloat() / max(page.width, 1).toFloat()
                        val rawHeight = (page.height * scale).roundToInt()
                        val maxHeight = 9600
                        val scaledHeight = rawHeight.coerceIn(400, maxHeight)
                        val scaledWidth = if (rawHeight > maxHeight) {
                            (page.width * (maxHeight.toFloat() / max(page.height, 1).toFloat())).roundToInt().coerceIn(600, targetWidth)
                        } else {
                            targetWidth
                        }

                        val bitmap = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.RGB_565)
                        try {
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val ordered = runTiledOcrOnBitmap(bitmap, recognizer)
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

    /**
     * Zerlegt sehr hohe Kassenbon-Bitmaps (z. B. 1200x5280) an echten weißen Zwischenräumen
     * in handliche Kacheln (~1400 px Höhe), damit ML Kit keine interne Herunterskalierung vornimmt
     * und keine Textzeile mitten durchgeschnitten wird.
     */
    private fun runTiledOcrOnBitmap(
        fullBitmap: Bitmap,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): String {
        val width = fullBitmap.width
        val height = fullBitmap.height
        val maxTileHeight = max((width * 1.35f).roundToInt(), 1300)

        if (height <= maxTileHeight) {
            val visionText = Tasks.await(recognizer.process(InputImage.fromBitmap(fullBitmap, 0)))
            return reconstructReceiptLines(visionText)
        }

        val tileTexts = mutableListOf<String>()
        var currentTop = 0

        while (currentTop < height) {
            val remaining = height - currentTop
            val cutY = if (remaining <= maxTileHeight + 250) {
                height
            } else {
                findCleanWhitespaceSplitY(fullBitmap, currentTop + maxTileHeight)
            }
            val tileHeight = (cutY - currentTop).coerceAtLeast(1)

            val tile = Bitmap.createBitmap(fullBitmap, 0, currentTop, width, tileHeight)
            try {
                val visionText = Tasks.await(recognizer.process(InputImage.fromBitmap(tile, 0)))
                val text = reconstructReceiptLines(visionText)
                if (text.isNotBlank()) {
                    tileTexts.add(text)
                }
            } finally {
                tile.recycle()
            }

            if (cutY <= currentTop) break
            currentTop = cutY
        }

        return tileTexts.joinToString("\n")
    }

    /**
     * Sucht im Bereich ±140 px um [targetY] die hellste horizontale Pixelzeile (reine Weißzeile
     * zwischen zwei Bon-Textzeilen), damit beim Kacheln kein einziges Zeichen zerschnitten wird.
     */
    private fun findCleanWhitespaceSplitY(bitmap: Bitmap, targetY: Int): Int {
        val width = bitmap.width
        val height = bitmap.height
        val minY = (targetY - 140).coerceIn(1, height - 1)
        val maxY = (targetY + 140).coerceIn(minY, height - 1)
        val rowPixels = IntArray(width)

        return findCleanWhitespaceSplitYFromDarkCounts(
            minY = minY,
            maxY = maxY,
            targetY = targetY
        ) { y ->
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            var darkCount = 0
            // Jedes 2. Pixel prüfen reicht völlig & ist doppelt so schnell
            var x = 0
            while (x < width) {
                val p = rowPixels[x]
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                if (r < 210 || g < 210 || b < 210) {
                    darkCount++
                }
                x += 2
            }
            darkCount
        }
    }

    /**
     * Reine JVM-testbare Kernlogik für die Weißzeilen-Suche beim Kacheln langer Bons:
     * Wählt im Bereich [minY..maxY] die Pixelzeile mit den wenigsten dunklen Pixeln
     * (bei Gleichstand gewinnt die kleinste Distanz zu [targetY]).
     */
    internal fun findCleanWhitespaceSplitYFromDarkCounts(
        minY: Int,
        maxY: Int,
        targetY: Int,
        darkCountAtRow: (y: Int) -> Int
    ): Int {
        val clampedMin = minY.coerceAtLeast(0)
        val clampedMax = maxY.coerceAtLeast(clampedMin)
        var bestY = targetY.coerceIn(clampedMin, clampedMax)
        var bestDarkCount = Int.MAX_VALUE
        var bestDistance = Int.MAX_VALUE

        for (y in clampedMin..clampedMax) {
            val darkCount = darkCountAtRow(y)
            val dist = abs(y - targetY)
            if (darkCount < bestDarkCount || (darkCount == bestDarkCount && dist < bestDistance)) {
                bestDarkCount = darkCount
                bestDistance = dist
                bestY = y
                if (darkCount == 0 && dist <= 16) break
            }
        }
        return bestY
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
     * Ordnet erkannte ML-Kit-Textzeilen strikt nach ihrer vertikalen `boundingBox.top`-Koordinate
     * und führt ausschließlich echte Spalten derselben visuellen Zeile zusammen.
     */
    private fun reconstructReceiptLines(visionText: Text): String {
        val allLines = visionText.textBlocks.flatMap { it.lines }
        if (allLines.isEmpty()) return visionText.text

        val boxes = allLines.mapNotNull { line ->
            val b = line.boundingBox ?: return@mapNotNull null
            val t = line.text.trim()
            if (t.isEmpty()) null else OcrLineBox(t, b.left, b.top, b.right, b.bottom)
        }
        if (boxes.isEmpty()) return visionText.text

        return reconstructLinesFromBoxes(boxes)
    }

    /**
     * Deterministische Zeilensortierung nach `top`-Koordinate + perspektivischer Neigungskorrektur
     * (Deskew) + horizontalem Spalten-Schutz:
     * 1. Schätzt aus nicht überlappenden Links↔Rechts-Boxpaaren die globale Zeilen-Steigung sowie
     *    deren lineare Perspektiv-Änderung von oben nach unten (`s(y) = s0 + s1 * normY`).
     *    Bei geraden/sauberen Bons bleibt `(s0, s1) == (0, 0)` unverändert.
     * 2. Gruppiert anschließend Boxen anhand ihrer entzerrten Y-Koordinaten mit horizontalem
     *    Spalten-Schutz (verhindert das Verrutschen benachbarter Zeilen bei schrägen Fotos).
     */
    fun reconstructLinesFromBoxes(boxes: List<OcrLineBox>): String {
        if (boxes.isEmpty()) return ""

        val (slopeS0, slopeS1, xRef, yMid, yHalfSpan) = estimatePerspectiveBaselineTilt(boxes)
        val hasTilt = slopeS0 != 0f || slopeS1 != 0f

        data class AdjustedBox(
            val box: OcrLineBox,
            val adjTop: Float,
            val adjBottom: Float,
            val adjCenterY: Float
        ) {
            val height: Float get() = max(adjBottom - adjTop, 1f)
        }

        val adjustedBoxes = boxes.map { box ->
            if (!hasTilt) {
                AdjustedBox(box, box.top.toFloat(), box.bottom.toFloat(), box.centerY)
            } else {
                val normY = (box.centerY - yMid) / yHalfSpan
                val slope = slopeS0 + slopeS1 * normY
                val shift = slope * ((box.left + box.right) / 2f - xRef)
                AdjustedBox(
                    box = box,
                    adjTop = box.top - shift,
                    adjBottom = box.bottom - shift,
                    adjCenterY = box.centerY - shift
                )
            }
        }

        val sortedByTop = adjustedBoxes.sortedWith(compareBy<AdjustedBox> { it.adjTop }.thenBy { it.box.left })
        val groupedRows = mutableListOf<MutableList<AdjustedBox>>()

        for (item in sortedByTop) {
            var targetRow: MutableList<AdjustedBox>? = null

            // Nur die jüngsten 4 Zeilen prüfen, um O(n) & strikte vertikale Reihenfolge zu wahren
            val searchStart = max(0, groupedRows.size - 4)
            for (rIdx in groupedRows.lastIndex downTo searchStart) {
                val row = groupedRows[rIdx]
                val refTop = row.map { it.adjTop.toDouble() }.average().toFloat()
                val refBottom = row.map { it.adjBottom.toDouble() }.average().toFloat()
                val refHeight = max(refBottom - refTop, 1f)
                val minHeight = min(refHeight, item.height)

                val verticalOverlap = min(refBottom, item.adjBottom) - max(refTop, item.adjTop)
                val centerDist = abs(((refTop + refBottom) / 2f) - item.adjCenterY)
                val sameVerticalLine = verticalOverlap >= minHeight * 0.45f && centerDist <= minHeight * 0.55f

                if (!sameVerticalLine) continue

                // Horizontaler Spalten-Schutz: überlappt die Box horizontal stark mit einem vorhandenen Element der Zeile,
                // handelt es sich um die nächste Zeile darunter (nicht um eine Spalte rechts daneben)!
                val overlapsHorizontally = row.any { existing ->
                    val xOverlap = min(existing.box.right, item.box.right) - max(existing.box.left, item.box.left)
                    val minW = min(existing.box.width, item.box.width).toFloat()
                    xOverlap > minW * 0.30f
                }

                if (!overlapsHorizontally) {
                    targetRow = row
                    break
                }
            }

            if (targetRow != null) {
                targetRow.add(item)
            } else {
                groupedRows.add(mutableListOf(item))
            }
        }

        // Zeilen final strikt nach ihrem kleinsten entzerrten `top` sortieren, innerhalb jeder Zeile von links nach rechts
        return groupedRows
            .sortedBy { row -> row.minOf { it.adjTop } }
            .joinToString("\n") { row ->
                row.sortedBy { it.box.left }
                    .joinToString("  ") { it.box.text }
            }
    }

    private data class TiltModel(
        val s0: Float,
        val s1: Float,
        val xRef: Float,
        val yMid: Float,
        val yHalfSpan: Float
    )

    /**
     * Schätzt per zweistufiger Grob-/Fein-Raster-Suche (< 0,5 ms) die Zeilen-Neigung `s(y) = s0 + s1 * normY`
     * für leicht gekippte oder perspektivisch verzerrte Kassenbon-Fotos.
     * Gibt `(0f, 0f)` zurück, sobald ein Bon gerade ist oder zu wenige Spaltenpaare vorliegen.
     */
    private fun estimatePerspectiveBaselineTilt(boxes: List<OcrLineBox>): TiltModel {
        if (boxes.size < 4) return TiltModel(0f, 0f, 0f, 0f, 1f)

        val minX = boxes.minOf { it.left }.toFloat()
        val maxX = boxes.maxOf { it.right }.toFloat()
        val minY = boxes.minOf { it.top }.toFloat()
        val maxY = boxes.maxOf { it.bottom }.toFloat()
        val xSpan = maxX - minX
        val ySpan = maxY - minY
        if (xSpan < 100f || ySpan < 50f) return TiltModel(0f, 0f, minX, minY, 1f)

        val heights = boxes.map { it.height }.sorted()
        val medianHeight = max(heights[heights.size / 2].toFloat(), 8f)
        val yMid = (minY + maxY) / 2f
        val yHalfSpan = max(ySpan / 2f, 1f)

        // Kandidaten-Paare aus horizontal getrennten Spalten (z. B. Artikelname links ↔ Preis rechts)
        val dxList = ArrayList<Float>()
        val dyList = ArrayList<Float>()
        val normYList = ArrayList<Float>()
        val minDx = xSpan * 0.22f
        val maxDy = medianHeight * 2.4f

        for (i in boxes.indices) {
            val a = boxes[i]
            val aCx = (a.left + a.right) / 2f
            for (j in boxes.indices) {
                if (i == j) continue
                val b = boxes[j]
                if (b.left <= a.left) continue
                val bCx = (b.left + b.right) / 2f
                val dx = bCx - aCx
                if (dx < minDx) continue

                val xOverlap = min(a.right, b.right) - max(a.left, b.left)
                val minW = min(a.width, b.width).toFloat()
                if (xOverlap > minW * 0.25f) continue

                val dy = b.centerY - a.centerY
                if (abs(dy) > maxDy) continue

                dxList.add(dx)
                dyList.add(dy)
                normYList.add((((a.centerY + b.centerY) / 2f) - yMid) / yHalfSpan)
            }
        }

        val pairCount = dxList.size
        if (pairCount < 3) return TiltModel(0f, 0f, minX, yMid, yHalfSpan)

        val sigma = max(medianHeight * 0.22f, 3f)
        val invTwoSigmaSq = 1f / (2f * sigma * sigma)
        val maxResidual = medianHeight * 0.65f

        fun rawAlignmentScore(s0: Float, s1: Float): Double {
            var score = 0.0
            for (k in 0 until pairCount) {
                val predictedDy = (s0 + s1 * normYList[k]) * dxList[k]
                val residual = abs(dyList[k] - predictedDy)
                if (residual <= maxResidual) {
                    score += exp((-(residual * residual) * invTwoSigmaSq).toDouble())
                }
            }
            return score
        }

        fun penalizedScore(s0: Float, s1: Float): Double {
            return rawAlignmentScore(s0, s1) - (s0 * s0 * 4.0 + s1 * s1 * 2.0)
        }

        val zeroRaw = rawAlignmentScore(0f, 0f)
        var bestS0 = 0f
        var bestS1 = 0f
        var bestPenalized = penalizedScore(0f, 0f)

        // Grob-Raster: Neigung ±8° (s0 ∈ [-0.14, +0.14]), Perspektiv-Gradient s1 ∈ [-0.08, +0.08]
        for (i0 in -14..14) {
            val s0 = i0 * 0.01f
            for (i1 in -4..4) {
                val s1 = i1 * 0.02f
                val sc = penalizedScore(s0, s1)
                if (sc > bestPenalized) {
                    bestPenalized = sc
                    bestS0 = s0
                    bestS1 = s1
                }
            }
        }

        // Fein-Raster rund um das Grob-Optimum
        val centerS0 = bestS0
        val centerS1 = bestS1
        for (i0 in -5..5) {
            val s0 = (centerS0 + i0 * 0.002f).coerceIn(-0.15f, 0.15f)
            for (i1 in -5..5) {
                val s1 = (centerS1 + i1 * 0.004f).coerceIn(-0.09f, 0.09f)
                val sc = penalizedScore(s0, s1)
                if (sc > bestPenalized) {
                    bestPenalized = sc
                    bestS0 = s0
                    bestS1 = s1
                }
            }
        }

        val bestRaw = rawAlignmentScore(bestS0, bestS1)
        val significantImprovement = bestRaw > zeroRaw + 0.35 &&
            (abs(bestS0) >= 0.008f || abs(bestS1) >= 0.008f)

        return if (significantImprovement) {
            TiltModel(bestS0, bestS1, minX, yMid, yHalfSpan)
        } else {
            TiltModel(0f, 0f, minX, yMid, yHalfSpan)
        }
    }
}
