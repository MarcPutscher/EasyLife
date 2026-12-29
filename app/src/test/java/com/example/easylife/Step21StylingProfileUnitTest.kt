package com.example.easylife

import com.example.easylife.data.util.StylingProfileConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step21StylingProfileUnitTest {

    @Test
    fun serializeAndDeserialize_matchesLegacyPlusFormatExactly() {
        val original = linkedMapOf(
            "Rand_Content_Popup" to "#2B6AD0",
            "Text_Button_Popup" to "#138B83",
            "Hintergrund_Content_Popup" to "#0B1C48"
        )

        val serialized = StylingProfileConverter.serialize(original)
        assertEquals(
            "Rand_Content_Popup=#2B6AD0+Text_Button_Popup=#138B83+Hintergrund_Content_Popup=#0B1C48",
            serialized
        )
        assertFalse(serialized.endsWith("+"))

        val deserialized = StylingProfileConverter.deserialize(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun deserialize_handlesNullBlankAndMalformedEntriesSafely() {
        assertTrue(StylingProfileConverter.deserialize(null).isEmpty())
        assertTrue(StylingProfileConverter.deserialize("").isEmpty())
        assertTrue(StylingProfileConverter.deserialize("   ").isEmpty())

        val partial = StylingProfileConverter.deserialize("ValidKey=#112233+BrokenEntry+=NoKey+NoVal=")
        assertEquals(1, partial.size)
        assertEquals("#112233", partial["ValidKey"])
    }

    @Test
    fun hexParsingAndContrastCalculation_workForAllValidFormats() {
        assertEquals(0xFF2B6AD0.toInt(), StylingProfileConverter.parseHexToArgb("#2b6ad0"))
        assertEquals(0xFF2B6AD0.toInt(), StylingProfileConverter.parseHexToArgb("2B6AD0"))
        assertEquals(0xFFFF00AA.toInt(), StylingProfileConverter.parseHexToArgb("#f0a"))
        assertEquals(0x80112233.toInt(), StylingProfileConverter.parseHexToArgb("#80112233"))
        assertNull(StylingProfileConverter.parseHexToArgb("not-a-color"))
        assertNull(StylingProfileConverter.parseHexToArgb("#12345"))

        assertEquals("#2B6AD0", StylingProfileConverter.normalizeHex("2b6ad0"))
        assertEquals("#FF00AA", StylingProfileConverter.normalizeHex("#f0a"))

        // Dunkler Hintergrund -> weißer Text, heller Hintergrund -> dunkler Text
        assertEquals(0xFFFFFFFF.toInt(), StylingProfileConverter.contrastingOnColorArgb(0xFF0B1C48.toInt()))
        assertEquals(0xFF111111.toInt(), StylingProfileConverter.contrastingOnColorArgb(0xFFE3F2FD.toInt()))
    }

    @Test
    fun hsvRoundtripAndCuratedPresets_areValidAndContrastConsistent() {
        val sampleHexes = listOf("#FF0000", "#00FF00", "#0000FF", "#1D5CC4", "#E5B84B", "#000000", "#FFFFFF")
        for (hex in sampleHexes) {
            val argb = StylingProfileConverter.parseHexToArgb(hex)!!
            val (h, s, v) = StylingProfileConverter.argbToHsv(argb)
            val restored = StylingProfileConverter.hsvToArgb(h, s, v)
            assertEquals("HSV roundtrip failed for $hex", argb, restored)
        }

        assertTrue("Mindestens 6 kuratierte Schnell-Vorlagen erwartet", StylingProfileConverter.presets.size >= 6)
        for (preset in StylingProfileConverter.presets) {
            val bgHex = preset.colors[StylingProfileConverter.KEY_HOME_BACKGROUND]
            val bgArgb = StylingProfileConverter.parseHexToArgb(bgHex)
            assertTrue("Ungültiger Hintergrund in Preset ${preset.name}", bgArgb != null)
            assertEquals(
                "Hell/Dunkel-Flag passt nicht zum Hintergrund in Preset ${preset.name}",
                preset.isDark,
                StylingProfileConverter.isDarkColor(bgArgb!!)
            )
            for ((key, value) in preset.colors) {
                assertTrue(
                    "Ungültiger Hex-Wert $value für $key in Preset ${preset.name}",
                    StylingProfileConverter.parseHexToArgb(value) != null
                )
            }
        }
    }
}
