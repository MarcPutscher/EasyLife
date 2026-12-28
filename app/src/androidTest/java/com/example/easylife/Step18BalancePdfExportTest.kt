package com.example.easylife

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.easylife.data.dao.ZweckAggregateRow
import com.example.easylife.data.util.BalanceCalculator
import com.example.easylife.data.util.BalancePdfExporter
import com.example.easylife.data.util.Balanceprofile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class Step18BalancePdfExportTest {

    @Test
    fun exportToUri_generatesValidPdfAndRejectsEmptyBalance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfFile = File(context.cacheDir, "step18_balance_test.pdf")

        try {
            val profile = Balanceprofile(
                id = 1,
                outcomeAccount = listOf("Miete:Ausgaben", "Strom:Ausgaben"),
                incomeAccount = listOf("Gehalt:Einnahmen"),
                outcomeCash = listOf("Bäcker:Ausgaben"),
                letterIncome = listOf("Sparen:Einnahmen")
            )

            // Empty balance must return false
            val emptyCalc = BalanceCalculator.calculate(profile, emptyList())
            assertFalse(BalancePdfExporter.exportToUri(context, Uri.fromFile(pdfFile), "Januar 2026", emptyCalc))

            // Populated balance must produce valid PDF starting with %PDF-
            val calc = BalanceCalculator.calculate(
                profile,
                listOf(
                    ZweckAggregateRow("Miete", 1, -800.0),
                    ZweckAggregateRow("Strom", 1, -110.0),
                    ZweckAggregateRow("Gehalt", 1, 2500.0),
                    ZweckAggregateRow("Bäcker", 2, -25.0),
                    ZweckAggregateRow("Sparen", 1, 200.0)
                )
            )
            assertTrue(BalancePdfExporter.exportToUri(context, Uri.fromFile(pdfFile), "Januar 2026", calc))
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 500L)

            val header = pdfFile.readBytes().take(5).toByteArray().toString(Charsets.US_ASCII)
            assertTrue("Expected %PDF- header but got $header", header.startsWith("%PDF-"))
        } finally {
            pdfFile.delete()
        }
    }
}
