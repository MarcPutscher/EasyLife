package com.example.easylife.data.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * 1-Klick-In-App-Updater gegen GitHub Releases (`MarcPutscher/EasyLife`).
 * Prüft `releases/latest`, vergleicht semantische Versionen, lädt die signierte APK
 * mit Fortschrittsanzeige in den App-Cache herunter und startet den Android-Installer über FileProvider.
 */
object AppUpdateManager {

    const val GITHUB_OWNER = "MarcPutscher"
    const val GITHUB_REPO = "EasyLife"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val LATEST_RELEASE_WEB_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    /**
     * Zerlegt einen Versionsstring wie "v1.2.3", "1.10.0" oder "1.2.0-beta" in ein (Major, Minor, Patch)-Tripel.
     */
    fun parseSemanticVersion(raw: String): Triple<Int, Int, Int>? {
        val cleaned = raw
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return null

        val parts = cleaned.split('.')
        if (parts.isEmpty()) return null
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        if (major < 0 || minor < 0 || patch < 0) return null
        return Triple(major, minor, patch)
    }

    /**
     * Gibt `true` zurück, wenn [remoteTag] (z. B. "v1.1.0") strikt neuer ist als
     * [currentVersion] (z. B. "1.0.0").
     */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseSemanticVersion(remoteTag) ?: return false
        val current = parseSemanticVersion(currentVersion) ?: return false

        if (remote.first != current.first) return remote.first > current.first
        if (remote.second != current.second) return remote.second > current.second
        return remote.third > current.third
    }

    /**
     * Parst die JSON-Antwort von GitHub `/releases/latest` mit einem leichtgewichtigen
     * Pure-Kotlin-JSON-Parser (funktioniert sowohl auf Android als auch direkt in JVM-Unit-Tests).
     */
    fun parseLatestReleaseJson(jsonString: String): AppReleaseInfo? {
        return try {
            @Suppress("UNCHECKED_CAST")
            val root = SimpleJsonParser(jsonString).parseValue() as? Map<String, Any?> ?: return null
            val tagName = (root["tag_name"] as? String).orEmpty().trim()
            if (tagName.isBlank()) return null

            val cleanVersion = tagName.removePrefix("v").removePrefix("V")
            val title = (root["name"] as? String).orEmpty().trim().ifBlank { "EasyLife $tagName" }
            val body = (root["body"] as? String).orEmpty().trim()
            val htmlUrl = (root["html_url"] as? String).orEmpty().trim()
                .ifBlank { LATEST_RELEASE_WEB_URL }

            var apkUrl: String? = null
            var apkName = "EasyLife-$tagName.apk"
            var apkSize = 0L

            val assets = root["assets"] as? List<*>
            if (assets != null) {
                for (item in assets) {
                    @Suppress("UNCHECKED_CAST")
                    val asset = item as? Map<String, Any?> ?: continue
                    val name = (asset["name"] as? String).orEmpty()
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = (asset["browser_download_url"] as? String)?.takeIf { it.isNotBlank() }
                        apkName = name
                        apkSize = (asset["size"] as? Number)?.toLong() ?: 0L
                        break
                    }
                }
            }

            AppReleaseInfo(
                tagName = tagName,
                versionName = cleanVersion,
                releaseTitle = title,
                releaseNotes = body,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
                htmlUrl = htmlUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fragt GitHub Releases ab und prüft, ob eine neuere Version als [currentVersionName] vorliegt.
     */
    suspend fun checkForUpdate(currentVersionName: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EasyLife-Android/$currentVersionName")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                // Noch kein GitHub Release veröffentlicht
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Update-Server konnte gerade nicht erreicht werden (Code $code)."
                )
            }

            val responseText = connection.inputStream.bufferedReader().use { it.readText() }
            val release = parseLatestReleaseJson(responseText)
                ?: return@withContext UpdateCheckResult.Error("Update-Informationen konnten nicht gelesen werden.")

            if (isNewerVersion(release.tagName, currentVersionName) && !release.apkDownloadUrl.isNullOrBlank()) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(currentVersionName)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Keine Internetverbindung oder GitHub ist gerade nicht erreichbar.")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Lädt die signierte Release-APK in `cacheDir/updates/` herunter und meldet den Fortschritt (0f..1f).
     */
    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (progress: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("Kein APK-Download-Link im Release vorhanden."))

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Alte heruntergeladene APKs bereinigen
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeName = release.apkFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeName)

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(downloadUrl)
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Download fehlgeschlagen (Code $code)."))
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val pct = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            onProgress(pct)
                        } else {
                            onProgress(-1f)
                        }
                    }
                    output.flush()
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Heruntergeladene Datei ist leer."))
            }
            onProgress(1f)
            Result.success(targetFile)
        } catch (e: Exception) {
            targetFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12000
                readTimeout = 30000
                setRequestProperty("User-Agent", "EasyLife-Android")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                currentUrl = location
            } else {
                return conn
            }
        }
        return (URL(currentUrl).openConnection() as HttpURLConnection)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Startet den Android-System-Installer für die heruntergeladene APK über unseren FileProvider.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Minimalistischer, standardkonformer JSON-Parser ohne Android-Framework-Abhängigkeit.
     */
    private class SimpleJsonParser(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    pos < input.length && input[pos] == ',' -> pos++
                    pos < input.length && input[pos] == '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    pos < input.length && input[pos] == ',' -> pos++
                    pos < input.length && input[pos] == ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = input[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (!input.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at $pos")
            }
            pos += literal.length
            return value
        }

        private fun expect(ch: Char) {
            if (pos >= input.length || input[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at $pos")
            }
            pos++
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
