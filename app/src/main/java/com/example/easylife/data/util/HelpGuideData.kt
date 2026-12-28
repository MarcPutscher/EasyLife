package com.example.easylife.data.util

import java.util.Locale

enum class HelpCategory(val title: String) {
    HOME_BUDGETS("Startseite & Budgets"),
    TRANSACTIONS("Buchungen & Komplementär"),
    RECURRING_ORDERS("Daueraufträge & Serien"),
    SEARCH_FILTER("Suche, Filter & Rechner"),
    BALANCE_COMPARE("Bilanz & Vergleich"),
    TRASH_BACKUP("Papierkorb, Backups & Hinweise"),
    STYLING("Styling-Profile & Design")
}

enum class HelpDemoType {
    HOME_SALDO_PERIOD,
    BUDGET_SWIPE_MINI,
    SINGLE_BOOKING_ZWECK,
    COMPLEMENTARY_BOOKING,
    RECURRING_CREATE,
    RECURRING_MODES_DIRTY,
    TIMESPANE_SHIFT,
    SEARCH_QUERSUCHE,
    CALCULATOR_DEMO,
    BALANCE_PROFILE_BUCKETS,
    BALANCE_CHARTS_PDF,
    COMPARE_DRILLDOWN,
    TRASH_AND_NOTIFICATIONS,
    BACKUP_PREVIEW_SHARE,
    STYLING_PICKER
}

data class HelpArticle(
    val id: String,
    val category: HelpCategory,
    val title: String,
    val summary: String,
    val example: String,
    val navigationPath: String,
    val targetRoute: String?,
    val targetButtonLabel: String? = null,
    val keywords: List<String>,
    val demoType: HelpDemoType
)

/**
 * Zentraler Katalog und Echtzeit-Suchindex (inkl. Synonymen & Relevanz-Ranking)
 * für die interaktive EasyLife-Anleitung.
 */
object HelpGuideRepository {

    val quickChips: List<String> = listOf(
        "Quersuche",
        "Dauerauftrag",
        "Komplementärbuchung",
        "Budget",
        "Bilanzprofil",
        "Papierkorb",
        "Backup",
        "Farben"
    )

    val allArticles: List<HelpArticle> = listOf(
        // 1. Startseite & Budgets
        HelpArticle(
            id = "home_saldo_period",
            category = HelpCategory.HOME_BUDGETS,
            title = "Kontostand, Briefumschlag & Zeitraum-Steuerung",
            summary = "Ganz oben auf der Startseite siehst du deinen aktuellen Kontostand (Stand). Tippst du auf die Stand-Karte, klappt zusätzlich der Stand deines Briefumschlages auf. Über das Kalender-Symbol direkt daneben kannst du den Saldo-Stichtag auf ein beliebiges Datum setzen. Darunter blätterst du monatsweise (< / >) oder wählst per Tipp einen Monat, ein ganzes Jahr oder alle Zeiträume – beim Start zeigt EasyLife immer direkt den aktuellen Monat.",
            example = "Du möchtest prüfen, wie hoch dein Kontostand am Ende des letzten Monats war: Tippe in der Stand-Karte auf das kleine Kalender-Symbol neben 'Stand bis heute' und wähle den Monatsletzten aus. Mit 'Heute' springst du sofort wieder zurück.",
            navigationPath = "Startseite → Stand-Karte antippen / Datums-Leiste (< Dez 2026 >)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "stand", "kontostand", "saldo", "briefumschlag", "stichtag", "heute",
                "zeitraum", "monat", "jahr", "datum", "blättern", "aktueller monat", "startseite", "home"
            ),
            demoType = HelpDemoType.HOME_SALDO_PERIOD
        ),
        HelpArticle(
            id = "home_budgets_swipe",
            category = HelpCategory.HOME_BUDGETS,
            title = "Wischbare Budgets & Monats-Limit",
            summary = "Direkt neben der Datumsanzeige auf der Startseite siehst du deine Budgets als kompakte Fortschrittskarte. Wenn du mehrere Budgets angelegt hast, wische einfach nach links oder rechts durch die Budget-Karten (die Punkte darunter zeigen die aktive Seite). Ein Tipp auf die Karte öffnet die Budget-Verwaltung: Dort legst du Monats- oder Zweck-Budgets an und kannst für das allgemeine Monatsbudget einzelne Zwecke (z. B. Miete) ausschließen.",
            example = "Du setzt dir ein 'Monat'-Budget von 600 € und schließt 'Miete' aus, plus ein eigenes Budget 'Einkaufen' über 350 €. Auf der Startseite wischst du direkt zwischen beiden Balken hin und her und siehst sofort den Restbetrag.",
            navigationPath = "Startseite → Budget-Karte neben dem Datum (oder Werkzeug-Menü → Budgets verwalten)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "budget", "budgets", "limit", "wischen", "swipe", "pager", "fortschrittsbalken",
                "ausgabenlimit", "monatsbudget", "ausschließen", "überzogen", "restbudget"
            ),
            demoType = HelpDemoType.BUDGET_SWIPE_MINI
        ),

        // 2. Buchungen & Komplementär
        HelpArticle(
            id = "single_booking_zweck",
            category = HelpCategory.TRANSACTIONS,
            title = "Einzelbuchung anlegen & neuen Zweck erstellen",
            summary = "Über das runde '+'-Symbol unten rechts erfasst du blitzschnell Einnahmen und Ausgaben. Wähle einen Zweck aus der Liste oder tippe direkt ganz oben im Dropdown auf '+ Neuer Zweck', um eine neue Kategorie (Einnahme oder Ausgabe) anzulegen. Über 'Verwalten' im Dropdown lassen sich bestehende Zwecke auch direkt umbenennen (inkl. automatischer Anpassung aller zugehörigen Buchungen).",
            example = "Du warst beim Bäcker und hast 6,40 € bezahlt: Tippe auf '+', gib 6,40 ein, wähle 'Bäcker' (oder lege ihn mit 'Neuer Zweck' als Ausgabe an), füge optional eine Notiz hinzu und speichere.",
            navigationPath = "Startseite → '+'-Button unten rechts → Zweck wählen / Neuer Zweck",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "buchung", "einzelbuchung", "hinzufügen", "erstellen", "zweck", "neuer zweck",
                "kategorie", "einnahme", "ausgabe", "notiz", "betrag", "plus", "bearbeiten"
            ),
            demoType = HelpDemoType.SINGLE_BOOKING_ZWECK
        ),
        HelpArticle(
            id = "complementary_booking",
            category = HelpCategory.TRANSACTIONS,
            title = "Komplementärbuchung (Umbuchung zwischen Konto, Bar & Briefumschlag)",
            summary = "Wenn Geld nicht wirklich ausgegeben wird, sondern nur zwischen Konten wandert (z. B. Bargeld am Automaten abheben oder Geld in den Briefumschlag legen), brauchst du zwei spiegelbildliche Buchungen. Aktiviere beim Erstellen einer Buchung einfach die zweite Buchung (Komplementärbuchung) und wähle den passenden Gegenzweck – EasyLife legt beide Buchungen automatisch mit entgegengesetztem Vorzeichen an und erkennt das Paar später auch beim Bearbeiten oder Löschen.",
            example = "Du hebst 100 € vom Konto ab: Hauptzweck 'Bargeldabhebung' (−100 € Konto) und Gegenzweck 'Bareinzahlung' (+100 € Bar). Später kannst du beide Buchungen auf Wunsch gemeinsam bearbeiten oder löschen.",
            navigationPath = "Startseite → '+'-Button → Zweiten Zweck / Umbuchung aktivieren",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "komplementärbuchung", "komplementär", "umbuchung", "abhebung", "bargeld",
                "spiegelbuchung", "zweite buchung", "gegenseite", "briefumschlag", "transfer", "umschichten"
            ),
            demoType = HelpDemoType.COMPLEMENTARY_BOOKING
        ),

        // 3. Daueraufträge & Serien
        HelpArticle(
            id = "recurring_create",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Daueraufträge anlegen (Anzahl oder Enddatum)",
            summary = "Für wiederkehrende Zahlungen wie Miete, Gehalt oder Abos schaltest du beim Erstellen einfach 'Dauerauftrag' ein. Du kannst feste Intervalle (Täglich, Wöchentlich, Monatlich, Jährlich sowie spezielle Wochentage/Monate) wählen und entweder eine feste Wiederholungsanzahl oder ein exaktes Enddatum (Option 3) festlegen. Zusätzlich kannst du steuern, ob Buchungen im Briefumschlag landen oder in der Bilanz sichtbar sind.",
            example = "Dein Fitnessstudio kostet 29,90 € pro Monat bis zum 31.12.2027: Schalte 'Dauerauftrag' ein, wähle 'Jeden Monat' und als Laufzeit das Enddatum 31.12.2027 – alle Termine werden automatisch inklusive Erinnerung für den letzten Termin angelegt.",
            navigationPath = "Startseite → '+'-Button → Schalter 'Dauerauftrag' aktivieren",
            targetRoute = "add_order",
            targetButtonLabel = "Dauerauftrag anlegen",
            keywords = listOf(
                "dauerauftrag", "abo", "wiederkehrend", "monatlich", "wöchentlich", "jährlich",
                "enddatum", "serie", "intervall", "anzahl", "miete", "gehalt", "regelmäßig", "bilanz sichtbar"
            ),
            demoType = HelpDemoType.RECURRING_CREATE
        ),
        HelpArticle(
            id = "recurring_edit_dirty_revive",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Serien bearbeiten (Dirty-Field-Tracking & Wiederbeleben)",
            summary = "Wenn du eine Dauerauftrag-Buchung antippst, wählst du aus 3 Modi: 'Nur diese Buchung', 'Ganze Serie' oder 'Ab diesem Datum'. Dank Dirty-Field-Tracking überschreibt EasyLife bei Serienänderungen ausschließlich die Felder, die du tatsächlich geändert hast – individuell angepasste Beträge oder Notizen anderer Termine bleiben geschützt! Mit dem Schalter 'Gelöschte Termine wiederherstellen' (Revive) holst du bei Bedarf auch bereits gelöschte Termine der Serie zurück.",
            example = "Du änderst nur den Zwecknamen einer Miet-Serie für alle Termine: Alle früheren Monate mit altem Mietbetrag behalten ihren exakten Betrag, nur der Name wird aktualisiert.",
            navigationPath = "Startseite → Dauerauftrag-Buchung (↻) antippen → Bearbeitungsmodus wählen",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "serie bearbeiten", "dirty field", "dauerauftrag ändern", "ab diesem datum",
                "ganze serie", "einzeltermin", "revive", "wiederbeleben", "betrag behalten", "serienmodus"
            ),
            demoType = HelpDemoType.RECURRING_MODES_DIRTY
        ),
        HelpArticle(
            id = "recurring_timespane",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Zeitversatz (Timespane) für Daueraufträge",
            summary = "Verschiebt sich ein regelmäßiger Abbuchungstag (z. B. Gehalt kommt 3 Tage früher oder ein Abo wird ab sofort 7 Tage später abgebucht), musst du die Serie nicht neu anlegen. Tippe auf eine Dauerauftrag-Buchung und wähle 'Zeitversatz': Per Schnellwahl (−30 bis +30 Tage) oder eigener Tageszahl verschiebst du alle Termine inkl. Live-Datumsvorschau.",
            example = "Deine Versicherung bucht künftig immer 5 Tage später ab: Tippe auf den ersten betroffenen Termin → 'Zeitversatz' → '+5 Tage' eingeben → Vorschau prüfen → 'Serie versetzen'.",
            navigationPath = "Startseite → Dauerauftrag-Buchung (↻) antippen → 'Zeitversatz'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "zeitversatz", "timespane", "verschieben", "tage", "früher", "später",
                "abbuchungstag", "datum verschieben", "serie versetzen"
            ),
            demoType = HelpDemoType.TIMESPANE_SHIFT
        ),

        // 4. Suche, Filter & Rechner
        HelpArticle(
            id = "search_quersuche",
            category = HelpCategory.SEARCH_FILTER,
            title = "7-Schalter-Suche, Quersuche & Suchvorschläge",
            summary = "Tippe oben rechts auf der Startseite auf das Lupen-Symbol, um die Suche aufzuklappen. Über das Filter-Icon rechts im Suchfeld (oder im Werkzeug-Menü) konfigurierst du 7 präzise Schalter: Betrag, Notiz, Zweck, Datum, Transaktions-ID, Auftrags-ID und die besonders mächtige 'Quersuche'. Ist 'Quersuche' aktiv, durchsucht EasyLife automatisch alle Jahre und Monate unabhängig vom aktuell gewählten Monat! Häufige Suchbegriffe speicherst du mit dem Lesezeichen-Symbol als Schnell-Vorschläge.",
            example = "Du suchst mit 'Quersuche' nach allen Ausgaben für 'Miete' oder nach einer Notiz 'Kaution' über alle Jahre hinweg, obwohl oben nur der aktuelle Monat ausgewählt ist.",
            navigationPath = "Startseite → Lupe oben rechts → Filter-Icon → Schalter 'Quersuche' aktivieren",
            targetRoute = "home",
            targetButtonLabel = "Suche auf Startseite öffnen",
            keywords = listOf(
                "quersuche", "querformat", "suche", "suchen", "filter", "suchfilter",
                "7 schalter", "suchvorschläge", "vorschlag", "lesezeichen", "notiz suchen",
                "betrag suchen", "auftrags-id", "transaktions-id", "alle zeiträume", "global suchen"
            ),
            demoType = HelpDemoType.SEARCH_QUERSUCHE
        ),
        HelpArticle(
            id = "calculator_rechenliste",
            category = HelpCategory.SEARCH_FILTER,
            title = "Summenrechner, Rechenliste & Gruppierung",
            summary = "Im Werkzeug-Menü oben rechts auf der Startseite findest du den integrierten Summenrechner. Sobald er aktiv ist, erscheint neben jeder Transaktion ein '+' / '−'-Button zum schnellen Aufsummieren einzelner Posten. Ein Tipp auf die Rechensumme öffnet die Rechenliste zum Prüfen oder Entfernen einzelner Einträge. Im selben Menü schaltest du auch den Konten-Filter (Alle / Hauptkonto / Briefumschlag) sowie die Gruppierung (Datum vs. Zweck) um.",
            example = "Du möchtest wissen, wie viel du diesen Monat für 4 ausgewählte Amazon-Bestellungen bezahlt hast: Werkzeug-Menü → Summenrechner aktivieren → die 4 Buchungen mit '+' markieren → Gesamtsumme sofort ablesen.",
            navigationPath = "Startseite → Werkzeug-Icon oben rechts → 'Summenrechner aktivieren'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "rechner", "summenrechner", "rechenliste", "addieren", "summe", "zusammenrechnen",
                "gruppierung", "datum", "zweck", "kontenfilter", "hauptkonto", "filter"
            ),
            demoType = HelpDemoType.CALCULATOR_DEMO
        ),

        // 5. Bilanz & Vergleich
        HelpArticle(
            id = "balance_profiles_7buckets",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Bilanz, 7-Eimer-Bilanzprofile & PDF-Export",
            summary = "Im Tab 'Bilanz' rechnet EasyLife deine Einnahmen und Ausgaben sauber getrennt nach Konto, Bar und Briefumschlag aus. Jedes Bilanzprofil ordnet deine Zwecke 7 Eimern zu (Ausgaben/Einnahmen Konto, Bar, Briefumschlag sowie Ignorieren). Wichtig: Das Gesamt-Restgeld ist immer Rest Konto + Rest Bar (der Briefumschlag wird separat ausgewiesen). Über die Icons oben rechts wechselst du zur Diagramm-Ansicht oder exportierst die Bilanz als echte PDF-Datei.",
            example = "Du willst deine Monatsbilanz für die Steuer oder den Überblick speichern: Öffne 'Bilanz', wähle über die einklappbare Datumszeile den gewünschten Monat (oder das ganze Jahr) und tippe oben rechts auf das PDF-Symbol.",
            navigationPath = "Unten 'Bilanz' → Datumszeile (aufklappbar) / PDF-Icon / Profil-Verwaltung",
            targetRoute = "balance",
            targetButtonLabel = "Zur Bilanz",
            keywords = listOf(
                "bilanz", "bilanzprofil", "7 eimer", "eimer", "restgeld", "rest konto",
                "rest bar", "pdf", "pdf export", "diagramm", "ignorieren", "auswertung", "kategorien zuordnen"
            ),
            demoType = HelpDemoType.BALANCE_PROFILE_BUCKETS
        ),
        HelpArticle(
            id = "compare_2stage_drilldown",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Vergleichs-Screen & 2-stufiger Drilldown",
            summary = "Im Tab 'Vergleich' stellst du zwei beliebige Monate oder Jahre direkt gegenüber (inkl. 12-Monats-Jahresverlauf und umkehrbarer Differenzrichtung über den Pfeil in der Mitte). Neu ist der 2-stufige visuelle Drilldown: Tippe auf eine Bilanz-Kategorie (z. B. 'Ausgaben Konto'), um darunter die horizontalen Anteilsbalken mit Betrag und Prozent je Zweck zu sehen (Stufe 1). Tippe dann auf einen Zweck, um direkt darunter alle einzelnen Buchungen aufzuklappen (Stufe 2).",
            example = "Du siehst, dass deine 'Ausgaben Konto' im Dezember 55 € höher waren als im November: Tippe auf 'Ausgaben Konto' → sieh sofort die Prozentanteile pro Zweck → tippe auf 'Einkauf' und prüfe die einzelnen Kassenbons.",
            navigationPath = "Unten 'Vergleich' → Kategorie antippen (Stufe 1) → Zweck antippen (Stufe 2)",
            targetRoute = "compare",
            targetButtonLabel = "Zum Vergleich",
            keywords = listOf(
                "vergleich", "vergleichen", "statistik", "drilldown", "balken", "prozent",
                "anteil", "jahresverlauf", "monatsvergleich", "jahresvergleich", "differenz", "einzelbuchungen"
            ),
            demoType = HelpDemoType.COMPARE_DRILLDOWN
        ),

        // 6. Papierkorb, Backups & Hinweise
        HelpArticle(
            id = "trashcan_and_notifications",
            category = HelpCategory.TRASH_BACKUP,
            title = "Papierkorb, 3 Löschmodi & Dauerauftrag-Erinnerungen",
            summary = "Gelöschte Einzelbuchungen oder Dauerauftrag-Serien landen zuerst sicher im Papierkorb (bei Serien kannst du wählen: nur diesen Termin, ab diesem Datum oder ganze Serie löschen). Im Papierkorb kannst du Einträge durchsuchen, mit einem Tipp vollständig wiederherstellen oder endgültig löschen. Außerdem verwaltet EasyLife in den Einstellungen lokale Erinnerungen für endende Daueraufträge.",
            example = "Du hast aus Versehen eine komplette Miet-Serie gelöscht: Öffne unten 'Papierkorb', tippe beim Serien-Bündel auf das Wiederherstellen-Icon – alle Termine sind sofort zurück auf der Startseite.",
            navigationPath = "Unten 'Papierkorb' (bzw. Optionen → Benachrichtigungen)",
            targetRoute = "trashcan",
            targetButtonLabel = "Zum Papierkorb",
            keywords = listOf(
                "papierkorb", "löschen", "wiederherstellen", "rückgängig", "endgültig löschen",
                "benachrichtigung", "erinnerung", "notification", "papierkorb leeren", "gelöscht"
            ),
            demoType = HelpDemoType.TRASH_AND_NOTIFICATIONS
        ),
        HelpArticle(
            id = "backup_export_preview_share",
            category = HelpCategory.TRASH_BACKUP,
            title = "Backup exportieren, vorher einsehen, teilen & importieren",
            summary = "In den Einstellungen schützt du deine gesamte Datenbank (.db): 'Backup exportieren' führt zuerst automatisch einen SQLite WAL-Checkpoint aus, damit wirklich jede letzte Buchung enthalten ist. Mit 'Backup einsehen' kannst du jede ältere .db-Datei schreibgeschützt prüfen (Buchungsanzahl, Kontostand, Zeitraum), ohne deine aktuellen Daten zu verändern. Über 'Backup teilen' sendest du die Sicherung direkt per Android Share-Sheet, und 'Backup importieren' stellt sie wieder her.",
            example = "Vor einem Handywechsel tippst du auf 'Backup exportieren' oder 'Backup teilen' (z. B. in deine Cloud). Auf dem neuen Handy prüfst du die Datei kurz mit 'Backup einsehen' und tippst dann direkt auf 'Importieren'.",
            navigationPath = "Unten 'Optionen' → Datensicherung & Import",
            targetRoute = "settings",
            targetButtonLabel = "Zu den Einstellungen",
            keywords = listOf(
                "backup", "sicherung", "export", "import", "wiederherstellen", "wal", "checkpoint",
                "vorschau", "backup einsehen", "teilen", "share", "datenbank", "umzug", "neues handy", "metadaten"
            ),
            demoType = HelpDemoType.BACKUP_PREVIEW_SHARE
        ),

        // 7. Styling-Profile & Design
        HelpArticle(
            id = "styling_profiles_hsv",
            category = HelpCategory.STYLING,
            title = "Styling-Profile, Schnell-Vorlagen & HSV-Farbpicker",
            summary = "Passe das komplette Erscheinungsbild von EasyLife nach deinem Geschmack an! Wähle eine von 8 kontrastoptimierten Hell- und Dunkel-Vorlagen (z. B. Modernes Dunkelblau / Midnight, Smaragd, Warmes Anthrazit / Gold oder OLED Dark) oder stelle einzelne Farben über den visuellen HSV-Farbpicker (Farbfläche + Regenbogen-Regler) und das live synchronisierte Hex-Textfeld exakt ein. Alle Änderungen greifen sofort live und lassen sich als eigene Styling-Profile speichern.",
            example = "Du möchtest abends ein kontrastreiches dunkles Design: Optionen → 'Benutzerdefinierte Farben / Stylingprofile' → tippe auf 'Modernes Dunkelblau / Midnight' oder 'OLED Dark' → 'Profil anlegen'.",
            navigationPath = "Unten 'Optionen' → Benutzerdefinierte Farben / Stylingprofile",
            targetRoute = "styling_color",
            targetButtonLabel = "Zu den Styling-Profilen",
            keywords = listOf(
                "farben", "styling", "stylingprofil", "theme", "design", "dark mode", "dunkel",
                "hell", "oled", "midnight", "farbpicker", "hsv", "hex", "vorlagen", "presets"
            ),
            demoType = HelpDemoType.STYLING_PICKER
        )
    )

    /**
     * Echtzeit-Suche über Titel, Keywords/Synonyme, Erklärung, Beispiel und Navigationspfad
     * mit Relevanz-Ranking (Titel > Keywords/Synonyme > Text).
     */
    fun searchArticles(
        query: String,
        category: HelpCategory? = null
    ): List<HelpArticle> {
        val base = if (category != null) {
            allArticles.filter { it.category == category }
        } else {
            allArticles
        }

        val normalizedQuery = query.trim().lowercase(Locale.GERMAN)
        if (normalizedQuery.isEmpty()) return base

        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }

        return base.mapNotNull { article ->
            val titleLower = article.title.lowercase(Locale.GERMAN)
            val keywordsLower = article.keywords.map { it.lowercase(Locale.GERMAN) }
            val summaryLower = article.summary.lowercase(Locale.GERMAN)
            val exampleLower = article.example.lowercase(Locale.GERMAN)
            val pathLower = article.navigationPath.lowercase(Locale.GERMAN)
            val categoryLower = article.category.title.lowercase(Locale.GERMAN)

            var totalScore = 0
            for (token in tokens) {
                val tokenScore = when {
                    titleLower.contains(token) -> 100
                    keywordsLower.any { it == token } -> 90
                    keywordsLower.any { it.contains(token) } -> 75
                    categoryLower.contains(token) -> 50
                    pathLower.contains(token) -> 40
                    exampleLower.contains(token) -> 30
                    summaryLower.contains(token) -> 20
                    else -> 0
                }
                if (tokenScore == 0) {
                    return@mapNotNull null
                }
                totalScore += tokenScore
            }
            article to totalScore
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
