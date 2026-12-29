package com.example.easylife.data.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class StylingColorToken(
    val key: String,
    val label: String,
    val group: String,
    val defaultHex: String
)

data class StylingPreset(
    val name: String,
    val description: String,
    val isDark: Boolean,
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
        StylingColorToken(KEY_PRIMARY_ACCENT, "Primär- & Akzentfarbe", "Allgemein & Popups", "#1D5CC4"),
        StylingColorToken(KEY_SECONDARY_ACCENT, "Sekundär- & Button-Farbe", "Allgemein & Popups", "#0E7C74"),
        StylingColorToken(KEY_SURFACE_ACCENT, "Tertiär- / Kopfzeilen-Farbe", "Allgemein & Popups", "#0B2545"),
        StylingColorToken(KEY_HOME_BACKGROUND, "App-Hintergrund", "Home", "#F4F7FB"),
        StylingColorToken(KEY_HOME_CARD_BACKGROUND, "Karten- & Surface-Farbe", "Home", "#FFFFFF"),
        StylingColorToken(KEY_HOME_EDIT_ACCENT, "Bearbeiten / Einnahmen-Akzent", "Home", "#2E7D32"),
        StylingColorToken(KEY_HOME_DELETE_ACCENT, "Löschen / Ausgaben-Akzent", "Home", "#C62828"),
        StylingColorToken(KEY_BALANCE_HEADER, "Bilanz-Kopfzeile", "Bilanz", "#DCE8F8"),
        StylingColorToken(KEY_ADD_INPUT_BG, "Eingabefelder-Akzent", "Hinzufügen / Bearbeiten", "#1D5CC4")
    )

    val presets: List<StylingPreset> = listOf(
        StylingPreset(
            name = "EasyLife Klassik",
            description = "Klares Blau & Türkis mit hoher Lesbarkeit",
            isDark = false,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#1D5CC4",
                KEY_SECONDARY_ACCENT to "#0E7C74",
                KEY_SURFACE_ACCENT to "#0B2545",
                KEY_HOME_BACKGROUND to "#F4F7FB",
                KEY_HOME_CARD_BACKGROUND to "#FFFFFF",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#DCE8F8",
                KEY_ADD_INPUT_BG to "#1D5CC4"
            )
        ),
        StylingPreset(
            name = "Modernes Dunkelblau / Midnight",
            description = "Tiefes Nachtblau mit klarem Eisblau-Kontrast",
            isDark = true,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#64A8FF",
                KEY_SECONDARY_ACCENT to "#4DD0C4",
                KEY_SURFACE_ACCENT to "#1B3358",
                KEY_HOME_BACKGROUND to "#0D1526",
                KEY_HOME_CARD_BACKGROUND to "#16223B",
                KEY_HOME_EDIT_ACCENT to "#66BB6A",
                KEY_HOME_DELETE_ACCENT to "#EF5350",
                KEY_BALANCE_HEADER to "#1E3054",
                KEY_ADD_INPUT_BG to "#64A8FF"
            )
        ),
        StylingPreset(
            name = "Smaragd / Waldgrün",
            description = "Sattes Smaragdgrün auf ruhigem Natur-Weiß",
            isDark = false,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#1B6E3A",
                KEY_SECONDARY_ACCENT to "#2E7D5B",
                KEY_SURFACE_ACCENT to "#0F4C29",
                KEY_HOME_BACKGROUND to "#F2F7F3",
                KEY_HOME_CARD_BACKGROUND to "#FFFFFF",
                KEY_HOME_EDIT_ACCENT to "#1B5E20",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#D8ECDF",
                KEY_ADD_INPUT_BG to "#1B6E3A"
            )
        ),
        StylingPreset(
            name = "Warmes Anthrazit / Gold",
            description = "Edles Dunkel-Anthrazit mit warmem Gold-Akzent",
            isDark = true,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#E5B84B",
                KEY_SECONDARY_ACCENT to "#D4A44C",
                KEY_SURFACE_ACCENT to "#3A3222",
                KEY_HOME_BACKGROUND to "#16161A",
                KEY_HOME_CARD_BACKGROUND to "#232329",
                KEY_HOME_EDIT_ACCENT to "#66BB6A",
                KEY_HOME_DELETE_ACCENT to "#EF5350",
                KEY_BALANCE_HEADER to "#2C2820",
                KEY_ADD_INPUT_BG to "#E5B84B"
            )
        ),
        StylingPreset(
            name = "Helles Mint / Salbei",
            description = "Luftiges Salbeigrün & Petrol, angenehm für die Augen",
            isDark = false,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#00796B",
                KEY_SECONDARY_ACCENT to "#4E8C75",
                KEY_SURFACE_ACCENT to "#004D40",
                KEY_HOME_BACKGROUND to "#EEF7F4",
                KEY_HOME_CARD_BACKGROUND to "#FFFFFF",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#D5ECE6",
                KEY_ADD_INPUT_BG to "#00796B"
            )
        ),
        StylingPreset(
            name = "Klassisches Violett / Lavendel",
            description = "Elegantes Violett auf zartem Lavendel-Hintergrund",
            isDark = false,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#673AB7",
                KEY_SECONDARY_ACCENT to "#7E57C2",
                KEY_SURFACE_ACCENT to "#4527A0",
                KEY_HOME_BACKGROUND to "#F6F2FA",
                KEY_HOME_CARD_BACKGROUND to "#FFFFFF",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#C62828",
                KEY_BALANCE_HEADER to "#E7DDF5",
                KEY_ADD_INPUT_BG to "#673AB7"
            )
        ),
        StylingPreset(
            name = "OLED Dark (Schwarz-Weiß)",
            description = "Maximaler Kontrast auf echtem OLED-Schwarz",
            isDark = true,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#FFFFFF",
                KEY_SECONDARY_ACCENT to "#CFD8DC",
                KEY_SURFACE_ACCENT to "#26262B",
                KEY_HOME_BACKGROUND to "#000000",
                KEY_HOME_CARD_BACKGROUND to "#141417",
                KEY_HOME_EDIT_ACCENT to "#66BB6A",
                KEY_HOME_DELETE_ACCENT to "#EF5350",
                KEY_BALANCE_HEADER to "#1F1F24",
                KEY_ADD_INPUT_BG to "#FFFFFF"
            )
        ),
        StylingPreset(
            name = "Abendrot / Terrakotta",
            description = "Warme Terrakotta-Akzente auf hellem Sand-Ton",
            isDark = false,
            colors = mapOf(
                KEY_PRIMARY_ACCENT to "#C2410C",
                KEY_SECONDARY_ACCENT to "#9A3412",
                KEY_SURFACE_ACCENT to "#7C2D12",
                KEY_HOME_BACKGROUND to "#FDF6F2",
                KEY_HOME_CARD_BACKGROUND to "#FFFFFF",
                KEY_HOME_EDIT_ACCENT to "#2E7D32",
                KEY_HOME_DELETE_ACCENT to "#B91C1C",
                KEY_BALANCE_HEADER to "#FBE4D8",
                KEY_ADD_INPUT_BG to "#C2410C"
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
        return argbToHex(argb)
    }

    fun argbToHex(argb: Int): String {
        val rgb = argb and 0x00FFFFFF
        return String.format(Locale.US, "#%06X", rgb)
    }

    /**
     * Berechnet die wahrgenommene Helligkeit (0.0 = schwarz .. 1.0 = weiß).
     */
    fun relativeLuminance(argb: Int): Double {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        return 0.299 * r + 0.587 * g + 0.114 * b
    }

    fun isDarkColor(argb: Int): Boolean = relativeLuminance(argb) < 0.45

    /**
     * Berechnet eine gut lesbare Textfarbe (Dunkel oder Weiß) für einen gegebenen Hintergrund-ARGB-Wert.
     */
    fun contrastingOnColorArgb(backgroundArgb: Int): Int {
        return if (relativeLuminance(backgroundArgb) > 0.55) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }

    /**
     * Konvertiert einen ARGB-Int in HSV: Triple(hue [0..360), saturation [0..1], value [0..1]).
     */
    fun argbToHsv(argb: Int): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta < 1e-6f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC < 1e-6f) 0f else delta / maxC
        return Triple(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), maxC.coerceIn(0f, 1f))
    }

    /**
     * Konvertiert HSV (hue [0..360], saturation [0..1], value [0..1]) in einen voll deckenden ARGB-Int.
     */
    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
