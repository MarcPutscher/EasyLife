package com.example.easylife.data.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.math.abs
import kotlin.math.max

/**
 * Kapselt die Offline-Texterkennung (Google ML Kit Text Recognition v2, Latin)
 * sowie die Erstellung temporärer Kamera-Dateien via FileProvider.
 */
object ReceiptScannerHelper {

    /**
     * Erstellt eine temporäre Bilddatei im App-Cache (`receipt_scans/`) und liefert deren
     * FileProvider-URI für `ActivityResultContracts.TakePicture`.
     */
    fun createTempReceiptUri(context: Context): Uri {
        val dir = File(context.cacheDir, "receipt_scans").apply { mkdirs() }
        // Alte temporäre Scans bereinigen, damit der Cache klein bleibt
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 10 * 60 * 1000L) {
                old.delete()
            }
        }
        val imageFile = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    /**
     * Führt die On-Device-OCR (komplett offline) auf der übergebenen Bild-URI aus
     * und übergibt das geparste Ergebnis an [onResult] bzw. eine verständliche Fehlermeldung an [onError].
     */
    fun scanReceiptUri(
        context: Context,
        imageUri: Uri,
        onResult: (ReceiptParseResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val inputImage = try {
            InputImage.fromFilePath(context, imageUri)
        } catch (e: Exception) {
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
