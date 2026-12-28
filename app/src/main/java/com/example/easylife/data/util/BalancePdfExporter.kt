package com.example.easylife.data.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.OutputStream

object BalancePdfExporter {

    private const val PAGE_WIDTH = 595   // A4 width in PostScript points
    private const val PAGE_HEIGHT = 842  // A4 height in PostScript points
    private const val MARGIN_X = 40f
    private const val MARGIN_TOP = 50f
    private const val MARGIN_BOTTOM = 50f

    fun buildPdfFileName(periodTitle: String): String {
        val sanitized = periodTitle.replace("/", "-").replace("\\", "-").trim()
        return "Bilanz $sanitized.pdf"
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        periodTitle: String,
        result: BalanceCalculationResult
    ): Boolean {
        if (result.isEmpty) return false
        return try {
            val out = context.contentResolver.openOutputStream(uri) ?: return false
            out.use { stream ->
                writePdf(stream, periodTitle, result)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun writePdf(
        outputStream: OutputStream,
        periodTitle: String,
        result: BalanceCalculationResult
    ) {
        val document = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 14f
            textAlign = Paint.Align.CENTER
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(230, 230, 230)
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun startNewPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN_TOP
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun drawTableHeader() {
            ensureSpace(26f)
            canvas.drawRect(MARGIN_X, y - 14f, PAGE_WIDTH - MARGIN_X, y + 6f, headerBgPaint)
            headerPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Zweck", MARGIN_X + 6f, y, headerPaint)
            headerPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Anzahl", PAGE_WIDTH - MARGIN_X - 140f, y, headerPaint)
            headerPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Summe", PAGE_WIDTH - MARGIN_X - 6f, y, headerPaint)
            y += 10f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
            y += 16f
        }

        fun amountColor(value: Double): Int = when {
            value > 0.0 -> Color.rgb(46, 125, 50)
            value < 0.0 -> Color.rgb(198, 40, 40)
            else -> Color.DKGRAY
        }

        fun drawBucket(summary: BalanceBucketSummary) {
            if (!summary.isVisible) return
            ensureSpace(22f)
            boldPaint.color = Color.BLACK
            boldPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(summary.bucket.label, MARGIN_X, y, boldPaint)
            y += 16f

            for (item in summary.items) {
                ensureSpace(18f)
                bodyPaint.color = Color.BLACK
                bodyPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(item.zweckName, MARGIN_X + 8f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(item.count.toString(), PAGE_WIDTH - MARGIN_X - 140f, y, bodyPaint)
                bodyPaint.color = amountColor(item.sum)
                bodyPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(BalanceCalculator.formatEuro(item.sum), PAGE_WIDTH - MARGIN_X - 6f, y, bodyPaint)
                y += 16f
            }

            ensureSpace(22f)
            boldPaint.color = Color.BLACK
            boldPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${summary.totalLabel} :", MARGIN_X + 8f, y, boldPaint)
            boldPaint.color = amountColor(summary.total)
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(BalanceCalculator.formatEuro(summary.total), PAGE_WIDTH - MARGIN_X - 6f, y, boldPaint)
            y += 20f
        }

        fun drawGroupRest(label: String, amount: Double) {
            ensureSpace(26f)
            canvas.drawRect(MARGIN_X, y - 13f, PAGE_WIDTH - MARGIN_X, y + 7f, headerBgPaint)
            boldPaint.color = Color.BLACK
            boldPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("$label :", MARGIN_X + 6f, y, boldPaint)
            boldPaint.color = amountColor(amount)
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(BalanceCalculator.formatEuro(amount), PAGE_WIDTH - MARGIN_X - 6f, y, boldPaint)
            y += 26f
        }

        // Titelblock (1:1 Balance_PageModel.Create_PDF_Methode)
        canvas.drawText("Haushaltsbuchbilanz", PAGE_WIDTH / 2f, y, titlePaint)
        y += 22f
        canvas.drawText("vom $periodTitle", PAGE_WIDTH / 2f, y, subtitlePaint)
        y += 12f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 24f

        drawTableHeader()

        drawBucket(result.outcomeAccount)
        drawBucket(result.incomeAccount)
        if (result.showRestKonto) {
            drawGroupRest("Rest Konto", result.restKonto)
        }

        drawBucket(result.outcomeCash)
        drawBucket(result.incomeCash)
        if (result.showRestBar) {
            drawGroupRest("Rest Bar", result.restBar)
        }

        drawBucket(result.letterOutcome)
        drawBucket(result.letterIncome)
        if (result.showRestBriefumschlag) {
            drawGroupRest("Rest Briefumschlag", result.restBriefumschlag)
        }

        // Abschlusszeile: Gesamt-Restgeld
        ensureSpace(34f)
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 20f
        headerPaint.color = Color.BLACK
        headerPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Restgeld :", MARGIN_X + 6f, y, headerPaint)
        headerPaint.color = amountColor(result.gesamtRestgeld)
        headerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(BalanceCalculator.formatEuro(result.gesamtRestgeld), PAGE_WIDTH - MARGIN_X - 6f, y, headerPaint)

        document.finishPage(page)
        document.writeTo(outputStream)
        outputStream.flush()
        document.close()
    }
}
