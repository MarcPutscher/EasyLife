package com.example.easylife.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Metadaten zu einem vom Nutzer hinzugefügten, lokal als 128×128-WebP gespeicherten
 * eigenen Transaktions-Icon (aus Galerie oder Web-Logo-Suche).
 */
data class CustomSavedIcon(
    val key: String,
    val label: String,
    val fileName: String
)

/**
 * Verwaltet benutzerdefinierte Bild-Icons dauerhaft & 100 % offline im internen App-Speicher
 * (`files/custom_icons/`) inkl. schnellem RAM-Cache (`LruCache`) für flüssiges Scrollen
 * und schema-freier Metadaten-Speicherung in `EasyLifePreferences`.
 */
object CustomIconStorage {
    const val KEY_CUSTOM_SAVED_ICONS = "Custom_Saved_Icons_V1"
    const val CUSTOM_KEY_PREFIX = "custom_"
    private const val DIR_NAME = "custom_icons"
    private const val DEFAULT_ICON_SIZE_PX = 128
    private const val MAX_ORIGINAL_SIZE_PX = 512

    private val _icons = MutableStateFlow<List<CustomSavedIcon>>(emptyList())
    val icons: StateFlow<List<CustomSavedIcon>> = _icons.asStateFlow()

    /** Wird bei jedem Speichern/Bearbeiten hochgezählt, damit Compose geänderte Bitmaps sofort neu zeichnet. */
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private val imageCache = LruCache<String, ImageBitmap>(64)

    @Volatile
    private var initialized = false

    fun isCustomIconKey(key: String?): Boolean {
        return !key.isNullOrBlank() && key.startsWith(CUSTOM_KEY_PREFIX)
    }

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val raw = prefs.getString(KEY_CUSTOM_SAVED_ICONS, null)
        _icons.value = deserializeIcons(raw)
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun findMetaByKey(key: String): CustomSavedIcon? {
        return _icons.value.firstOrNull { it.key == key }
    }

    fun getImageBitmap(context: Context, key: String): ImageBitmap? {
        if (!isCustomIconKey(key)) return null
        imageCache.get(key)?.let { return it }

        val meta = findMetaByKey(key)
        val fileName = meta?.fileName ?: "$key.webp"
        val file = File(iconDir(context), fileName)
        if (!file.exists()) return null

        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val imgBmp = bmp.asImageBitmap()
        imageCache.put(key, imgBmp)
        return imgBmp
    }

    /**
     * Lädt für die Nachbearbeitung möglichst die ungeschnittene Originalvorlage (`orig_<file>`),
     * ansonsten das gespeicherte 128×128-Icon.
     */
    fun loadEditableBitmap(context: Context, key: String): Bitmap? {
        val meta = findMetaByKey(key)
        val fileName = meta?.fileName ?: "$key.webp"
        val dir = iconDir(context)
        val origFile = File(dir, "orig_$fileName")
        if (origFile.exists()) {
            BitmapFactory.decodeFile(origFile.absolutePath)?.let { return it }
        }
        val formattedFile = File(dir, fileName)
        if (formattedFile.exists()) {
            return BitmapFactory.decodeFile(formattedFile.absolutePath)
        }
        return null
    }

    /**
     * Dekodiert eine vom Nutzer gewählte Galerie-URI sicher (max. 512 px Kantenlänge),
     * damit auch hochauflösende Fotos sofort flüssig im Zuschnitt-Editor laufen.
     */
    fun decodeBitmapFromUri(context: Context, uri: Uri, maxDim: Int = MAX_ORIGINAL_SIZE_PX): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            scaleDownIfNeeded(decoded, maxDim)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Erzeugt das exakt zugeschnittene, gezoomte, gedrehte und gepaddete 128×128-Quadrat-Icon
     * entsprechend den Einstellungen aus dem Bild-Editor.
     */
    fun renderFormattedIconBitmap(
        source: Bitmap,
        zoom: Float = 1f,
        offsetXFraction: Float = 0f,
        offsetYFraction: Float = 0f,
        rotationDegrees: Int = 0,
        paddingFraction: Float = 0.08f,
        whiteBackground: Boolean = false,
        outputSize: Int = DEFAULT_ICON_SIZE_PX
    ): Bitmap {
        val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (whiteBackground) {
            canvas.drawColor(AndroidColor.WHITE)
        }

        val safePadding = paddingFraction.coerceIn(0f, 0.30f)
        val innerSize = outputSize * (1f - 2f * safePadding)
        val safeZoom = zoom.coerceIn(0.4f, 4.0f)

        val normRot = ((rotationDegrees % 360) + 360) % 360
        val effectiveW = if (normRot == 90 || normRot == 270) source.height.toFloat() else source.width.toFloat()
        val effectiveH = if (normRot == 90 || normRot == 270) source.width.toFloat() else source.height.toFloat()
        val baseScale = innerSize / max(1f, max(effectiveW, effectiveH))
        val finalScale = baseScale * safeZoom

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            if (normRot != 0) {
                postRotate(normRot.toFloat())
            }
            postScale(finalScale, finalScale)
            postTranslate(
                outputSize / 2f + offsetXFraction * outputSize,
                outputSize / 2f + offsetYFraction * outputSize
            )
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return out
    }

    /**
     * Speichert ein formatiertes 128×128-WebP-Icon (sowie optional die Originalvorlage für späteres
     * Nachbearbeiten) dauerhaft lokal im App-Speicher und aktualisiert Cache & StateFlow.
     */
    fun saveCustomIcon(
        context: Context,
        label: String,
        formattedBitmap: Bitmap,
        originalBitmap: Bitmap? = null,
        existingKey: String? = null
    ): CustomSavedIcon {
        ensureInitialized(context)
        val cleanLabel = sanitizeLabel(label)
        val key = existingKey?.takeIf { isCustomIconKey(it) }
            ?: "$CUSTOM_KEY_PREFIX${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val fileName = "$key.webp"
        val dir = iconDir(context)
        if (!dir.exists()) dir.mkdirs()

        writeWebp(File(dir, fileName), formattedBitmap, quality = 92)
        if (originalBitmap != null) {
            val origScaled = scaleDownIfNeeded(originalBitmap, MAX_ORIGINAL_SIZE_PX)
            writeWebp(File(dir, "orig_$fileName"), origScaled, quality = 88)
        }

        imageCache.remove(key)
        imageCache.put(key, formattedBitmap.asImageBitmap())

        val saved = CustomSavedIcon(key = key, label = cleanLabel, fileName = fileName)
        val updated = _icons.value
            .filterNot { it.key == key }
            .plus(saved)
            .sortedBy { it.label.lowercase(Locale.GERMAN) }
        persistList(context, updated)
        _version.value = _version.value + 1L
        return saved
    }

    fun deleteCustomIcon(context: Context, key: String) {
        ensureInitialized(context)
        val meta = findMetaByKey(key)
        val fileName = meta?.fileName ?: "$key.webp"
        val dir = iconDir(context)
        runCatching { File(dir, fileName).delete() }
        runCatching { File(dir, "orig_$fileName").delete() }
        imageCache.remove(key)

        val updated = _icons.value.filterNot { it.key == key }
        persistList(context, updated)
        _version.value = _version.value + 1L
    }

    fun sanitizeLabel(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        return if (cleaned.isNotEmpty()) cleaned.take(32) else "Eigenes Icon"
    }

    fun serializeIcons(icons: List<CustomSavedIcon>): String {
        return icons.joinToString("\n") { icon ->
            listOf(
                encodeField(icon.key),
                encodeField(icon.label),
                encodeField(icon.fileName)
            ).joinToString("|")
        }
    }

    fun deserializeIcons(raw: String?): List<CustomSavedIcon> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 3) return@mapNotNull null
                val key = decodeField(parts[0]).trim()
                val label = sanitizeLabel(decodeField(parts[1]))
                val fileName = decodeField(parts[2]).trim()
                if (!isCustomIconKey(key) || fileName.isEmpty()) return@mapNotNull null
                CustomSavedIcon(key = key, label = label, fileName = fileName)
            }
            .toList()
    }

    private fun persistList(context: Context, updated: List<CustomSavedIcon>) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_CUSTOM_SAVED_ICONS, serializeIcons(updated)).apply()
        _icons.value = updated
        initialized = true
    }

    private fun iconDir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME)

    @Suppress("DEPRECATION")
    private fun writeWebp(target: File, bitmap: Bitmap, quality: Int) {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        FileOutputStream(target).use { out ->
            bitmap.compress(format, quality, out)
        }
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0 || maxDim <= 0) return 1
        var sample = 1
        while (width / (sample * 2) >= maxDim && height / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val nw = max(1, (bitmap.width * scale).roundToInt())
        val nh = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    private fun encodeField(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun decodeField(value: String): String = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }
}
