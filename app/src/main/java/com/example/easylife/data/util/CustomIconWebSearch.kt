package com.example.easylife.data.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Ein in der Web-Suche gefundener Logo-/Bild-Kandidat, den der Nutzer antippen,
 * im Format-Editor zuschneiden und dauerhaft offline als Icon speichern kann.
 */
data class WebIconCandidate(
    val title: String,
    val sourceLabel: String,
    val imageUrl: String
)

/**
 * Kostenlose, API-Key-freie Web-Suche für Firmenlogos & App-Icons direkt in der App:
 * 1. Deutscher App Store (itunes.apple.com) – gestochen scharfe quadratische Firmen-/App-Icons
 * 2. Deutsche Wikipedia (de.wikipedia.org) – offizielle Unternehmens-Logos (SVG → PNG)
 * 3. Website-Icon-Auflösung (icon.horse) – für direkte Domain-Eingaben (z. B. `dvb.de`)
 */
object CustomIconWebSearch {

    private const val USER_AGENT = "EasyLifePersonalApp/1.0 (Android; CustomIconSearch)"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_DECODE_DIM = 512

    suspend fun searchWebIcons(rawQuery: String): Result<List<WebIconCandidate>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.length < 2) {
            return@withContext Result.success(emptyList())
        }

        try {
            val combined = coroutineScope {
                val itunesDeferred = async { runCatching { fetchItunesCandidates(query) }.getOrDefault(emptyList()) }
                val wikiLogoDeferred = async { runCatching { fetchWikipediaLogoCandidates(query) }.getOrDefault(emptyList()) }
                val wikiPageDeferred = async { runCatching { fetchWikipediaPageThumbCandidates(query) }.getOrDefault(emptyList()) }

                val out = mutableListOf<WebIconCandidate>()
                val seenUrls = HashSet<String>()
                fun addAllUnique(list: List<WebIconCandidate>) {
                    for (item in list) {
                        if (item.imageUrl.isNotBlank() && seenUrls.add(item.imageUrl)) {
                            out.add(item)
                        }
                    }
                }

                // Direkte Domain-Treffer (z. B. "dvb.de") ganz oben einreihen
                val domains = deriveDomainCandidates(query)
                if (query.contains('.')) {
                    domains.forEach { dom ->
                        addAllUnique(
                            listOf(
                                WebIconCandidate(
                                    title = dom,
                                    sourceLabel = "Website",
                                    imageUrl = "https://icon.horse/icon/$dom"
                                )
                            )
                        )
                    }
                }

                addAllUnique(wikiLogoDeferred.await())
                addAllUnique(itunesDeferred.await())
                addAllUnique(wikiPageDeferred.await())

                // Zusätzliche Website-Optionen für Firmennamen ohne Punkt
                if (!query.contains('.')) {
                    domains.take(2).forEach { dom ->
                        addAllUnique(
                            listOf(
                                WebIconCandidate(
                                    title = dom,
                                    sourceLabel = "Website",
                                    imageUrl = "https://icon.horse/icon/$dom"
                                )
                            )
                        )
                    }
                }

                out.take(21)
            }
            Result.success(combined)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bytes = httpGetBytes(imageUrl) ?: return@withContext null
            if (bytes.size < 100) return@withContext null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val sample = CustomIconStorage.computeInSampleSize(
                boundsOpts.outWidth,
                boundsOpts.outHeight,
                MAX_DECODE_DIM
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext null

            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= MAX_DECODE_DIM) {
                decoded
            } else {
                val scale = MAX_DECODE_DIM.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    max(1, (decoded.width * scale).roundToInt()),
                    max(1, (decoded.height * scale).roundToInt()),
                    true
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchItunesCandidates(query: String): List<WebIconCandidate> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&country=de&entity=software&limit=8"
        val body = httpGetText(url) ?: return emptyList()
        return parseItunesResponse(body)
    }

    private fun fetchWikipediaLogoCandidates(query: String): List<WebIconCandidate> {
        val encoded = URLEncoder.encode("$query logo", "UTF-8")
        val url = "https://de.wikipedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=6&prop=imageinfo&iiprop=url|mime&iiurlwidth=256&format=json"
        val body = httpGetText(url) ?: return emptyList()
        return parseWikipediaImageInfoResponse(body)
    }

    private fun fetchWikipediaPageThumbCandidates(query: String): List<WebIconCandidate> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://de.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=6&prop=pageimages&pithumbsize=256&format=json"
        val body = httpGetText(url) ?: return emptyList()
        return parseWikipediaPageImagesResponse(body)
    }

    @Suppress("UNCHECKED_CAST")
    internal fun parseItunesResponse(jsonText: String): List<WebIconCandidate> {
        return try {
            val root = MiniJson.parse(jsonText) as? Map<String, Any?> ?: return emptyList()
            val arr = root["results"] as? List<Any?> ?: return emptyList()
            val out = mutableListOf<WebIconCandidate>()
            for (elem in arr) {
                val obj = elem as? Map<String, Any?> ?: continue
                val name = (obj["trackName"] as? String)?.trim().orEmpty()
                val rawUrl = ((obj["artworkUrl512"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (obj["artworkUrl100"] as? String))?.trim().orEmpty()
                if (name.isNotEmpty() && rawUrl.startsWith("http")) {
                    val crispUrl = rawUrl.replace("512x512bb", "256x256bb").replace("100x100bb", "256x256bb")
                    out.add(
                        WebIconCandidate(
                            title = name.substringBefore(" - ").substringBefore(": ").take(28),
                            sourceLabel = "App Store",
                            imageUrl = crispUrl
                        )
                    )
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("UNCHECKED_CAST")
    internal fun parseWikipediaImageInfoResponse(jsonText: String): List<WebIconCandidate> {
        return try {
            val root = MiniJson.parse(jsonText) as? Map<String, Any?> ?: return emptyList()
            val queryObj = root["query"] as? Map<String, Any?> ?: return emptyList()
            val pages = queryObj["pages"] as? Map<String, Any?> ?: return emptyList()
            val out = mutableListOf<WebIconCandidate>()
            for (pageVal in pages.values) {
                val page = pageVal as? Map<String, Any?> ?: continue
                val rawTitle = (page["title"] as? String).orEmpty()
                val infoArr = page["imageinfo"] as? List<Any?> ?: continue
                val info = infoArr.firstOrNull() as? Map<String, Any?> ?: continue
                val mime = (info["mime"] as? String).orEmpty().lowercase(Locale.US)
                if (mime.contains("pdf") || mime.contains("video") || mime.contains("audio")) continue
                val imgUrl = ((info["thumburl"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (info["url"] as? String))?.trim().orEmpty()
                if (imgUrl.startsWith("http") && !imgUrl.lowercase(Locale.US).endsWith(".svg")) {
                    val cleanTitle = rawTitle
                        .removePrefix("Datei:")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .take(28)
                    out.add(
                        WebIconCandidate(
                            title = cleanTitle.ifBlank { "Logo" },
                            sourceLabel = "Wikipedia",
                            imageUrl = imgUrl
                        )
                    )
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("UNCHECKED_CAST")
    internal fun parseWikipediaPageImagesResponse(jsonText: String): List<WebIconCandidate> {
        return try {
            val root = MiniJson.parse(jsonText) as? Map<String, Any?> ?: return emptyList()
            val queryObj = root["query"] as? Map<String, Any?> ?: return emptyList()
            val pages = queryObj["pages"] as? Map<String, Any?> ?: return emptyList()
            val out = mutableListOf<WebIconCandidate>()
            for (pageVal in pages.values) {
                val page = pageVal as? Map<String, Any?> ?: continue
                val title = (page["title"] as? String)?.trim().orEmpty()
                val thumb = page["thumbnail"] as? Map<String, Any?>
                val thumbUrl = (thumb?.get("source") as? String)?.trim().orEmpty()
                if (title.isNotEmpty() && thumbUrl.startsWith("http")) {
                    out.add(
                        WebIconCandidate(
                            title = title.take(28),
                            sourceLabel = "Wikipedia",
                            imageUrl = thumbUrl
                        )
                    )
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Schlanker, abhängigkeitsfreier JSON-Parser in reinem Kotlin (funktioniert identisch
     * auf Android-Geräten und in reinen JVM-Unit-Tests ohne org.json-Stub-Probleme).
     */
    private class MiniJson(private val src: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') { pos++; return map }
            while (pos < src.length) {
                skipWs()
                val key = readString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                map[key] = readValue()
                skipWs()
                if (pos < src.length && src[pos] == ',') { pos++; continue }
                if (pos < src.length && src[pos] == '}') { pos++; break }
                break
            }
            return map
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') { pos++; return list }
            while (pos < src.length) {
                list.add(readValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') { pos++; continue }
                if (pos < src.length && src[pos] == ']') { pos++; break }
                break
            }
            return list
        }

        private fun readString(): String {
            if (pos < src.length && src[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> if (pos + 4 <= src.length) {
                            val code = src.substring(pos, pos + 4).toIntOrNull(16)
                            if (code != null) sb.append(code.toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "0123456789-+.eE") pos++
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        companion object {
            fun parse(text: String): Any? = MiniJson(text).readValue()
        }
    }

    internal fun deriveDomainCandidates(rawQuery: String): List<String> {
        val cleaned = rawQuery
            .trim()
            .lowercase(Locale.GERMAN)
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore('/')
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        if (cleaned.contains('.') && !cleaned.contains(' ') && cleaned.length >= 4) {
            return listOf(cleaned)
        }

        val slug = cleaned
            .replace("ä", "ae")
            .replace("ö", "oe")
            .replace("ü", "ue")
            .replace("ß", "ss")
            .replace(Regex("[^a-z0-9]"), "")
        if (slug.length < 2) return emptyList()
        return listOf("$slug.de", "$slug.com")
    }

    private fun httpGetText(urlString: String): String? {
        val bytes = httpGetBytes(urlString) ?: return null
        return String(bytes, Charsets.UTF_8)
    }

    private fun httpGetBytes(urlString: String): ByteArray? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json, image/*, */*")
            }
            if (connection.responseCode !in 200..299) return null
            BufferedInputStream(connection.inputStream).use { it.readBytes() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
