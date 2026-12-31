package com.example.easylife.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Ein lokal im internen App-Speicher (`files/receipt_archive/`) archiviertes Kassenbon-
 * oder Rechnungsfoto inklusive optionaler Transaktions-Verknüpfung und Garantie-Laufzeit.
 */
data class ArchivedReceipt(
    val id: String,
    val transaktionId: Int? = null,
    val title: String,
    val zweckName: String = "",
    val amountText: String = "",
    val purchaseDateMillis: Long,
    val warrantyMonths: Int = 0,
    val fileName: String,
    val note: String = "",
    val createdAtMillis: Long = purchaseDateMillis
)

enum class WarrantyStatus {
    NONE,
    ACTIVE,
    EXPIRING_SOON,
    EXPIRED
}

enum class ReceiptArchiveFilter(val label: String) {
    ALL("Alle"),
    WITH_WARRANTY("Mit Garantie"),
    EXPIRING_SOON("Bald ablaufend"),
    EXPIRED("Abgelaufen")
}

/**
 * Verwaltet lokale, platzsparend komprimierte WebP-Belegfotos (100 % offline) sowie
 * Garantie-Metadaten schema-frei in `EasyLifePreferences`, sodass bestehende Room-v2-Backups
 * jederzeit vollständig kompatibel bleiben.
 */
object ReceiptArchiveStorage {
    const val KEY_RECEIPT_ARCHIVE_V1 = "Beta_Receipt_Archive_V1"
    private const val DIR_NAME = "receipt_archive"
    private const val MAX_ARCHIVE_DIM_PX = 1280
    private const val WEBP_QUALITY = 78
    private const val EXPIRING_SOON_DAYS = 60L
    private const val MILLIS_PER_DAY = 86_400_000L

    private val _receipts = MutableStateFlow<List<ArchivedReceipt>>(emptyList())
    val receipts: StateFlow<List<ArchivedReceipt>> = _receipts.asStateFlow()

    private val thumbCache = LruCache<String, ImageBitmap>(48)

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        _receipts.value = deserializeReceipts(prefs.getString(KEY_RECEIPT_ARCHIVE_V1, null))
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun receiptsForTransaction(transaktionId: Int): List<ArchivedReceipt> {
        return _receipts.value.filter { it.transaktionId == transaktionId }
    }

    fun archiveDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getReceiptFile(context: Context, fileName: String): File {
        return File(archiveDir(context), fileName)
    }

    fun createTempCameraUri(context: Context): Uri {
        val scanDir = File(context.applicationContext.cacheDir, "receipt_scans")
        if (!scanDir.exists()) scanDir.mkdirs()
        val tempFile = File(scanDir, "archive_cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context.applicationContext,
            "${context.applicationContext.packageName}.fileprovider",
            tempFile
        )
    }

    /**
     * Speichert ein Foto oder die erste Seite eines PDF-Belegs platzsparend als WebP (~80–150 KB).
     */
    fun saveReceiptFromUri(
        context: Context,
        uri: Uri,
        title: String,
        zweckName: String = "",
        amountText: String = "",
        purchaseDateMillis: Long = System.currentTimeMillis(),
        warrantyMonths: Int = 0,
        transaktionId: Int? = null,
        note: String = ""
    ): ArchivedReceipt? {
        ensureInitialized(context)
        val bitmap = decodeScaledBitmapFromUri(context, uri, MAX_ARCHIVE_DIM_PX) ?: return null
        return try {
            saveReceiptFromBitmap(
                context = context,
                bitmap = bitmap,
                title = title,
                zweckName = zweckName,
                amountText = amountText,
                purchaseDateMillis = purchaseDateMillis,
                warrantyMonths = warrantyMonths,
                transaktionId = transaktionId,
                note = note
            )
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    fun saveReceiptFromBitmap(
        context: Context,
        bitmap: Bitmap,
        title: String,
        zweckName: String = "",
        amountText: String = "",
        purchaseDateMillis: Long = System.currentTimeMillis(),
        warrantyMonths: Int = 0,
        transaktionId: Int? = null,
        note: String = ""
    ): ArchivedReceipt? {
        ensureInitialized(context)
        val id = UUID.randomUUID().toString().replace("-", "").take(12)
        val fileName = "receipt_${transaktionId ?: "free"}_$id.webp"
        val targetFile = getReceiptFile(context, fileName)

        val scaled = scaleBitmapIfNeeded(bitmap, MAX_ARCHIVE_DIM_PX)
        val writeOk = runCatching {
            FileOutputStream(targetFile).use { fos ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(format, WEBP_QUALITY, fos)
            }
        }.getOrDefault(false)

        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        if (!writeOk || !targetFile.exists()) return null

        val entry = ArchivedReceipt(
            id = id,
            transaktionId = transaktionId,
            title = title.trim().ifBlank { zweckName.trim().ifBlank { "Beleg" } },
            zweckName = zweckName.trim(),
            amountText = amountText.trim(),
            purchaseDateMillis = purchaseDateMillis,
            warrantyMonths = warrantyMonths.coerceIn(0, 240),
            fileName = fileName,
            note = note.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(entry) + _receipts.value
        persist(context, updated)
        return entry
    }

    fun updateReceiptMeta(context: Context, updated: ArchivedReceipt) {
        ensureInitialized(context)
        val next = _receipts.value.map { existing ->
            if (existing.id == updated.id) {
                updated.copy(
                    title = updated.title.trim().ifBlank { "Beleg" },
                    zweckName = updated.zweckName.trim(),
                    amountText = updated.amountText.trim(),
                    warrantyMonths = updated.warrantyMonths.coerceIn(0, 240),
                    note = updated.note.trim()
                )
            } else {
                existing
            }
        }
        persist(context, next)
    }

    fun deleteReceipt(context: Context, id: String) {
        ensureInitialized(context)
        val target = _receipts.value.firstOrNull { it.id == id } ?: return
        runCatching { getReceiptFile(context, target.fileName).delete() }
        thumbCache.remove(target.fileName)
        persist(context, _receipts.value.filterNot { it.id == id })
    }

    fun deleteReceiptsForTransaction(context: Context, transaktionId: Int) {
        ensureInitialized(context)
        val toDelete = _receipts.value.filter { it.transaktionId == transaktionId }
        if (toDelete.isEmpty()) return
        toDelete.forEach { entry ->
            runCatching { getReceiptFile(context, entry.fileName).delete() }
            thumbCache.remove(entry.fileName)
        }
        persist(context, _receipts.value.filterNot { it.transaktionId == transaktionId })
    }

    /**
     * Bereinigt verwaiste Bilddateien im Archivordner und entfernt Metadaten ohne zugehörige Datei
     * (optional auch Belege zu endgültig gelöschten Transaktionen).
     */
    fun cleanupOrphanedFiles(context: Context, existingTransactionIds: Set<Int>? = null): Int {
        ensureInitialized(context)
        var removedCount = 0
        val dir = archiveDir(context)
        val current = _receipts.value

        val validMeta = current.filter { entry ->
            val fileExists = File(dir, entry.fileName).exists()
            val txStillExists = existingTransactionIds == null ||
                entry.transaktionId == null ||
                existingTransactionIds.contains(entry.transaktionId)
            val keep = fileExists && txStillExists
            if (!keep) {
                removedCount++
                runCatching { File(dir, entry.fileName).delete() }
                thumbCache.remove(entry.fileName)
            }
            keep
        }

        if (validMeta.size != current.size) {
            persist(context, validMeta)
        }

        val referencedFiles = validMeta.map { it.fileName }.toSet()
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in referencedFiles) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removedCount++
                }
            }
        }
        return removedCount
    }

    fun totalStorageSizeBytes(context: Context): Long {
        val dir = archiveDir(context)
        return dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }

    fun formatStorageSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.GERMANY, "%.0f KB", bytes / 1024.0)
            else -> String.format(Locale.GERMANY, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun loadThumbnail(context: Context, fileName: String, maxDimPx: Int = 280): ImageBitmap? {
        thumbCache.get(fileName)?.let { return it }
        val file = getReceiptFile(context, fileName)
        if (!file.exists()) return null
        val bmp = decodeScaledBitmapFromFile(file, maxDimPx) ?: return null
        val img = bmp.asImageBitmap()
        thumbCache.put(fileName, img)
        return img
    }

    fun loadFullImage(context: Context, fileName: String): ImageBitmap? {
        val file = getReceiptFile(context, fileName)
        if (!file.exists()) return null
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        return bmp.asImageBitmap()
    }

    fun shareReceipt(context: Context, receipt: ArchivedReceipt): Boolean {
        val file = getReceiptFile(context, receipt.fileName)
        if (!file.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/webp"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Beleg: ${receipt.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Beleg teilen").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun persist(context: Context, items: List<ArchivedReceipt>) {
        _receipts.value = items
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_RECEIPT_ARCHIVE_V1, serializeReceipts(items)).apply()
    }

    // -------------------------------------------------------------------------
    // Reine JVM-testbare Garantie-, Filter- & Serialisierungslogik
    // -------------------------------------------------------------------------

    fun calculateWarrantyExpiryMillis(purchaseDateMillis: Long, warrantyMonths: Int): Long? {
        if (warrantyMonths <= 0) return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = purchaseDateMillis
            add(Calendar.MONTH, warrantyMonths)
        }
        return cal.timeInMillis
    }

    fun daysUntilWarrantyExpiry(receipt: ArchivedReceipt, nowMillis: Long): Long? {
        val expiry = calculateWarrantyExpiryMillis(receipt.purchaseDateMillis, receipt.warrantyMonths)
            ?: return null
        val diff = expiry - nowMillis
        return if (diff >= 0L) {
            (diff + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY
        } else {
            diff / MILLIS_PER_DAY
        }
    }

    fun evaluateWarrantyStatus(receipt: ArchivedReceipt, nowMillis: Long): WarrantyStatus {
        val daysLeft = daysUntilWarrantyExpiry(receipt, nowMillis) ?: return WarrantyStatus.NONE
        return when {
            daysLeft < 0L -> WarrantyStatus.EXPIRED
            daysLeft <= EXPIRING_SOON_DAYS -> WarrantyStatus.EXPIRING_SOON
            else -> WarrantyStatus.ACTIVE
        }
    }

    fun filterAndSortReceipts(
        items: List<ArchivedReceipt>,
        query: String,
        filter: ReceiptArchiveFilter,
        nowMillis: Long
    ): List<ArchivedReceipt> {
        val trimmed = query.trim().lowercase(Locale.GERMANY)
        return items
            .filter { entry ->
                val status = evaluateWarrantyStatus(entry, nowMillis)
                val matchesFilter = when (filter) {
                    ReceiptArchiveFilter.ALL -> true
                    ReceiptArchiveFilter.WITH_WARRANTY ->
                        status == WarrantyStatus.ACTIVE || status == WarrantyStatus.EXPIRING_SOON
                    ReceiptArchiveFilter.EXPIRING_SOON -> status == WarrantyStatus.EXPIRING_SOON
                    ReceiptArchiveFilter.EXPIRED -> status == WarrantyStatus.EXPIRED
                }
                if (!matchesFilter) return@filter false
                if (trimmed.isEmpty()) return@filter true
                entry.title.lowercase(Locale.GERMANY).contains(trimmed) ||
                    entry.zweckName.lowercase(Locale.GERMANY).contains(trimmed) ||
                    entry.note.lowercase(Locale.GERMANY).contains(trimmed) ||
                    entry.amountText.lowercase(Locale.GERMANY).contains(trimmed)
            }
            .sortedWith(
                when (filter) {
                    ReceiptArchiveFilter.EXPIRING_SOON,
                    ReceiptArchiveFilter.WITH_WARRANTY -> compareBy<ArchivedReceipt> {
                        calculateWarrantyExpiryMillis(it.purchaseDateMillis, it.warrantyMonths)
                            ?: Long.MAX_VALUE
                    }.thenByDescending { it.purchaseDateMillis }

                    else -> compareByDescending<ArchivedReceipt> { it.purchaseDateMillis }
                        .thenByDescending { it.createdAtMillis }
                }
            )
    }

    fun serializeReceipts(items: List<ArchivedReceipt>): String {
        return items.joinToString("\n") { r ->
            listOf(
                enc(r.id),
                r.transaktionId?.toString() ?: "",
                enc(r.title),
                enc(r.zweckName),
                enc(r.amountText),
                r.purchaseDateMillis.toString(),
                r.warrantyMonths.toString(),
                enc(r.fileName),
                enc(r.note),
                r.createdAtMillis.toString()
            ).joinToString("|")
        }
    }

    fun deserializeReceipts(raw: String?): List<ArchivedReceipt> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 9) return@mapNotNull null
                val id = dec(parts[0]).ifBlank { return@mapNotNull null }
                val txId = parts[1].toIntOrNull()
                val title = dec(parts[2]).ifBlank { "Beleg" }
                val zweck = dec(parts[3])
                val amount = dec(parts[4])
                val purchaseMillis = parts[5].toLongOrNull() ?: return@mapNotNull null
                val warrantyMonths = parts[6].toIntOrNull()?.coerceIn(0, 240) ?: 0
                val fileName = dec(parts[7]).ifBlank { return@mapNotNull null }
                val note = dec(parts[8])
                val createdAt = parts.getOrNull(9)?.toLongOrNull() ?: purchaseMillis
                ArchivedReceipt(
                    id = id,
                    transaktionId = txId,
                    title = title,
                    zweckName = zweck,
                    amountText = amount,
                    purchaseDateMillis = purchaseMillis,
                    warrantyMonths = warrantyMonths,
                    fileName = fileName,
                    note = note,
                    createdAtMillis = createdAt
                )
            }
            .toList()
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun dec(value: String): String = runCatching {
        URLDecoder.decode(value, "UTF-8")
    }.getOrDefault(value)

    private fun decodeScaledBitmapFromFile(file: File, maxDimPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        if (mime.contains("pdf", ignoreCase = true) || uri.toString().lowercase(Locale.ROOT).endsWith(".pdf")) {
            return renderFirstPdfPage(context, uri, maxDimPx)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull() ?: return null
        return scaleBitmapIfNeeded(decoded, maxDimPx).also {
            if (it !== decoded && !decoded.isRecycled) decoded.recycle()
        }
    }

    private fun renderFirstPdfPage(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val maxSide = max(page.width, page.height).coerceAtLeast(1)
                        val scale = (maxDimPx.toFloat() / maxSide.toFloat()).coerceAtMost(2.5f)
                        val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                        val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
        var sample = 1
        var curW = width
        var curH = height
        while (max(curW, curH) > maxDimPx * 2) {
            sample *= 2
            curW /= 2
            curH /= 2
        }
        return sample
    }

    private fun scaleBitmapIfNeeded(source: Bitmap, maxDimPx: Int): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxDimPx) return source
        val ratio = maxDimPx.toFloat() / maxSide.toFloat()
        val targetW = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
