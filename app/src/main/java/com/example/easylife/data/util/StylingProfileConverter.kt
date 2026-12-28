package com.example.easylife.data.util

import java.util.Locale

data class StylingColorToken(
    val key: String,
    val label: String,
    val group: String,
    val defaultHex: String
)

data class StylingPreset(
    val name: String,
    val description: String,
    val colors: Map<String, String>
)

/**
 * 1:1 Port von EasyLife.Services.Stylingprofile_Konverter (key=value+ Serialisierung)
 * sowie der Legacy-Farb-Keys aus Styling_Color_PageModel.Create_Default_Colordic().
 */
object StylingProfileConverter {

    /** Exakter Legacy-Preferences-Key aus Styling_Color_PageModel.cs */
    const val KEY_ACTIVE_STYLING_PROFILE = "Stylingprofil"

    const val KEY_PRIMARY_ACCENT = "Rand_Content_Popup"
    const val KEY_SECONDARY_ACCENT = "Text_Button_Popup"
    const val KEY_SURFACE_ACCENT = "Hintergrund_Content_Popup"
    const val KEY_HOME_BACKGROUND = "Hintergrund_Home"
    const val KEY_HOME_CARD_BACKGROUND = "Hintergrund_Transaktion_Home"
    const val KEY_HOME_EDIT_ACCENT = "Hintergrund_Bearbeiten_Home"
    const val KEY_HOME_DELETE_ACCENT = "Hintergrund_Löschen_Home"
    const val KEY_BALANCE_HEADER = "Hintergrund_Kopfzeile_Bilanz"
    const val KEY_ADD_INPUT_BG = "Hintergrund_Eingabefeld_Hinzufügen"

    val editableTokens: List<StylingColorToken> = listOf(
        StylingColorToken(KEY_PRIMARY_ACCENT, "Primär- & Akzentfarbe", "Allgemein & Popups", "#2B6AD0"),
        StylingColorToken(KEY_SECONDARY_ACCENT, "Sekundär- & Button-Farbe", "Allgemein & Popups", "#138B83"),
        StylingColorToken(KEY_SURFACE_ACCENT, "Tertiär- / Kopfzeilen-Farbe", "Allgemein & Popups", "#0B1C48"),
        StylingColorToken(KEY_HOME_BACKGROUND, "Hauptliste Hintergrund-Tint", "Home", "#2F4F4F"),
        StylingColorToken(KEY_HOME_CARD_BACKGROUND, "Buchungskarten-Akzent", "Home", "#607D8B"),
        StylingColorToken(KEY_HOME_EDIT_ACCENT, "Bearbeiten / Einnahmen-Akzent", "Home", "#2E7D32"),
        StylingColorToken(KEY_HOME_DELETE_ACCENT, "Löschen / Ausgaben-Akzent", "Home", "#C62828"),
        StylingColorToken(KEY_BALANCE_HEADER, "Bilanz-Kopfzeile", "Bilanz", "#455A64"),
        StylingColorToken(KEY_ADD_INPUT_BG, "Eingabefelder-Akzent", "Hinzufügen / Bearbeiten", "#EF6C00")
    )

    val presets: List<StylingPreset> = listOf(
        StylingPreset(
            name = "EasyLife Klassik",
            description = "Original-Farben aus EasyLife (Blau, Türkis, Tiefblau)",
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#2B6AD0",
                KEY_SECONDARY_ACCENT to "#138B83",
                KEY_SURFACE_ACCENT to "#0B1C48",
                KEY_HOME_BACKGROUND to "#2F4F4F",
                KEY_HOME_CARD_BACKGROUND to "#607D8B",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#455A64",
                KEY_ADD_INPUT_BG to "#EF6C00"
            )
        ),
        StylingPreset(
            name = "Ozeanblau",
            description = "Ruhiges Blau & Cyan für klare Kontraste",
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#1565C0",
                KEY_SECONDARY_ACCENT to "#00838F",
                KEY_SURFACE_ACCENT to "#0D47A1",
                KEY_HOME_BACKGROUND to "#E3F2FD",
                KEY_HOME_CARD_BACKGROUND to "#1E88E5",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#0277BD",
                KEY_ADD_INPUT_BG to "#00ACC1"
            )
        ),
        StylingPreset(
            name = "Waldgrün",
            description = "Natürliche Grüntöne für entspanntes Lesen",
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#2E7D32",
                KEY_SECONDARY_ACCENT to "#558B2F",
                KEY_SURFACE_ACCENT to "#1B5E20",
                KEY_HOME_BACKGROUND to "#E8F5E9",
                KEY_HOME_CARD_BACKGROUND to "#43A047",
                KEY_HOME_EDIT_ACCENT to "#1B5E20",
                KEY_HOME_DELETE_ACCENT to "#B71C1C",
                KEY_BALANCE_HEADER to "#33691E",
                KEY_ADD_INPUT_BG to "#689F38"
            )
        ),
        StylingPreset(
            name = "Abendrot",
            description = "Warme Terrakotta- und Bernsteintöne",
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#BF360C",
                KEY_SECONDARY_ACCENT to "#D84315",
                KEY_SURFACE_ACCENT to "#6D1B09",
                KEY_HOME_BACKGROUND to "#FBE9E7",
                KEY_HOME_CARD_BACKGROUND to "#E64A19",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#B71C1C",
                KEY_BALANCE_HEADER to "#8D2B0B",
                KEY_ADD_INPUT_BG to "#F4511E"
            )
        )
    )

    fun defaultColors(): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (token in editableTokens) {
            map[token.key] = token.defaultHex
        }
        return map
    }

    /**
     * Serialisiert eine Farb-Map im Legacy-Format: "Key1=Value1+Key2=Value2" (ohne abschließendes '+').
     */
    fun serialize(input: Map<String, String>): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder()
        for ((key, value) in input) {
            val cleanKey = key.trim().replace("=", "").replace("+", "")
            val cleanVal = value.trim().replace("+", "")
            if (cleanKey.isNotEmpty() && cleanVal.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append('+')
                sb.append(cleanKey).append('=').append(cleanVal)
            }
        }
        return sb.toString()
    }

    /**
     * Deserialisiert den Legacy-String "Key1=Value1+Key2=Value2" zurück in eine Map.
     */
    fun deserialize(serialized: String?): Map<String, String> {
        if (serialized.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        val entries = serialized.split('+')
        for (entry in entries) {
            val eqIdx = entry.indexOf('=')
            if (eqIdx > 0 && eqIdx < entry.length - 1) {
                val key = entry.substring(0, eqIdx).trim()
                val value = entry.substring(eqIdx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    result[key] = value
                }
            }
        }
        return result
    }

    /**
     * Normalisiert und parst einen Hex-Farbstring (#RGB, #RRGGBB oder #AARRGGBB) zu einem ARGB-Int.
     * Gibt null zurück, falls das Format ungültig ist.
     */
    fun parseHexToArgb(hex: String?): Int? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#").uppercase(Locale.US)
        return try {
            when (cleaned.length) {
                6 -> (0xFF000000L or cleaned.toLong(16)).toInt()
                8 -> cleaned.toLong(16).toInt()
                3 -> {
                    val r = cleaned[0]
                    val g = cleaned[1]
                    val b = cleaned[2]
                    val expanded = "$r$r$g$g$b$b"
                    (0xFF000000L or expanded.toLong(16)).toInt()
                }
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun normalizeHex(hex: String): String? {
        val argb = parseHexToArgb(hex) ?: return null
        val rgb = argb and 0x00FFFFFF
        return String.format(Locale.US, "#%06X", rgb)
    }

    /**
     * Berechnet eine gut lesbare Textfarbe (Schwarz oder Weiß) für einen gegebenen Hintergrund-ARGB-Wert.
     */
    fun contrastingOnColorArgb(backgroundArgb: Int): Int {
        val r = ((backgroundArgb shr 16) and 0xFF) / 255.0
        val g = ((backgroundArgb shr 8) and 0xFF) / 255.0
        val b = (backgroundArgb and 0xFF) / 255.0
        val luminance = 0.299 * r + 0.587 * g + 0.114 * b
        return if (luminance > 0.55) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }
}
