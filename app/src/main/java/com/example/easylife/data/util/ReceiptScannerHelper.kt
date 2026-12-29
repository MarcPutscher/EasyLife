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
        var bestY = targetY.coerceIn(minY, maxY)
        var bestDarkCount = Int.MAX_VALUE
        var bestDistance = Int.MAX_VALUE

        for (y in minY..maxY) {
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
     * Deterministische Zeilensortierung nach `top`-Koordinate + horizontalem Spalten-Schutz:
     * Zwei Elemente werden nur dann zu einer Zeile verbunden, wenn sie vertikal stark überlappen
     * UND horizontal getrennte Spalten bilden (verhindert das Verrutschen benachbarter Zeilen
     * wie "Bananen kg" + "Zwischensumme" oder "Knoblauch Kg" + "Äpfel Pink Lady kg").
     */
    fun reconstructLinesFromBoxes(boxes: List<OcrLineBox>): String {
        if (boxes.isEmpty()) return ""

        val sortedByTop = boxes.sortedWith(compareBy<OcrLineBox> { it.top }.thenBy { it.left })
        val groupedRows = mutableListOf<MutableList<OcrLineBox>>()

        for (box in sortedByTop) {
            var targetRow: MutableList<OcrLineBox>? = null

            // Nur die jüngsten 3 Zeilen prüfen, um O(n) & strikte vertikale Reihenfolge zu wahren
            val searchStart = max(0, groupedRows.size - 3)
            for (rIdx in groupedRows.lastIndex downTo searchStart) {
                val row = groupedRows[rIdx]
                val refTop = row.map { it.top }.average().toFloat()
                val refBottom = row.map { it.bottom }.average().toFloat()
                val refHeight = max(refBottom - refTop, 1f)
                val minHeight = min(refHeight, box.height.toFloat())

                val verticalOverlap = min(refBottom, box.bottom.toFloat()) - max(refTop, box.top.toFloat())
                val centerDist = abs(((refTop + refBottom) / 2f) - box.centerY)
                val sameVerticalLine = verticalOverlap >= minHeight * 0.45f && centerDist <= minHeight * 0.55f

                if (!sameVerticalLine) continue

                // Horizontaler Spalten-Schutz: überlappt die Box horizontal stark mit einem vorhandenen Element der Zeile,
                // handelt es sich um die nächste Zeile darunter (nicht um eine Spalte rechts daneben)!
                val overlapsHorizontally = row.any { existing ->
                    val xOverlap = min(existing.right, box.right) - max(existing.left, box.left)
                    val minW = min(existing.width, box.width).toFloat()
                    xOverlap > minW * 0.30f
                }

                if (!overlapsHorizontally) {
                    targetRow = row
                    break
                }
            }

            if (targetRow != null) {
                targetRow.add(box)
            } else {
                groupedRows.add(mutableListOf(box))
            }
        }

        // Zeilen final strikt nach ihrem kleinsten `top` sortieren, innerhalb jeder Zeile von links nach rechts
        return groupedRows
            .sortedBy { row -> row.minOf { it.top } }
            .joinToString("\n") { row ->
                row.sortedBy { it.left }
                    .joinToString("  ") { it.text }
            }
    }
}
