package com.example.easylife.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.easylife.data.util.TransactionIconType
import java.util.Locale

enum class IconCatalogCategory(val title: String) {
    BRANDS("Marken"),
    SHOPPING("Einkauf"),
    FOOD("Essen"),
    PETS_NATURE("Tiere & Natur"),
    HOME("Wohnen"),
    MOBILITY("Mobilität"),
    FINANCE("Finanzen"),
    HEALTH("Gesundheit"),
    TECH("Technik"),
    LEISURE("Freizeit"),
    TRAVEL_MISC("Post & Reise"),
    AUTHORITIES("Behörden & Ämter")
}

data class IconCatalogEntry(
    val key: String,
    val label: String,
    val category: IconCatalogCategory,
    val keywords: String,
    val defaultColorHex: String,
    val vector: ImageVector? = null,
    val specialType: TransactionIconType? = null
)

/**
 * Vollständiger 100 % offline Icon-Katalog mit über 200 eindeutigen Icons
 * (30 deutsche Marken-Embleme + eigene Vektor-Katze + 175+ Material-Vektor-Icons)
 * sowie 24 kuratierte Farbvorlagen.
 */
object TransactionIconCatalog {

    val presetColors: List<Pair<String, String>> = listOf(
        "Rot" to "#D32F2F",
        "Kirschrot" to "#C2185B",
        "Rosa" to "#E91E63",
        "Violett" to "#8E24AA",
        "Lila" to "#6A1B9A",
        "Indigo" to "#3949AB",
        "Königsblau" to "#1565C0",
        "Himmelblau" to "#0288D1",
        "Türkis" to "#00838F",
        "Smaragd" to "#00796B",
        "Grün" to "#2E7D32",
        "Hellgrün" to "#558B2F",
        "Limette" to "#827717",
        "Goldgelb" to "#F9A825",
        "Bernstein" to "#FF8F00",
        "Orange" to "#EF6C00",
        "Tieforange" to "#D84315",
        "Braun" to "#6D4C41",
        "Kaffee" to "#4E342E",
        "Blaugrau" to "#455A64",
        "Schiefer" to "#37474F",
        "Grau" to "#616161",
        "Anthrazit" to "#263238",
        "Schwarz" to "#1A1A1A"
    )

    val allIcons: List<IconCatalogEntry> by lazy {
        listOf(
            // =========================================================================
            // 1. TOP 70+ DEUTSCHE MARKEN & GESCHÄFTE (71)
            // =========================================================================
            // Supermärkte & Discounter
            brand(TransactionIconType.BRAND_KAUFLAND, "Kaufland", "kaufland supermarkt einkauf", "#E10915"),
            brand(TransactionIconType.BRAND_REWE, "REWE", "rewe supermarkt einkauf", "#CC071E"),
            brand(TransactionIconType.BRAND_LIDL, "LIDL", "lidl discounter einkauf", "#0050AA"),
            brand(TransactionIconType.BRAND_ALDI, "ALDI", "aldi nord sued discounter einkauf", "#00205B"),
            brand(TransactionIconType.BRAND_EDEKA, "EDEKA", "edeka ecenter supermarkt einkauf", "#005CA9"),
            brand(TransactionIconType.BRAND_NETTO, "Netto", "netto supermarkt discounter", "#E30613"),
            brand(TransactionIconType.BRAND_PENNY, "PENNY", "penny discounter einkauf", "#CD1414"),
            brand(TransactionIconType.BRAND_NORMA, "NORMA", "norma discounter einkauf", "#E36C0A"),
            brand(TransactionIconType.BRAND_GLOBUS, "Globus", "globus supermarkt warenhaus", "#F39200"),
            brand(TransactionIconType.BRAND_ALNATURA, "Alnatura", "alnatura bio supermarkt lebensmittel", "#7AB51D"),
            brand(TransactionIconType.BRAND_MARKTKAUF, "Marktkauf", "marktkauf edeka supermarkt einkauf", "#E2001A"),
            brand(TransactionIconType.BRAND_TEGUT, "tegut", "tegut bio supermarkt lebensmittel", "#E36C0A"),

            // Drogerien, Parfümerie & Optik
            brand(TransactionIconType.BRAND_DM, "dm", "dm drogerie kosmetik", "#1F2B6C"),
            brand(TransactionIconType.BRAND_ROSSMANN, "Rossmann", "rossmann drogerie", "#C8102E"),
            brand(TransactionIconType.BRAND_MUELLER, "Müller", "mueller drogerie parfuemerie", "#F39200"),
            brand(TransactionIconType.BRAND_BUDNI, "Budni", "budni budnikowsky drogerie", "#005CA9"),
            brand(TransactionIconType.BRAND_DOUGLAS, "Douglas", "douglas parfuemerie kosmetik beauty", "#00A79D"),
            brand(TransactionIconType.BRAND_FIELMANN, "Fielmann", "fielmann optiker brille kontaktlinsen", "#007A33"),

            // Elektronik & Technik
            brand(TransactionIconType.BRAND_MEDIAMARKT, "MediaMarkt", "mediamarkt elektronik technik", "#DF0000"),
            brand(TransactionIconType.BRAND_SATURN, "Saturn", "saturn elektronik technik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_EXPERT, "expert", "expert elektronik fachmarkt technik", "#003B7E"),
            brand(TransactionIconType.BRAND_EURONICS, "EURONICS", "euronics elektronik technik", "#004F9F"),

            // Mode, Schuhe, Schmuck & Sport
            brand(TransactionIconType.BRAND_HM, "H&M", "hm hennes mauritz mode kleidung", "#E50010"),
            brand(TransactionIconType.BRAND_CA, "C&A", "ca mode kleidung familie", "#003087"),
            brand(TransactionIconType.BRAND_PEEK_CLOPPENBURG, "P&C", "peek cloppenburg pc mode kleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_ZALANDO, "Zalando", "zalando online mode schuhe kleidung", "#FF6900"),
            brand(TransactionIconType.BRAND_ABOUT_YOU, "ABOUT YOU", "about you online mode kleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_DEICHMANN, "Deichmann", "deichmann schuhe mode", "#007A3D"),
            brand(TransactionIconType.BRAND_ZARA, "ZARA", "zara mode kleidung fashion", "#1A1A1A"),
            brand(TransactionIconType.BRAND_MANGO, "MANGO", "mango mode damen kleidung", "#262626"),
            brand(TransactionIconType.BRAND_NEW_YORKER, "New Yorker", "new yorker mode kleidung", "#D40029"),
            brand(TransactionIconType.BRAND_TAKKO, "Takko", "takko fashion kleidung textil", "#FFD100"),
            brand(TransactionIconType.BRAND_ERNSTINGS, "Ernsting's", "ernstings family kleidung kinder familie", "#E4003A"),
            brand(TransactionIconType.BRAND_KIK, "KiK", "kik textil discounter kleidung", "#E30613"),
            brand(TransactionIconType.BRAND_FOOT_LOCKER, "Foot Locker", "foot locker sneaker schuhe sport", "#1A1A1A"),
            brand(TransactionIconType.BRAND_JD_SPORTS, "JD Sports", "jd sports sneaker sport kleidung", "#212121"),
            brand(TransactionIconType.BRAND_ADIDAS, "adidas", "adidas sport schuhe kleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_DECATHLON, "Decathlon", "decathlon sport ausruestung outdoor", "#0082C3"),
            brand(TransactionIconType.BRAND_CHRIST, "CHRIST", "christ juwelier schmuck uhren", "#2E2E2E"),

            // Möbel, Baumarkt & Non-Food
            brand(TransactionIconType.BRAND_IKEA, "IKEA", "ikea moebel wohnen einrichtung", "#0051BA"),
            brand(TransactionIconType.BRAND_HOEFFNER, "Höffner", "hoeffner moebel wohnen einrichtung", "#004A99"),
            brand(TransactionIconType.BRAND_XXXLUTZ, "XXXLutz", "xxxlutz lutz moebel wohnen", "#E30613"),
            brand(TransactionIconType.BRAND_POCO, "POCO", "poco moebel discounter einrichtung", "#E30613"),
            brand(TransactionIconType.BRAND_ROLLER, "ROLLER", "roller moebel discounter wohnen", "#E30613"),
            brand(TransactionIconType.BRAND_BAUHAUS, "BAUHAUS", "bauhaus baumarkt werkzeug", "#E2001A"),
            brand(TransactionIconType.BRAND_OBI, "OBI", "obi baumarkt garten", "#FF6600"),
            brand(TransactionIconType.BRAND_HORNBACH, "Hornbach", "hornbach baumarkt projekt garten", "#FF6600"),
            brand(TransactionIconType.BRAND_TOOM, "toom", "toom baumarkt rewe garten", "#E30613"),
            brand(TransactionIconType.BRAND_HAGEBAU, "hagebau", "hagebau hagebaumarkt baumarkt garten", "#E30613"),
            brand(TransactionIconType.BRAND_ACTION, "Action", "action deko haushalt discounter", "#002D72"),
            brand(TransactionIconType.BRAND_TEDI, "TEDi", "tedi deko nonfood sonderposten", "#005CA9"),
            brand(TransactionIconType.BRAND_NANU_NANA, "Nanu-Nana", "nanu nana deko geschenke wohnen", "#E40045"),
            brand(TransactionIconType.BRAND_WOOLWORTH, "Woolworth", "woolworth kaufhaus haushalt kleidung", "#E30613"),

            // Online, Buch, Warenhaus & Tierbedarf
            brand(TransactionIconType.BRAND_AMAZON, "Amazon", "amazon online paket bestellen", "#232F3E"),
            brand(TransactionIconType.BRAND_OTTO, "OTTO", "otto online versandhandel shoppen", "#E30613"),
            brand(TransactionIconType.BRAND_EBAY, "eBay", "ebay online auktion kleinanzeigen", "#0064D2"),
            brand(TransactionIconType.BRAND_TCHIBO, "Tchibo", "tchibo kaffee kleidung wohnen", "#1A237E"),
            brand(TransactionIconType.BRAND_THALIA, "Thalia", "thalia buchhandlung buecher lesen", "#005CA9"),
            brand(TransactionIconType.BRAND_HUGENDUBEL, "Hugendubel", "hugendubel buchhandlung buecher lesen", "#D32F2F"),
            brand(TransactionIconType.BRAND_GALERIA, "GALERIA", "galeria kaufhof karstadt warenhaus", "#00665E"),
            brand(TransactionIconType.BRAND_FRESSNAPF, "Fressnapf", "fressnapf futterhaus tiere katze hund", "#008D36"),

            // Post, Tanken, Essen, Gesundheit & Finanzen
            brand(TransactionIconType.BRAND_DEUTSCHE_POST, "Deutsche Post", "deutsche post briefmarke porto", "#FFCC00"),
            brand(TransactionIconType.BRAND_DHL, "DHL", "dhl paket versand post", "#D40511"),
            brand(TransactionIconType.BRAND_HERMES, "Hermes", "hermes paket versand", "#0090D4"),
            brand(TransactionIconType.BRAND_ARAL, "Aral", "aral tankstelle tanken benzin", "#0055A4"),
            brand(TransactionIconType.BRAND_SHELL, "Shell", "shell tankstelle tanken benzin", "#DD1D21"),
            brand(TransactionIconType.BRAND_MCDONALDS, "McDonald's", "mcdonalds fastfood burger essen", "#DA291C"),
            brand(TransactionIconType.BRAND_BURGER_KING, "Burger King", "burger king fastfood burger essen", "#D62300"),
            brand(TransactionIconType.BRAND_LIEFERANDO, "Lieferando", "lieferando lieferdienst essen bestellen", "#FF8000"),
            brand(TransactionIconType.BRAND_APOTHEKE, "Apotheke", "apotheke medizin medikamente gesundheit", "#D50000"),
            brand(TransactionIconType.BRAND_PAYPAL, "PayPal", "paypal online zahlung", "#003087"),
            brand(TransactionIconType.BRAND_SPARKASSE, "Sparkasse", "sparkasse bank konto geld", "#FF0000"),
            brand(TransactionIconType.BRAND_VOLKSBANK, "Volksbank", "volksbank raiffeisen vr bank konto", "#003D8F"),

            // Alltagsinstitutionen, Verträge, Wohnen, Energie & Behörden (81)
            brand(TransactionIconType.BRAND_ASOS, "ASOS", "asos mode kleidung online shopping", "#1A1A1A"),
            brand(TransactionIconType.BRAND_BAMF, "BAMF", "bamf migration fluechtlinge aufenthalt behoerde", "#1A1A1A"),
            brand(TransactionIconType.BRAND_BAYWA, "BayWa Bau & Garten", "baywa bau garten baumarkt", "#008542"),
            brand(TransactionIconType.BRAND_BEITRAGSSERVICE, "Beitragsservice (GEZ)", "beitragsservice gez rundfunkbeitrag ard zdf deutschlandradio", "#004B87"),
            brand(TransactionIconType.BRAND_BOESNER, "Boesner", "boesner kuenstlerbedarf malen kunst basteln", "#007A5E"),
            brand(TransactionIconType.BRAND_BONPRIX, "Bonprix", "bonprix mode kleidung online versand", "#E30613"),
            brand(TransactionIconType.BRAND_BRUNATA_METRONA, "Brunata-Metrona", "brunata metrona heizkosten nebenkosten abrechnung", "#005AA9"),
            brand(TransactionIconType.BRAND_ARBEITSAGENTUR, "Bundesagentur für Arbeit", "bundesagentur fuer arbeit arbeitsamt arbeitslosengeld alg", "#E30613"),
            brand(TransactionIconType.BRAND_CINEMAXX, "CinemaxX / Kino", "cinemaxx cinestar uci kino film ticket freizeit", "#E65100"),
            brand(TransactionIconType.BRAND_CLARK, "Clark", "clark versicherung manager app", "#0055FF"),
            brand(TransactionIconType.BRAND_CLEVER_FIT, "Clever fit", "clever fit fitnessstudio gym sport training beitrag", "#E30613"),
            brand(TransactionIconType.BRAND_COSMOSDIREKT, "CosmosDirekt", "cosmosdirekt cosmos direkt versicherung risiko leben kfz", "#005CA9"),
            brand(TransactionIconType.BRAND_DA_DIREKT, "DA Direkt", "da direkt versicherung kfz zahn haftpflicht", "#005A8B"),
            brand(TransactionIconType.BRAND_DEKABANK, "DekaBank", "dekabank deka zukunftsplan fonds sparkasse sparen", "#E30613"),
            brand(TransactionIconType.BRAND_DRV, "Deutsche Rentenversicherung", "deutsche rentenversicherung drv rente altersvorsorge", "#004B87"),
            brand(TransactionIconType.BRAND_DEUTSCHE_WOHNEN, "Deutsche Wohnen", "deutsche wohnen miete wohnung vermieter", "#1F3C88"),
            brand(TransactionIconType.BRAND_DEVK, "DEVK", "devk versicherung kfz hausrat haftpflicht", "#007A3D"),
            brand(TransactionIconType.BRAND_DOMCURA, "DOMCURA", "domcura versicherung hausrat wohngebaeude haftpflicht", "#A5C614"),
            brand(TransactionIconType.BRAND_DWS, "DWS", "dws fonds riester rente altersvorsorge etf", "#1A1A1A"),
            brand(TransactionIconType.BRAND_ELSTER, "ELSTER", "elster finanzamt steuer steuererklaerung online", "#76B82A"),
            brand(TransactionIconType.BRAND_EPRIMO, "eprimo", "eprimo strom gas energie discounter", "#64B42D"),
            brand(TransactionIconType.BRAND_ESPRIT, "Esprit", "esprit mode kleidung bekleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_EWG_DRESDEN, "EWG Dresden", "ewg eisenbahner wohnungsbaugenossenschaft dresden miete wohnen", "#E30613"),
            brand(TransactionIconType.BRAND_FAMILIENKASSE, "Familienkasse", "familienkasse kindergeld kinderzuschlag behoerde", "#E30613"),
            brand(TransactionIconType.BRAND_FITX, "FitX", "fitx fitnessstudio gym sport training beitrag", "#FF6600"),
            brand(TransactionIconType.BRAND_GAEDEKE, "Gaedeke Wohnen", "gaedeke wohnungsunternehmen miete wohnen dresden vermieter", "#1A4D80"),
            brand(TransactionIconType.BRAND_GAMESTOP, "GameStop", "gamestop videospiele gaming konsole spiele", "#E30613"),
            brand(TransactionIconType.BRAND_GETSAFE, "Getsafe", "getsafe digitale versicherung haftpflicht hausrat app", "#1A1A1A"),
            brand(TransactionIconType.BRAND_GLOBUS_BAUMARKT, "Globus Baumarkt", "globus baumarkt heimwerken garten werkzeug", "#F39200"),
            brand(TransactionIconType.BRAND_GOTHAER, "Gothaer", "gothaer versicherung kfz haftpflicht", "#006996"),
            brand(TransactionIconType.BRAND_GREEN_PLANET_ENERGY, "Green Planet Energy", "green planet energy greenpeace energy oekostrom strom", "#2E7D32"),
            brand(TransactionIconType.BRAND_HELLWEG, "Hellweg", "hellweg baumarkt garten heimwerken", "#E30613"),
            brand(TransactionIconType.BRAND_HUK24, "HUK24", "huk24 versicherung kfz auto direktversicherer", "#FFD100"),
            brand(TransactionIconType.BRAND_IDEE_CREATIVMARKT, "idee. Creativmarkt", "idee creativmarkt basteln kuenstlerbedarf malen hobby", "#E6007E"),
            brand(TransactionIconType.BRAND_IHK_HWK, "IHK / HWK", "ihk hwk handelskammer handwerkskammer beitrag pruefung", "#004B87"),
            brand(TransactionIconType.BRAND_IKK_CLASSIC, "IKK classic", "ikk classic krankenkasse gesundheit beitrag", "#008996"),
            brand(TransactionIconType.BRAND_IMMOSCOUT24, "ImmoScout24", "immoscout24 immobilienscout miete wohnung immobilien", "#17E5B8"),
            brand(TransactionIconType.BRAND_IMMOWELT, "Immowelt", "immowelt miete wohnung immobilien", "#FFCC00"),
            brand(TransactionIconType.BRAND_ISTA, "ista", "ista heizkosten nebenkosten abrechnung miete", "#002B5C"),
            brand(TransactionIconType.BRAND_JOBCENTER, "Jobcenter", "jobcenter buergergeld grundsicherung behoerde", "#E30613"),
            brand(TransactionIconType.BRAND_KBA, "Kraftfahrt-Bundesamt", "kraftfahrt bundesamt kba flensburg punkte fahrzeug behoerde", "#1A1A1A"),
            brand(TransactionIconType.BRAND_LBS, "LBS", "lbs landesbausparkasse bausparen sparkasse", "#E30613"),
            brand(TransactionIconType.BRAND_LEG_IMMOBILIEN, "LEG Immobilien", "leg immobilien wohnen miete vermieter", "#004687"),
            brand(TransactionIconType.BRAND_LEGO, "LEGO", "lego store klemmbausteine spielwaren spielzeug", "#D01012"),
            brand(TransactionIconType.BRAND_MAINGAU, "MAINGAU Energie", "maingau energie strom gas autostrom laden", "#0066B3"),
            brand(TransactionIconType.BRAND_MCFIT, "McFIT", "mcfit fitnessstudio gym sport training beitrag", "#FFCC00"),
            brand(TransactionIconType.BRAND_MONTANA_ENERGIE, "Montana Energie", "montana energie strom gas versorger", "#D9001B"),
            brand(TransactionIconType.BRAND_NATURSTROM, "Naturstrom", "naturstrom oekostrom strom gas energie", "#4CAF50"),
            brand(TransactionIconType.BRAND_OCTOPUS_ENERGY, "Octopus Energy", "octopus energy oekostrom strom gas energie", "#F050F8"),
            brand(TransactionIconType.BRAND_PLAYSTATION, "PlayStation", "playstation psn ps5 ps4 sony gaming spiele store", "#003791"),
            brand(TransactionIconType.BRAND_PROVINZIAL, "Provinzial", "provinzial versicherung hausrat kfz haftpflicht", "#006A4E"),
            brand(TransactionIconType.BRAND_RUV, "R+V Versicherung", "r+v ruv versicherung riester rente altersvorsorge", "#003D8F"),
            brand(TransactionIconType.BRAND_RAISIN, "raisin (WeltSparen)", "raisin weltsparen tagesgeld festgeld ruerup sparen", "#0088FF"),
            brand(TransactionIconType.BRAND_SOLIVER, "s.Oliver", "s.oliver soliver mode kleidung bekleidung", "#E30613"),
            brand(TransactionIconType.BRAND_SCHWAEBISCH_HALL, "Schwäbisch Hall", "schwaebisch hall bausparkasse bausparen wohn riester", "#FFCC00"),
            brand(TransactionIconType.BRAND_SIGNAL_IDUNA, "Signal Iduna", "signal iduna versicherung krankenversicherung haftpflicht", "#004B93"),
            brand(TransactionIconType.BRAND_SMYTHS_TOYS, "Smyths Toys", "smyths toys spielwaren spielzeug kinder", "#E30613"),
            brand(TransactionIconType.BRAND_SNIPES, "Snipes", "snipes sneaker streetwear schuhe mode", "#1A1A1A"),
            brand(TransactionIconType.BRAND_SONDERPREIS_BAUMARKT, "Sonderpreis Baumarkt", "sonderpreis baumarkt discounter werkzeug schrauben", "#E30613"),
            brand(TransactionIconType.BRAND_SV_SACHSEN, "Sparkassen-Vers. Sachsen", "sparkassen versicherung sachsen sv sachsen versicherung", "#E30613"),
            brand(TransactionIconType.BRAND_SPORTSCHECK, "SportScheck", "sportscheck sport ausruestung schuhe kleidung", "#FF5500"),
            brand(TransactionIconType.BRAND_STADTENTWAESSERUNG, "Stadtentwässerung", "stadtentwaesserung abwasser gebuehren kanalisation wasser", "#0077C8"),
            brand(TransactionIconType.BRAND_STADTREINIGUNG, "Stadtreinigung", "stadtreinigung abfallwirtschaft muellabfuhr muell gebuehr srd", "#2E7D32"),
            brand(TransactionIconType.BRAND_STEAM, "Steam", "steam valve pc spiele gaming", "#171A21"),
            brand(TransactionIconType.BRAND_TAG_IMMOBILIEN, "TAG Immobilien", "tag immobilien wohnen miete vermieter", "#004F7C"),
            brand(TransactionIconType.BRAND_TECHEM, "Techem", "techem heizkosten nebenkosten energie abrechnung", "#E30613"),
            brand(TransactionIconType.BRAND_THOMANN, "Thomann", "thomann musikhaus instrumente gitarre audio musik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_TIBBER, "Tibber", "tibber dynamischer oekostrom strom energie", "#23B8CC"),
            brand(TransactionIconType.BRAND_TOM_TAILOR, "Tom Tailor", "tom tailor mode kleidung bekleidung", "#1D2B44"),
            brand(TransactionIconType.BRAND_UNION_INVESTMENT, "Union Investment", "union investment uniprofirente fonds riester sparen", "#003D8F"),
            brand(TransactionIconType.BRAND_VONOVIA, "Vonovia", "vonovia miete wohnung vermieter immobilien", "#005AA9"),
            brand(TransactionIconType.BRAND_WELTBILD, "Weltbild", "weltbild buecher geschenke lesen", "#005AA9"),
            brand(TransactionIconType.BRAND_WG_GESUCHT, "WG-Gesucht.de", "wg gesucht miete zimmer wohnung", "#F28500"),
            brand(TransactionIconType.BRAND_WGA_DRESDEN, "WGA Dresden", "wga aufbau dresden wohnungsgenossenschaft miete wohnen", "#0066B3"),
            brand(TransactionIconType.BRAND_WGJ_DRESDEN, "WGJ Johannstadt", "wgj johannstadt dresden wohnungsgenossenschaft miete wohnen", "#F26522"),
            brand(TransactionIconType.BRAND_WGS_DRESDEN, "WGS Glückauf Süd", "wgs glueckauf sued dresden wohnungsgenossenschaft miete wohnen", "#F59C00"),
            brand(TransactionIconType.BRAND_WID_DRESDEN, "WID Wohnen in Dresden", "wid wohnen in dresden miete wohnung vermieter", "#005A9C"),
            brand(TransactionIconType.BRAND_WUERTH, "Würth", "wuerth werkzeug montage schrauben handwerk", "#CC0000"),
            brand(TransactionIconType.BRAND_WUESTENROT, "Wüstenrot", "wuestenrot bausparkasse bausparen baufinanzierung", "#FF6600"),
            brand(TransactionIconType.BRAND_YELLO, "Yello Strom", "yello strom gas energie versorger", "#FFED00"),
            brand(TransactionIconType.BRAND_ZOLL, "Zoll", "zoll bundeszollverwaltung kfz steuer einfuhrabgaben behoerde", "#005AA9"),

            // Erweiterte Alltagsmarken & Unternehmen (166)
            brand(TransactionIconType.BRAND_1UND1, "1&1", "1und1 1&1 mobilfunk handy dsl internet festnetz", "#003D8F"),
            brand(TransactionIconType.BRAND_ADAC, "ADAC", "adac automobilclub pannenhilfe mitgliedschaft auto", "#FFCC00"),
            brand(TransactionIconType.BRAND_AIRBNB, "Airbnb", "airbnb unterkunft ferienwohnung urlaub reise hotel", "#FF5A5F"),
            brand(TransactionIconType.BRAND_ALLIANZ, "Allianz", "allianz versicherung kfz haftpflicht lebensversicherung", "#003781"),
            brand(TransactionIconType.BRAND_AMAZON_LOGISTICS, "Amazon Logistics", "amazon logistics paket lieferung versand", "#232F3E"),
            brand(TransactionIconType.BRAND_PRIME_VIDEO, "Amazon Prime Video", "amazon prime video streaming filme serien abo", "#00A8E1"),
            brand(TransactionIconType.BRAND_AMERICAN_EXPRESS, "American Express", "american express amex kreditkarte bezahlen", "#016FD0"),
            brand(TransactionIconType.BRAND_AOK, "AOK", "aok krankenkasse gesundheit beitrag versicherung", "#008542"),
            brand(TransactionIconType.BRAND_APPLE, "Apple", "apple iphone ipad macbook icloud app store technik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_APPLE_MUSIC, "Apple Music", "apple music musik streaming abo", "#FA243C"),
            brand(TransactionIconType.BRAND_APPLE_PAY, "Apple Pay", "apple pay mobiles bezahlen karte kontaktlos", "#1A1A1A"),
            brand(TransactionIconType.BRAND_APPLE_TV, "Apple TV+", "apple tv plus streaming filme serien abo", "#1A1A1A"),
            brand(TransactionIconType.BRAND_ARD_MEDIATHEK, "ARD Mediathek", "ard mediathek rundfunk gez beitrag tv streaming", "#003478"),
            brand(TransactionIconType.BRAND_ASUS, "Asus", "asus laptop computer hardware technik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_AUDI, "Audi", "audi auto kfz werkstatt leasing", "#1A1A1A"),
            brand(TransactionIconType.BRAND_AUDIBLE, "Audible", "audible hoerbuch hoerbuecher podcast abo", "#F8991D"),
            brand(TransactionIconType.BRAND_AXA, "AXA", "axa versicherung kfz haftpflicht", "#00008F"),
            brand(TransactionIconType.BRAND_BARMER, "Barmer", "barmer krankenkasse gesundheit beitrag versicherung", "#00A651"),
            brand(TransactionIconType.BRAND_BLAU, "blau.de", "blau.de blau mobilfunk handy vertrag prepaid", "#009FE3"),
            brand(TransactionIconType.BRAND_BMW, "BMW", "bmw auto kfz werkstatt leasing", "#1C69D4"),
            brand(TransactionIconType.BRAND_BOLT, "Bolt", "bolt taxi fahrdienst scooter roller mobilitaet", "#34D186"),
            brand(TransactionIconType.BRAND_BOOKING, "Booking.com", "booking hotel reise urlaub unterkunft", "#003580"),
            brand(TransactionIconType.BRAND_BOSCH, "Bosch", "bosch haushaltsgeraete werkzeug technik", "#E20015"),
            brand(TransactionIconType.BRAND_BRAUN, "Braun", "braun rasierer zahnbuerste kleingeraete technik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_CANON, "Canon", "canon kamera drucker tinte foto technik", "#BC0024"),
            brand(TransactionIconType.BRAND_CHECK24, "CHECK24", "check24 vergleichsportal versicherung strom urlaub shopping", "#005EA8"),
            brand(TransactionIconType.BRAND_COCA_COLA, "Coca-Cola", "coca cola getraenke softdrink limo", "#F40009"),
            brand(TransactionIconType.BRAND_COLGATE, "Colgate", "colgate zahnpasta zahnpflege drogerie", "#E4002B"),
            brand(TransactionIconType.BRAND_COMDIRECT, "comdirect", "comdirect bank direktbank depot konto", "#FFCC00"),
            brand(TransactionIconType.BRAND_COMMERZBANK, "Commerzbank", "commerzbank bank konto finanzen", "#FFCC00"),
            brand(TransactionIconType.BRAND_CONGSTAR, "Congstar", "congstar mobilfunk handy internet vertrag", "#1A1A1A"),
            brand(TransactionIconType.BRAND_CONSORSBANK, "Consorsbank", "consorsbank bank direktbank depot aktien", "#008EA8"),
            brand(TransactionIconType.BRAND_CYBERPORT, "Cyberport", "cyberport technik elektronik computer laptop", "#1A1A1A"),
            brand(TransactionIconType.BRAND_DAK, "DAK-Gesundheit", "dak gesundheit krankenkasse beitrag versicherung", "#E35205"),
            brand(TransactionIconType.BRAND_DAZN, "DAZN", "dazn sport fussball streaming abo", "#1A1A1A"),
            brand(TransactionIconType.BRAND_DEBEKA, "Debeka", "debeka versicherung pkv bausparkasse", "#005AA9"),
            brand(TransactionIconType.BRAND_DEEZER, "Deezer", "deezer musik streaming abo", "#A238FF"),
            brand(TransactionIconType.BRAND_DELL, "Dell", "dell computer laptop monitor technik", "#007DB8"),
            brand(TransactionIconType.BRAND_DENNS, "Denn's Biomarkt", "denns dennree bio biomarkt supermarkt lebensmittel", "#8BB927"),
            brand(TransactionIconType.BRAND_DEUTSCHE_BAHN, "Deutsche Bahn", "deutsche bahn db zug bahncard deutschlandticket ticket reise", "#EC0016"),
            brand(TransactionIconType.BRAND_DEUTSCHE_BANK, "Deutsche Bank", "deutsche bank konto finanzen giro", "#0018A8"),
            brand(TransactionIconType.BRAND_DISNEY_PLUS, "Disney+", "disney plus streaming filme serien abo", "#113CCF"),
            brand(TransactionIconType.BRAND_DKB, "DKB", "dkb deutsche kreditbank direktbank konto visa", "#148DEA"),
            brand(TransactionIconType.BRAND_DOMINOS, "Domino's Pizza", "dominos pizza lieferdienst essen bestellen", "#006491"),
            brand(TransactionIconType.BRAND_DPD, "DPD", "dpd paket versand post lieferung", "#DC0032"),
            brand(TransactionIconType.BRAND_DR_OETKER, "Dr. Oetker", "dr oetker pizza backen lebensmittel", "#E30613"),
            brand(TransactionIconType.BRAND_DYSON, "Dyson", "dyson staubsauger foehn airwrap haushalt technik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_EON, "E.ON", "eon e.on strom gas energie versorger", "#EA1C0A"),
            brand(TransactionIconType.BRAND_ENBW, "EnBW", "enbw strom gas energie laden eauto mobility", "#003087"),
            brand(TransactionIconType.BRAND_ERGO, "ERGO", "ergo versicherung zahnzusatz haftpflicht", "#D40032"),
            brand(TransactionIconType.BRAND_ESSO, "Esso", "esso tankstelle tanken benzin diesel sprit", "#D52B1E"),
            brand(TransactionIconType.BRAND_EUROPCAR, "Europcar", "europcar mietwagen autovermietung auto reise", "#009900"),
            brand(TransactionIconType.BRAND_EUROWINGS, "Eurowings", "eurowings flug fluggesellschaft airline urlaub reise", "#961453"),
            brand(TransactionIconType.BRAND_FACEBOOK, "Facebook", "facebook meta soziales netzwerk werbung", "#1877F2"),
            brand(TransactionIconType.BRAND_FEDEX, "FedEx", "fedex paket express versand kurier", "#4D148C"),
            brand(TransactionIconType.BRAND_FERRERO, "Ferrero", "ferrero suesswaren schokolade nutella kinder", "#6B3A1E"),
            brand(TransactionIconType.BRAND_FLIXBUS, "FlixBus / FlixTrain", "flixbus flixtrain fernbus zug reise ticket", "#73D700"),
            brand(TransactionIconType.BRAND_FORD, "Ford", "ford auto kfz werkstatt leasing", "#003478"),
            brand(TransactionIconType.BRAND_FREENET, "freenet", "freenet mobilcom debitel handy mobilfunk tv", "#00B140"),
            brand(TransactionIconType.BRAND_FUTTERHAUS, "Futterhaus", "futterhaus tierbedarf tierfutter katze hund", "#E30613"),
            brand(TransactionIconType.BRAND_GALAXUS, "Galaxus", "galaxus digitec online warenhaus technik shopping", "#1A1A1A"),
            brand(TransactionIconType.BRAND_GENERALI, "Generali", "generali versicherung kfz haftpflicht", "#C5281C"),
            brand(TransactionIconType.BRAND_GLS, "GLS", "gls paket versand lieferung", "#061AB1"),
            brand(TransactionIconType.BRAND_GOOGLE, "Google", "google play one storage cloud pixel technik", "#4285F4"),
            brand(TransactionIconType.BRAND_GOOGLE_PAY, "Google Pay", "google pay gpay mobiles bezahlen kontaktlos", "#4285F4"),
            brand(TransactionIconType.BRAND_HARIBO, "Haribo", "haribo gummibaerchen suesswaren snacks", "#E30613"),
            brand(TransactionIconType.BRAND_HELLOFRESH, "HelloFresh", "hellofresh kochbox lieferdienst essen abo", "#91C11E"),
            brand(TransactionIconType.BRAND_HEM, "HEM", "hem tankstelle tanken benzin diesel sprit", "#78BE20"),
            brand(TransactionIconType.BRAND_HP, "HP", "hp hewlett packard drucker laptop tinte instant ink", "#0096D6"),
            brand(TransactionIconType.BRAND_HUK_COBURG, "HUK-Coburg", "huk coburg huk24 kfz auto versicherung haftpflicht", "#FFD100"),
            brand(TransactionIconType.BRAND_HYUNDAI, "Hyundai", "hyundai auto kfz werkstatt leasing", "#002C5F"),
            brand(TransactionIconType.BRAND_IDEALO, "idealo", "idealo preisvergleich online shopping", "#0A3761"),
            brand(TransactionIconType.BRAND_ING, "ING", "ing diba direktbank bank konto depot", "#FF6200"),
            brand(TransactionIconType.BRAND_INSTAGRAM, "Instagram", "instagram meta soziales netzwerk", "#E1306C"),
            brand(TransactionIconType.BRAND_INTERSPORT, "Intersport", "intersport sport ausruestung schuhe kleidung", "#003B7E"),
            brand(TransactionIconType.BRAND_IONITY, "IONITY", "ionity schnellladen laden eauto strom tanken", "#D9006C"),
            brand(TransactionIconType.BRAND_JACK_WOLFSKIN, "Jack Wolfskin", "jack wolfskin outdoor jacke wandern kleidung", "#F5A623"),
            brand(TransactionIconType.BRAND_JET, "JET", "jet tankstelle tanken benzin diesel sprit", "#FFD100"),
            brand(TransactionIconType.BRAND_JOYN, "Joyn", "joyn streaming tv serien abo", "#0F1B24"),
            brand(TransactionIconType.BRAND_JYSK, "JYSK", "jysk daenisches bettenlager moebel wohnen einrichtung", "#003A70"),
            brand(TransactionIconType.BRAND_KFC, "KFC", "kfc kentucky fried chicken fastfood essen", "#E4002B"),
            brand(TransactionIconType.BRAND_KLARMOBIL, "klarmobil", "klarmobil mobilfunk handy vertrag discounter", "#FF6600"),
            brand(TransactionIconType.BRAND_KLARNA, "Klarna", "klarna rechnung ratenzahlung bezahlen online", "#FFB3C7"),
            brand(TransactionIconType.BRAND_KLEINANZEIGEN, "Kleinanzeigen", "kleinanzeigen ebay gebraucht second hand flohmarkt", "#86B817"),
            brand(TransactionIconType.BRAND_LOREAL, "L'Oréal", "loreal kosmetik pflege shampoo beauty", "#1A1A1A"),
            brand(TransactionIconType.BRAND_LENOVO, "Lenovo", "lenovo thinkpad laptop computer tablet technik", "#E2231A"),
            brand(TransactionIconType.BRAND_LG, "LG", "lg fernseher tv waschmaschine elektronik", "#A50034"),
            brand(TransactionIconType.BRAND_LICHTBLICK, "LichtBlick", "lichtblick oekostrom strom gas energie", "#F9A825"),
            brand(TransactionIconType.BRAND_LINKEDIN, "LinkedIn", "linkedin karriere netzwerk premium abo", "#0A66C2"),
            brand(TransactionIconType.BRAND_LOGITECH, "Logitech", "logitech maus tastatur headset zubehoer pc", "#1A1A1A"),
            brand(TransactionIconType.BRAND_LUFTHANSA, "Lufthansa", "lufthansa flug fluggesellschaft airline urlaub reise", "#05164D"),
            brand(TransactionIconType.BRAND_MASTERCARD, "Mastercard", "mastercard kreditkarte karte bezahlen", "#EB001B"),
            brand(TransactionIconType.BRAND_MELITTA, "Melitta", "melitta kaffee filter haushalt", "#E30613"),
            brand(TransactionIconType.BRAND_MERCEDES, "Mercedes-Benz", "mercedes benz auto kfz werkstatt leasing", "#1A1A1A"),
            brand(TransactionIconType.BRAND_MICROSOFT, "Microsoft", "microsoft 365 office xbox game pass onedrive software", "#00A4EF"),
            brand(TransactionIconType.BRAND_MIELE, "Miele", "miele waschmaschine staubsauger spuelmaschine haushaltsgeraete", "#8C0014"),
            brand(TransactionIconType.BRAND_MILKA, "Milka", "milka schokolade suesswaren snacks mondelez", "#7D69AC"),
            brand(TransactionIconType.BRAND_N26, "N26", "n26 smartphone bank konto finanzen", "#36A18B"),
            brand(TransactionIconType.BRAND_NESTLE, "Nestlé", "nestle lebensmittel nahrung kaffee", "#005AA9"),
            brand(TransactionIconType.BRAND_NETFLIX, "Netflix", "netflix streaming filme serien abo", "#E50914"),
            brand(TransactionIconType.BRAND_NIKE, "Nike", "nike sport schuhe sneaker kleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_NINTENDO, "Nintendo", "nintendo switch eshop spiele gaming konsole", "#E60012"),
            brand(TransactionIconType.BRAND_NIVEA, "Nivea", "nivea beiersdorf creme hautpflege kosmetik", "#0032A0"),
            brand(TransactionIconType.BRAND_NORDSEE, "Nordsee", "nordsee fisch restaurant imbiss essen", "#005596"),
            brand(TransactionIconType.BRAND_NOTEBOOKSBILLIGER, "Notebooksbilliger.de", "notebooksbilliger nbb elektronik laptop computer technik", "#F37021"),
            brand(TransactionIconType.BRAND_O2, "O2", "o2 telefonica mobilfunk handy dsl internet", "#0019A5"),
            brand(TransactionIconType.BRAND_OPEL, "Opel", "opel auto kfz werkstatt leasing", "#1A1A1A"),
            brand(TransactionIconType.BRAND_ORAL_B, "Oral-B", "oral-b oralb zahnbuerste zahnpflege", "#0047BA"),
            brand(TransactionIconType.BRAND_PAMPERS, "Pampers", "pampers windeln baby pflege", "#00A6A0"),
            brand(TransactionIconType.BRAND_PARAMOUNT_PLUS, "Paramount+", "paramount plus streaming filme serien abo", "#0064FF"),
            brand(TransactionIconType.BRAND_PEPSICO, "PepsiCo", "pepsi pepsico getraenke snacks softdrink", "#004B93"),
            brand(TransactionIconType.BRAND_PERSIL, "Persil", "persil henkel waschmittel haushalt waschen", "#D71920"),
            brand(TransactionIconType.BRAND_PHILIPS, "Philips", "philips hue elektronik rasierer haushalt", "#0B5ED7"),
            brand(TransactionIconType.BRAND_PINTEREST, "Pinterest", "pinterest ideen soziales netzwerk", "#E60023"),
            brand(TransactionIconType.BRAND_POSTBANK, "Postbank", "postbank bank konto giro finanzen", "#FFCC00"),
            brand(TransactionIconType.BRAND_PRIMARK, "Primark", "primark mode kleidung textil discounter", "#00A1DF"),
            brand(TransactionIconType.BRAND_PUMA, "Puma", "puma sport schuhe sneaker kleidung", "#1A1A1A"),
            brand(TransactionIconType.BRAND_RED_BULL, "Red Bull", "red bull energy drink getraenk", "#DB0A40"),
            brand(TransactionIconType.BRAND_REDDIT, "Reddit", "reddit forum premium abo", "#FF4500"),
            brand(TransactionIconType.BRAND_REVOLUT, "Revolut", "revolut finanz app bank karte ueberweisung", "#191C1F"),
            brand(TransactionIconType.BRAND_RITTER_SPORT, "Ritter Sport", "ritter sport schokolade suesswaren", "#004C97"),
            brand(TransactionIconType.BRAND_RITUALS, "Rituals", "rituals kosmetik duschgel raumduft geschenk", "#1E1E1E"),
            brand(TransactionIconType.BRAND_RTL_PLUS, "RTL+", "rtl plus tvnow streaming musik abo", "#1A1A1A"),
            brand(TransactionIconType.BRAND_RWE, "RWE", "rwe strom energie versorger", "#005AA9"),
            brand(TransactionIconType.BRAND_RYANAIR, "Ryanair", "ryanair flug fluggesellschaft airline urlaub reise", "#073590"),
            brand(TransactionIconType.BRAND_SACHSENENERGIE, "SachsenEnergie", "sachsenenergie drewag enso strom gas wasser energie", "#D9004C"),
            brand(TransactionIconType.BRAND_SAMSUNG, "Samsung", "samsung galaxy smartphone tv elektronik", "#1428A0"),
            brand(TransactionIconType.BRAND_SCALABLE_CAPITAL, "Scalable Capital", "scalable capital broker etf aktien sparplan depot", "#00D09C"),
            brand(TransactionIconType.BRAND_SCHWARZKOPF, "Schwarzkopf", "schwarzkopf haarpflege shampoo haarfarbe", "#1A1A1A"),
            brand(TransactionIconType.BRAND_SHEIN, "Shein", "shein online mode kleidung shopping", "#1A1A1A"),
            brand(TransactionIconType.BRAND_SIEMENS, "Siemens", "siemens hausgeraete waschmaschine technik", "#009999"),
            brand(TransactionIconType.BRAND_SIGNAL, "Signal", "signal messenger spende app", "#3A76F0"),
            brand(TransactionIconType.BRAND_SIXT, "Sixt", "sixt mietwagen autovermietung carsharing auto", "#FF5F00"),
            brand(TransactionIconType.BRAND_SNAPCHAT, "Snapchat", "snapchat messenger snapchat plus abo", "#FFFC00"),
            brand(TransactionIconType.BRAND_SONY, "Sony", "sony playstation psn kopfhoerer tv elektronik", "#1A1A1A"),
            brand(TransactionIconType.BRAND_SPOTIFY, "Spotify", "spotify musik podcast streaming abo", "#1DB954"),
            brand(TransactionIconType.BRAND_STARBUCKS, "Starbucks", "starbucks kaffee cafe latte espresso", "#00704A"),
            brand(TransactionIconType.BRAND_SUBWAY, "Subway", "subway sandwich fastfood essen", "#008C15"),
            brand(TransactionIconType.BRAND_TK, "Techniker Krankenkasse", "tk techniker krankenkasse gesundheit beitrag versicherung", "#009EE3"),
            brand(TransactionIconType.BRAND_TELEGRAM, "Telegram", "telegram messenger premium abo", "#26A5E4"),
            brand(TransactionIconType.BRAND_TELEKOM, "Telekom", "telekom magenta handy dsl glasfaser internet festnetz", "#E20074"),
            brand(TransactionIconType.BRAND_TEMU, "Temu", "temu online marktplatz shopping bestellen", "#FB7701"),
            brand(TransactionIconType.BRAND_TESLA, "Tesla", "tesla elektroauto supercharger laden auto", "#E31937"),
            brand(TransactionIconType.BRAND_NORTH_FACE, "The North Face", "the north face outdoor jacke wandern kleidung", "#E31937"),
            brand(TransactionIconType.BRAND_TIKTOK, "TikTok", "tiktok shop coins soziales netzwerk", "#1A1A1A"),
            brand(TransactionIconType.BRAND_TOTALENERGIES, "TotalEnergies", "totalenergies total tankstelle tanken benzin diesel laden", "#EE3124"),
            brand(TransactionIconType.BRAND_TOYOTA, "Toyota", "toyota auto kfz werkstatt leasing", "#EB0A1E"),
            brand(TransactionIconType.BRAND_TRADE_REPUBLIC, "Trade Republic", "trade republic broker etf aktien sparplan zinsen bank", "#1A1A1A"),
            brand(TransactionIconType.BRAND_TUI, "TUI", "tui reise urlaub pauschalreise hotel flug", "#D40E14"),
            brand(TransactionIconType.BRAND_TWITCH, "Twitch", "twitch gaming live streaming sub abo", "#9146FF"),
            brand(TransactionIconType.BRAND_UBER, "Uber", "uber fahrdienst taxi fahrt mobilitaet", "#1A1A1A"),
            brand(TransactionIconType.BRAND_UBER_EATS, "Uber Eats", "uber eats lieferdienst essen bestellen", "#06C167"),
            brand(TransactionIconType.BRAND_UPS, "UPS", "ups paket express versand kurier", "#351C15"),
            brand(TransactionIconType.BRAND_VATTENFALL, "Vattenfall", "vattenfall strom gas energie versorger", "#2071B5"),
            brand(TransactionIconType.BRAND_VINTED, "Vinted", "vinted kleiderkreisel second hand mode kleidung", "#09B1BA"),
            brand(TransactionIconType.BRAND_VISA, "Visa", "visa kreditkarte debitkarte karte bezahlen", "#1A1F71"),
            brand(TransactionIconType.BRAND_VODAFONE, "Vodafone", "vodafone handy mobilfunk kabel dsl internet", "#E60000"),
            brand(TransactionIconType.BRAND_VOLKSWAGEN, "Volkswagen (VW)", "volkswagen vw auto kfz werkstatt leasing", "#001E50"),
            brand(TransactionIconType.BRAND_WHATSAPP, "WhatsApp", "whatsapp messenger chat", "#25D366"),
            brand(TransactionIconType.BRAND_WOLT, "Wolt", "wolt lieferdienst essen bestellen", "#009DE0"),
            brand(TransactionIconType.BRAND_WOW_SKY, "WOW (Sky)", "wow sky ticket pay tv streaming serien sport abo", "#007377"),
            brand(TransactionIconType.BRAND_X_TWITTER, "X (Twitter)", "x twitter premium abo netzwerk", "#1A1A1A"),
            brand(TransactionIconType.BRAND_XIAOMI, "Xiaomi", "xiaomi redmi smartphone smart home technik", "#FF6900"),
            brand(TransactionIconType.BRAND_YOUTUBE, "YouTube", "youtube premium music video streaming abo", "#FF0000"),
            brand(TransactionIconType.BRAND_ZDF_MEDIATHEK, "ZDFmediathek", "zdf mediathek tv streaming rundfunk", "#FA7D19"),
            brand(TransactionIconType.BRAND_SKODA, "Škoda", "skoda auto kfz werkstatt leasing", "#4BA82E"),

            // =========================================================================
            // 2. EINKAUF & ALLTAG (20)
            // =========================================================================
            mat("mat_shopping_cart", "Einkaufswagen", IconCatalogCategory.SHOPPING, "einkauf supermarkt lebensmittel", "#2E7D32", Icons.Default.ShoppingCart),
            mat("mat_shopping_bag", "Einkaufstasche", IconCatalogCategory.SHOPPING, "einkauf tasche shopping laden", "#388E3C", Icons.Default.ShoppingBag),
            mat("mat_shopping_basket", "Einkaufskorb", IconCatalogCategory.SHOPPING, "korb einkauf markt", "#43A047", Icons.Default.ShoppingBasket),
            mat("mat_storefront", "Geschäft", IconCatalogCategory.SHOPPING, "laden geschaeft shop markt", "#00796B", Icons.Default.Storefront),
            mat("mat_local_mall", "Shopping-Center", IconCatalogCategory.SHOPPING, "mall einkaufszentrum mode", "#00897B", Icons.Default.LocalMall),
            mat("mat_local_grocery_store", "Lebensmittel", IconCatalogCategory.SHOPPING, "lebensmittel einkaufen", "#2E7D32", Icons.Default.LocalGroceryStore),
            mat("mat_local_offer", "Preisschild", IconCatalogCategory.SHOPPING, "rabatt angebot schnaeppchen", "#EF6C00", Icons.Default.LocalOffer),
            mat("mat_sell", "Etikett", IconCatalogCategory.SHOPPING, "verkauf preis etikett", "#F57C00", Icons.Default.Sell),
            mat("mat_loyalty", "Treuekarte", IconCatalogCategory.SHOPPING, "payback karte punkte treue", "#D81B60", Icons.Default.Loyalty),
            mat("mat_redeem", "Gutschein", IconCatalogCategory.SHOPPING, "gutschein geschenk coupon", "#C2185B", Icons.Default.Redeem),
            mat("mat_card_giftcard", "Geschenk", IconCatalogCategory.SHOPPING, "geschenk geburtstag weihnachten", "#D81B60", Icons.Default.CardGiftcard),
            mat("mat_inventory_2", "Paket / Karton", IconCatalogCategory.SHOPPING, "paket karton bestellung lager", "#6D4C41", Icons.Default.Inventory2),
            mat("mat_category", "Kategorie", IconCatalogCategory.SHOPPING, "kategorie sonstiges formen", "#5E35B1", Icons.Default.Category),
            mat("mat_receipt_long", "Kassenbon", IconCatalogCategory.SHOPPING, "kassenbon quittung rechnung beleg", "#455A64", Icons.AutoMirrored.Filled.ReceiptLong),
            mat("mat_checkroom", "Kleidung", IconCatalogCategory.SHOPPING, "kleidung klamotten mode schuhe", "#AD1457", Icons.Default.Checkroom),
            mat("mat_dry_cleaning", "Reinigung", IconCatalogCategory.SHOPPING, "waescherei reinigung kleidung", "#8E24AA", Icons.Default.DryCleaning),
            mat("mat_watch", "Uhr & Schmuck", IconCatalogCategory.SHOPPING, "uhr schmuck accessoires", "#546E7A", Icons.Default.Watch),
            mat("mat_diamond", "Schmuck", IconCatalogCategory.SHOPPING, "diamant schmuck luxus", "#00ACC1", Icons.Default.Diamond),
            mat("mat_umbrella", "Schirm / Schutz", IconCatalogCategory.SHOPPING, "regenschirm schutz wetter", "#1976D2", Icons.Default.Umbrella),
            mat("mat_luggage", "Koffer", IconCatalogCategory.SHOPPING, "koffer reise gepaeck urlaub", "#0277BD", Icons.Default.Luggage),

            // =========================================================================
            // 3. ESSEN & TRINKEN (22)
            // =========================================================================
            mat("mat_restaurant", "Restaurant", IconCatalogCategory.FOOD, "restaurant essen mittagessen abendessen", "#D84315", Icons.Default.Restaurant),
            mat("mat_local_cafe", "Café / Kaffee", IconCatalogCategory.FOOD, "kaffee cafe tasse espresso", "#6D4C41", Icons.Default.LocalCafe),
            mat("mat_bakery_dining", "Bäckerei", IconCatalogCategory.FOOD, "baecker baeckerei broetchen brot croissant", "#8D6E63", Icons.Default.BakeryDining),
            mat("mat_local_pizza", "Pizza", IconCatalogCategory.FOOD, "pizza pizzeria italienisch essen", "#E65100", Icons.Default.LocalPizza),
            mat("mat_fastfood", "Fastfood", IconCatalogCategory.FOOD, "fastfood imbiss burger pommes", "#F4511E", Icons.Default.Fastfood),
            mat("mat_lunch_dining", "Burger", IconCatalogCategory.FOOD, "burger mittagessen imbiss", "#EF6C00", Icons.Default.LunchDining),
            mat("mat_dinner_dining", "Abendessen", IconCatalogCategory.FOOD, "pasta nudeln abendessen restaurant", "#BF360C", Icons.Default.DinnerDining),
            mat("mat_breakfast_dining", "Frühstück", IconCatalogCategory.FOOD, "fruehstueck toast brot", "#FF8F00", Icons.Default.BreakfastDining),
            mat("mat_icecream", "Eis", IconCatalogCategory.FOOD, "eis eisdiele dessert suess", "#EC407A", Icons.Default.Icecream),
            mat("mat_cake", "Kuchen / Torte", IconCatalogCategory.FOOD, "kuchen torte geburtstag konditorei", "#D81B60", Icons.Default.Cake),
            mat("mat_cookie", "Gebäck / Snack", IconCatalogCategory.FOOD, "keks snack suessigkeiten", "#8D6E63", Icons.Default.Cookie),
            mat("mat_local_bar", "Cocktail / Bar", IconCatalogCategory.FOOD, "bar cocktail drink ausgehen", "#7B1FA2", Icons.Default.LocalBar),
            mat("mat_wine_bar", "Wein", IconCatalogCategory.FOOD, "wein getraenke restaurant", "#880E4F", Icons.Default.WineBar),
            mat("mat_sports_bar", "Bier / Kneipe", IconCatalogCategory.FOOD, "bier kneipe getraenke pub", "#F9A825", Icons.Default.SportsBar),
            mat("mat_liquor", "Getränke", IconCatalogCategory.FOOD, "flasche getraenke markt", "#4E342E", Icons.Default.Liquor),
            mat("mat_coffee", "Coffee to go", IconCatalogCategory.FOOD, "kaffee becher togo", "#5D4037", Icons.Default.Coffee),
            mat("mat_emoji_food_beverage", "Tee", IconCatalogCategory.FOOD, "tee heissgetraenk tasse", "#558B2F", Icons.Default.EmojiFoodBeverage),
            mat("mat_kitchen", "Küche / Vorrat", IconCatalogCategory.FOOD, "kuehlschrank kueche vorrat", "#455A64", Icons.Default.Kitchen),
            mat("mat_soup_kitchen", "Suppe / Kantine", IconCatalogCategory.FOOD, "suppe kantine warm essen", "#E64A19", Icons.Default.SoupKitchen),
            mat("mat_kebab_dining", "Döner / Grill", IconCatalogCategory.FOOD, "doener grill spiess imbiss", "#BF360C", Icons.Default.KebabDining),
            mat("mat_ramen_dining", "Asiatisch", IconCatalogCategory.FOOD, "asia nudeln ramen sushi", "#C62828", Icons.Default.RamenDining),
            mat("mat_set_meal", "Fisch / Menü", IconCatalogCategory.FOOD, "fisch menue essen teller", "#0277BD", Icons.Default.SetMeal),

            // =========================================================================
            // 4. TIERE & NATUR (16)
            // =========================================================================
            IconCatalogEntry(
                key = TransactionIconType.TOPIC_CAT_PETS.key,
                label = "Katze",
                category = IconCatalogCategory.PETS_NATURE,
                keywords = "katze kater tiere haustier katzenstreu katzenfutter tierarzt",
                defaultColorHex = "#E65100",
                specialType = TransactionIconType.TOPIC_CAT_PETS
            ),
            mat("mat_pets", "Pfote / Hund", IconCatalogCategory.PETS_NATURE, "pfote hund tiere haustier futter", "#8D6E63", Icons.Default.Pets),
            mat("mat_cruelty_free", "Hase / Kleintier", IconCatalogCategory.PETS_NATURE, "hase kaninchen kleintier tiere", "#EC407A", Icons.Default.CrueltyFree),
            mat("mat_park", "Park / Baum", IconCatalogCategory.PETS_NATURE, "park baum natur wald garten", "#2E7D32", Icons.Default.Park),
            mat("mat_forest", "Wald", IconCatalogCategory.PETS_NATURE, "wald natur baeume ausflug", "#1B5E20", Icons.Default.Forest),
            mat("mat_yard", "Blume / Garten", IconCatalogCategory.PETS_NATURE, "garten blume pflanze hof", "#558B2F", Icons.Default.Yard),
            mat("mat_grass", "Rasen / Garten", IconCatalogCategory.PETS_NATURE, "rasen garten natur gruen", "#388E3C", Icons.Default.Grass),
            mat("mat_local_florist", "Blumenstrauß", IconCatalogCategory.PETS_NATURE, "blumen florist geschenk pflanzen", "#D81B60", Icons.Default.LocalFlorist),
            mat("mat_spa", "Wellness / Natur", IconCatalogCategory.PETS_NATURE, "spa wellness blatt entspannung", "#00897B", Icons.Default.Spa),
            mat("mat_wb_sunny", "Sonne / Sommer", IconCatalogCategory.PETS_NATURE, "sonne sommer wetter strom solar", "#F9A825", Icons.Default.WbSunny),
            mat("mat_water_drop", "Wasser", IconCatalogCategory.PETS_NATURE, "wasser abwasser tropfen stadtwerke", "#0288D1", Icons.Default.WaterDrop),
            mat("mat_ac_unit", "Winter / Kälte", IconCatalogCategory.PETS_NATURE, "winter schnee klima kaelte", "#0277BD", Icons.Default.AcUnit),
            mat("mat_air", "Wind / Luft", IconCatalogCategory.PETS_NATURE, "wind luft energie wetter", "#0097A7", Icons.Default.Air),
            mat("mat_terrain", "Berge", IconCatalogCategory.PETS_NATURE, "berge wandern urlaub natur", "#4E342E", Icons.Default.Terrain),
            mat("mat_landscape", "Landschaft", IconCatalogCategory.PETS_NATURE, "landschaft natur ausflug", "#388E3C", Icons.Default.Landscape),
            mat("mat_compost", "Bio / Öko", IconCatalogCategory.PETS_NATURE, "bio oeko nachhaltig pflanze", "#2E7D32", Icons.Default.Compost),

            // =========================================================================
            // 5. WOHNEN & HAUSHALT (20)
            // =========================================================================
            mat("mat_home", "Zuhause / Miete", IconCatalogCategory.HOME, "miete wohnen haus wohnung", "#3949AB", Icons.Default.Home),
            mat("mat_apartment", "Wohnung", IconCatalogCategory.HOME, "wohnung miete mehrfamilienhaus", "#303F9F", Icons.Default.Apartment),
            mat("mat_house", "Eigenheim", IconCatalogCategory.HOME, "haus eigenheim grundsteuer", "#283593", Icons.Default.House),
            mat("mat_cottage", "Ferienhaus", IconCatalogCategory.HOME, "haus huetten urlaub gartenhaus", "#5D4037", Icons.Default.Cottage),
            mat("mat_bed", "Schlafzimmer", IconCatalogCategory.HOME, "bett moebel schlafen hotel", "#5E35B1", Icons.Default.Bed),
            mat("mat_chair", "Möbel / Sessel", IconCatalogCategory.HOME, "sessel stuhl moebel einrichtung", "#6D4C41", Icons.Default.Chair),
            mat("mat_weekend", "Sofa / Wohnzimmer", IconCatalogCategory.HOME, "sofa couch wohnzimmer moebel", "#795548", Icons.Default.Weekend),
            mat("mat_table_restaurant", "Tisch / Esszimmer", IconCatalogCategory.HOME, "tisch moebel esszimmer", "#8D6E63", Icons.Default.TableRestaurant),
            mat("mat_bathtub", "Bad / Sanitär", IconCatalogCategory.HOME, "bad badewanne sanitaer", "#0288D1", Icons.Default.Bathtub),
            mat("mat_shower", "Dusche", IconCatalogCategory.HOME, "dusche wasser bad", "#0097A7", Icons.Default.Shower),
            mat("mat_countertops", "Küchenzeile", IconCatalogCategory.HOME, "kueche einrichtung haushalt", "#455A64", Icons.Default.Countertops),
            mat("mat_blender", "Küchengerät", IconCatalogCategory.HOME, "mixer geraet kueche haushalt", "#00796B", Icons.Default.Blender),
            mat("mat_microwave", "Mikrowelle / Ofen", IconCatalogCategory.HOME, "mikrowelle ofen geraet kueche", "#546E7A", Icons.Default.Microwave),
            mat("mat_local_laundry_service", "Waschmaschine", IconCatalogCategory.HOME, "waschen waesche waschmaschine", "#1976D2", Icons.Default.LocalLaundryService),
            mat("mat_cleaning_services", "Putzen / Reinigung", IconCatalogCategory.HOME, "putzen reinigen haushalt besen", "#00897B", Icons.Default.CleaningServices),
            mat("mat_bolt", "Strom / Energie", IconCatalogCategory.HOME, "strom blitz energie stadtwerke", "#F9A825", Icons.Default.Bolt),
            mat("mat_fireplace", "Heizung / Gas", IconCatalogCategory.HOME, "heizung gas kamin feuer waerme", "#E65100", Icons.Default.Fireplace),
            mat("mat_lightbulb", "Licht / Lampe", IconCatalogCategory.HOME, "lampe licht strom idee", "#FFB300", Icons.Default.Lightbulb),
            mat("mat_key", "Schlüssel / Kaution", IconCatalogCategory.HOME, "schluessel kaution miete schloss", "#616161", Icons.Default.Key),
            mat("mat_delete", "Müll / Entsorgung", IconCatalogCategory.HOME, "muell abfall gebuehr nebenkosten", "#546E7A", Icons.Default.Delete),

            // =========================================================================
            // 6. MOBILITÄT & AUTO (20)
            // =========================================================================
            mat("mat_directions_car", "Auto / KFZ", IconCatalogCategory.MOBILITY, "auto kfz pkw fahren", "#455A64", Icons.Default.DirectionsCar),
            mat("mat_local_gas_station", "Tanken", IconCatalogCategory.MOBILITY, "tanken tankstelle benzin diesel sprit", "#E65100", Icons.Default.LocalGasStation),
            mat("mat_ev_station", "E-Auto laden", IconCatalogCategory.MOBILITY, "elektroauto laden strom ladesaeule", "#2E7D32", Icons.Default.EvStation),
            mat("mat_car_repair", "Werkstatt / TÜV", IconCatalogCategory.MOBILITY, "werkstatt reparatur tuev auto", "#37474F", Icons.Default.CarRepair),
            mat("mat_local_car_wash", "Waschanlage", IconCatalogCategory.MOBILITY, "waschanlage autowaesche", "#0288D1", Icons.Default.LocalCarWash),
            mat("mat_local_parking", "Parken", IconCatalogCategory.MOBILITY, "parken parkhaus parkgebuehr", "#1565C0", Icons.Default.LocalParking),
            mat("mat_directions_bus", "Bus", IconCatalogCategory.MOBILITY, "bus oepnv ticket nahverkehr", "#0277BD", Icons.Default.DirectionsBus),
            mat("mat_train", "Bahn / Zug", IconCatalogCategory.MOBILITY, "bahn zug db deutschlandticket", "#C62828", Icons.Default.Train),
            mat("mat_tram", "Straßenbahn", IconCatalogCategory.MOBILITY, "strassenbahn tram oepnv", "#00838F", Icons.Default.Tram),
            mat("mat_subway", "U-Bahn / S-Bahn", IconCatalogCategory.MOBILITY, "ubahn sbahn nahverkehr", "#1976D2", Icons.Default.Subway),
            mat("mat_directions_bike", "Fahrrad", IconCatalogCategory.MOBILITY, "fahrrad rad ebike sport", "#2E7D32", Icons.AutoMirrored.Filled.DirectionsBike),
            mat("mat_electric_scooter", "E-Scooter", IconCatalogCategory.MOBILITY, "scooter roller elektro", "#00897B", Icons.Default.ElectricScooter),
            mat("mat_two_wheeler", "Motorrad / Roller", IconCatalogCategory.MOBILITY, "motorrad moped roller", "#37474F", Icons.Default.TwoWheeler),
            mat("mat_flight", "Flug / Urlaub", IconCatalogCategory.MOBILITY, "flug flugzeug reise urlaub", "#0277BD", Icons.Default.Flight),
            mat("mat_directions_boat", "Schiff / Fähre", IconCatalogCategory.MOBILITY, "schiff faehre boot kreuzfahrt", "#01579B", Icons.Default.DirectionsBoat),
            mat("mat_local_taxi", "Taxi / Uber", IconCatalogCategory.MOBILITY, "taxi uber fahrt", "#F9A825", Icons.Default.LocalTaxi),
            mat("mat_commute", "Pendeln", IconCatalogCategory.MOBILITY, "pendeln arbeitsweg fahrtkosten", "#546E7A", Icons.Default.Commute),
            mat("mat_navigation", "Navigation / Maut", IconCatalogCategory.MOBILITY, "maut autobahn fahrt", "#1565C0", Icons.Default.Navigation),
            mat("mat_map", "Karte / Reise", IconCatalogCategory.MOBILITY, "karte reise ausflug", "#388E3C", Icons.Default.Map),
            mat("mat_route", "Strecke / Fahrt", IconCatalogCategory.MOBILITY, "strecke fahrt benzin", "#455A64", Icons.Default.Route),

            // =========================================================================
            // 7. FINANZEN & ARBEIT (20)
            // =========================================================================
            mat("mat_account_balance", "Bank / Steuer", IconCatalogCategory.FINANCE, "bank versicherung steuer finanzamt", "#1565C0", Icons.Default.AccountBalance),
            mat("mat_account_balance_wallet", "Gehalt / Geldbeutel", IconCatalogCategory.FINANCE, "gehalt lohn geldbeutel einkommen", "#1B5E20", Icons.Default.AccountBalanceWallet),
            mat("mat_savings", "Sparen / Sparschwein", IconCatalogCategory.FINANCE, "sparen ruecklage sparschwein briefumschlag", "#00695C", Icons.Default.Savings),
            mat("mat_payments", "Bargeld / Zahlung", IconCatalogCategory.FINANCE, "bargeld abhebung geldschein zahlung", "#2E7D32", Icons.Default.Payments),
            mat("mat_credit_card", "Karte / EC / Kredit", IconCatalogCategory.FINANCE, "kreditkarte ec karte bank", "#3949AB", Icons.Default.CreditCard),
            mat("mat_euro", "Euro", IconCatalogCategory.FINANCE, "euro geld betrag waehrung", "#1565C0", Icons.Default.Euro),
            mat("mat_currency_exchange", "Umbuchung / Tausch", IconCatalogCategory.FINANCE, "umbuchung wechsel tausch", "#00796B", Icons.Default.CurrencyExchange),
            mat("mat_trending_up", "Einnahme / Gewinn", IconCatalogCategory.FINANCE, "einnahme gewinn zinsen dividende etf", "#2E7D32", Icons.AutoMirrored.Filled.TrendingUp),
            mat("mat_trending_down", "Ausgabe / Verlust", IconCatalogCategory.FINANCE, "ausgabe kosten minus", "#C62828", Icons.AutoMirrored.Filled.TrendingDown),
            mat("mat_show_chart", "Aktien / ETF", IconCatalogCategory.FINANCE, "aktien depot etf boerse", "#0277BD", Icons.AutoMirrored.Filled.ShowChart),
            mat("mat_pie_chart", "Bilanz / Budget", IconCatalogCategory.FINANCE, "bilanz budget anteil statistik", "#5E35B1", Icons.Default.PieChart),
            mat("mat_work", "Arbeit / Job", IconCatalogCategory.FINANCE, "arbeit beruf job gehalt koffer", "#4E342E", Icons.Default.Work),
            mat("mat_business_center", "Geschäftlich", IconCatalogCategory.FINANCE, "buero arbeit steuer", "#37474F", Icons.Default.BusinessCenter),
            mat("mat_badge", "Ausweis / Beitrag", IconCatalogCategory.FINANCE, "beitrag mitglied ausweis", "#1976D2", Icons.Default.Badge),
            mat("mat_handshake", "Vertrag / Partner", IconCatalogCategory.FINANCE, "vertrag vereinbarung handel", "#00796B", Icons.Default.Handshake),
            mat("mat_request_quote", "Rechnung", IconCatalogCategory.FINANCE, "rechnung angebot zahlung", "#455A64", Icons.Default.RequestQuote),
            mat("mat_receipt", "Beleg", IconCatalogCategory.FINANCE, "beleg quittung bon", "#616161", Icons.Default.Receipt),
            mat("mat_calculate", "Rechner / Steuer", IconCatalogCategory.FINANCE, "rechner steuer buchhaltung", "#283593", Icons.Default.Calculate),
            mat("mat_percent", "Zinsen / Rabatt", IconCatalogCategory.FINANCE, "prozent zinsen rabatt skonto", "#EF6C00", Icons.Default.Percent),
            mat("mat_paid", "Bezahlt / Münze", IconCatalogCategory.FINANCE, "muenze bezahlt geld", "#F9A825", Icons.Default.Paid),

            // =========================================================================
            // 8. GESUNDHEIT & PFLEGE (16)
            // =========================================================================
            mat("mat_medical_services", "Arzt / Medizin", IconCatalogCategory.HEALTH, "arzt medizin gesundheit koffer", "#C62828", Icons.Default.MedicalServices),
            mat("mat_local_hospital", "Krankenhaus", IconCatalogCategory.HEALTH, "krankenhaus klinik notfall kreuz", "#D32F2F", Icons.Default.LocalHospital),
            mat("mat_local_pharmacy", "Pharmazie", IconCatalogCategory.HEALTH, "apotheke pharmazie rezept", "#B71C1C", Icons.Default.LocalPharmacy),
            mat("mat_medication", "Medikamente", IconCatalogCategory.HEALTH, "medikamente tabletten pille", "#E53935", Icons.Default.Medication),
            mat("mat_healing", "Pflaster / Heilung", IconCatalogCategory.HEALTH, "pflaster verletzung therapie", "#F4511E", Icons.Default.Healing),
            mat("mat_vaccines", "Impfung / Spritze", IconCatalogCategory.HEALTH, "impfung arzt zahnarzt", "#00897B", Icons.Default.Vaccines),
            mat("mat_health_and_safety", "Krankenkasse", IconCatalogCategory.HEALTH, "krankenkasse schutz gesundheit", "#2E7D32", Icons.Default.HealthAndSafety),
            mat("mat_favorite", "Herz / Familie", IconCatalogCategory.HEALTH, "herz liebe familie spende gesundheit", "#D81B60", Icons.Default.Favorite),
            mat("mat_monitor_heart", "Vorsorge / Puls", IconCatalogCategory.HEALTH, "puls herz vorsorge fitness", "#C62828", Icons.Default.MonitorHeart),
            mat("mat_psychology", "Therapie / Kopf", IconCatalogCategory.HEALTH, "therapie psychologie kopf", "#7B1FA2", Icons.Default.Psychology),
            mat("mat_visibility", "Optiker / Brille", IconCatalogCategory.HEALTH, "optiker brille augenarzt auge", "#1976D2", Icons.Default.Visibility),
            mat("mat_content_cut", "Friseur", IconCatalogCategory.HEALTH, "friseur frisoer schere haare", "#8E24AA", Icons.Default.ContentCut),
            mat("mat_face", "Kosmetik / Pflege", IconCatalogCategory.HEALTH, "kosmetik gesicht beauty pflege", "#EC407A", Icons.Default.Face),
            mat("mat_self_improvement", "Yoga / Entspannung", IconCatalogCategory.HEALTH, "yoga meditation entspannung massage", "#00796B", Icons.Default.SelfImprovement),
            mat("mat_accessibility_new", "Physio / Körper", IconCatalogCategory.HEALTH, "physio bewegung gesundheit", "#0288D1", Icons.Default.AccessibilityNew),
            mat("mat_elderly", "Pflege / Senioren", IconCatalogCategory.HEALTH, "pflege senioren rente betreuung", "#546E7A", Icons.Default.Elderly),

            // =========================================================================
            // 9. TECHNIK & MEDIEN (18)
            // =========================================================================
            mat("mat_wifi", "Internet / WLAN", IconCatalogCategory.TECH, "internet wlan dsl glasfaser", "#6A1B9A", Icons.Default.Wifi),
            mat("mat_smartphone", "Handy / Mobilfunk", IconCatalogCategory.TECH, "handy smartphone mobilfunk tarif", "#1976D2", Icons.Default.Smartphone),
            mat("mat_phone", "Telefon", IconCatalogCategory.TECH, "telefon festnetz anruf", "#2E7D32", Icons.Default.Phone),
            mat("mat_laptop", "Laptop", IconCatalogCategory.TECH, "laptop notebook computer arbeit", "#37474F", Icons.Default.Laptop),
            mat("mat_computer", "Computer / PC", IconCatalogCategory.TECH, "computer pc monitor technik", "#283593", Icons.Default.Computer),
            mat("mat_devices", "Elektronik", IconCatalogCategory.TECH, "elektronik geraete technik", "#3949AB", Icons.Default.Devices),
            mat("mat_tablet", "Tablet", IconCatalogCategory.TECH, "tablet ipad geraet", "#455A64", Icons.Default.Tablet),
            mat("mat_tv", "Fernseher / GEZ", IconCatalogCategory.TECH, "tv fernseher gez rundfunk", "#5E35B1", Icons.Default.Tv),
            mat("mat_headphones", "Kopfhörer / Audio", IconCatalogCategory.TECH, "kopfhoerer musik audio podcast", "#00838F", Icons.Default.Headphones),
            mat("mat_speaker", "Lautsprecher", IconCatalogCategory.TECH, "lautsprecher musik anlage", "#455A64", Icons.Default.Speaker),
            mat("mat_camera_alt", "Kamera / Foto", IconCatalogCategory.TECH, "kamera foto bilder druck", "#37474F", Icons.Default.CameraAlt),
            mat("mat_print", "Drucker / Büro", IconCatalogCategory.TECH, "drucker papier tinte buero", "#616161", Icons.Default.Print),
            mat("mat_router", "Router / Netz", IconCatalogCategory.TECH, "router internet telekom vodafone", "#1565C0", Icons.Default.Router),
            mat("mat_memory", "Hardware / Chip", IconCatalogCategory.TECH, "chip hardware pc elektronik", "#00796B", Icons.Default.Memory),
            mat("mat_battery_charging_full", "Akku / Laden", IconCatalogCategory.TECH, "akku batterie laden strom", "#388E3C", Icons.Default.BatteryChargingFull),
            mat("mat_subscriptions", "Abo / Streaming", IconCatalogCategory.TECH, "abo netflix spotify streaming", "#7B1FA2", Icons.Default.Subscriptions),
            mat("mat_movie", "Film / Kino", IconCatalogCategory.TECH, "film kino streaming video", "#C62828", Icons.Default.Movie),
            mat("mat_music_note", "Musik", IconCatalogCategory.TECH, "musik spotify konzert noten", "#AD1457", Icons.Default.MusicNote),

            // =========================================================================
            // 10. FREIZEIT, SPORT & BILDUNG (18)
            // =========================================================================
            mat("mat_fitness_center", "Fitness / Gym", IconCatalogCategory.LEISURE, "fitness sport gym hantel studio", "#00796B", Icons.Default.FitnessCenter),
            mat("mat_sports_soccer", "Fußball / Verein", IconCatalogCategory.LEISURE, "fussball sport verein stadion", "#2E7D32", Icons.Default.SportsSoccer),
            mat("mat_sports_tennis", "Tennis", IconCatalogCategory.LEISURE, "tennis sport verein", "#558B2F", Icons.Default.SportsTennis),
            mat("mat_sports_basketball", "Basketball", IconCatalogCategory.LEISURE, "basketball sport verein", "#EF6C00", Icons.Default.SportsBasketball),
            mat("mat_pool", "Schwimmbad / Therme", IconCatalogCategory.LEISURE, "schwimmbad schwimmen therme pool", "#0288D1", Icons.Default.Pool),
            mat("mat_hiking", "Wandern", IconCatalogCategory.LEISURE, "wandern ausflug natur outdoor", "#4E342E", Icons.Default.Hiking),
            mat("mat_directions_run", "Laufen / Joggen", IconCatalogCategory.LEISURE, "laufen joggen sport marathon", "#00897B", Icons.AutoMirrored.Filled.DirectionsRun),
            mat("mat_sports_esports", "Gaming / Spiele", IconCatalogCategory.LEISURE, "gaming spiel konsole hobby", "#5E35B1", Icons.Default.SportsEsports),
            mat("mat_casino", "Brettspiel / Lotto", IconCatalogCategory.LEISURE, "spiel wuerfel lotto gluecksspiel", "#C62828", Icons.Default.Casino),
            mat("mat_theater_comedy", "Theater / Kultur", IconCatalogCategory.LEISURE, "theater kultur kabarett show", "#8E24AA", Icons.Default.TheaterComedy),
            mat("mat_confirmation_number", "Ticket / Eintritt", IconCatalogCategory.LEISURE, "ticket eintritt konzert kino freizeit", "#5E35B1", Icons.Default.ConfirmationNumber),
            mat("mat_menu_book", "Buch / Bücher", IconCatalogCategory.LEISURE, "buch buecher lesen thalia zeitung", "#6D4C41", Icons.AutoMirrored.Filled.MenuBook),
            mat("mat_school", "Schule / Bildung", IconCatalogCategory.LEISURE, "schule uni studium kurs bildung", "#1565C0", Icons.Default.School),
            mat("mat_brush", "Basteln / Kunst", IconCatalogCategory.LEISURE, "basteln malen pinsel kunst hobby", "#EC407A", Icons.Default.Brush),
            mat("mat_palette", "Farben / Deko", IconCatalogCategory.LEISURE, "farbe deko kunst kreativ", "#7B1FA2", Icons.Default.Palette),
            mat("mat_build", "Reparatur", IconCatalogCategory.LEISURE, "reparatur werkzeug schraubenschluessel", "#455A64", Icons.Default.Build),
            mat("mat_handyman", "Heimwerken / Baumarkt", IconCatalogCategory.LEISURE, "baumarkt heimwerken garten werkzeug", "#558B2F", Icons.Default.Handyman),
            mat("mat_child_care", "Kinder / Kita", IconCatalogCategory.LEISURE, "kind kinder kita baby spielzeug", "#00838F", Icons.Default.ChildCare),

            // =========================================================================
            // 11. POST, REISE & SONSTIGES (14)
            // =========================================================================
            mat("mat_local_shipping", "Versand / Paket", IconCatalogCategory.TRAVEL_MISC, "paket versand lieferung lkw post", "#F57F17", Icons.Default.LocalShipping),
            mat("mat_mail", "Brief / Briefumschlag", IconCatalogCategory.TRAVEL_MISC, "brief post porto briefumschlag", "#FF8F00", Icons.Default.Mail),
            mat("mat_markunread_mailbox", "Briefkasten / Post", IconCatalogCategory.TRAVEL_MISC, "briefkasten post porto", "#EF6C00", Icons.Default.MarkunreadMailbox),
            mat("mat_send", "Überweisung / Senden", IconCatalogCategory.TRAVEL_MISC, "senden ueberweisung geld", "#1976D2", Icons.AutoMirrored.Filled.Send),
            mat("mat_hotel", "Hotel / Übernachtung", IconCatalogCategory.TRAVEL_MISC, "hotel urlaub reise uebernachtung", "#0277BD", Icons.Default.Hotel),
            mat("mat_beach_access", "Strand / Ferien", IconCatalogCategory.TRAVEL_MISC, "strand urlaub meer ferien", "#00ACC1", Icons.Default.BeachAccess),
            mat("mat_festival", "Fest / Zirkus", IconCatalogCategory.TRAVEL_MISC, "fest festival kirmes veranstaltung", "#D81B60", Icons.Default.Festival),
            mat("mat_celebration", "Feier / Party", IconCatalogCategory.TRAVEL_MISC, "party feier geburtstag silvester", "#F57C00", Icons.Default.Celebration),
            mat("mat_security", "Versicherung / Schutz", IconCatalogCategory.TRAVEL_MISC, "versicherung schutz sicherheit schild", "#1565C0", Icons.Default.Security),
            mat("mat_shield", "Garantie / Recht", IconCatalogCategory.TRAVEL_MISC, "garantie rechtsschutz schutz", "#283593", Icons.Default.Shield),
            mat("mat_star", "Favorit / Highlight", IconCatalogCategory.TRAVEL_MISC, "stern favorit wichtig besonders", "#F9A825", Icons.Default.Star),
            mat("mat_flag", "Ziel / Markierung", IconCatalogCategory.TRAVEL_MISC, "fahne flagge ziel projekt", "#C62828", Icons.Default.Flag),
            mat("mat_volunteer_activism", "Spende / Hilfe", IconCatalogCategory.TRAVEL_MISC, "spende hilfe herz gemeinnuetzig", "#D81B60", Icons.Default.VolunteerActivism),
            mat("mat_outdoor_grill", "Grillen / Gartenparty", IconCatalogCategory.TRAVEL_MISC, "grillen bbq garten sommer", "#BF360C", Icons.Default.OutdoorGrill),

            // =========================================================================
            // 12. BEHÖRDEN & ÖFFENTLICHE STELLEN (13)
            // =========================================================================
            mat("auth_finanzamt", "Finanzamt", IconCatalogCategory.AUTHORITIES, "finanzamt steuer lohnsteuer kfz steuer behoerde", "#1565C0", Icons.Default.AccountBalance),
            mat("auth_buergerbuero", "Bürgerbüro / Meldeamt", IconCatalogCategory.AUTHORITIES, "buergerbuero einwohnermeldeamt personalausweis reisepass ummeldung", "#1976D2", Icons.Default.Badge),
            mat("auth_kfz_zulassung", "Kfz-Zulassungsstelle", IconCatalogCategory.AUTHORITIES, "kfz zulassungsstelle kennzeichen anmeldung auto behoerde", "#283593", Icons.Default.DirectionsCar),
            mat("auth_fuehrerschein", "Führerscheinstelle", IconCatalogCategory.AUTHORITIES, "fuehrerscheinstelle fuehrerschein antrag umtausch behoerde", "#3949AB", Icons.Default.CreditCard),
            mat("auth_standesamt", "Standesamt", IconCatalogCategory.AUTHORITIES, "standesamt urkunde geburt ehe hochzeit behoerde", "#5E35B1", Icons.Default.Description),
            mat("auth_jugendamt", "Jugendamt", IconCatalogCategory.AUTHORITIES, "jugendamt elterngeld kita jugendhilfe familie behoerde", "#00838F", Icons.Default.ChildCare),
            mat("auth_sozialamt", "Sozialamt", IconCatalogCategory.AUTHORITIES, "sozialamt wohngeld sozialleistungen behoerde", "#00695C", Icons.Default.VolunteerActivism),
            mat("auth_bauamt", "Bauamt / Stadtplanung", IconCatalogCategory.AUTHORITIES, "bauamt stadtplanungsamt baugenehmigung behoerde", "#455A64", Icons.Default.Apartment),
            mat("auth_ordnungsamt", "Ordnungsamt", IconCatalogCategory.AUTHORITIES, "ordnungsamt bussgeld strafzettel sicherheit behoerde", "#C62828", Icons.Default.Shield),
            mat("auth_gewerbeamt", "Gewerbeamt", IconCatalogCategory.AUTHORITIES, "gewerbeamt gewerbeanmeldung betrieb behoerde", "#37474F", Icons.Default.BusinessCenter),
            mat("auth_gesundheitsamt", "Gesundheitsamt", IconCatalogCategory.AUTHORITIES, "gesundheitsamt impfung infektionsschutz arzt behoerde", "#D32F2F", Icons.Default.LocalHospital),
            mat("auth_amtsgericht", "Amtsgericht", IconCatalogCategory.AUTHORITIES, "amtsgericht grundbuchamt nachlassgericht gericht recht behoerde", "#4E342E", Icons.Default.Gavel),
            mat("auth_auslaenderbehoerde", "Ausländerbehörde", IconCatalogCategory.AUTHORITIES, "auslaenderbehoerde aufenthaltstitel visum pass behoerde", "#0277BD", Icons.Default.Public)
        )
    }

    private val byKeyMap: Map<String, IconCatalogEntry> by lazy {
        allIcons.associateBy { it.key }
    }

    fun findByKey(key: String): IconCatalogEntry? = byKeyMap[key]

    fun search(query: String, category: IconCatalogCategory? = null): List<IconCatalogEntry> {
        val base = if (category == null) allIcons else allIcons.filter { it.category == category }
        val q = query.trim().lowercase(Locale.GERMAN)
        if (q.isEmpty()) return base
        val terms = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return base.filter { entry ->
            val haystack = "${entry.label} ${entry.keywords} ${entry.category.title}".lowercase(Locale.GERMAN)
            terms.all { haystack.contains(it) }
        }
    }

    fun parseColorOrNull(hex: String?): Color? {
        val clean = hex?.trim()?.removePrefix("#") ?: return null
        if (clean.length != 6) return null
        val rgb = clean.toLongOrNull(16) ?: return null
        return Color((0xFF000000L or rgb).toInt())
    }

    private fun brand(
        type: TransactionIconType,
        label: String,
        keywords: String,
        defaultColorHex: String
    ): IconCatalogEntry = IconCatalogEntry(
        key = type.key,
        label = label,
        category = IconCatalogCategory.BRANDS,
        keywords = keywords,
        defaultColorHex = defaultColorHex,
        specialType = type
    )

    private fun mat(
        key: String,
        label: String,
        category: IconCatalogCategory,
        keywords: String,
        defaultColorHex: String,
        vector: ImageVector
    ): IconCatalogEntry = IconCatalogEntry(
        key = key,
        label = label,
        category = category,
        keywords = keywords,
        defaultColorHex = defaultColorHex,
        vector = vector
    )
}
