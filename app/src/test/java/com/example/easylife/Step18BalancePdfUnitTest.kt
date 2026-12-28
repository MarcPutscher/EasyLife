package com.example.easylife

import com.example.easylife.data.util.BalancePdfExporter
import org.junit.Assert.assertEquals
import org.junit.Test

class Step18BalancePdfUnitTest {

    @Test
    fun buildPdfFileName_matchesLegacyConventionAndSanitizesSlashes() {
        assertEquals("Bilanz Dezember 2026.pdf", BalancePdfExporter.buildPdfFileName("Dezember 2026"))
        assertEquals("Bilanz Gesamtjahr 2026.pdf", BalancePdfExporter.buildPdfFileName("Gesamtjahr 2026"))
        assertEquals("Bilanz 12-2026.pdf", BalancePdfExporter.buildPdfFileName("12/2026"))
    }
}
