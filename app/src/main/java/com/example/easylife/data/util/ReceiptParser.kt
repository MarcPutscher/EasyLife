package com.example.easylife.data.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Erkennungssicherheit einer einzelnen Artikelzeile aus der Kassenbon-OCR.
 * Dient zur farbigen Hervorhebung unsicherer oder problematischer Positionen in der Prüfliste.
 */
enum class ReceiptItemConfidence {
    /** Sicher erkannt – keine Auffälligkeit. */
    HIGH,
    /** Unsicher oder automatisch korrigiert – kurz gegenprüfen (gelb/amber). */
    UNSURE,
    /** Wahrscheinliches Problem / Unstimmigkeit – Prüfung empfohlen (rot). */
    ERROR
}

/**
 * Einzelne erkannte Position auf einem Kassenbon inkl. Menge, Gesamtpreis dieser Zeile,
 * Kennzeichnung für Rabatt-/Pfandzeilen, optionaler Verknüpfung zum zugehörigen
 * Artikel (für automatische Zweck-Vererbung bei artikelbezogenen Rabatten) sowie
 * Konfidenzstufe und Hinweisgrund bei möglichen OCR-/Erkennungsproblemen.
 */
data class ReceiptLineItem(
    val name: String,
    val quantity: Int = 1,
    val totalPrice: Double,
    val isDiscountOrDeposit: Boolean = false,
    val isDiscount: Boolean = false,
    val linkedParentIndex: Int? = null,
    val confidence: ReceiptItemConfidence = ReceiptItemConfidence.HIGH,
    val warningReason: String? = null
)

data class ReceiptParseResult(
    val totalAmount: Double?,
    val formattedAmount: String?,
    val merchantName: String?,
    val detectedDate: Date?,
    val formattedDate: String?,
    val items: List<String>,
    val suggestedNote: String,
    val rawText: String,
    val lineItems: List<ReceiptLineItem> = emptyList()
)

/**
 * Mehrstufiger, zustandsbehafteter Parser für deutsche Kassenbons
 * (REWE, EDEKA, LIDL, ALDI, Kaufland, Netto, PENNY, dm, Rossmann, Müller,
 * Baumärkte, Tankstellen, Bäckereien, Gastronomie & Apotheken).
 *
 * Verarbeitungsstufen:
 * 1. Chirurgische OCR-Ziffernreparatur (O/o -> 0, l/I -> 1 nur in Zahlen-/Preis-/Datums-Tokens)
 * 2. Kontextsensitiver Zustands-Parser (Vorzeile + Folgezeile) für:
 *    - Mehrzeilige Artikel (Gewichtszeilen, Stück-Multiplikationen, umgebrochene 2-Zeilen-Namen)
 *    - Artikelbezogene Rabatte (-30% Rabatt, Preisvorteil, Coupons) verknüpft mit dem Vorartikel
 *    - Pfand (positiv) & Leergut / Pfandrückgabe (negativ, niemals verschluckt)
 *    - Striktes Beenden am Summen-/Zahlungs-/TSE-/MwSt-Footer
 * 3. Gesamtsummen-Extraktion mit Plausibilitätsabgleich gegen die Artikelsumme
 */
object ReceiptParser {

    private data class KnownMerchant(val pattern: Regex, val displayName: String)

    private val knownMerchants = listOf(
        KnownMerchant(Regex("\\brewe\\b", RegexOption.IGNORE_CASE), "REWE"),
        KnownMerchant(Regex("\\bedeka\\b", RegexOption.IGNORE_CASE), "EDEKA"),
        KnownMerchant(Regex("\\blidl\\b", RegexOption.IGNORE_CASE), "LIDL"),
        KnownMerchant(Regex("\\baldi\\s*s[uü]d\\b", RegexOption.IGNORE_CASE), "ALDI SÜD"),
        KnownMerchant(Regex("\\baldi\\s*nord\\b", RegexOption.IGNORE_CASE), "ALDI NORD"),
        KnownMerchant(Regex("\\baldi\\b", RegexOption.IGNORE_CASE), "ALDI"),
        KnownMerchant(Regex("\\bdm[-\\s]*drogerie(?:\\s*markt)?\\b", RegexOption.IGNORE_CASE), "dm-drogerie markt"),
        KnownMerchant(Regex("^dm\\s+markt$|^dm$", RegexOption.IGNORE_CASE), "dm-drogerie markt"),
        KnownMerchant(Regex("\\brossmann\\b", RegexOption.IGNORE_CASE), "Rossmann"),
        KnownMerchant(Regex("\\bkaufland\\b", RegexOption.IGNORE_CASE), "Kaufland"),
        KnownMerchant(Regex("\\bnetto\\b", RegexOption.IGNORE_CASE), "Netto"),
        KnownMerchant(Regex("\\bpenny\\b", RegexOption.IGNORE_CASE), "PENNY"),
        KnownMerchant(Regex("\\bnorma\\b", RegexOption.IGNORE_CASE), "NORMA"),
        KnownMerchant(Regex("\\bglobus\\b", RegexOption.IGNORE_CASE), "Globus"),
        KnownMerchant(Regex("\\btegut\\b", RegexOption.IGNORE_CASE), "tegut"),
        KnownMerchant(Regex("\\balnatura\\b", RegexOption.IGNORE_CASE), "Alnatura"),
        KnownMerchant(Regex("\\bfamila\\b", RegexOption.IGNORE_CASE), "famila"),
        KnownMerchant(Regex("\\bm[uü]ller\\b", RegexOption.IGNORE_CASE), "Müller"),
        KnownMerchant(Regex("\\bikea\\b", RegexOption.IGNORE_CASE), "IKEA"),
        KnownMerchant(Regex("\\bobi\\b", RegexOption.IGNORE_CASE), "OBI"),
        KnownMerchant(Regex("\\bbauhaus\\b", RegexOption.IGNORE_CASE), "BAUHAUS"),
        KnownMerchant(Regex("\\bhornbach\\b", RegexOption.IGNORE_CASE), "HORNBACH"),
        KnownMerchant(Regex("\\btoom\\b", RegexOption.IGNORE_CASE), "toom"),
        KnownMerchant(Regex("\\bhagebau(?:markt)?\\b", RegexOption.IGNORE_CASE), "hagebaumarkt"),
        KnownMerchant(Regex("\\bmedia\\s*markt\\b", RegexOption.IGNORE_CASE), "MediaMarkt"),
        KnownMerchant(Regex("\\bsaturn\\b", RegexOption.IGNORE_CASE), "SATURN"),
        KnownMerchant(Regex("\\bdecathlon\\b", RegexOption.IGNORE_CASE), "Decathlon"),
        KnownMerchant(Regex("\\bdeichmann\\b", RegexOption.IGNORE_CASE), "Deichmann"),
        KnownMerchant(Regex("\\baction\\b", RegexOption.IGNORE_CASE), "Action"),
        KnownMerchant(Regex("\\baral\\b", RegexOption.IGNORE_CASE), "Aral"),
        KnownMerchant(Regex("\\bshell\\b", RegexOption.IGNORE_CASE), "Shell"),
        KnownMerchant(Regex("\\btotalenergies\\b", RegexOption.IGNORE_CASE), "TotalEnergies"),
        KnownMerchant(Regex("\\bjet\\s+tankstelle\\b|\\bjet\\b", RegexOption.IGNORE_CASE), "JET"),
        KnownMerchant(Regex("\\besso\\b", RegexOption.IGNORE_CASE), "Esso"),
        KnownMerchant(Regex("\\bhem\\s+tankstelle\\b|\\bhem\\b", RegexOption.IGNORE_CASE), "HEM"),
        KnownMerchant(Regex("\\bav[i1]a\\b", RegexOption.IGNORE_CASE), "AVIA"),
        KnownMerchant(Regex("\\bomv\\b", RegexOption.IGNORE_CASE), "OMV"),
        KnownMerchant(Regex("\\borlen\\b", RegexOption.IGNORE_CASE), "ORLEN"),
        KnownMerchant(Regex("\\bstar\\s+tankstelle\\b", RegexOption.IGNORE_CASE), "star Tankstelle"),
        KnownMerchant(Regex("\\bmcdonald'?s\\b", RegexOption.IGNORE_CASE), "McDonald's"),
        KnownMerchant(Regex("\\bburger\\s*king\\b", RegexOption.IGNORE_CASE), "Burger King"),
        KnownMerchant(Regex("\\bbackwerk\\b", RegexOption.IGNORE_CASE), "BackWerk"),
        KnownMerchant(Regex("\\bkamps\\b", RegexOption.IGNORE_CASE), "Kamps"),
        KnownMerchant(Regex("\\bdeutsche\\s*post\\b", RegexOption.IGNORE_CASE), "Deutsche Post"),
        KnownMerchant(Regex("\\bdhl\\b", RegexOption.IGNORE_CASE), "DHL"),
        KnownMerchant(Regex("\\bhermes\\b", RegexOption.IGNORE_CASE), "Hermes"),
        KnownMerchant(Regex("\\bdpd\\b", RegexOption.IGNORE_CASE), "DPD"),
        KnownMerchant(Regex("\\bgls\\b", RegexOption.IGNORE_CASE), "GLS"),
        KnownMerchant(Regex("\\bfressnapf\\b", RegexOption.IGNORE_CASE), "Fressnapf"),
        KnownMerchant(Regex("\\bfutterhaus\\b", RegexOption.IGNORE_CASE), "Futterhaus"),
        KnownMerchant(Regex("\\bapotheke\\b", RegexOption.IGNORE_CASE), "Apotheke"),
        KnownMerchant(Regex("\\bb[aä]ckerei\\b", RegexOption.IGNORE_CASE), "Bäckerei")
    )

    // Chirurgische OCR-Reparatur für typische O/l/I-Verwechslungen in Preisen & Daten
    private val ocrDecimalTokenRegex = Regex(
        "(?<![A-Za-z0-9])(-?[0-9OolI]{1,3}(?:\\.[0-9OolI]{3})*[.,][0-9OolI]{2,3})(?![A-Za-z0-9])"
    )
    private val ocrDateTokenRegex = Regex(
        "(?<![A-Za-z0-9])([0-9OolI]{1,2}[./][0-9OolI]{1,2}[./][0-9OolI]{2,4})(?![A-Za-z0-9])"
    )

    // Zeilen, die bei Fallback / Zahlungsart ignoriert werden müssen
    private val ignoredAmountLineRegex = Regex(
        "\\b(r[uü]ckgeld|rueckgeld|wechselgeld|restgeld|gegeben|erhalten|mwst|ust|mehrwertsteuer|umsatzsteuer|steuer|netto|brutto|rabatt|ersparnis|gespart|payback|deutschlandcard|punkte|treuepunkte|guthaben|iban|bic|ust-?id|steuernr|st\\.?-?nr|tse|kassen-?nr|kassen-?id|terminal|bon-?nr|beleg-?nr|transaktion|telefon|tel\\.?|fax|www\\.)\\b",
        RegexOption.IGNORE_CASE
    )

    // Harte Ausschlüsse selbst dann, wenn ein Summenwort vorkommt
    private val hardTotalExclusionRegex = Regex(
        "\\b(r[uü]ckgeld|rueckgeld|wechselgeld|restgeld|gegeben|erhalten|netto|rabatt|ersparnis|gespart|pfand|payback|punkte|treuepunkte|guthaben|mwst-?betrag|steuerbetrag|steuersumme|ust-?betrag)\\b",
        RegexOption.IGNORE_CASE
    )

    // Höchste Priorität: Expliziter Endbetrag
    private val tier1StrongTotalRegex = Regex(
        "\\b(zu\\s*zahlen|zuzahlen|endsumme|gesamtbetrag|gesamtsumme|rechnungsbetrag|endbetrag|gesamt\\s*eur|summe\\s*eur|total\\s*eur)\\b",
        RegexOption.IGNORE_CASE
    )

    // Zweithöchste Priorität: Klassische Summen-Schlüsselwörter
    private val tier1GeneralTotalRegex = Regex(
        "\\b(summe|gesamt|total|betrag)\\b",
        RegexOption.IGNORE_CASE
    )

    // Dritte Priorität: Zahlungsart-Zeilen (Karte / Bar – aber ohne "gegeben" / "rückgeld")
    private val tier2PaymentTotalRegex = Regex(
        "\\b(ec-?karte|girocard|kartenzahlung|karte|kreditkarte|visa|mastercard|maestro|debit|kontaktlos|barzahlung|bar)\\b",
        RegexOption.IGNORE_CASE
    )

    // Vierte Priorität: Zwischensumme (nur falls keine Endsumme erkannt)
    private val tier3SubtotalRegex = Regex(
        "\\b(zwischensumme|subtotal)\\b",
        RegexOption.IGNORE_CASE
    )

    // Erkennt deutsche/europäische Geldbeträge wie 34,89 | 1.234,56 | 12.49 | 34, 89
    private val currencyAmountRegex = Regex(
        "(?<![\\d.,])([0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+,\\s?[0-9]{2}|[0-9]+\\.[0-9]{2})(?![\\d.,%])"
    )

    // Preis am Ende einer Artikelzeile (inkl. optionalem Minus, Tausenderpunkte, Steuerklasse vor/nach EUR/€ wie "6,98B EUR" / "19,98 BEUR" / "12,99 1EUR")
    private val trailingItemPriceRegex = Regex(
        "\\s+(?:EUR|€)?\\s*(-?(?:[0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+[.,]\\s?[0-9]{2}))\\s*(?:(?:[A-Z0-9*#]\\s*)?(?:EUR|€)(?:\\s*[A-Z0-9*#]{1,2})?|[A-Z0-9*#]{1,2})?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Direkt an einen langen Artikelnamen angeklebter EUR-Preis (z. B. "DUCK ESYLNR ADHES SRFCS1,49 EUR", "TRNSTNTDYES DARKVINT19,98 EUR")
    private val gluedTrailingEurPriceRegex = Regex(
        "(?<=[A-Za-zÄÖÜäöüß])(-?[0-9]{1,3},\\s?[0-9]{2})\\s*(?:[A-Z0-9*#]\\s*)?(?:EUR|€)(?:\\s*[A-Z0-9*#]{1,2})?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Eigenständige Preiszeile direkt unter einem Artikelnamen ("3,99 A", "1,49 €", "-1,50 B")
    private val standaloneItemPriceLineRegex = Regex(
        "^\\s*(?:EUR|€)?\\s*(-?(?:[0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+[.,]\\s?[0-9]{2}))\\s*(?:(?:[A-Z0-9*#]\\s*)?(?:EUR|€)(?:\\s*[A-Z0-9*#]{1,2})?|[A-Z0-9*#]{1,2})?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Gewichts-/Volumen-/Meter-Folgezeile (mit oder ohne Einzelpreis: "0,842 kg x 1,99 EUR/kg 1,68 A" ODER "0,380 kg 1,33 B")
    private val weightOrMeasureLineRegex = Regex(
        "^\\s*[0-9]+[.,][0-9]+\\s*(?:kg|g|mg|l|ml|cl|m|qm|m2)(?:\\s*[x×*]\\s*(?:EUR|€)?\\s*[0-9]+[.,][0-9]{2,3}(?:\\s*(?:EUR|€)?(?:/(?:kg|g|l|ml|m|qm|stk))?)?)?(?:\\s+(?:EUR|€)?\\s*(-?(?:[0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+[.,]\\s?[0-9]{2}))\\s*(?:EUR|€)?\\s*(?:[A-Z0-9*#]{1,2})?)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Reine Stück-Multiplikationszeile ("2 x 1,49   2,98 A", "2×24,99EUR", "3 Stk x 1,29   3,87 B", "6 x 0,317   1,90 B", "2 x 1,49")
    private val qtyMultLineWithOptionalTotalRegex = Regex(
        "^\\s*(\\d{1,3})\\s*(?:stk\\.?|st\\.?|x|×|\\*)\\s*(?:x|×|\\*)?\\s*(?:EUR|€)?\\s*([0-9]+[.,]\\s?[0-9]{2,3})(?:\\s*(?:EUR|€)?(?:/stk)?)?(?:\\s+(?:EUR|€)?\\s*(-?(?:[0-9]{1,3}(?:\\.[0-9]{3})*,\\s?[0-9]{2}|[0-9]+[.,]\\s?[0-9]{2}))\\s*(?:EUR|€)?\\s*(?:[A-Z0-9*#]{1,2})?)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Führende Menge am Zeilenanfang: "2x Vollmilch", "2× Vollmilch", "3 Stk Brötchen"
    private val leadingQuantityRegex = Regex(
        "^\\s*(\\d{1,3})\\s*(?:x|×|\\*|stk\\.?|st\\.?)\\s+",
        RegexOption.IGNORE_CASE
    )

    // Eingebettete Mengen-Multiplikation am Ende des Artikelnamens: "Avocado Hass 3 x 1,49"
    private val inlineQuantityMultRegex = Regex(
        "\\s+(\\d{1,3})\\s*(?:stk\\.?|st\\.?)?\\s*[x×*]\\s*[0-9]+[.,]\\s?[0-9]{2,3}\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Eingebettete Liter-/Gewichts-Multiplikation am Ende des Namens: "Super E10 42,15 L x 1,77"
    private val inlineMeasureMultRegex = Regex(
        "\\s+[0-9]+[.,][0-9]+\\s*(?:kg|g|l|ml|m)\\s*[x×*]\\s*[0-9]+[.,][0-9]{2,3}(?:\\s*(?:EUR|€)?(?:/[a-z]+)?)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Eingebettetes Einzelgewicht vor dem Zeilenpreis (z. B. "Weisskohl kg 2,034 kg", "Knoblauch Kg 0,078 kg", "Bananen kg 1,418 kg")
    private val inlineTrailingWeightRegex = Regex(
        "\\s+[0-9]+[.,][0-9]{2,3}\\s*(?:kg|g|mg|l|ml|m)\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Nachgestellte Stückzahl im Artikelnamen: "Brötchen 3 Stk" oder "Brötchen 3x"
    private val trailingQuantityUnitRegex = Regex(
        "\\s+(\\d{1,3})\\s*(?:stk\\.?|st\\.?|x|×)\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Gewichts-/Mengenzeilen allgemein
    private val unitOrCalcLineRegex = Regex(
        "\\b([0-9]+[.,][0-9]+\\s*(kg|g|mg|l|ml|cl|m|stk|st\\.?|x|×)|[0-9]+\\s*[x×*]\\s*[0-9]+[.,][0-9]{2,3})\\b",
        RegexOption.IGNORE_CASE
    )

    // Datumsmuster (dd.MM.yyyy, dd.MM.yy, dd/MM/yyyy, yyyy-MM-dd)
    private val germanDateRegex = Regex("(?<!\\d)(\\d{1,2})[./](\\d{1,2})[./](\\d{2,4})(?!\\d)")
    private val isoDateRegex = Regex("(?<!\\d)(20\\d{2})-(\\d{2})-(\\d{2})(?!\\d)")
    private val nonReceiptDateLineRegex = Regex(
        "\\b(g[uü]ltig\\s*bis|mhd|haltbar|ablauf|verfall|geb\\.?|karte\\s*g[uü]ltig)\\b",
        RegexOption.IGNORE_CASE
    )

    private val headerSkipForMerchantRegex = Regex(
        "^(kassenbon|quittung|beleg|rechnung|kundenbeleg|h[aä]ndlerbeleg|willkommen|herzlich\\s+willkommen|vielen\\s+dank|datum|zeit|filiale|markt|tel\\.?|telefon|www\\.|http|ust|steuernr|iban|eur|preis|preis\\s+eur|artikel|rabattaktion|leergut-?r[uü]cknahme|\\*+|-+|=+)$",
        RegexOption.IGNORE_CASE
    )

    private val addressOrCompanyHeaderRegex = Regex(
        "\\b(\\d{5}|de\\d{9}|gmbh|co\\.?\\s*kg|ltd\\.?|ohg|kgaa|dienstleistung|warenhandel|autobahn|tel\\.?|telefon|fax|www\\.|steuernr|st\\.?-?nr|ust-?id(?:nr)?)\\b|\\b(str\\.?|stra[sß]e|weg|platz|allee|gasse|chaussee|damm|ring)\\s*\\d",
        RegexOption.IGNORE_CASE
    )

    private val addressOrPlzRegex = Regex(
        "\\b\\d{5}\\b|\\b(str\\.?|stra[sß]e|weg|platz|allee|gasse|chaussee|damm|ring)\\s*\\d",
        RegexOption.IGNORE_CASE
    )

    // Zwischensumme / Trennbalken wie "---Rabattaktion---": NICHT stoppen, damit nachfolgende globale Rabatte gelesen werden!
    private val subtotalLineRegex = Regex(
        "\\b(zwischensumme|subtotal)\\b",
        RegexOption.IGNORE_CASE
    )

    private val decorativeSectionBannerRegex = Regex(
        "^[-=*_]{3,}.*[-=*_]{3,}$"
    )

    // Zuverlässiger Stopp am echten Summen-, Zahlungs-, Kundenbeleg-, Steuer- & TSE-Block
    private val footerBoundaryRegex = Regex(
        "(\\b(summe|gesamt|gesamtbetrag|gesamtsumme|zu\\s*zahlen|zuzahlen|endsumme|rechnungsbetrag|endbetrag|mwst|ust(?!-?id)|mehrwertsteuer|steuer\\s*%|steuerdetails|gegeben|r[uü]ckgeld|rueckgeld|rueckgabe|wechselgeld|ec-?karte|girocard|kartenzahlung|kundenbeleg|h[aä]ndlerbeleg|barzahlung|bar\\s+eur|bar\\s+[0-9]|karte\\s+eur|karte\\s+[0-9]|visa|mastercard|maestro|amex|beleg-?nr|kassen-?id|terminal-?id|emv-?aid|vu-?nr|genehmigungs-?nr|zahlung\\s+erfolgt|eur\\s+gespart|tse|payback\\s+punkte|deutschlandcard|vielen\\s+dank|pos\\s+summe)\\b|k[-\\s]*u[-\\s]*n[-\\s]*d[-\\s]*e[-\\s]*n[-\\s]*b[-\\s]*e[-\\s]*l[-\\s]*e[-\\s]*g|^\\s*(?:total|bar)\\b|\\btotal\\s*(?:eur|€|[0-9]))",
        RegexOption.IGNORE_CASE
    )

    private val ignoredItemNameRegex = Regex(
        "\\b(summe|gesamt|zwischensumme|subtotal|zu\\s*zahlen|total|betrag|mwst|ust|netto|brutto|steuer|gegeben|r[uü]ckgeld|rueckgabe|wechselgeld|bar|karte|ec-?karte|girocard|visa|mastercard|kundenbeleg|terminal|punkte|artikel|menge|preis|datum|uhrzeit|filiale|kasse|kassen-?id|kassen-?nr|bediener|bon|beleg|tse|uid|iban|bic|tel|eur|euro|vielen\\s+dank)\\b",
        RegexOption.IGNORE_CASE
    )

    // Pfand & Leergut (inkl. Pfandartikel, Pfandbon, Einwegpfand, Mehrwegpfand, Leergut / OCR "Leerqut" – niemals als Rabatt verschlucken!)
    private val depositOrReturnRegex = Regex(
        "\\b(pfand\\w*|einwegpfand\\w*|mehrwegpfand\\w*|leer[gq]ut\\w*|flaschenpfand\\w*|kastenpfand\\w*)\\b",
        RegexOption.IGNORE_CASE
    )

    // Rabatt-Aktionen & Coupons (werden dem Vorartikel-Zweck zugeordnet, außer globale Rabatte nach Zwischensumme)
    private val discountRegex = Regex(
        "\\b(rabatt\\w*|aktion\\w*|preisvorteil\\w*|coupon\\w*|gutschein\\w*|nachlass\\w*|preisnachlass\\w*|ersparnis\\w*|sofortrabatt\\w*|treuerabatt\\w*|vorteilskarte|mhd[-\\s]*rabatt|bonus\\s+coupon|app\\s+coupon|xtra\\s+rabatt)\\b",
        RegexOption.IGNORE_CASE
    )

    /**
     * Fügt die OCR-Texte mehrerer Teil-Fotos eines langen Kassenbons (z. B. obere & untere Hälfte
     * oder 3 Drittel) nahtlos zu einem Gesamt-Bon zusammen.
     *
     * Erkennt automatisch Überlappungs-Zeilen am Übergang zwischen Teil k und Teil k+1
     * (inkl. leichter OCR-Abweichungen bei Satzzeichen/Steuerkürzeln sowie 1–2 abgeschnittener
     * Randzeilen am oberen Rand des Folge-Fotos), damit überlappende Artikel nicht doppelt zählen.
     */
    fun mergeMultiPartReceiptTexts(parts: List<String>): String {
        val nonBlankParts = parts
            .map { raw ->
                raw.replace("\r\n", "\n")
                    .replace('\r', '\n')
                    .replace('\uFFFD', '\n')
                    .split('\n')
                    .map { cleanNonLatinOcrNoise(it).trim().replace(Regex("\\s{2,}"), " ") }
                    .filter { it.isNotBlank() }
            }
            .filter { it.isNotEmpty() }

        if (nonBlankParts.isEmpty()) return ""
        if (nonBlankParts.size == 1) return nonBlankParts.first().joinToString("\n")

        val merged = nonBlankParts.first().toMutableList()

        for (partIdx in 1 until nonBlankParts.size) {
            val nextLines = nonBlankParts[partIdx]
            val mergedNorm = merged.map { normalizeLineForOverlap(it) }
            val nextNorm = nextLines.map { normalizeLineForOverlap(it) }

            val dropCount = findOverlapDropCount(mergedNorm, nextNorm)
            if (dropCount < nextLines.size) {
                merged.addAll(nextLines.subList(dropCount, nextLines.size))
            }
        }

        return merged.joinToString("\n")
    }

    private fun normalizeLineForOverlap(line: String): String {
        val repaired = repairOcrNumericTokens(line)
        return repaired
            .lowercase(Locale.GERMAN)
            // Optionale Steuerklasse am Zeilenende (A/B/1/2) ignorieren, da OCR sie am Rand manchmal weglässt
            .replace(Regex("\\s+[ab12*#]$"), "")
            // Satzzeichen/Punkte/Leerzeichen vereinheitlichen
            .replace(Regex("[^a-z0-9äöüß,.-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun linesOverlapMatch(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // Toleranz für 1–2 kleine OCR-Zeichenabweichungen bei längeren Zeilen (>= 8 Zeichen)
        if (a.length >= 8 && b.length >= 8 && kotlin.math.abs(a.length - b.length) <= 2) {
            return levenshteinDistance(a, b) <= 2
        }
        return false
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, b.length + 1)
        }
        return prev[b.length]
    }

    /**
     * Ermittelt, wie viele Zeilen am Anfang von [nextNorm] übersprungen werden müssen,
     * weil sie eine Überlappung mit dem Ende von [mergedNorm] darstellen.
     */
    private fun findOverlapDropCount(mergedNorm: List<String>, nextNorm: List<String>): Int {
        val maxWindow = minOf(12, mergedNorm.size, nextNorm.size)

        // 1. Direkte Block-Überlappung am Übergang (längster Treffer zuerst)
        for (len in maxWindow downTo 1) {
            var allMatch = true
            for (k in 0 until len) {
                val prevLine = mergedNorm[mergedNorm.size - len + k]
                val nextLine = nextNorm[k]
                if (!linesOverlapMatch(prevLine, nextLine)) {
                    allMatch = false
                    break
                }
            }
            if (allMatch) {
                // Bei genau 1 Zeile nur deduplizieren, wenn es keine zu generische Kurzzeile ist (z. B. "Pfandartikel 0,25"
                // könnte zweimal hintereinander echt vorkommen -> bei 1-Zeilen-Overlap mind. 10 Zeichen & kein reines Pfand)
                if (len >= 2 || (nextNorm[0].length >= 10 && !depositOrReturnRegex.containsMatchIn(nextNorm[0]))) {
                    return len
                }
            }
        }

        // 2. Toleranz für 1–2 abgeschnittene Randzeilen oben an Foto 2 vor einer >= 2-zeiligen Überlappung
        for (skip in 1..minOf(2, nextNorm.size - 2)) {
            val remaining = nextNorm.size - skip
            val maxLen = minOf(10, mergedNorm.size, remaining)
            for (len in maxLen downTo 2) {
                var allMatch = true
                for (k in 0 until len) {
                    if (!linesOverlapMatch(mergedNorm[mergedNorm.size - len + k], nextNorm[skip + k])) {
                        allMatch = false
                        break
                    }
                }
                if (allMatch) {
                    return skip + len
                }
            }
        }

        return 0
    }

    fun parse(rawText: String): ReceiptParseResult {
        val rawLines = rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\uFFFD', '\n')
            .split('\n')
            .map { cleanNonLatinOcrNoise(it).trim().replace(Regex("\\s{2,}"), " ") }
            .filter { it.isNotBlank() }

        // Stufe 1: Chirurgische OCR-Ziffernreparatur (nur auf Zahlen-/Preis-/Datumstokens)
        val lines = rawLines.map { repairOcrNumericTokens(it) }
        val ocrRepairedIndices = rawLines.indices.filter { idx -> rawLines[idx] != lines[idx] }.toSet()

        val merchantName = extractMerchantName(lines)
        val detectedDate = extractDate(lines)
        val formattedDate = detectedDate?.let {
            SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN).format(it)
        }

        // Stufe 2: Kontextsensitiver Zustands-Parser für Einzelartikel, Mehrzeiler, Rabatte & Pfand
        val rawLineItems = extractLineItems(lines, merchantName, ocrRepairedIndices)

        // Stufe 3: Gesamtsumme mit Plausibilitätsabgleich gegen die Artikelsumme
        val rawItemsSum = if (rawLineItems.isNotEmpty()) {
            rawLineItems.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(BigDecimal.valueOf(item.totalPrice))
            }.setScale(2, RoundingMode.HALF_UP).toDouble()
        } else null

        val totalAmount = extractTotalAmount(lines, rawItemsSum)

        // Stufe 4: Mathematische 1-Ziffer-OCR-Selbstheilung gegen die erkannte Bon-Summe
        // (z. B. heilt ML-Kit-Verwechslung "-9,32" unter 1,59 € Artikel automatisch zu "-0,32", wenn exakt +9,00 € zur Summe 69,81 € fehlen!)
        val reconciledItems = reconcileSingleDigitOcrError(rawLineItems, totalAmount)

        // Stufe 5: Finale Plausibilitäts- & Problemprüfung pro Artikel (für farbige Markierung in der UI)
        val lineItems = evaluateItemConfidences(reconciledItems, totalAmount)
        val formattedAmount = totalAmount?.let { formatGermanAmount(it) }

        val compactItemNames = lineItems
            .filter { !it.isDiscountOrDeposit && it.totalPrice > 0.0 }
            .map { it.name }
            .distinctBy { it.lowercase(Locale.GERMAN) }
            .take(5)
        val suggestedNote = buildSuggestedNote(merchantName, compactItemNames)

        return ReceiptParseResult(
            totalAmount = totalAmount,
            formattedAmount = formattedAmount,
            merchantName = merchantName,
            detectedDate = detectedDate,
            formattedDate = formattedDate,
            items = compactItemNames,
            suggestedNote = suggestedNote,
            rawText = rawText,
            lineItems = lineItems
        )
    }

    /**
     * Entfernt nicht-lateinische OCR-Artefakte (z. B. Thai "พ" in "Champignon พ. 400g"),
     * während deutsche Umlaute (äöüÄÖÜß), Ziffern, € und gängige Satzzeichen erhalten bleiben.
     */
    private fun cleanNonLatinOcrNoise(line: String): String {
        val sb = StringBuilder(line.length)
        for (ch in line) {
            if (ch in '\u0020'..'\u024F' || ch == '€') {
                sb.append(ch)
            } else {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    /**
     * Repariert typische ML-Kit-OCR-Verwechslungen (O/o -> 0, l/I -> 1) ausschließlich in
     * Zahlen-/Preis- und Datums-Tokens (z. B. "l,9O" -> "1,90", "O,85" -> "0,85", "l4.O3.2026" -> "14.03.2026"),
     * ohne reguläre Wörter (z. B. "Olivenöl", "LIDL") zu verändern.
     */
    internal fun repairOcrNumericTokens(line: String): String {
        val afterDates = ocrDateTokenRegex.replace(line) { match ->
            val token = match.groupValues[1]
            // Nur reparieren, wenn mindestens eine echte Ziffer vorkommt
            if (token.any { it.isDigit() }) {
                token.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1')
            } else {
                token
            }
        }

        return ocrDecimalTokenRegex.replace(afterDates) { match ->
            val token = match.groupValues[1]
            val hasOcrLetter = token.any { it == 'O' || it == 'o' || it == 'l' || it == 'I' }
            if (!hasOcrLetter) return@replace token

            val hasComma = token.contains(',')
            val hasDigit = token.any { it.isDigit() }
            // Bei Komma-Preisen ("l,l9", "O,99", "l,9O", "2O,OO") oder Punkt-Preisen mit Ziffer reparieren
            if (hasComma || hasDigit) {
                token.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1')
            } else {
                token
            }
        }
    }

    fun formatGermanAmount(amount: Double): String {
        val rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toDouble()
        return String.format(Locale.GERMAN, "%.2f", kotlin.math.abs(rounded))
    }

    fun formatSignedGermanAmount(amount: Double): String {
        val rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toDouble()
        return String.format(Locale.GERMAN, "%.2f", rounded)
    }

    private fun extractTotalAmount(lines: List<String>, itemsSum: Double?): Double? {
        data class Candidate(val amount: Double, val priority: Int, val lineIndex: Int)

        val candidates = mutableListOf<Candidate>()

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.GERMAN)

            val isExplicitExcluded = ignoredAmountLineRegex.containsMatchIn(line)
            val isHardTotalExcluded = hardTotalExclusionRegex.containsMatchIn(line)
            val isStrongTotal = tier1StrongTotalRegex.containsMatchIn(line)
            val isGeneralTotal = tier1GeneralTotalRegex.containsMatchIn(line) &&
                !lower.contains("steuer") &&
                !lower.contains("netto") &&
                !lower.contains("rabatt") &&
                !lower.contains("pfand") &&
                !lower.contains("zwischensumme")
            val isPaymentLine = tier2PaymentTotalRegex.containsMatchIn(line) &&
                !lower.contains("gegeben") &&
                !lower.contains("rückgeld") &&
                !lower.contains("rueckgeld") &&
                !lower.contains("wechselgeld")
            val isSubtotal = tier3SubtotalRegex.containsMatchIn(line)

            val priority = when {
                isStrongTotal && !isHardTotalExcluded -> 400
                isGeneralTotal && !isHardTotalExcluded -> 300
                isPaymentLine && !isExplicitExcluded -> 200
                isSubtotal && !isHardTotalExcluded -> 100
                else -> 0
            }

            if (priority > 0) {
                val sameLineAmounts = extractAmountsFromLine(line)
                if (sameLineAmounts.isNotEmpty()) {
                    val amt = sameLineAmounts.last()
                    val plausibilityBonus = if (itemsSum != null && kotlin.math.abs(amt - itemsSum) <= 0.02) 50 else 0
                    candidates.add(Candidate(amt, priority + plausibilityBonus, i))
                } else if (i + 1 < lines.size) {
                    val nextLine = lines[i + 1]
                    if (!ignoredAmountLineRegex.containsMatchIn(nextLine)) {
                        val nextAmounts = extractAmountsFromLine(nextLine)
                        if (nextAmounts.size == 1 || (nextAmounts.isNotEmpty() && isStandaloneAmountLine(nextLine))) {
                            val amt = nextAmounts.last()
                            val plausibilityBonus = if (itemsSum != null && kotlin.math.abs(amt - itemsSum) <= 0.02) 50 else 0
                            candidates.add(Candidate(amt, priority - 10 + plausibilityBonus, i + 1))
                        }
                    }
                }
            }
        }

        if (candidates.isNotEmpty()) {
            val best = candidates.maxWithOrNull(
                compareBy<Candidate> { it.priority }.thenBy { it.lineIndex }
            )
            if (best != null) return best.amount
        }

        // Plausibilitäts-Fallback: Eigenständige Summe, die zur Artikelsumme passt
        if (itemsSum != null && itemsSum > 0.0) {
            for (line in lines) {
                if (ignoredAmountLineRegex.containsMatchIn(line)) continue
                if (isStandaloneAmountLine(line)) {
                    val amt = extractAmountsFromLine(line).lastOrNull()
                    if (amt != null && kotlin.math.abs(amt - itemsSum) <= 0.02) {
                        return amt
                    }
                }
            }
        }

        // Allgemeiner Fallback: größter plausibler Geldbetrag unter Ausschluss von GEGEBEN / RÜCKGELD / MwSt
        var fallbackMax: Double? = null
        for (line in lines) {
            if (ignoredAmountLineRegex.containsMatchIn(line)) continue
            if (line.contains('%')) continue
            if (unitOrCalcLineRegex.containsMatchIn(line) && !line.contains("€") && !line.contains("EUR", ignoreCase = true)) {
                val amounts = extractAmountsFromLine(line)
                val last = amounts.lastOrNull()
                if (last != null && last in 0.01..50_000.0) {
                    if (fallbackMax == null || last > fallbackMax) fallbackMax = last
                }
                continue
            }
            val amounts = extractAmountsFromLine(line)
            for (amount in amounts) {
                if (amount in 0.01..50_000.0) {
                    if (fallbackMax == null || amount > fallbackMax) {
                        fallbackMax = amount
                    }
                }
            }
        }

        return fallbackMax ?: itemsSum?.takeIf { it > 0.0 }
    }

    private fun isStandaloneAmountLine(line: String): Boolean {
        val cleaned = line
            .replace("EUR", "", ignoreCase = true)
            .replace("€", "")
            .replace("*", "")
            .replace("=", "")
            .trim()
        return currencyAmountRegex.matches(cleaned)
    }

    private fun extractAmountsFromLine(line: String): List<Double> {
        val sanitized = line
            .replace(germanDateRegex, " ")
            .replace(isoDateRegex, " ")
            .replace(Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b"), " ")
            .replace(Regex("\\b\\d+(?:[.,]\\d+)?\\s*%"), " ")
            .replace(Regex("\\b\\d+(?:[.,]\\d+)?\\s*(?:kg|g|mg|l|ml|cl|m|qm)\\b", RegexOption.IGNORE_CASE), " ")

        val result = mutableListOf<Double>()
        for (match in currencyAmountRegex.findAll(sanitized)) {
            val raw = match.groupValues[1].replace(" ", "")
            val parsed = parseFlexibleAmount(raw)
            if (parsed != null && parsed in 0.01..50_000.0) {
                result.add(parsed)
            }
        }
        return result
    }

    internal fun parseFlexibleAmount(raw: String): Double? {
        return try {
            val trimmed = raw.trim().replace(" ", "")
            val isNegative = trimmed.startsWith("-")
            val unsigned = trimmed.removePrefix("-").removePrefix("+")
            val normalized = when {
                unsigned.contains('.') && unsigned.contains(',') -> unsigned.replace(".", "").replace(',', '.')
                unsigned.contains(',') -> unsigned.replace(',', '.')
                else -> unsigned
            }
            val value = normalized.toDoubleOrNull() ?: return null
            val rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
            if (isNegative) -rounded else rounded
        } catch (_: Exception) {
            null
        }
    }

    private fun extractMerchantName(lines: List<String>): String? {
        val headerWindow = lines.take(7)

        for (line in headerWindow) {
            for (merchant in knownMerchants) {
                if (merchant.pattern.containsMatchIn(line)) {
                    return merchant.displayName
                }
            }
        }

        for (line in lines.take(4)) {
            val cleaned = line.trim('*', '-', '=', '_', ' ', ':')
            if (cleaned.length < 3 || cleaned.length > 42) continue
            val letterCount = cleaned.count { it.isLetter() }
            if (letterCount < 3) continue
            if (headerSkipForMerchantRegex.matches(cleaned)) continue
            if (addressOrPlzRegex.containsMatchIn(cleaned)) continue
            if (germanDateRegex.containsMatchIn(cleaned) || isoDateRegex.containsMatchIn(cleaned)) continue
            if (currencyAmountRegex.containsMatchIn(cleaned)) continue
            return cleaned
        }

        return null
    }

    private fun extractDate(lines: List<String>): Date? {
        data class DateCandidate(val date: Date, val priority: Int)

        val candidates = mutableListOf<DateCandidate>()

        for (line in lines) {
            if (nonReceiptDateLineRegex.containsMatchIn(line)) continue
            val hasDateLabel = Regex("\\b(datum|dat\\.?|zeit|uhr|beleg)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(line)

            for (match in germanDateRegex.findAll(line)) {
                val day = match.groupValues[1].toIntOrNull() ?: continue
                val month = match.groupValues[2].toIntOrNull() ?: continue
                val rawYear = match.groupValues[3].toIntOrNull() ?: continue
                val year = if (rawYear < 100) 2000 + rawYear else rawYear
                val date = buildValidDate(year, month, day) ?: continue
                val priority = (if (hasDateLabel) 20 else 10) + (if (match.groupValues[3].length == 4) 5 else 0)
                candidates.add(DateCandidate(date, priority))
            }

            for (match in isoDateRegex.findAll(line)) {
                val year = match.groupValues[1].toIntOrNull() ?: continue
                val month = match.groupValues[2].toIntOrNull() ?: continue
                val day = match.groupValues[3].toIntOrNull() ?: continue
                val date = buildValidDate(year, month, day) ?: continue
                val priority = if (hasDateLabel) 18 else 12
                candidates.add(DateCandidate(date, priority))
            }
        }

        return candidates.maxByOrNull { it.priority }?.date
    }

    private fun buildValidDate(year: Int, month: Int, day: Int): Date? {
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return try {
            cal.time
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Kontextsensitiver Zustands-Parser (Vorzeile + Folgezeile) für alle Artikel, Mehrzeiler,
     * Rabatte sowie Pfand/Leergut vor dem Summen-/Zahlungs-Footer.
     */
    private fun extractLineItems(
        lines: List<String>,
        merchantName: String?,
        ocrRepairedIndices: Set<Int> = emptySet()
    ): List<ReceiptLineItem> {
        val result = mutableListOf<ReceiptLineItem>()
        var pendingNameOnly: String? = null
        var lastNormalItemIndex: Int? = null
        var seenSubtotal = false

        fun addClassifiedItem(
            name: String,
            quantity: Int,
            price: Double,
            initialConfidence: ReceiptItemConfidence = ReceiptItemConfidence.HIGH,
            initialReason: String? = null
        ) {
            val isDepositOrReturn = depositOrReturnRegex.containsMatchIn(name)
            val isDiscountLine = !isDepositOrReturn && (discountRegex.containsMatchIn(name) || price < 0.0)
            val isDiscOrDep = isDepositOrReturn || isDiscountLine
            // Nach "Zwischensumme" folgende Rabatte (z. B. "K Card XTRA Rabatt -7,00") sind globale Warenkorb-Rabatte,
            // nicht an den letzten Einzelartikel (z. B. Bananen) gekoppelt!
            val parentIdx = if (isDiscountLine && !seenSubtotal) lastNormalItemIndex else null

            val compactName = if (name.length > 46) name.take(46).trimEnd() else name
            val safeQty = quantity.coerceAtLeast(1)

            var confidence = initialConfidence
            var reason = initialReason

            if (confidence == ReceiptItemConfidence.HIGH) {
                if (safeQty >= 20) {
                    confidence = ReceiptItemConfidence.UNSURE
                    reason = "Ungewöhnlich hohe Menge (${safeQty}x) – bitte prüfen"
                } else if (!isDiscOrDep && isSuspiciousItemName(compactName)) {
                    confidence = ReceiptItemConfidence.UNSURE
                    reason = "Artikelname evtl. unvollständig oder schwer lesbar"
                }
            }

            result.add(
                ReceiptLineItem(
                    name = compactName,
                    quantity = safeQty,
                    totalPrice = price,
                    isDiscountOrDeposit = isDiscOrDep,
                    isDiscount = isDiscountLine,
                    linkedParentIndex = parentIdx,
                    confidence = confidence,
                    warningReason = reason
                )
            )
            if (!isDiscOrDep && price > 0.0) {
                lastNormalItemIndex = result.lastIndex
            }
        }

        for (i in lines.indices) {
            var line = lines[i]
            var rescuedFromSubtotal = false

            // 0. Spezialfall Zwischensumme:
            //    a) Eigenständige Zeile "Zwischensumme 76,81" -> überspringen, NICHT stoppen (damit globale Rabatte danach folgen können!)
            //    b) Verrauscht mit Artikelzeile verschmolzen ("Bananen kg Zwischensumme 1,418 kg 76,81 1,83 B") -> Artikel sauber retten!
            if (subtotalLineRegex.containsMatchIn(line)) {
                seenSubtotal = true
                val beforeSubtotal = line.substring(0, subtotalLineRegex.find(line)!!.range.first).trim()
                if (beforeSubtotal.count { it.isLetter() } >= 3 && trailingItemPriceRegex.containsMatchIn(line)) {
                    val priceMatchTmp = trailingItemPriceRegex.find(line)!!
                    val endPriceSuffix = line.substring(priceMatchTmp.range.first)
                    val prefixCleaned = line.substring(0, priceMatchTmp.range.first)
                        .replace(subtotalLineRegex, " ")
                        .replace(currencyAmountRegex, " ")
                        .replace(Regex("\\s{2,}"), " ")
                        .trim()
                    line = "$prefixCleaned$endPriceSuffix"
                    rescuedFromSubtotal = true
                } else {
                    pendingNameOnly = null
                    continue
                }
            }

            // Dekorative Abschnitts-Trenner wie "------------Rabattaktion------------" überspringen
            if (decorativeSectionBannerRegex.matches(line)) {
                pendingNameOnly = null
                continue
            }

            // Firmen-/Steuer-/Adress-Kopfzeilen (z. B. "USt-IdNr.: DE987654321", "DE145804180") vor Footer-Check überspringen
            if (i <= 4 && addressOrCompanyHeaderRegex.containsMatchIn(line) && !trailingItemPriceRegex.containsMatchIn(line)) {
                pendingNameOnly = null
                continue
            }

            // 1. Zuverlässiger Stopp am Summen-/Zahlungs-/Kundenbeleg-/Steuer-/TSE-Footer
            // (Ausnahme: echte Rabatt-/Coupon-Zeilen wie "Payback Coupon -2,00" oder "K Card XTRA Rabatt -7,00")
            val isCouponOrDiscountLine = discountRegex.containsMatchIn(line) && trailingItemPriceRegex.containsMatchIn(line)
            if (i >= 1 && !isCouponOrDiscountLine && footerBoundaryRegex.containsMatchIn(line)) {
                break
            }

            // Adress-/Trennlinien & Datum/Uhrzeit überspringen
            if (addressOrPlzRegex.containsMatchIn(line) && !trailingItemPriceRegex.containsMatchIn(line)) {
                pendingNameOnly = null
                continue
            }
            if ((germanDateRegex.containsMatchIn(line) || isoDateRegex.containsMatchIn(line)) &&
                trailingItemPriceRegex.find(line) == null &&
                gluedTrailingEurPriceRegex.find(line) == null
            ) {
                pendingNameOnly = null
                continue
            }
            if (line.all { it == '-' || it == '=' || it == '*' || it == '_' || it == ' ' }) {
                pendingNameOnly = null
                continue
            }

            // 2. Mehrzeiler Fall A: Gewichts-/Volumen-/Meter-Folgezeile ("0,842 kg x 1,99 EUR/kg   1,68 A")
            val measureMatch = weightOrMeasureLineRegex.matchEntire(line)
            if (measureMatch != null) {
                val explicitTotal = measureMatch.groupValues[1].takeIf { it.isNotBlank() }?.let { parseFlexibleAmount(it) }
                if (pendingNameOnly != null && explicitTotal != null) {
                    val lineConfidence = if (i in ocrRepairedIndices) ReceiptItemConfidence.UNSURE else ReceiptItemConfidence.HIGH
                    val lineReason = if (i in ocrRepairedIndices) "OCR-Zeichen im Preis bereinigt – bitte prüfen" else null
                    addClassifiedItem(pendingNameOnly, 1, explicitTotal, lineConfidence, lineReason)
                    pendingNameOnly = null
                }
                continue
            }

            // 3. Mehrzeiler Fall B: Stück-Multiplikationszeile ("3 Stk x 1,29   3,87 B", "2 x 1,49   2,98 A", "2 x 1,49")
            val qtyMultMatch = qtyMultLineWithOptionalTotalRegex.matchEntire(line)
            if (qtyMultMatch != null) {
                val qty = qtyMultMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
                val unitPrice = parseFlexibleAmount(qtyMultMatch.groupValues[2])
                val explicitTotal = qtyMultMatch.groupValues[3].takeIf { it.isNotBlank() }?.let { parseFlexibleAmount(it) }

                val expectedFromUnit = unitPrice?.let {
                    BigDecimal.valueOf(it).multiply(BigDecimal.valueOf(qty.toLong()))
                        .setScale(2, RoundingMode.HALF_UP).toDouble()
                }
                val computedTotal = explicitTotal ?: expectedFromUnit

                if (pendingNameOnly != null && computedTotal != null) {
                    val hasQtyMismatch = explicitTotal != null &&
                        expectedFromUnit != null &&
                        kotlin.math.abs(explicitTotal - expectedFromUnit) > 0.02
                    val lineConfidence = when {
                        hasQtyMismatch -> ReceiptItemConfidence.ERROR
                        i in ocrRepairedIndices -> ReceiptItemConfidence.UNSURE
                        else -> ReceiptItemConfidence.HIGH
                    }
                    val lineReason = when {
                        hasQtyMismatch && unitPrice != null ->
                            "Menge × Einzelpreis (${qty}×${formatGermanAmount(unitPrice)} €) weicht vom Zeilenpreis ab"
                        i in ocrRepairedIndices ->
                            "OCR-Zeichen im Preis bereinigt – bitte prüfen"
                        else -> null
                    }
                    addClassifiedItem(pendingNameOnly, qty, computedTotal, lineConfidence, lineReason)
                    pendingNameOnly = null
                } else if (result.isNotEmpty() && explicitTotal == null) {
                    // Preis stand oben, "2 x 1,49" darunter -> Menge an Vorartikel anhängen
                    val last = result.last()
                    if (last.quantity == 1) {
                        val hasQtyMismatch = expectedFromUnit != null &&
                            kotlin.math.abs(last.totalPrice - expectedFromUnit) > 0.02
                        result[result.lastIndex] = last.copy(
                            quantity = qty,
                            confidence = if (hasQtyMismatch) ReceiptItemConfidence.ERROR else last.confidence,
                            warningReason = if (hasQtyMismatch && unitPrice != null) {
                                "Menge × Einzelpreis (${qty}×${formatGermanAmount(unitPrice)} €) weicht vom Zeilenpreis ab"
                            } else {
                                last.warningReason
                            }
                        )
                    }
                }
                continue
            }

            // 4. Mehrzeiler Fall C: Eigenständige Preiszeile ("3,99 A") direkt unter Artikelnamen
            val standalonePriceMatch = standaloneItemPriceLineRegex.matchEntire(line)
            if (standalonePriceMatch != null) {
                val price = parseFlexibleAmount(standalonePriceMatch.groupValues[1])
                if (pendingNameOnly != null && price != null && kotlin.math.abs(price) in 0.01..50_000.0) {
                    val lineConfidence = if (i in ocrRepairedIndices) ReceiptItemConfidence.UNSURE else ReceiptItemConfidence.HIGH
                    val lineReason = if (i in ocrRepairedIndices) "OCR-Zeichen im Preis bereinigt – bitte prüfen" else null
                    addClassifiedItem(pendingNameOnly, 1, price, lineConfidence, lineReason)
                    pendingNameOnly = null
                } else if (pendingNameOnly == null && result.isNotEmpty() && price != null) {
                    // Eigenständige Zahl ohne Artikelnamen darüber (z. B. Gesamtsumme ohne Summenwort wie "9,70") -> Artikelblock zu Ende
                    val currentSum = result.fold(BigDecimal.ZERO) { acc, it -> acc.add(BigDecimal.valueOf(it.totalPrice)) }
                        .setScale(2, RoundingMode.HALF_UP).toDouble()
                    if (kotlin.math.abs(price - currentSum) <= 0.02) {
                        break
                    }
                }
                continue
            }

            // Sonstige reine Rechenzeilen ohne Produktnamen überspringen
            if (unitOrCalcLineRegex.containsMatchIn(line) && line.count { it.isLetter() } < 4) {
                continue
            }

            // 5. Standard-Artikel-, Rabatt- oder Pfandzeile mit Preis am Ende
            val trailingMatch = trailingItemPriceRegex.find(line)
            val gluedMatch = if (trailingMatch == null) gluedTrailingEurPriceRegex.find(line) else null
            val priceMatch = trailingMatch ?: gluedMatch
            if (priceMatch != null) {
                // Lookahead: Folgt direkt eine Rechenzeile mit Gesamtpreis (z. B. "Pfand 0,25" -> nächste Zeile "6 x 0,25  1,50 B")?
                // Dann ist diese Zeile in Wahrheit der Artikelname (z. B. "Pfand 0,25") für die Folgezeile!
                val nextLine = lines.getOrNull(i + 1)
                if (nextLine != null) {
                    val nextQty = qtyMultLineWithOptionalTotalRegex.matchEntire(nextLine)
                    val nextHasExplicitQtyTotal = nextQty != null && nextQty.groupValues[3].isNotBlank()
                    val nextMeasure = weightOrMeasureLineRegex.matchEntire(nextLine)
                    val nextHasExplicitMeasureTotal = nextMeasure != null && nextMeasure.groupValues[1].isNotBlank()
                    if (nextHasExplicitQtyTotal || nextHasExplicitMeasureTotal) {
                        pendingNameOnly = line.trim(' ', '-', '*', ':', '.')
                        continue
                    }
                }

                val parsedPrice = parseFlexibleAmount(priceMatch.groupValues[1])
                if (parsedPrice == null || kotlin.math.abs(parsedPrice) < 0.01 || kotlin.math.abs(parsedPrice) > 50_000.0) {
                    pendingNameOnly = null
                    continue
                }

                var rawName = line.substring(0, priceMatch.range.first).trim()
                var qty = 1
                var inlineUnitPrice: Double? = null

                // Führende Menge ("2x Vollmilch", "2 x Vollmilch", "3 Stk Brötchen")
                val leadMatch = leadingQuantityRegex.find(rawName)
                if (leadMatch != null) {
                    qty = leadMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
                    rawName = rawName.removeRange(leadMatch.range).trim()
                }

                // Eingebettete Multiplikation ("Avocado Hass 3 x 1,49")
                val inlineMult = inlineQuantityMultRegex.find(rawName)
                if (inlineMult != null) {
                    qty = inlineMult.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: qty
                    inlineUnitPrice = inlineMult.groupValues.getOrNull(2)?.let { parseFlexibleAmount(it) }
                    rawName = rawName.removeRange(inlineMult.range).trim()
                }

                // Eingebettete Kraftstoff-/Gewichts-Multiplikation ("Super E10 42,15 L x 1,77")
                val inlineMeasure = inlineMeasureMultRegex.find(rawName)
                if (inlineMeasure != null) {
                    rawName = rawName.removeRange(inlineMeasure.range).trim()
                }

                // Eingebettetes Einzelgewicht vor dem Preis ("Weisskohl kg 2,034 kg", "Bananen kg 1,418 kg")
                val inlineWeight = inlineTrailingWeightRegex.find(rawName)
                if (inlineWeight != null) {
                    rawName = rawName.removeRange(inlineWeight.range).trim()
                }

                // Nachgestellte Stückzahl ("Brötchen 3 Stk" / "Brötchen 3x")
                val trailQty = trailingQuantityUnitRegex.find(rawName)
                if (trailQty != null) {
                    qty = trailQty.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: qty
                    rawName = rawName.removeRange(trailQty.range).trim()
                }

                val cleanName = rawName
                    .replace(Regex("\\s+EUR$", RegexOption.IGNORE_CASE), "")
                    .trim(' ', '*', ':', '.')
                    .let { if (it.startsWith("-") && it.contains('%')) it else it.trimStart('-').trim() }

                val isDiscountOrDepositName = depositOrReturnRegex.containsMatchIn(cleanName) || discountRegex.containsMatchIn(cleanName)
                val isValidName = cleanName.length >= 2 &&
                    cleanName.count { it.isLetter() } >= 2 &&
                    (isDiscountOrDepositName || !ignoredItemNameRegex.containsMatchIn(cleanName)) &&
                    !(merchantName != null && cleanName.equals(merchantName, ignoreCase = true))

                if (isValidName) {
                    // Mehrzeiler Fall D: Umgebrochener 2-Zeilen-Produktname ("Bio Hähnchenbrustfilet" + "frisch   4,99 A")
                    val finalName = if (pendingNameOnly != null && !isDiscountOrDepositName && parsedPrice > 0.0) {
                        "$pendingNameOnly $cleanName"
                    } else {
                        cleanName
                    }

                    val expectedInline = inlineUnitPrice?.let {
                        BigDecimal.valueOf(it).multiply(BigDecimal.valueOf(qty.toLong()))
                            .setScale(2, RoundingMode.HALF_UP).toDouble()
                    }
                    val hasInlineMismatch = expectedInline != null &&
                        qty > 1 &&
                        kotlin.math.abs(parsedPrice - expectedInline) > 0.02

                    val lineConfidence = when {
                        hasInlineMismatch -> ReceiptItemConfidence.ERROR
                        rescuedFromSubtotal || gluedMatch != null || i in ocrRepairedIndices -> ReceiptItemConfidence.UNSURE
                        else -> ReceiptItemConfidence.HIGH
                    }
                    val lineReason = when {
                        hasInlineMismatch && inlineUnitPrice != null ->
                            "Menge × Einzelpreis (${qty}×${formatGermanAmount(inlineUnitPrice)} €) weicht vom Zeilenpreis ab"
                        rescuedFromSubtotal ->
                            "Zeile mit Zwischensumme verschmolzen – bitte prüfen"
                        gluedMatch != null ->
                            "Preis war mit Artikelnamen verklebt – bitte prüfen"
                        i in ocrRepairedIndices ->
                            "OCR-Zeichen im Preis bereinigt – bitte prüfen"
                        else -> null
                    }
                    addClassifiedItem(finalName, qty, parsedPrice, lineConfidence, lineReason)
                }
                pendingNameOnly = null
                continue
            }

            // 6. Hängender Artikelname ohne Preis (Vorzeile für Folgezeilen-Preis, Gewicht, Menge oder 2-Zeilen-Namen)
            val candidateName = line.trim(' ', '-', '*', ':', '.')
            val nextLineForPending = lines.getOrNull(i + 1)
            val nextIsPriceOrCalcLine = nextLineForPending != null && (
                weightOrMeasureLineRegex.matches(nextLineForPending) ||
                    qtyMultLineWithOptionalTotalRegex.matches(nextLineForPending) ||
                    standaloneItemPriceLineRegex.matches(nextLineForPending)
                )
            val isMerchantHeaderLine = i == 0 ||
                (!nextIsPriceOrCalcLine && i <= 2 && merchantName != null && (
                    candidateName.equals(merchantName, ignoreCase = true) ||
                        knownMerchants.any { it.pattern.containsMatchIn(candidateName) }
                    ))
            val looksLikeStandaloneProduct = i >= 1 &&
                !isMerchantHeaderLine &&
                candidateName.length in 3..42 &&
                candidateName.count { it.isLetter() } >= 3 &&
                !headerSkipForMerchantRegex.matches(candidateName) &&
                !addressOrCompanyHeaderRegex.containsMatchIn(candidateName) &&
                !ignoredItemNameRegex.containsMatchIn(candidateName)

            pendingNameOnly = if (looksLikeStandaloneProduct) candidateName else null
        }

        return result
    }

    /**
     * Mathematische 1-Ziffer-OCR-Selbstheilung:
     * Stimmt die Summe der erkannten Einzelartikel nicht mit der explizit gelesenen Bon-Gesamtsumme
     * überein (z. B. 60,81 € vs. 69,81 €), prüft diese Stufe typische visuelle 1-Ziffer-OCR-Verwechslungen
     * (0↔9, 0↔8, 0↔6, 3↔8, 5↔6, 1↔7, 1↔4). Eine Reparatur wird nur angewendet, wenn sie
     * - einen mathematisch unmöglichen Einzelartikel-Rabatt (|Rabatt| > Artikelpreis, z. B. -9,32 unter 1,59 €)
     *   auf den Cent exakt zur Gesamtsumme heilt, ODER
     * - die einzige eindeutige 1-Ziffer-Korrektur über den gesamten Bon ist.
     */
    internal fun reconcileSingleDigitOcrError(
        items: List<ReceiptLineItem>,
        totalAmount: Double?
    ): List<ReceiptLineItem> {
        if (totalAmount == null || items.isEmpty()) return items

        fun toCents(v: Double): Long =
            BigDecimal.valueOf(v).multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).toLong()

        val totalCents = toCents(totalAmount)
        val itemsCents = items.sumOf { toCents(it.totalPrice) }
        if (itemsCents == totalCents) return items

        val confusions = mapOf(
            '0' to charArrayOf('9', '8', '6'),
            '9' to charArrayOf('0', '8', '4'),
            '8' to charArrayOf('0', '9', '6', '3', '5'),
            '6' to charArrayOf('0', '8', '5'),
            '5' to charArrayOf('6', '8'),
            '3' to charArrayOf('8'),
            '1' to charArrayOf('7', '4'),
            '7' to charArrayOf('1', '2'),
            '4' to charArrayOf('1', '9'),
            '2' to charArrayOf('7')
        )

        data class RepairCandidate(val index: Int, val newPrice: Double, val score: Int)

        val candidates = mutableListOf<RepairCandidate>()

        for ((idx, item) in items.withIndex()) {
            val oldCents = toCents(item.totalPrice)
            val unsignedStr = formatGermanAmount(item.totalPrice)
            val isNegative = item.totalPrice < 0.0
            val parentPrice = item.linkedParentIndex?.let { items.getOrNull(it)?.totalPrice }

            for (pos in unsignedStr.indices) {
                val ch = unsignedStr[pos]
                val alts = confusions[ch] ?: continue
                for (alt in alts) {
                    val mutated = unsignedStr.substring(0, pos) + alt + unsignedStr.substring(pos + 1)
                    val parsedAbs = parseFlexibleAmount(mutated) ?: continue
                    if (parsedAbs < 0.01) continue
                    val signedCandidate = if (isNegative) -parsedAbs else parsedAbs
                    val candCents = toCents(signedCandidate)

                    if (itemsCents - oldCents + candCents == totalCents) {
                        val fixesImpossibleDiscount = item.isDiscount &&
                            parentPrice != null &&
                            parentPrice > 0.0 &&
                            kotlin.math.abs(item.totalPrice) > parentPrice &&
                            kotlin.math.abs(signedCandidate) <= parentPrice

                        val score = when {
                            fixesImpossibleDiscount -> 100
                            item.isDiscountOrDeposit && kotlin.math.abs(signedCandidate) < kotlin.math.abs(item.totalPrice) -> 60
                            !isNegative && signedCandidate > 0.0 -> 30
                            else -> 20
                        }
                        candidates.add(RepairCandidate(idx, signedCandidate, score))
                    }
                }
            }
        }

        if (candidates.isEmpty()) return items

        // 1. Eindeutiger Hoch-Konfidenz-Treffer (unmöglicher Einzelrabatt geheilt, z. B. -9,32 -> -0,32)
        val highConfidence = candidates.filter { it.score >= 100 }
        val chosen = when {
            highConfidence.size == 1 -> highConfidence.first()
            candidates.size == 1 -> candidates.first()
            else -> null
        }

        if (chosen != null) {
            return items.toMutableList().apply {
                val oldItem = this[chosen.index]
                val oldStr = formatSignedGermanAmount(oldItem.totalPrice)
                val newStr = formatSignedGermanAmount(chosen.newPrice)
                this[chosen.index] = oldItem.copy(
                    totalPrice = chosen.newPrice,
                    confidence = maxConfidence(oldItem.confidence, ReceiptItemConfidence.UNSURE),
                    warningReason = "Preis automatisch korrigiert ($oldStr → $newStr €) – kurz prüfen"
                )
            }
        }

        // 2. Mehrdeutige 1-Ziffer-Kandidaten (2–4 verschiedene Artikel könnten die Summenabweichung erklären):
        //    Nicht blind überschreiben, sondern genau diese Artikel rot als mögliche Fehlerquelle markieren!
        val distinctCandidatesByIndex = candidates.groupBy { it.index }
        if (distinctCandidatesByIndex.size in 2..4) {
            return items.toMutableList().apply {
                for ((idx, candList) in distinctCandidatesByIndex) {
                    val item = this[idx]
                    val bestCand = candList.maxByOrNull { it.score } ?: continue
                    val oldStr = formatSignedGermanAmount(item.totalPrice)
                    val altStr = formatSignedGermanAmount(bestCand.newPrice)
                    this[idx] = item.copy(
                        confidence = ReceiptItemConfidence.ERROR,
                        warningReason = "Möglicher Ziffern-Lesefehler ($oldStr ↔ $altStr €)"
                    )
                }
            }
        }

        return items
    }

    /**
     * Stufe 5: Abschließende Plausibilitätsprüfung jeder Position (z. B. Rabatt > Artikelpreis,
     * positiver Rabattbetrag, Einzelpreis > Bon-Endbetrag) für die farbige Hervorhebung in der UI.
     */
    internal fun evaluateItemConfidences(
        items: List<ReceiptLineItem>,
        totalAmount: Double?
    ): List<ReceiptLineItem> {
        if (items.isEmpty()) return items

        return items.map { item ->
            var confidence = item.confidence
            var reason = item.warningReason

            val parentPrice = item.linkedParentIndex?.let { items.getOrNull(it)?.totalPrice }

            when {
                item.isDiscount && parentPrice != null && parentPrice > 0.0 &&
                    kotlin.math.abs(item.totalPrice) > parentPrice + 0.01 -> {
                    confidence = ReceiptItemConfidence.ERROR
                    reason = "Rabatt höher als Artikelpreis (${formatGermanAmount(parentPrice)} €) – bitte prüfen"
                }
                item.isDiscount && item.totalPrice > 0.0 -> {
                    confidence = ReceiptItemConfidence.ERROR
                    reason = "Rabatt hat positiven Betrag – Vorzeichen prüfen"
                }
                totalAmount != null && totalAmount > 0.0 &&
                    !item.isDiscountOrDeposit && item.totalPrice > totalAmount + 0.01 -> {
                    confidence = ReceiptItemConfidence.ERROR
                    reason = "Artikelpreis höher als der Bon-Endbetrag (${formatGermanAmount(totalAmount)} €)"
                }
            }

            if (confidence != item.confidence || reason != item.warningReason) {
                item.copy(confidence = confidence, warningReason = reason)
            } else {
                item
            }
        }
    }

    private fun isSuspiciousItemName(name: String): Boolean {
        val compact = name.filterNot { it.isWhitespace() }
        if (compact.isEmpty()) return true
        val letters = compact.count { it.isLetter() }
        val nonAlpha = compact.length - letters
        // Sehr kurzer Name (< 3 Buchstaben) außer üblichen Kurzbegriffen wie "Öl"
        val lower = name.trim().lowercase(Locale.GERMAN)
        if (letters < 3 && lower != "öl" && lower != "oel" && lower != "ei") {
            return true
        }
        // Überwiegend Zahlen/Sonderzeichen statt lesbarem Artikelnamen (z. B. OCR-Salat "X#9281!a")
        if (compact.length >= 4 && nonAlpha.toDouble() / compact.length > 0.55) {
            return true
        }
        return false
    }

    private fun maxConfidence(a: ReceiptItemConfidence, b: ReceiptItemConfidence): ReceiptItemConfidence {
        return when {
            a == ReceiptItemConfidence.ERROR || b == ReceiptItemConfidence.ERROR -> ReceiptItemConfidence.ERROR
            a == ReceiptItemConfidence.UNSURE || b == ReceiptItemConfidence.UNSURE -> ReceiptItemConfidence.UNSURE
            else -> ReceiptItemConfidence.HIGH
        }
    }

    private fun buildSuggestedNote(merchantName: String?, items: List<String>): String {
        return when {
            !merchantName.isNullOrBlank() && items.isNotEmpty() ->
                "Einkauf bei $merchantName: ${items.joinToString(", ")}"
            !merchantName.isNullOrBlank() ->
                "Einkauf bei $merchantName"
            items.isNotEmpty() ->
                items.joinToString(", ")
            else -> ""
        }
    }
}
