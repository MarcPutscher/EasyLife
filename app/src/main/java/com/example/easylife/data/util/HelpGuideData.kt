package com.example.easylife.data.util

import java.util.Locale

enum class HelpCategory(val title: String) {
    TIPS_AND_WORKFLOWS("Tipps, Tricks & Erste Schritte"),
    HOME_OVERVIEW("Startseite & Überblick"),
    BOOKINGS_REASONS("Buchungen & Zwecke"),
    RECURRING_ORDERS("Daueraufträge & Serien"),
    SEARCH_CALC("Suche & Summenrechner"),
    BALANCE_COMPARE("Bilanz & Vergleich"),
    TRASH_BACKUP("Papierkorb, Hinweise & Sicherung"),
    STYLING("Farben & Aussehen"),
    BETA_FEATURES("Beta-Features & Extras")
}

enum class HelpDemoType {
    TIP_FIRST_STEPS_CHECKLIST,
    TIP_MONTHLY_ROUTINE,
    TIP_ENVELOPE_METHOD,
    TIP_TROUBLESHOOT_BALANCE,
    TIP_PLAN_FUTURE_COSTS,
    TIP_BACKUP_GOLDEN_RULE,
    TIP_FLOATING_MENU_GUIDE,
    TIP_COMBO_SEARCH_CALC,
    TIP_HIDE_SINGLE_FROM_BALANCE,
    TIP_MULTI_PROFILES_SWITCH,
    TIP_HIDDEN_FEATURES_EXPANDABLES,
    HOME_SALDO_ENVELOPE,
    HOME_SALDO_STICHTAG,
    HOME_PERIOD_SWITCH,
    HOME_BUDGET_SWIPE,
    BOOKING_CREATE_SINGLE,
    BOOKING_RECEIPT_SCANNER,
    BOOKING_ZWECK_SAFETY,
    BOOKING_COMPLEMENTARY,
    HOME_FILTERS_SORT_DETAILS,
    RECURRING_CREATE_1_356,
    RECURRING_EDIT_3MODES,
    RECURRING_SHIFT_DAYS,
    RECURRING_DELETE_3MODES,
    SEARCH_BAR_SUGGESTIONS,
    SEARCH_QUERSUCHE_7SWITCHES,
    CALCULATOR_LIVE_LIST,
    BALANCE_ACCORDION_SUMMARY,
    BALANCE_7BUCKETS_PROFILES,
    BALANCE_CHARTS_AND_PDF,
    COMPARE_2STAGE_CLICK,
    TRASH_RECOVER_OR_DELETE,
    NOTIFICATIONS_AND_METADATA,
    SETTINGS_EXTRA_INFO_SWITCH,
    BACKUP_EXPORT_INSPECT_SHARE,
    APP_UPDATES_ONE_CLICK,
    STYLING_THEME_TEMPLATES,
    STYLING_COLOR_PICKER,
    ICONS_AUTO_OFFLINE,
    ICONS_CUSTOM_RULES_COLOR_WHEEL,
    BETA_FIXED_COSTS,
    BETA_FIXED_COSTS_REMINDERS,
    BETA_SPENDING_INSIGHTS,
    BETA_INSIGHTS_FORECAST_CHART,
    BETA_RECEIPT_ARCHIVE,
    BETA_RECEIPT_WARRANTY_TRACKING,
    BETA_WIDGET_QUICK_BOOKING,
    BETA_QUICK_TEMPLATES,
    BETA_PRIVACY_SECURITY,
    BETA_DISCRETE_MODE,
    BETA_AUTO_BACKUP_ALERTS,
    BETA_BUDGET_ALERTS_ROLLOVER
}

data class QuickTip(
    val id: String,
    val title: String,
    val text: String,
    val linkedArticleId: String
)

data class HelpArticle(
    val id: String,
    val category: HelpCategory,
    val title: String,
    /** Wofür ist das gut? (1–2 einfache Sätze aus dem Alltag) */
    val summary: String,
    /** Nummerierte, leicht verständliche Schritt-für-Schritt-Anleitung (1, 2, 3) */
    val steps: List<String>,
    /** Optionaler, klarer Bedien- & Gesten-Hinweis ohne englische Fachwörter */
    val gestureTip: String? = null,
    /** Konkretes Alltags-Beispiel */
    val example: String,
    /** Klarer Navigations-Pfad in der App */
    val navigationPath: String,
    val targetRoute: String?,
    val targetButtonLabel: String? = null,
    /** Such-Stichwörter & Alltags-Synonyme für die Echtzeit-Suche */
    val keywords: List<String>,
    val demoType: HelpDemoType
)

/**
 * Vollständiger Einsteiger-Katalog (35 Themen über alle App-Funktionen inkl. Kassenzettel-Scanner & Tipps)
 * sowie wischbare Praxis-Tipps und Echtzeit-Suchindex inkl. Alltagsbegriffen & Synonymen.
 */
object HelpGuideRepository {

    val quickChips: List<String> = listOf(
        "Erste Schritte",
        "Beta-Features",
        "Diskret-Modus",
        "Widget",
        "Aufklappen",
        "Versteckt",
        "Kassenzettel",
        "Quersuche",
        "Wischen",
        "Fehlerhilfe",
        "Dauerauftrag",
        "Umbuchung",
        "Budget",
        "Briefumschlag",
        "Bilanzprofil",
        "PDF",
        "Papierkorb",
        "Backup",
        "Icons",
        "Farben"
    )

    val dailyTips: List<QuickTip> = listOf(
        QuickTip(
            id = "tip_1",
            title = "Versteckter Briefumschlag-Stand",
            text = "Tippen Sie oben auf der Startseite direkt auf die Stand-Karte – darunter klappt sofort Ihr Briefumschlag-Stand auf.",
            linkedArticleId = "home_saldo_envelope"
        ),
        QuickTip(
            id = "tip_2",
            title = "Durch alle Budgets blättern",
            text = "Haben Sie mehrere Budgets? Wischen Sie mit dem Finger auf der Startseite seitlich über die Budget-Karte neben dem Datum.",
            linkedArticleId = "home_budget_swipe"
        ),
        QuickTip(
            id = "tip_3",
            title = "Über alle Jahre suchen",
            text = "Findet die Suche eine alte Rechnung nicht? Tippen Sie auf das Filter-Symbol im Suchfeld und schalten Sie 'Quersuche' ein.",
            linkedArticleId = "search_quersuche"
        ),
        QuickTip(
            id = "tip_4",
            title = "Warum stimmt die Bilanz nicht?",
            text = "Prüfen Sie bei Abweichungen zuerst, ob neue Zwecke im Bilanzprofil einem Eimer zugeordnet sind und Umbuchungen auf 'Ignorieren' stehen.",
            linkedArticleId = "tip_troubleshoot_balance"
        ),
        QuickTip(
            id = "tip_5",
            title = "Zukunft vorausplanen",
            text = "Legen Sie jährliche Fixkosten als Dauerauftrag an und setzen Sie den Stichtag in der Stand-Karte auf Jahresende – so sehen Sie Engpässe frühzeitig.",
            linkedArticleId = "tip_plan_future_costs"
        ),
        QuickTip(
            id = "tip_6",
            title = "Einzelne Buchung ausblenden",
            text = "Ausgelegtes Geld für Freunde verzerrt Ihre Monatsbilanz? Schalten Sie in der Buchung einfach 'In Bilanz anzeigen' aus.",
            linkedArticleId = "tip_hide_single_from_balance"
        ),
        QuickTip(
            id = "tip_7",
            title = "Kassenbons im Vergleich ansehen",
            text = "Tippen Sie im Vergleich erst auf eine Kategorie (Balken & Prozent) und danach auf einen Zweck, um alle Einzelbuchungen direkt aufzuklappen.",
            linkedArticleId = "compare_2stage_click"
        ),
        QuickTip(
            id = "tip_8",
            title = "Sicherungen erst gefahrlos prüfen",
            text = "Mit 'Backup einsehen' prüfen Sie Kontostand und Buchungszahl einer älteren Datei, bevor Sie Ihre aktuellen Daten überschreiben.",
            linkedArticleId = "backup_export_inspect_share"
        ),
        QuickTip(
            id = "tip_9",
            title = "Kassenzettel & digitale Bons einlesen",
            text = "Scannen Sie Kassenbons per Kamera, Galerie oder PDF – oder senden Sie digitale Bons (z. B. aus der Kaufland-App) direkt über 'Teilen → EasyLife'.",
            linkedArticleId = "booking_receipt_scanner"
        ),
        QuickTip(
            id = "tip_10",
            title = "Zeitraum & Budget platzsparend aufklappen",
            text = "Auf der Startseite ist die Datums- und Budget-Leiste unter der Stand-Karte platzsparend eingeklappt. Ein Tipp darauf klappt Zeitraum-Steuerung und wischbare Budgets sofort auf.",
            linkedArticleId = "home_period_switch"
        ),
        QuickTip(
            id = "tip_11",
            title = "Fehlende Artikel beim Kassenbon ergänzen",
            text = "Fehlt auf einem gescannten Bon ein Artikel? Klappen Sie im Split-Bon-Fenster 'Artikel anzeigen & anpassen' auf und tippen Sie auf 'Fehlenden Artikel hinzufügen' – der Betrag aktualisiert sich automatisch.",
            linkedArticleId = "booking_receipt_scanner"
        ),
        QuickTip(
            id = "tip_12",
            title = "Versteckte Funktionen & Aufklapp-Bereiche",
            text = "Briefumschlag-Stand, Zeitraum & Budget, Artikelliste im Bon-Scanner, Suche, Werkzeuge und Bilanz-Datum lassen sich alle per Tipp gezielt auf- und wieder zuklappen.",
            linkedArticleId = "tip_hidden_features_and_expandables"
        ),
        QuickTip(
            id = "tip_13",
            title = "Zusätzliche Infos ein- oder ausblenden",
            text = "Eintrags- & Themenzähler, Datenbank-Metadaten und erkannter Bon-Rohtext sind für eine ruhige Oberfläche standardmäßig ausgeblendet – in den erweiterten Einstellungen schalten Sie sie bei Bedarf ein.",
            linkedArticleId = "settings_extra_info"
        ),
        QuickTip(
            id = "tip_14",
            title = "320+ Original-Logos & Ämter-Icons (offline)",
            text = "Jede Buchung bekommt automatisch das passende Original-Firmen- oder Behördenlogo (z. B. Kaufland, REWE, Netflix, Telekom, Allianz, Vonovia, GEZ oder Katze bei 'Tiere') – komplett offline.",
            linkedArticleId = "icons_auto_offline"
        ),
        QuickTip(
            id = "tip_15",
            title = "Eigene Icons, Bilder, Web-Suche & Farbkreis",
            text = "Unter Optionen → 'Transaktions-Icons & Regeln verwalten' ordnen Sie gleich mehrere Zwecke & Stichwörter einem Icon zu, färben per Farbkreis oder laden eigene Bilder aus Galerie & Web-Suche inklusive Zuschnitt-Editor.",
            linkedArticleId = "icons_custom_rules_colors"
        ),
        QuickTip(
            id = "tip_16",
            title = "Unsichere Artikel beim Bon-Scan sofort finden",
            text = "Erkennt der Kassenbon-Scanner bei einem Artikel ein Problem (rot) oder eine unsichere Stelle (gelb), zeigt er einen Zähler am Artikellisten-Kopf und den Schnellfilter 'Nur auffällige' zum direkten Korrigieren.",
            linkedArticleId = "booking_receipt_scanner"
        ),
        QuickTip(
            id = "tip_17",
            title = "Zukunfts-Prognose für jeden Zweck ansehen",
            text = "In den Ausgaben-Insights wählen Sie oben einen beliebigen Zweck aus und sehen im Balkendiagramm direkt die grauen Zukunfts-Balken für die nächsten Monate oder Wochen.",
            linkedArticleId = "beta_insights_forecast_chart_guide"
        ),
        QuickTip(
            id = "tip_18",
            title = "Diskret-Modus per Auge-Symbol einschalten",
            text = "Schaut jemand kurz mit aufs Handy? Ein Tipp auf das Auge-Symbol in der oberen Leiste blendet alle Beträge auf Startseite, Bilanz, Vergleich, Fixkosten, Insights & im Widget sofort als '•••,•• €' aus.",
            linkedArticleId = "beta_discrete_mode_guide"
        ),
        QuickTip(
            id = "tip_19",
            title = "1-Tipp-Schnellbuchungen direkt im Widget",
            text = "Legen Sie häufige Ausgaben wie Bäcker, Kantine oder Tanken als Vorlage an – bis zu 3 davon erscheinen automatisch als Direkt-Tasten im Startbildschirm-Widget.",
            linkedArticleId = "beta_quick_templates_guide"
        ),
        QuickTip(
            id = "tip_20",
            title = "Automatisches Ordner-Backup mit Rotation",
            text = "Wählen Sie unter Beta-Features einen eigenen Sicherungsordner – EasyLife2 erstellt dort automatisch saubere Datenbank-Backups und behält auf Wunsch die letzten 3, 5 oder 10 Sicherungen.",
            linkedArticleId = "beta_auto_backup_alerts_guide"
        )
    )

    val allArticles: List<HelpArticle> = listOf(
        // ============================================================
        // 0. TIPPS, TRICKS & ERSTE SCHRITTE (10 Karten)
        // ============================================================
        HelpArticle(
            id = "tip_first_steps",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Erste Schritte: EasyLife in 3 Minuten einrichten",
            summary = "Wenn Sie EasyLife zum ersten Mal öffnen, reichen vier kleine Schritte, damit Kontostand, Bilanz und Budgets von Anfang an exakt stimmen.",
            steps = listOf(
                "Prüfen Sie zuerst auf der Startseite Ihre Buchungen – falls Sie bereits eine Sicherungsdatei haben, spielen Sie diese unter Optionen → 'Datenbank-Backup importieren' ein.",
                "Legen Sie über das '+'-Symbol Ihre wichtigsten regelmäßigen Posten (z. B. Gehalt und Miete) als Dauerauftrag an.",
                "Öffnen Sie unten 'Bilanz' und weisen Sie im Bilanzprofil jedem Zweck den passenden Eimer (Konto, Bar, Briefumschlag oder Ignorieren) zu.",
                "Setzen Sie sich zum Schluss über das Werkzeug-Symbol auf der Startseite ein erstes Monats-Budget (z. B. für Einkäufe)."
            ),
            gestureTip = "Tipp zur Bedienung: Sie können alle Einstellungen später jederzeit problemlos ändern – nichts ist endgültig festgelegt.",
            example = "Nach nur 3 Minuten Einrichtung sehen Sie beim Start immer direkt Ihren aktuellen Monatsstand, wie viel Monats-Budget noch übrig ist und wie sich Ihre Ausgaben verteilen.",
            navigationPath = "Startseite → '+'-Knopf → Bilanz → Optionen",
            targetRoute = "home",
            targetButtonLabel = "Jetzt auf der Startseite starten",
            keywords = listOf(
                "erste schritte", "start", "einrichten", "anfänger", "einsteiger", "beginnen",
                "checkliste", "neu hier", "tipps", "tricks", "anleitung", "loslegen"
            ),
            demoType = HelpDemoType.TIP_FIRST_STEPS_CHECKLIST
        ),
        HelpArticle(
            id = "tip_monthly_routine",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Monatsabschluss-Routine: In 2 Minuten alles im Griff",
            summary = "Mit einer kurzen Gewohnheit am Monatsende behalten Sie dauerhaft die volle Kontrolle über Ihre Finanzen und schützen Ihre Daten zuverlässig vor Verlust.",
            steps = listOf(
                "Öffnen Sie am Monatsletzten den Bereich 'Bilanz' und prüfen Sie Ihr Monats-Restgeld (Rest Konto + Rest Bar).",
                "Wechseln Sie kurz zu 'Vergleich', um den abgeschlossenen Monat mit dem Vormonat zu vergleichen und Ausreißer per Tipp auf die Kategorie zu entdecken.",
                "Tippen Sie unter 'Optionen' einmal auf 'Backup exportieren' (oder 'Backup teilen'), damit der neue Monat sicher gesichert ist.",
                "Wechseln Sie wieder zur Startseite – ab dem 1. des neuen Monats startet EasyLife automatisch frisch im neuen Monat."
            ),
            gestureTip = "Tipp zur Bedienung: In den Einstellungen zeigt EasyLife Ihnen automatisch das Datum Ihres letzten Backups sowie das nächste empfohlene Sicherungsdatum an.",
            example = "Jeden 1. im Monat kurz Bilanz prüfen, 1x Backup speichern – in unter 2 Minuten wissen Sie genau, was übrig blieb, und haben eine frische Sicherung.",
            navigationPath = "Bilanz → Vergleich → Optionen (Datensicherung)",
            targetRoute = "balance",
            targetButtonLabel = "Monatsbilanz prüfen",
            keywords = listOf(
                "monatsabschluss", "routine", "monatsende", "überblick", "tipps", "gewohnheit",
                "monatswechsel", "sparen", "kontrolle", "finanzen prüfen"
            ),
            demoType = HelpDemoType.TIP_MONTHLY_ROUTINE
        ),
        HelpArticle(
            id = "tip_envelope_method",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Umschlag-Methode (Briefumschlag) clever zum Sparen nutzen",
            summary = "Viele Menschen legen Geld für Urlaub, Geschenke oder Reparaturen in eigene Umschläge beiseite. EasyLife bildet genau dieses Briefumschlag-Prinzip ab und hält dieses Geld bewusst getrennt vom alltäglichen Kontostand.",
            steps = listOf(
                "Legen Sie bei Bedarf einen passenden Zweck an (z. B. 'Urlaubskasse' oder 'Notgroschen').",
                "Schalten Sie beim Erstellen einer Buchung den Schalter 'Briefumschlag' ein – die Buchung erhält ein kleines Brief-Symbol.",
                "Ordnen Sie den Zweck im Bilanzprofil den Eimern 'Einnahmen Briefumschlag' bzw. 'Ausgaben Briefumschlag' zu.",
                "Auf der Startseite bleibt Ihr normaler Kontostand unverfälscht; ein kurzer Tipp auf die Stand-Karte klappt jederzeit Ihr angespartes Briefumschlag-Guthaben auf."
            ),
            gestureTip = "Tipp zur Bedienung: Über den Konten-Filter im Werkzeug-Menü der Startseite können Sie sich auch ausschließlich alle Briefumschlag-Buchungen anzeigen lassen.",
            example = "Sie legen jeden Monat 100 € als Dauerauftrag in Ihren Urlaubs-Briefumschlag: Ihr Alltagskonto zeigt nur das wirklich verfügbare Geld, während Ihr Urlaubsgeld separat sichtbar mitwächst.",
            navigationPath = "Startseite → '+'-Knopf → Schalter 'Briefumschlag' (Stand: Stand-Karte antippen)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "briefumschlag", "umschlag-methode", "sparen", "urlaubskasse", "notgroschen",
                "rücklage", "getrennt", "sparziele", "tipps", "geld zurücklegen"
            ),
            demoType = HelpDemoType.TIP_ENVELOPE_METHOD
        ),
        HelpArticle(
            id = "tip_troubleshoot_balance",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Fehlerhilfe: Warum stimmt meine Bilanz nicht?",
            summary = "Wenn eine Summe in der Bilanz anders aussieht als erwartet, liegt das fast immer an einem von vier schnell prüfbaren Punkten. Mit dieser Checkliste finden Sie die Ursache in Sekunden.",
            steps = listOf(
                "Prüfen Sie in der Bilanz oben, ob eine gelbe Warnung 'Nicht zugeordnete Zwecke' erscheint – neue Zwecke zählen erst mit, wenn sie einem der 7 Eimer zugewiesen sind.",
                "Prüfen Sie, ob oben rechts das richtige Bilanzprofil ('P1' / 'P2') und der richtige Zeitraum (Monat vs. Ganzes Jahr) ausgewählt sind.",
                "Kontrollieren Sie bei internen Umbuchungen (z. B. Bargeldabhebung), ob diese im Bilanzprofil auf 'Ignorieren' stehen, damit sie nicht doppelt als Ausgabe zählen.",
                "Öffnen Sie eine fehlende Einzelbuchung auf der Startseite und prüfen Sie, ob der Schalter 'In Bilanz anzeigen' eingeschaltet ist."
            ),
            gestureTip = "Tipp zur Bedienung: Tippen Sie in der Bilanz direkt auf einen Zweck, um sofort zu sehen, welche Einzelbuchungen in genau dieser Summe stecken.",
            example = "Ihre Ausgaben erscheinen 200 € zu hoch: Ein Blick ins Bilanzprofil zeigt, dass 'Bargeldabhebung' noch in 'Ausgaben Konto' statt in 'Ignorieren' lag – nach einem Tipp stimmt die Bilanz sofort.",
            navigationPath = "Bilanz → Warnhinweis / Profil-Knopf (P1/P2) / Regler-Symbol",
            targetRoute = "balance",
            targetButtonLabel = "Bilanz jetzt prüfen",
            keywords = listOf(
                "fehlerhilfe", "stimmt nicht", "falsch", "bilanz falsch", "abweichung", "hilfe",
                "problem", "fehlt", "doppelt", "warum", "lösung", "checkliste", "fehler"
            ),
            demoType = HelpDemoType.TIP_TROUBLESHOOT_BALANCE
        ),
        HelpArticle(
            id = "tip_plan_future_costs",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Zukünftige Fixkosten & Jahresrechnungen vorausschauend planen",
            summary = "Große jährliche Rechnungen (KFZ-Versicherung, Steuern, Jahresbeiträge) überraschen viele erst bei der Abbuchung. Wenn Sie sie als Daueraufträge anlegen, können Sie Ihren Kontostand schon Monate im Voraus prüfen.",
            steps = listOf(
                "Tragen Sie bekannte kommende Ausgaben (z. B. Versicherung im Januar oder Rundfunkbeitrag vierteljährlich) als Dauerauftrag ein.",
                "Gehen Sie auf die Startseite und tippen Sie in der Stand-Karte auf das kleine Kalender-Symbol neben 'Stand bis heute'.",
                "Wählen Sie ein zukünftiges Datum (z. B. Ende des Quartals oder Jahresende) aus.",
                "EasyLife berechnet sofort Ihren voraussichtlichen Kontostand inklusive aller bis dahin geplanten Daueraufträge."
            ),
            gestureTip = "Tipp zur Bedienung: Nach der Vorschau tippen Sie einfach auf 'Heute' in der Stand-Karte, um sofort wieder Ihren heutigen echten Kontostand zu sehen.",
            example = "Im Januar stehen 420 € KFZ-Versicherung an: Sie stellen den Stichtag kurz auf den 31.01. und sehen sofort, ob Ihr aktuelles Polster ausreicht.",
            navigationPath = "Startseite → '+' (Dauerauftrag) → Stand-Karte → Kalender-Symbol",
            targetRoute = "home",
            targetButtonLabel = "Stichtag ausprobieren",
            keywords = listOf(
                "fixkosten", "planen", "zukunft", "vorausschau", "jahresrechnung", "versicherung",
                "engpass", "stichtag", "prognose", "tipps", "vorausplanen"
            ),
            demoType = HelpDemoType.TIP_PLAN_FUTURE_COSTS
        ),
        HelpArticle(
            id = "tip_backup_golden_rule",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Die goldene Datensicherungs-Regel (Handywechsel & Schutz)",
            summary = "Da EasyLife komplett offline und privat ohne fremde Server arbeitet, ist eine gelegentliche Sicherung Ihre beste Lebensversicherung für jahrelang gesammelte Finanzdaten.",
            steps = listOf(
                "Sichern Sie Ihre Datenbank mindestens einmal im Monat – am besten direkt nach dem Monatsabschluss – sowie immer vor größeren Aufräumaktionen.",
                "Nutzen Sie ab und zu 'Backup teilen', um eine Kopie außerhalb des Handys abzulegen (z. B. auf dem Computer, einem USB-Stick oder in Ihrem persönlichen Cloud-Ordner).",
                "Wenn Sie eine ältere Sicherung wiederfinden, nutzen Sie zuerst 'Backup einsehen', um Datum und Buchungsanzahl risikofrei zu prüfen.",
                "Löschen Sie das alte Handy erst, wenn Sie die Sicherung auf dem neuen Handy importiert und kurz die Startseite geprüft haben."
            ),
            gestureTip = "Tipp zur Bedienung: Der Dateiname enthält automatisch das aktuelle Datum (z. B. EasyLife-Backup-28.12.2026.db), sodass Sie verschiedene Stände leicht unterscheiden können.",
            example = "Ihr Handy geht plötzlich kaputt: Dank Ihrer monatlichen Sicherung im Cloud-Ordner sind alle Buchungen der letzten Jahre auf dem neuen Gerät in 30 Sekunden wieder komplett da.",
            navigationPath = "Unten 'Optionen' → Datensicherung & Import",
            targetRoute = "settings",
            targetButtonLabel = "Zur Datensicherung",
            keywords = listOf(
                "datensicherheit", "handywechsel", "neues handy", "kaputt", "sichern", "backup regel",
                "goldene regel", "cloud", "privat", "offline", "tipps", "schutz"
            ),
            demoType = HelpDemoType.TIP_BACKUP_GOLDEN_RULE
        ),
        HelpArticle(
            id = "tip_floating_menu_guide",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Die untere schwebende Menüleiste richtig nutzen",
            summary = "Über die schwebende Leiste am unteren Bildschirmrand wechseln Sie jederzeit mit einem Tipp zwischen den 5 Hauptbereichen der App. Der aktive Bereich hebt sich farbig hervor und zeigt seinen Namen an.",
            steps = listOf(
                "Haus-Symbol (Home): Ihre Startseite mit Kontostand, Datum, wischbaren Budgets und Buchungsliste.",
                "Säulen-Symbol (Bilanz): Ihre Monats- und Jahresauswertung nach Konto, Bar und Briefumschlag inkl. PDF.",
                "Pfeil-Symbol (Vergleich): Stellt zwei Zeiträume gegenüber und lässt Sie bis zu den Einzelbuchungen aufklappen.",
                "Papierkorb & Zahnrad (Optionen): Gelöschte Buchungen wiederherstellen sowie Einstellungen, Farben, Datensicherung und diese Anleitung."
            ),
            gestureTip = "Tipp zur Bedienung: Die Buchungsliste läuft modern unter der schwebenden Menüleiste hindurch – scrollen Sie ganz nach unten, hebt sich das letzte Element vollständig über die Leiste und lässt sich bequem antippen.",
            example = "Sie möchten schnell von Ihrer Monatsliste in den Vergleich wechseln: Ein einzelner Tipp auf das Doppelpfeil-Symbol unten in der Mitte genügt.",
            navigationPath = "Schwebende Menüleiste am unteren Bildschirmrand (auf allen Hauptseiten sichtbar)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "menüleiste", "unten", "navigation", "symbole", "icons", "tabs", "wechseln",
                "scrollen", "letzter eintrag", "bedienung", "erklärung symbole"
            ),
            demoType = HelpDemoType.TIP_FLOATING_MENU_GUIDE
        ),
        HelpArticle(
            id = "tip_combo_search_calc",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Profi-Trick: Quersuche + Summenrechner kombinieren",
            summary = "Sie möchten wissen, wie viel Sie über das ganze Jahr hinweg für ein bestimmtes Stichwort in den Notizen (z. B. 'Geburtstag', 'Urlaub Italien' oder einen bestimmten Laden) ausgegeben haben? Kombinieren Sie einfach Quersuche und Summenrechner!",
            steps = listOf(
                "Tippen Sie auf der Startseite auf das Lupen-Symbol, öffnen Sie das Filter-Symbol im Suchfeld und schalten Sie 'Quersuche' ein.",
                "Geben Sie Ihr Stichwort ein (z. B. 'Urlaub' oder 'Tierarzt') – nun erscheinen alle passenden Buchungen aus allen Monaten und Jahren untereinander.",
                "Öffnen Sie oben rechts das Werkzeug-Symbol und wählen Sie 'Summenrechner aktivieren'.",
                "Tippen Sie bei allen relevanten Treffern auf das grüne '+' – oben sehen Sie sofort die exakte Gesamtsumme über alle Jahre hinweg."
            ),
            gestureTip = "Tipp zur Bedienung: Vergessen Sie danach nicht, das Suchfeld wieder zu leeren und den Summenrechner über das Werkzeug-Menü auszublenden.",
            example = "Sie möchten nach dem Sommerurlaub wissen, was alle Ausgaben mit der Notiz 'Italien' zusammen gekostet haben: Quersuche 'Italien' + Summenrechner → Gesamtsumme in 10 Sekunden.",
            navigationPath = "Startseite → Lupe (Quersuche) + Werkzeug-Symbol (Summenrechner)",
            targetRoute = "home",
            targetButtonLabel = "Auf Startseite ausprobieren",
            keywords = listOf(
                "profi-trick", "trick", "kombination", "quersuche", "summenrechner", "notiz auswerten",
                "urlaubskosten", "zusammenrechnen", "jahressumme", "stichwort", "tipps"
            ),
            demoType = HelpDemoType.TIP_COMBO_SEARCH_CALC
        ),
        HelpArticle(
            id = "tip_hide_single_from_balance",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Einzelne Buchung aus der Bilanz ausblenden (Durchlaufposten)",
            summary = "Manchmal bezahlen Sie etwas für Freunde mit und bekommen das Geld bar zurück, oder Sie buchen eine Kaution. Damit solche einmaligen Durchlaufposten Ihre normale Monatsbilanz nicht verzerren, können Sie jede Buchung einzeln aus der Bilanz ausblenden.",
            steps = listOf(
                "Tippen Sie auf der Startseite die gewünschte Buchung an (oder legen Sie über '+' eine neue an).",
                "Scrollen Sie im Eingabefenster nach unten zum Schalter 'In Bilanz anzeigen'.",
                "Schalten Sie diesen Schalter aus und tippen Sie auf 'Speichern'.",
                "Die Buchung bleibt weiterhin korrekt in Ihrem Kontostand auf der Startseite, taucht aber weder in der Bilanz noch im Vergleich auf."
            ),
            gestureTip = "Tipp zur Bedienung: Wenn Sie in den Einstellungen 'Mehr Details bei Transaktionen' einschalten, sehen Sie direkt an jeder Buchung 'In Bilanz: Ja / Nein'.",
            example = "Sie legen 120 € Konzerttickets für 3 Freunde aus: Schalten Sie bei dieser Buchung 'In Bilanz anzeigen' aus – Ihr Kontostand stimmt weiterhin, aber Ihre persönlichen Freizeit-Ausgaben bleiben unverfälscht.",
            navigationPath = "Startseite → Buchung antippen → Schalter 'In Bilanz anzeigen'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "in bilanz anzeigen", "ausblenden", "durchlaufposten", "ausgelegt", "kaution",
                "freunde", "bilanz ausblenden", "verstecken", "nicht zählen", "tipps"
            ),
            demoType = HelpDemoType.TIP_HIDE_SINGLE_FROM_BALANCE
        ),
        HelpArticle(
            id = "tip_multi_profiles_switch",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Mehrere Bilanzprofile clever für verschiedene Blickwinkel nutzen",
            summary = "Sie müssen sich nicht auf eine einzige Auswertung festlegen: Mit mehreren Bilanzprofilen betrachten Sie dieselben Buchungen blitzschnell aus verschiedenen Blickwinkeln – zum Beispiel einmal komplett und einmal nur Ihre frei beeinflussbaren Alltagskosten.",
            steps = listOf(
                "Öffnen Sie unten 'Bilanz' und tippen Sie oben rechts auf das Regler-Symbol (oder Optionen → 'Bilanzprofile verwalten').",
                "Tippen Sie unten rechts auf '+', um ein zweites Bilanzprofil anzulegen.",
                "Lassen Sie in Profil 1 alle Zwecke normal zugeordnet. Setzen Sie in Profil 2 feste Posten wie 'Miete', 'Strom' oder 'Gehalt' auf 'Ignorieren'.",
                "Auf der Bilanz- und Vergleichs-Seite schalten Sie oben rechts über 'P1 / P2' mit einem Tipp zwischen beiden Sichten hin und her."
            ),
            gestureTip = "Tipp zur Bedienung: Ihre Buchungen selbst werden dabei niemals verändert – ein Bilanzprofil steuert nur, wie die Zahlen zusammengerechnet werden.",
            example = "Mit Profil 1 sehen Sie Ihr gesamtes Monats-Restgeld inkl. Gehalt & Miete; mit Profil 2 prüfen Sie auf einen Blick, wie viel Sie nur für Freizeit, Essen und Shopping ausgegeben haben.",
            navigationPath = "Bilanz oder Vergleich → Profil-Knopf oben rechts ('P1 / P2') → Profil wählen",
            targetRoute = "manage_categories_profiles?tab=1",
            targetButtonLabel = "Bilanzprofile verwalten",
            keywords = listOf(
                "mehrere bilanzprofile", "profil wechseln", "p1", "p2", "fixkosten ausblenden",
                "variable ausgaben", "blickwinkel", "auswertung", "tipps", "tricks"
            ),
            demoType = HelpDemoType.TIP_MULTI_PROFILES_SWITCH
        ),
        HelpArticle(
            id = "tip_hidden_features_and_expandables",
            category = HelpCategory.TIPS_AND_WORKFLOWS,
            title = "Versteckte Funktionen & aufklappbare Bereiche auf einen Blick",
            summary = "Damit Ihre Startseite und alle Fenster schön übersichtlich bleiben, sind viele praktische Werkzeuge standardmäßig eingeklappt oder direkt hinter einer Karte versteckt. Mit einem kurzen Tipp klappen Sie genau das auf, was Sie gerade brauchen.",
            steps = listOf(
                "Startseite aufklappen: Tippen Sie auf die Stand-Karte für Ihren versteckten Briefumschlag-Stand, auf die kompakte Leiste direkt darunter für Datums-Auswahl und wischbare Budgets, auf das Lupen-Symbol oben rechts für die Suche (inkl. Lesezeichen zum Merken von Suchbegriffen) und auf das Regler-Symbol oben rechts für Konto-Filter, Gruppierung, Summenrechner und Budget-Verwaltung.",
                "Split-Bon-Prüfung aufklappen: Im Bon-Fenster bleibt die Artikelliste standardmäßig eingeklappt ('Artikel anzeigen & anpassen') und 'Alle Artikel in Notizen übernehmen' ausgeschaltet. Klappen Sie die Liste bei Bedarf auf, tippen Sie auf Artikelnamen zum Bearbeiten, fügen Sie fehlende Artikel per '+ Artikel' hinzu (inkl. Differenz-Vorschlag) oder klappen Sie ganz unten 'Erkannten Text anzeigen' auf.",
                "Bilanz, Vergleich & Zwecke: In der Bilanz klappt ein Tipp auf den Monatsnamen die Datumszeile auf (Jahre laufen überall aufsteigend von links nach rechts). Im Vergleich öffnen zwei Tipps nacheinander zuerst die Zwecke einer Kategorie und dann alle Einzelbuchungen. In der Zwecke-Liste schützt der Schalter 'Verwalten' das Bearbeiten und Löschen."
            ),
            gestureTip = "Tipp zur Bedienung: Achten Sie in der ganzen App auf kleine Pfeil-Symbole nach unten oder oben – überall dort lässt sich ein Bereich platzsparend auf- und wieder zuklappen.",
            example = "Sie möchten auf der Startseite schnell mehr Buchungen sehen: Lassen Sie Zeitraum & Budget sowie die Suche einfach eingeklappt. Sobald Sie den Monat wechseln oder Ihr Monats-Limit prüfen wollen, genügt ein einziger Tipp auf die kompakte Leiste unter dem Kontostand.",
            navigationPath = "Startseite, Split-Bon-Fenster, Bilanz & Vergleich (überall an den kleinen Aufklapp-Pfeilen)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "versteckt", "versteckte funktionen", "aufklappen", "ausklappbar", "einklappen",
                "zuklappen", "übersichtlich", "platz sparen", "startseite", "briefumschlag",
                "zeitraum", "budget", "artikelliste", "fehlender artikel", "rohtext", "lupe",
                "werkzeuge", "sicherheitsschalter", "tipps", "tricks", "geheimtipp"
            ),
            demoType = HelpDemoType.TIP_HIDDEN_FEATURES_EXPANDABLES
        ),

        // ============================================================
        // 1. STARTSEITE & ÜBERBLICK (4 Karten)
        // ============================================================
        HelpArticle(
            id = "home_saldo_envelope",
            category = HelpCategory.HOME_OVERVIEW,
            title = "Kontostand & Briefumschlag anzeigen",
            summary = "Ganz oben auf der Startseite sehen Sie sofort Ihren aktuellen Kontostand. Wenn Sie zusätzlich Geld im Briefumschlag (z. B. Spar- oder Bargeld-Umschlag) verwalten, lässt sich dessen Stand direkt darunter ausklappen.",
            steps = listOf(
                "Öffnen Sie unten links den Bereich 'Home' (Startseite).",
                "Sehen Sie ganz oben in der großen Stand-Karte Ihren aktuellen Hauptkontostand.",
                "Tippen Sie einmal direkt auf die Stand-Karte, um darunter den Stand des Briefumschlages ein- oder wieder auszublenden."
            ),
            gestureTip = "Tipp zur Bedienung: Die gesamte Stand-Karte ist antippbar – ein kurzes Tippen klappt den Briefumschlag-Stand sanft auf und wieder zu.",
            example = "Sie möchten vor dem Einkaufen kurz prüfen, wie viel Geld auf Ihrem Konto liegt und wie viel noch in Ihrem Urlaubs-Briefumschlag ist: Ein einzelner Tipp auf die Stand-Karte zeigt beides untereinander an.",
            navigationPath = "Startseite → Stand-Karte ganz oben antippen",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "stand", "kontostand", "saldo", "briefumschlag", "hauptkonto", "guthaben",
                "ausklappen", "aufklappen", "startseite", "home", "geld", "überblick"
            ),
            demoType = HelpDemoType.HOME_SALDO_ENVELOPE
        ),
        HelpArticle(
            id = "home_saldo_stichtag",
            category = HelpCategory.HOME_OVERVIEW,
            title = "Stichtag für den Kontostand ändern",
            summary = "Standardmäßig rechnet EasyLife Ihren Kontostand bis zum heutigen Tag aus. Sie können den Stichtag jedoch auf jedes beliebige frühere oder zukünftige Datum umstellen, um Ihren Kontostand zu einem bestimmten Tag zu prüfen.",
            steps = listOf(
                "Tippen Sie in der Stand-Karte oben auf 'Stand bis heute' oder auf das kleine Kalender-Symbol direkt daneben.",
                "Wählen Sie im Kalender das gewünschte Datum aus und bestätigen Sie mit 'Übernehmen'.",
                "Um wieder zum heutigen Tag zurückzukehren, tippen Sie einfach auf das farbige Wort 'Heute' neben dem Datum."
            ),
            gestureTip = "Tipp zur Bedienung: Sobald ein eigener Stichtag aktiv ist, erscheint direkt daneben der Schnell-Knopf 'Heute', mit dem Sie mit einem Tipp zurückspringen.",
            example = "Sie möchten wissen, wie viel Geld nach den kommenden Abbuchungen am 31. des Monats noch auf dem Konto sein wird: Wählen Sie den Monatsletzten als Stichtag und lesen Sie den voraussichtlichen Stand sofort ab.",
            navigationPath = "Startseite → Stand-Karte → Kalender-Symbol neben 'Stand bis heute'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "stichtag", "datum ändern", "kontostand datum", "stand bis heute", "kalender",
                "zukunft", "vergangenheit", "heute", "saldo datum"
            ),
            demoType = HelpDemoType.HOME_SALDO_STICHTAG
        ),
        HelpArticle(
            id = "home_period_switch",
            category = HelpCategory.HOME_OVERVIEW,
            title = "Monat & Jahr wechseln (Zeitraum wählen)",
            summary = "Beim Öffnen zeigt EasyLife immer automatisch den aktuellen Monat, damit Sie sofort Ihre neuesten Buchungen sehen. Die Zeitraum- und Budget-Leiste unter der Stand-Karte ist standardmäßig platzsparend eingeklappt und lässt sich mit einem Tipp aufklappen.",
            steps = listOf(
                "Tippen Sie unterhalb der Stand-Karte auf die kompakte Leiste (z. B. 'Dez 2026'), um die Datums-Steuerung und die Budget-Karte daneben aufzuklappen.",
                "Nutzen Sie links den linken Pfeil (<) für den Vormonat oder den rechten Pfeil (>) für den nächsten Monat – oder tippen Sie auf den Monatsnamen in der Mitte für die vollständige Jahres- und Monatsauswahl.",
                "Wählen Sie dort oben ein Jahr (die Jahre laufen übersichtlich von links nach rechts aufsteigend und springen automatisch zum aktuellen Jahr) und darunter einen Monat, das ganze Jahr oder 'Alle Zeiträume'.",
                "Falls Sie in einem anderen Monat sind, bringt Sie der kleine Knopf 'Heute' (sowohl eingeklappt als auch ausgeklappt) sofort in den aktuellen Monat zurück."
            ),
            gestureTip = "Tipp zur Bedienung: In der Jahreszeile liegen ältere Jahre links und neuere Jahre rechts. Wischen Sie seitlich nach links oder rechts, um schnell durch alle Jahre zu blättern – und tippen Sie die Leiste oben wieder an, um sie für mehr Listenplatz einzuklappen.",
            example = "Sie suchen eine Buchung aus dem Sommer letzten Jahres: Tippen Sie auf die kompakte Leiste unter dem Kontostand, öffnen Sie die Jahresauswahl, wählen Sie links das Vorjahr und tippen Sie auf 'Jul' – fertig.",
            navigationPath = "Startseite → Ausklappbare Leiste (Dez 2026) direkt unter dem Kontostand",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "monat wechseln", "jahr wechseln", "zeitraum", "monat", "jahr", "blättern",
                "alle zeiträume", "heute", "aktueller monat", "kalender", "datum wählen", "wischen",
                "aufklappen", "ausklappbar", "einklappen", "links nach rechts", "aufsteigend"
            ),
            demoType = HelpDemoType.HOME_PERIOD_SWITCH
        ),
        HelpArticle(
            id = "home_budget_swipe",
            category = HelpCategory.HOME_OVERVIEW,
            title = "Wischbare Budgets & Monats-Limit nutzen",
            summary = "Budgets helfen Ihnen, Ihre monatlichen Ausgaben im Blick zu behalten. Bereits in der eingeklappten Leiste unter dem Kontostand sehen Sie Ihren aktuellen Budget-Stand in Prozent – nach dem Aufklappen erscheinen die farbigen Budget-Balken direkt neben dem Datum.",
            steps = listOf(
                "Tippen Sie unter der Stand-Karte auf die kompakte Datums- und Budget-Leiste, um rechts neben dem Zeitraum Ihre wischbare Budget-Karte aufzuklappen (Grün = entspannt, Orange = fast voll, Rot = überschritten).",
                "Öffnen Sie die Budget-Verwaltung durch Antippen der Budget-Karte (oder über das Werkzeug-Menü oben rechts → 'Budgets verwalten') und tippen Sie unten auf '+ Budget', um ein Monats- oder Zweck-Budget anzulegen.",
                "Haben Sie mehrere Budgets angelegt, wischen Sie im ausgeklappten Bereich mit dem Finger einfach nach links oder rechts über die Budget-Karte, um zwischen allen Budgets zu wechseln."
            ),
            gestureTip = "Tipp zur Bedienung: Wenn mehrere Budgets existieren, sehen Sie eingeklappt ein '+1' neben der Prozentzahl und ausgeklappt kleine Punkte unter dem Balken. Wischen Sie seitlich über die Budget-Karte, um zwischen allen Budgets zu blättern.",
            example = "Sie legen über '+ Budget' ein 'Monat'-Budget von 700 € (ohne 'Miete') und ein Budget 'Einkaufen' über 350 € an. Im Alltag sehen Sie den Prozentwert platzsparend in der kompakten Zeile und klappen bei Bedarf die Details auf.",
            navigationPath = "Startseite → Ausklappbare Datums- & Budget-Leiste (oder Werkzeug-Symbol → Budgets verwalten)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "budget", "budgets", "wischen", "seitlich wischen", "limit", "ausgabenlimit",
                "monatsbudget", "fortschrittsbalken", "balken", "restbetrag", "überzogen",
                "ausschließen", "aufklappen", "ausklappbar", "einklappen", "neues budget"
            ),
            demoType = HelpDemoType.HOME_BUDGET_SWIPE
        ),

        // ============================================================
        // 2. BUCHUNGEN & ZWECKE (4 Karten)
        // ============================================================
        HelpArticle(
            id = "booking_create_single",
            category = HelpCategory.BOOKINGS_REASONS,
            title = "Neue Einnahme oder Ausgabe eintragen",
            summary = "Jede einzelne Einnahme oder Ausgabe tragen Sie über das runde Plus-Symbol unten rechts ein. EasyLife erkennt anhand des gewählten Zwecks automatisch, ob es sich um eine Einnahme (+) oder Ausgabe (−) handelt.",
            steps = listOf(
                "Tippen Sie auf der Startseite unten rechts auf den runden '+'-Knopf.",
                "Geben Sie den Betrag ein und wählen Sie aus der Auswahlliste den passenden Zweck (z. B. 'Einkauf' oder 'Gehalt').",
                "Prüfen Sie das Datum, tragen Sie bei Bedarf eine kurze Notiz ein und schalten Sie optional 'Briefumschlag' oder 'In Bilanz anzeigen' um.",
                "Tippen Sie unten auf 'Speichern' – die Buchung erscheint sofort in Ihrer Liste."
            ),
            gestureTip = "Tipp zur Bedienung: Um eine bereits vorhandene Buchung später zu ändern, tippen Sie sie einfach in der Startseiten-Liste kurz an.",
            example = "Sie haben für 18,50 € getankt: Tippen Sie auf '+', geben Sie 18,50 ein, wählen Sie 'Tanken', schreiben Sie optional 'Vollgetankt' in die Notiz und tippen Sie auf 'Speichern'.",
            navigationPath = "Startseite → Runder '+'-Knopf unten rechts",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "buchung", "eintragen", "hinzufügen", "erstellen", "einzelbuchung", "ausgabe",
                "einnahme", "betrag", "notiz", "plus", "speichern", "bearbeiten", "transaktion"
            ),
            demoType = HelpDemoType.BOOKING_CREATE_SINGLE
        ),
        HelpArticle(
            id = "booking_receipt_scanner",
            category = HelpCategory.BOOKINGS_REASONS,
            title = "Split-Kassenzettel-Scanner: Bons aufteilen, Fehler finden & Regeln pflegen",
            summary = "Scannen Sie Papierbons per Kamera, laden Sie Bilder oder PDF-Kassenbons aus Ihrer Galerie bzw. Ihren Dateien – oder senden Sie digitale Bons (z. B. aus der Kaufland-App) über 'Teilen → EasyLife2'. Der echte Bon-Endbetrag steht direkt bearbeitbar oben; unsichere (gelb) oder problematische (rot) Artikel werden in der Liste farbig hervorgehoben, damit Sie Erkennungsfehler sofort finden.",
            steps = listOf(
                "Weg 1 (in EasyLife2): Tippen Sie auf der Startseite auf '+' → oben auf 'Kassenzettel scannen' und wählen Sie 'Foto aufnehmen', 'Aus Galerie wählen' oder 'PDF oder Datei wählen'. Weg 2 (andere App, z. B. Kaufland): Tippen Sie dort auf 'Teilen' → 'EasyLife2'.",
                "Im Split-Bon-Fenster steht oben der Haupt-Zweck (inkl. automatischer Händler-Regeln z. B. Deutsche Post → Sonstiges) sowie der echte, direkt bearbeitbare Endbetrag. 'Alle Artikel in Notizen übernehmen' ist standardmäßig aus und die Artikelliste übersichtlich eingeklappt.",
                "Farbige Fehler- & Unsicherheits-Markierung: Gibt es bei der Erkennung Auffälligkeiten, erscheinen bereits am eingeklappten Listen-Kopf rote/gelbe Zähler (z. B. '1 Problem' oder '2 unsicher'). In der geöffneten Liste sind problematische Artikel rot (z. B. Ziffern-Lesefehler, Menge × Einzelpreis ≠ Zeilenpreis, Rabatt zu hoch) und unsichere bzw. automatisch bereinigte Artikel gelb hinterlegt – mit konkretem Hinweisgrund. Über den Filter 'Nur auffällige' springen Sie direkt zu diesen Zeilen; nach dem Antippen und Speichern verschwindet die Markierung automatisch.",
                "Fehlt ein Artikel? Tippen Sie in der Liste auf '+ Artikel' bzw. 'Fehlenden Artikel hinzufügen' und übernehmen Sie bei Bedarf den fehlenden Differenzbetrag mit einem Tipp. Über 'Im Formular prüfen' gehen Sie die Buchungen Schritt für Schritt durch."
            ),
            gestureTip = "Tipp zur Bedienung: Lange Kassenzettel können Sie in 2–3 Abschnitten abfotografieren ('Weiteres Foto aufnehmen') oder mehrere Bilder aus der Galerie wählen. Ein Tipp auf einen markierten Artikel öffnet sofort den Korrektur-Dialog.",
            example = "Auf einem langen Supermarkt-Bon weicht die Artikelsumme um 3,00 € ab: Am Listen-Kopf steht sofort '2 Probleme'. Sie klappen die Liste auf, tippen auf 'Nur auffällige', sehen die 2 rot markierten Kandidaten mit dem Hinweis auf einen möglichen Ziffern-Lesefehler, korrigieren den Preis mit einem Tipp – fertig.",
            navigationPath = "Startseite → '+' → 'Kassenzettel scannen' ODER aus anderer App → 'Teilen' → 'EasyLife2'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "kassenzettel", "split-bon", "bon aufteilen", "mehrere fotos", "langer bon",
                "halbieren", "abschnitte", "artikel", "fehlender artikel", "artikel hinzufügen",
                "artikel ergänzen", "artikelliste", "aufklappen", "ausklappbar", "einklappen",
                "farbig", "markiert", "unsicher", "problem", "fehler finden", "auffällige",
                "nur auffällige", "rot", "gelb", "erkennungsfehler", "korrigieren",
                "katzenstreu", "merken", "lernregel", "händler-regel", "regel bearbeiten", "neue regel",
                "in notiz", "notiz auswählen", "notizen aus", "standard",
                "warteschlange", "schrittweise prüfen", "überspringen", "zuordnung merken",
                "bon", "kassenbon", "digitaler kassenbon", "quittung", "scannen", "scanner",
                "kamera", "foto", "abfotografieren", "galerie", "pdf", "datei", "teilen",
                "andere app", "kaufland", "lidl plus", "beleg", "ocr", "texterkennung",
                "automatisch ausfüllen", "offline", "supermarkt", "rewe", "lidl", "edeka", "aldi"
            ),
            demoType = HelpDemoType.BOOKING_RECEIPT_SCANNER
        ),
        HelpArticle(
            id = "booking_zweck_safety",
            category = HelpCategory.BOOKINGS_REASONS,
            title = "Zwecke anlegen & Sicherheits-Schalter 'Verwalten'",
            summary = "Zwecke (wie 'Einkauf', 'Miete' oder 'Gehalt') ordnen Ihre Buchungen. Damit Sie in der Auswahlliste nicht aus Versehen einen Zweck löschen oder umbenennen, sind die Bearbeiten- und Löschen-Symbole hinter dem Sicherheits-Schalter 'Verwalten' geschützt.",
            steps = listOf(
                "Öffnen Sie beim Erstellen einer Buchung die Zweck-Auswahlliste.",
                "Tippen Sie ganz oben links auf '+ Neuer Zweck', vergeben Sie einen Namen und wählen Sie 'Ausgabe' oder 'Einnahme'.",
                "Möchten Sie bestehende Zwecke umbenennen oder entfernen, schalten Sie oben rechts in der Auswahlliste den Knopf 'Verwalten' ein – erst dann erscheinen die Stift- und Papierkorb-Symbole neben jedem Zweck.",
                "Alternativ verwalten Sie alle Zwecke zentral unter Optionen → 'Kategorien (Zweck) verwalten'."
            ),
            gestureTip = "Tipp zur Bedienung: Schalten Sie 'Verwalten' nach dem Ändern einfach wieder auf 'Fertig', damit Ihre Zweck-Liste sicher vor Fehltippern bleibt.",
            example = "Sie möchten den Zweck 'Supermarkt' in 'Einkauf' umbenennen: Schalten Sie in der Liste 'Verwalten' ein, tippen Sie auf den Stift neben 'Supermarkt' – EasyLife benennt automatisch alle bisherigen Buchungen mit um.",
            navigationPath = "Startseite → '+'-Knopf → Zweck-Liste → 'Neuer Zweck' / 'Verwalten' (oder Optionen → Kategorien verwalten)",
            targetRoute = "manage_categories_profiles?tab=0",
            targetButtonLabel = "Kategorien (Zweck) öffnen",
            keywords = listOf(
                "zweck", "neuer zweck", "kategorie", "verwalten", "sicherheitsschalter",
                "sicherheits-schalter", "umbenennen", "zweck löschen", "auswahlliste", "stift"
            ),
            demoType = HelpDemoType.BOOKING_ZWECK_SAFETY
        ),
        HelpArticle(
            id = "booking_complementary",
            category = HelpCategory.BOOKINGS_REASONS,
            title = "Umbuchung / Komplementärbuchung (Konto ↔ Bar ↔ Briefumschlag)",
            summary = "Wenn Sie Bargeld abheben oder Geld in einen Briefumschlag legen, geben Sie das Geld nicht aus, sondern verschieben es nur. Mit der Komplementärbuchung erstellt EasyLife automatisch beide passenden Buchungen (Minus auf der einen Seite, Plus auf der anderen).",
            steps = listOf(
                "Tippen Sie auf '+' und geben Sie Betrag, Datum sowie den ersten Zweck ein (z. B. 'Bargeldabhebung').",
                "Schalten Sie den Bereich für die zweite Buchung (Gegenbuchung / Umbuchung) ein.",
                "Wählen Sie den passenden Gegenzweck (z. B. 'Bareinzahlung' oder einen Briefumschlag-Zweck) und tippen Sie auf 'Speichern'.",
                "Wenn Sie später eine der beiden Buchungen bearbeiten oder löschen, fragt EasyLife automatisch, ob Sie beide zusammengehörigen Buchungen gemeinsam ändern möchten."
            ),
            gestureTip = "Tipp zur Bedienung: Sie müssen den Betrag nur ein einziges Mal eintippen – das passende entgegengesetzte Vorzeichen berechnet EasyLife ganz automatisch.",
            example = "Sie heben 100 € vom Bankkonto ab: EasyLife bucht gleichzeitig −100,00 € auf 'Bargeldabhebung' und +100,00 € auf 'Bareinzahlung', sodass Ihr Gesamtgeld exakt stimmt.",
            navigationPath = "Startseite → '+'-Knopf → Zweite Buchung (Umbuchung) einschalten",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "komplementärbuchung", "komplementär", "umbuchung", "abhebung", "bargeld abheben",
                "spiegelbuchung", "gegenbuchung", "zweite buchung", "briefumschlag umbuchen", "transfer"
            ),
            demoType = HelpDemoType.BOOKING_COMPLEMENTARY
        ),
        HelpArticle(
            id = "home_filters_sort_details",
            category = HelpCategory.BOOKINGS_REASONS,
            title = "Konten-Filter, Sortierung (Datum vs. Zweck) & Detailansicht",
            summary = "Über das Werkzeug-Menü oben rechts auf der Startseite können Sie die Liste auf Hauptkonto oder Briefumschlag einschränken und zwischen zeitlicher Sortierung (Datum) und thematischer Gruppierung (Zweck) wechseln. In den Einstellungen lässt sich zudem die ausführliche Detailansicht für jede Buchung einschalten.",
            steps = listOf(
                "Tippen Sie auf der Startseite ganz oben rechts auf das Regler-/Werkzeug-Symbol.",
                "Wählen Sie unter 'Konto filtern' zwischen 'Alle', 'Hauptkonto' oder 'Briefumschlag'.",
                "Tippen Sie auf 'Gruppierung: Datum', um alle Buchungen statt nach Datum übersichtlich nach Zweck zu gruppieren.",
                "Für erweiterte Angaben (Buchungs-ID, Kontoart, Serien-Details) aktivieren Sie unter Optionen → 'Erweiterte Einstellungen' den Schalter 'Mehr Details bei Transaktionen'."
            ),
            gestureTip = "Tipp zur Bedienung: Ist ein Konto-Filter oder die Zweck-Gruppierung aktiv, erscheint über der Liste ein kleines Kästchen mit '×' – ein Tipp darauf setzt die Ansicht sofort zurück.",
            example = "Sie möchten alle Buchungen dieses Monats nach Kategorien geordnet sehen statt durcheinander nach Tagen: Werkzeug-Symbol → 'Gruppierung: Datum' antippen → schon stehen alle 'Einkauf'-Buchungen ordentlich untereinander.",
            navigationPath = "Startseite → Werkzeug-Symbol oben rechts (Detailansicht: Optionen → Erweiterte Einstellungen)",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "sortierung", "gruppierung", "datum", "zweck", "kontenfilter", "hauptkonto",
                "briefumschlag filtern", "detailansicht", "mehr details", "ansicht", "ordnen"
            ),
            demoType = HelpDemoType.HOME_FILTERS_SORT_DETAILS
        ),

        // ============================================================
        // 3. DAUERAUFTRÄGE & SERIEN (4 Karten)
        // ============================================================
        HelpArticle(
            id = "recurring_create_1_356",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Dauerauftrag anlegen (1–356 Wiederholungen oder Enddatum)",
            summary = "Regelmäßige Zahlungen wie Miete, Gehalt, Strom oder Mitgliedschaften müssen Sie nur einmal eintragen. Sie wählen das passende Intervall (täglich, wöchentlich, monatlich, jährlich oder spezielle Wochentage/Monate) und entweder eine feste Anzahl von 1 bis 356 Wiederholungen oder ein konkretes Enddatum.",
            steps = listOf(
                "Tippen Sie auf der Startseite auf '+' und schalten Sie den Schalter 'Dauerauftrag / Wiederkehrend' ein.",
                "Wählen Sie das Intervall (z. B. 'Jeden Monat', 'Jede Woche' oder 'Spezielle Monate' für vierteljährliche Beiträge).",
                "Entscheiden Sie sich für eine feste Anzahl an Wiederholungen (1 bis 356) ODER schalten Sie 'Bis zu einem bestimmten Tag (Enddatum)' ein und wählen das Abschlussdatum.",
                "Tippen Sie auf 'Speichern' – alle Termine werden automatisch erstellt und mit dem kleinen Kreispfeil (↻) markiert."
            ),
            gestureTip = "Tipp zur Bedienung: Bei 'Spezielle Monate' (z. B. Rundfunkbeitrag) tippen Sie einfach die gewünschten Monate wie Jan, Apr, Jul und Okt nacheinander an.",
            example = "Ihre Haftpflichtversicherung wird jedes Vierteljahr bis Ende 2028 abgebucht: Schalten Sie 'Dauerauftrag' ein, wählen Sie 'Spezielle Monate' (Jan, Apr, Jul, Okt) und setzen Sie das Enddatum auf 31.12.2028.",
            navigationPath = "Startseite → '+'-Knopf → Schalter 'Dauerauftrag' einschalten",
            targetRoute = "add_order",
            targetButtonLabel = "Dauerauftrag anlegen",
            keywords = listOf(
                "dauerauftrag", "wiederkehrend", "abo", "miete", "gehalt", "monatlich", "wöchentlich",
                "jährlich", "356", "anzahl", "enddatum", "spezielle monate", "spezielle tage", "serie anlegen"
            ),
            demoType = HelpDemoType.RECURRING_CREATE_1_356
        ),
        HelpArticle(
            id = "recurring_edit_3modes",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Dauerauftrag bearbeiten (3 Modi & Schutz individueller Beträge)",
            summary = "Wenn Sie eine wiederkehrende Buchung antippen, können Sie genau festlegen, welche Termine geändert werden sollen. EasyLife überschreibt dabei immer nur die Felder, die Sie wirklich angepasst haben – frühere abweichende Beträge oder Notizen bleiben sicher erhalten.",
            steps = listOf(
                "Tippen Sie auf der Startseite eine Buchung mit dem Kreispfeil-Symbol (↻) an.",
                "Wählen Sie im Auswahlfenster einen der 3 Bearbeitungsmodi: 'Nur diese Buchung', 'Ganze Serie' oder 'Ab diesem Datum'.",
                "Ändern Sie nur das gewünschte Feld (z. B. neuen Betrag ab nächsten Monat) – alles Unveränderte bleibt unangetastet.",
                "Falls einzelne Termine der Serie früher gelöscht wurden, können Sie bei 'Ganze Serie' zusätzlich den Schalter zum Wiederherstellen gelöschter Termine aktivieren."
            ),
            gestureTip = "Tipp zur Bedienung: Bei einer Mieterhöhung ab Mai tippen Sie einfach auf die Mai-Buchung und wählen 'Ab diesem Datum' – Januar bis April behalten automatisch die alte Miete.",
            example = "Ihr Stromabschlag steigt ab Juli von 62 € auf 70 €: Tippen Sie auf den Juli-Eintrag → 'Ab diesem Datum bearbeiten' → Betrag auf 70 € ändern → speichern. Alle früheren Monate bleiben bei 62 €.",
            navigationPath = "Startseite → Dauerauftrag-Buchung (↻) antippen → Bearbeitungsmodus wählen",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "dauerauftrag bearbeiten", "serie bearbeiten", "ab diesem datum", "ganze serie",
                "einzeltermin", "mieterhöhung", "betrag ändern", "wiederbeleben", "dirty field", "serienmodus"
            ),
            demoType = HelpDemoType.RECURRING_EDIT_3MODES
        ),
        HelpArticle(
            id = "recurring_shift_days",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Abbuchungstag einer Serie verschieben (Zeitversatz)",
            summary = "Wird ein Dauerauftrag künftig ein paar Tage früher oder später abgebucht, können Sie alle Termine der Serie in einem Rutsch um eine beliebige Anzahl von Tagen nach vorne (−) oder hinten (+) verschieben.",
            steps = listOf(
                "Tippen Sie auf der Startseite auf eine Buchung des gewünschten Dauerauftrags.",
                "Wählen Sie im Aktionsmenü den Punkt 'Zeitversatz'.",
                "Tippen Sie eine der Schnellwahl-Tasten (−30, −14, −7, −1 oder +1, +7, +14, +30 Tage) an oder geben Sie eine eigene Tageszahl ein.",
                "Prüfen Sie in der Vorschau-Box das neue Datum und bestätigen Sie mit 'Serie versetzen'."
            ),
            gestureTip = "Tipp zur Bedienung: Die Vorschau zeigt Ihnen schon vor dem Bestätigen exakt an, auf welches neue Datum die Buchung verschoben wird.",
            example = "Ihr Handyvertrag wird ab sofort nicht mehr am 1., sondern am 15. des Monats abgebucht: Tippen Sie auf den Vertrag → 'Zeitversatz' → '+14 Tage' wählen → 'Serie versetzen'.",
            navigationPath = "Startseite → Dauerauftrag-Buchung (↻) antippen → 'Zeitversatz'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "zeitversatz", "verschieben", "tage verschieben", "abbuchungstag", "früher",
                "später", "serie versetzen", "datum verschieben", "timespane"
            ),
            demoType = HelpDemoType.RECURRING_SHIFT_DAYS
        ),
        HelpArticle(
            id = "recurring_delete_3modes",
            category = HelpCategory.RECURRING_ORDERS,
            title = "Dauerauftrag löschen (3 sichere Lösch-Optionen)",
            summary = "Wenn Sie eine wiederkehrende Buchung löschen möchten, schützt EasyLife Sie vor Versehen: Sie entscheiden genau, ob nur dieser eine Termin, alle Termine ab diesem Datum (z. B. nach Kündigung) oder die gesamte Serie in den Papierkorb wandert.",
            steps = listOf(
                "Tippen Sie auf der Startseite eine Buchung des Dauerauftrags an und öffnen Sie den Bearbeitungsmodus.",
                "Tippen Sie ganz unten auf den roten Knopf 'Löschen'.",
                "Wählen Sie eine der 3 Optionen: 'Nur diesen Termin', 'Ab diesem Datum löschen' (ideal bei Vertragskündigung) oder 'Ganze Serie löschen'.",
                "Keine Sorge: Alles landet zuerst sicher im Papierkorb und lässt sich jederzeit wiederherstellen."
            ),
            gestureTip = "Tipp zur Bedienung: Bei einer Vertragskündigung wählen Sie am besten 'Ab diesem Datum löschen' – so bleiben alle bisherigen Zahlungen in Ihrer Bilanz erhalten.",
            example = "Sie haben Ihr Fitnessstudio zum Monatsende gekündigt: Tippen Sie auf den ersten Termin im Folgemonat → 'Löschen' → 'Ab diesem Datum löschen'. Alle alten Monate bleiben korrekt gespeichert.",
            navigationPath = "Startseite → Dauerauftrag-Buchung (↻) → 'Löschen' → Lösch-Option wählen",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "dauerauftrag löschen", "serie löschen", "kündigung", "vertrag kündigen",
                "3 löschmodi", "ab diesem datum löschen", "löschen", "entfernen"
            ),
            demoType = HelpDemoType.RECURRING_DELETE_3MODES
        ),

        // ============================================================
        // 4. SUCHE & SUMMENRECHNER (3 Karten)
        // ============================================================
        HelpArticle(
            id = "search_bar_suggestions",
            category = HelpCategory.SEARCH_CALC,
            title = "Schnelle Suche & gemerkte Suchvorschläge",
            summary = "Mit der Suchleiste auf der Startseite filtern Sie Ihre Buchungen sofort beim Tippen. Wörter, nach denen Sie öfter suchen, können Sie als Schnell-Vorschläge abspeichern und später mit einem einzigen Tipp wieder aufrufen.",
            steps = listOf(
                "Tippen Sie auf der Startseite oben rechts auf das Lupen-Symbol, um das Suchfeld aufzuklappen.",
                "Tippen Sie ein beliebiges Wort oder einen Betrag ein – die Liste filtert sofort live.",
                "Tippen Sie auf das kleine Lesezeichen-Symbol im Suchfeld, um diesen Suchbegriff dauerhaft als Schnell-Vorschlag unter dem Suchfeld zu merken.",
                "Nicht mehr benötigte Vorschläge entfernen Sie einfach über das kleine '×' direkt am Vorschlag."
            ),
            gestureTip = "Tipp zur Bedienung: Ein weiterer Tipp auf das Lupen-Symbol oben rechts klappt das Suchfeld wieder platzsparend zu, sobald Sie fertig sind.",
            example = "Sie prüfen öfter Ihre Ausgaben für 'Tankstelle': Suchen Sie einmal nach 'Tankstelle' und tippen Sie auf das Lesezeichen – künftig reicht ein einziger Tipp auf den Vorschlag.",
            navigationPath = "Startseite → Lupen-Symbol oben rechts → Suchfeld & Lesezeichen-Symbol",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "suche", "suchen", "lupe", "suchfeld", "suchvorschläge", "vorschlag",
                "lesezeichen", "merken", "finden", "filtern"
            ),
            demoType = HelpDemoType.SEARCH_BAR_SUGGESTIONS
        ),
        HelpArticle(
            id = "search_quersuche",
            category = HelpCategory.SEARCH_CALC,
            title = "7-Schalter-Suche & Quersuche über alle Monate und Jahre",
            summary = "Normalerweise sucht EasyLife nur im aktuell ausgewählten Monat. Wenn Sie den Schalter 'Quersuche' einschalten, durchsucht die App gleichzeitig alle Monate und Jahre. Über die 6 weiteren Schalter bestimmen Sie zudem exakt, in welchen Feldern (Betrag, Notiz, Zweck, Datum, Buchungs-ID, Auftrags-ID) gesucht wird.",
            steps = listOf(
                "Öffnen Sie auf der Startseite über das Lupen-Symbol die Suchleiste.",
                "Tippen Sie rechts im Suchfeld auf das Filter-Symbol (die drei absteigenden Striche).",
                "Schalten Sie ganz unten 'Quersuche (alle Zeiträume)' ein und wählen Sie bei Bedarf einzelne Suchfelder (z. B. nur 'Notiz' oder 'Betrag').",
                "Tippen Sie auf 'Übernehmen' – das Filter-Symbol leuchtet nun grün und Ihre Suche findet Treffer aus allen Jahren."
            ),
            gestureTip = "Tipp zur Bedienung: Leuchtet das Filter-Symbol grün, ist mindestens ein Suchfilter oder die Quersuche aktiv. Im Filterfenster können Sie jederzeit auf 'Zurücksetzen' tippen.",
            example = "Sie möchten wissen, wann Sie zuletzt eine Waschmaschine gekauft haben, erinnern sich aber nicht an das Jahr: Schalten Sie 'Quersuche' ein, tippen Sie 'Waschmaschine' ein – EasyLife findet den Eintrag sofort über alle Jahre hinweg.",
            navigationPath = "Startseite → Lupe oben rechts → Filter-Symbol → 'Quersuche' aktivieren",
            targetRoute = "home",
            targetButtonLabel = "Suche auf Startseite öffnen",
            keywords = listOf(
                "quersuche", "querformat", "7 schalter", "suchfilter", "filter", "suchen",
                "alle jahre suchen", "alle monate", "global suchen", "notiz suchen",
                "betrag suchen", "auftrags-id", "transaktions-id"
            ),
            demoType = HelpDemoType.SEARCH_QUERSUCHE_7SWITCHES
        ),
        HelpArticle(
            id = "calculator_live_list",
            category = HelpCategory.SEARCH_CALC,
            title = "Summenrechner & Rechenliste (Buchungen zusammenrechnen)",
            summary = "Sie müssen keinen externen Taschenrechner öffnen, um mehrere Buchungen zusammenzurechnen. Der eingebaute Summenrechner addiert alle von Ihnen angetippten Buchungen live und zeigt die gesamte Rechenliste auf einen Blick.",
            steps = listOf(
                "Tippen Sie auf der Startseite oben rechts auf das Werkzeug-Symbol und wählen Sie 'Summenrechner aktivieren'.",
                "Neben jeder Buchung in Ihrer Liste erscheint nun links ein grünes '+'-Symbol – tippen Sie auf '+' bei allen Buchungen, die Sie zusammenrechnen möchten.",
                "Über der Liste sehen Sie sofort die aktuelle Rechensumme. Mit einem Tipp auf die Rechensumme öffnen Sie die vollständige Rechenliste und können einzelne Posten wieder entfernen.",
                "Mit dem Rückgängig-Pfeil entfernen Sie den zuletzt gewählten Eintrag, mit dem Besen-Symbol leeren Sie die ganze Rechnung."
            ),
            gestureTip = "Tipp zur Bedienung: Bereits ausgewählte Buchungen sind farblich leicht hervorgehoben und zeigen ein rotes '−', mit dem Sie sie wieder aus der Summe nehmen.",
            example = "Sie möchten zusammenrechnen, was Sie für eine Familienfeier bei 3 verschiedenen Geschäften ausgegeben haben: Summenrechner einschalten, die 3 Buchungen mit '+' antippen – die genaue Gesamtsumme steht sofort oben.",
            navigationPath = "Startseite → Werkzeug-Symbol oben rechts → 'Summenrechner aktivieren'",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "summenrechner", "rechner", "taschenrechner", "rechenliste", "addieren",
                "zusammenrechnen", "summe", "plus", "berechnen"
            ),
            demoType = HelpDemoType.CALCULATOR_LIVE_LIST
        ),

        // ============================================================
        // 5. BILANZ & VERGLEICH (4 Karten)
        // ============================================================
        HelpArticle(
            id = "balance_accordion_summary",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Bilanz lesen & Datumsauswahl ausklappen",
            summary = "Im Bereich 'Bilanz' sehen Sie für jeden Monat oder jedes ganze Jahr auf einen Blick, wie viel Geld auf Konto, in Bar und im Briefumschlag übrig bleibt. Oben sehen Sie Ihr Gesamt-Restgeld (Rest Konto + Rest Bar; der Briefumschlag wird bewusst getrennt angezeigt).",
            steps = listOf(
                "Tippen Sie in der unteren Menüleiste auf 'Bilanz'.",
                "Oben sehen Sie die kompakte Datumszeile (z. B. '< Dezember 2026 >'). Mit den Pfeilen blättern Sie direkt einen Monat zurück oder vor.",
                "Tippen Sie direkt auf den Monatsnamen in der Mitte, um die Datumszeile aufzuklappen und schnell ein anderes Jahr, einen bestimmten Monat oder 'Ganzes Jahr' auszuwählen.",
                "Tippen Sie in der Bilanz auf einen beliebigen Zweck, um alle einzelnen Buchungen dieses Zwecks anzusehen."
            ),
            gestureTip = "Tipp zur Bedienung: Die Datumszeile auf der Bilanz-Seite ist platzsparend eingeklappt – erst ein Tipp auf das Datum klappt die Jahres- und Monatsknöpfe aus.",
            example = "Sie möchten am Jahresende prüfen, wie viel Geld im gesamten Jahr 2026 übrig blieb: Öffnen Sie 'Bilanz', tippen Sie auf das Datum oben, wählen Sie 'Ganzes Jahr' und lesen Sie das Jahres-Restgeld ab.",
            navigationPath = "Untere Menüleiste → 'Bilanz' → Datumszeile oben antippen",
            targetRoute = "balance",
            targetButtonLabel = "Zur Bilanz",
            keywords = listOf(
                "bilanz", "ausklappen", "datumsauswahl", "restgeld", "rest konto", "rest bar",
                "briefumschlag", "monatsbilanz", "jahresbilanz", "gesamtjahr", "monat wechseln"
            ),
            demoType = HelpDemoType.BALANCE_ACCORDION_SUMMARY
        ),
        HelpArticle(
            id = "balance_7buckets_profiles",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Bilanzprofile & die 7 Eimer einrichten",
            summary = "Ein Bilanzprofil legt fest, in welchen der 7 Eimer jeder Zweck in Ihrer Auswertung gezählt wird: Ausgaben Konto, Einnahmen Konto, Barausgaben, Bareinnahmen, Ausgaben Briefumschlag, Einnahmen Briefumschlag oder Ignorieren (z. B. interne Umbuchungen).",
            steps = listOf(
                "Tippen Sie auf der Bilanz-Seite oben rechts auf das Regler-Symbol (oder unter Optionen → 'Bilanzprofile verwalten').",
                "Wählen Sie ein Profil aus oder erstellen Sie mit '+' ein neues Bilanzprofil.",
                "Tippen Sie einfach auf einen Zweck, um ihn einem der 7 Eimer zuzuweisen (z. B. 'Bargeldabhebung' in 'Ignorieren', damit Umbuchungen die Bilanz nicht verfälschen).",
                "Wenn Sie mehrere Profile angelegt haben, wechseln Sie auf der Bilanz-Seite oben rechts über 'P1 / P2' blitzschnell zwischen ihnen."
            ),
            gestureTip = "Tipp zur Bedienung: Sobald Sie einen neuen Zweck erstellen, erinnert EasyLife Sie automatisch auf der Bilanz-Seite daran, ihn einem Eimer zuzuordnen.",
            example = "Sie möchten einmal eine normale Monatsbilanz (Profil 1) und einmal eine Urlaubs-Bilanz ohne laufende Fixkosten (Profil 2): Legen Sie einfach ein zweites Profil an und setzen dort Miete & Strom auf 'Ignorieren'.",
            navigationPath = "Unten 'Bilanz' → Regler-Symbol oben rechts (oder Optionen → Bilanzprofile verwalten)",
            targetRoute = "manage_categories_profiles?tab=1",
            targetButtonLabel = "Bilanzprofile öffnen",
            keywords = listOf(
                "bilanzprofil", "bilanzprofile", "7 eimer", "eimer", "zuordnen", "ignorieren",
                "konto", "bar", "briefumschlag", "profil wechseln", "auswertung konfigurieren"
            ),
            demoType = HelpDemoType.BALANCE_7BUCKETS_PROFILES
        ),
        HelpArticle(
            id = "balance_charts_pdf",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Bilanz-Diagramme ansehen & als PDF speichern",
            summary = "Sie können Ihre Bilanz nicht nur als Tabelle lesen, sondern auch grafisch als Balkendiagramm betrachten – sowohl für den gesamten Zeitraum als auch für einen einzelnen Zweck im Monatsverlauf. Außerdem erstellen Sie mit einem Tipp ein druckfertiges PDF-Dokument.",
            steps = listOf(
                "Öffnen Sie unten 'Bilanz' und wählen Sie den gewünschten Monat oder das ganze Jahr aus.",
                "Tippen Sie oben rechts auf das Balkendiagramm-Symbol, um zwischen Tabellen- und Diagramm-Ansicht umzuschalten.",
                "Tippen Sie oben rechts auf das PDF-Symbol, wählen Sie auf Ihrem Smartphone den gewünschten Speicherort und tippen Sie auf 'Speichern'."
            ),
            gestureTip = "Tipp zur Bedienung: In der Diagramm-Ansicht können Sie oben einen einzelnen Zweck auswählen, um genau dessen Entwicklung über das Jahr hinweg zu verfolgen.",
            example = "Sie möchten Ihre Jahresbilanz ausdrucken oder an Ihren Steuerberater weitergeben: Wählen Sie 'Ganzes Jahr', tippen Sie oben rechts auf das PDF-Symbol und speichern Sie das fertige PDF auf Ihrem Gerät.",
            navigationPath = "Unten 'Bilanz' → Diagramm-Symbol oder PDF-Symbol oben rechts",
            targetRoute = "balance",
            targetButtonLabel = "Zur Bilanz",
            keywords = listOf(
                "pdf", "pdf export", "drucken", "dokument", "diagramm", "bilanz diagramm",
                "balkendiagramm", "grafik", "tabellenansicht", "speichern"
            ),
            demoType = HelpDemoType.BALANCE_CHARTS_AND_PDF
        ),
        HelpArticle(
            id = "compare_2stage_click",
            category = HelpCategory.BALANCE_COMPARE,
            title = "Vergleichs-Screen & 2-stufiges Aufklappen (Kategorie → Zweck → Buchungen)",
            summary = "Im Bereich 'Vergleich' vergleichen Sie zwei beliebige Monate oder Jahre direkt miteinander. Über zwei einfache Klicks blicken Sie von der groben Kategorie über die Prozentanteile der einzelnen Zwecke bis hinunter zu jedem einzelnen Kassenbon.",
            steps = listOf(
                "Tippen Sie unten in der Menüleiste auf 'Vergleich'. Oben tippen Sie auf 'Zeitraum 1' oder 'Zeitraum 2', um beliebige Monate oder Jahre zu wählen (der Pfeil in der Mitte kehrt die Rechenrichtung um).",
                "Stufe 1: Tippen Sie weiter unten auf eine Bilanz-Kategorie (z. B. 'Ausgaben Konto') – direkt darunter klappen horizontale Balken mit Euro-Betrag und Prozentanteil für jeden einzelnen Zweck auf.",
                "Stufe 2: Tippen Sie anschließend auf einen dieser Zwecke (z. B. 'Einkauf') – direkt darunter erscheinen alle einzelnen Buchungen dieses Zwecks mit Datum und Notiz."
            ),
            gestureTip = "Tipp zur Bedienung: Über die beiden Zeitraum-Knöpfe innerhalb der aufgeklappten Kategorie schalten Sie blitzschnell zwischen den Buchungen von Zeitraum 1 und Zeitraum 2 um.",
            example = "Im Dezember waren Ihre 'Ausgaben Konto' höher als im November: Tippen Sie auf 'Ausgaben Konto' → sehen Sie, welcher Zweck den größten Prozentbalken hat → tippen Sie darauf und prüfen Sie die Einzelbuchungen.",
            navigationPath = "Untere Menüleiste → 'Vergleich' → Kategorie antippen → Zweck antippen",
            targetRoute = "compare",
            targetButtonLabel = "Zum Vergleich",
            keywords = listOf(
                "vergleich", "vergleichen", "statistik", "2-stufig", "aufklappen", "prozent",
                "anteil", "balken", "jahresverlauf", "monatsvergleich", "jahresvergleich",
                "einzelbuchungen", "differenz", "drilldown"
            ),
            demoType = HelpDemoType.COMPARE_2STAGE_CLICK
        ),

        // ============================================================
        // 6. PAPIERKORB, HINWEISE & DATENSICHERUNG (3 Karten)
        // ============================================================
        HelpArticle(
            id = "trash_recover_or_delete",
            category = HelpCategory.TRASH_BACKUP,
            title = "Papierkorb: Gelöschtes wiederherstellen oder endgültig löschen",
            summary = "Wenn Sie versehentlich eine Buchung oder einen ganzen Dauerauftrag gelöscht haben, ist nichts verloren! Alle gelöschten Einträge warten im Papierkorb und lassen sich dort durchsuchen, mit einem Tipp zurückholen oder endgültig entfernen.",
            steps = listOf(
                "Tippen Sie in der unteren Menüleiste auf 'Papierkorb'.",
                "Nutzen Sie bei vielen Einträgen das Suchfeld ganz oben, um die gesuchte Buchung schnell zu finden.",
                "Tippen Sie rechts an einem Eintrag auf den grünen Zurückholen-Pfeil, um die Buchung (oder das ganze Dauerauftrag-Bündel) wieder auf die Startseite zurückzuholen.",
                "Möchten Sie Platz schaffen, tippen Sie auf den roten Papierkorb an einem Eintrag (oder ganz oben rechts für 'Papierkorb komplett leeren')."
            ),
            gestureTip = "Tipp zur Bedienung: Gelöschte Daueraufträge werden als ordentliches Bündel angezeigt – ein Tipp auf Wiederherstellen holt sofort alle zugehörigen Termine zurück.",
            example = "Sie haben aus Versehen gestern Ihren Einkauf gelöscht: Öffnen Sie 'Papierkorb', tippen Sie auf das grüne Wiederherstellen-Symbol – der Einkauf ist sofort wieder an seinem ursprünglichen Datum zurück.",
            navigationPath = "Untere Menüleiste → 'Papierkorb'",
            targetRoute = "trashcan",
            targetButtonLabel = "Zum Papierkorb",
            keywords = listOf(
                "papierkorb", "löschen rückgängig", "wiederherstellen", "rückgängig", "versehentlich gelöscht",
                "endgültig löschen", "papierkorb leeren", "zurückholen", "gelöscht"
            ),
            demoType = HelpDemoType.TRASH_RECOVER_OR_DELETE
        ),
        HelpArticle(
            id = "notifications_and_metadata",
            category = HelpCategory.TRASH_BACKUP,
            title = "Erinnerungen für Daueraufträge & Datenbank-Metadaten",
            summary = "EasyLife erinnert Sie rechtzeitig per Handy-Mitteilung, wenn ein Dauerauftrag seinen letzten Termin erreicht, damit Sie ihn bei Bedarf verlängern können. Zudem zeigen Ihnen die vollständigen Metadaten alle Zahlen Ihrer Datenbank auf einen Blick.",
            steps = listOf(
                "Öffnen Sie unten rechts 'Optionen' (Einstellungen).",
                "Im Bereich 'Benachrichtigungen' sehen Sie, ob Mitteilungen erlaubt sind – falls nicht, tippen Sie auf 'Benachrichtigungs-Berechtigung anfragen'.",
                "Tippen Sie auf 'Anstehende Benachrichtigungen', um geplante Erinnerungen einzusehen, einzelne zu entfernen oder mit 'Neu synchronisieren' alle aktiven Daueraufträge abzugleichen.",
                "Wenn Sie in den 'Erweiterten Einstellungen' den Schalter 'Zusätzliche Infos' aktivieren, erscheint unter 'Datensicherung & Import' zusätzlich 'Vollständige Metadaten anzeigen' mit allen Datenbank-Zahlen."
            ),
            gestureTip = "Tipp zur Bedienung: Nach dem Einspielen einer älteren Datensicherung empfiehlt sich ein kurzer Tipp auf 'Neu synchronisieren', damit alle Erinnerungen wieder aktuell geplant sind.",
            example = "Ihr 12-Monats-Dauerauftrag für die Miete endet im Dezember: Sie erhalten automatisch eine Erinnerung und können die Serie rechtzeitig verlängern.",
            navigationPath = "Unten 'Optionen' → 'Benachrichtigungen' & 'Erweiterte Einstellungen → Zusätzliche Infos'",
            targetRoute = "settings",
            targetButtonLabel = "Zu den Einstellungen",
            keywords = listOf(
                "benachrichtigung", "benachrichtigungen", "erinnerung", "mitteilung", "berechtigung",
                "metadaten", "datenbankgröße", "statistik", "anzahl buchungen", "synchronisieren"
            ),
            demoType = HelpDemoType.NOTIFICATIONS_AND_METADATA
        ),
        HelpArticle(
            id = "settings_extra_info",
            category = HelpCategory.TRASH_BACKUP,
            title = "Zusätzliche Infos ein- oder ausblenden (aufgeräumte Ansicht)",
            summary = "Im Alltag braucht man technische Angaben wie Eintragszähler, Themenzähler, Datenbankgröße oder den rohen Scanner-Text meistens nicht. Mit dem Schalter 'Zusätzliche Infos' bleiben solche Entwickler- und Detailangaben standardmäßig versteckt – für eine ruhige, übersichtliche App.",
            steps = listOf(
                "Tippen Sie in der unteren Menüleiste ganz rechts auf 'Optionen' (Einstellungen).",
                "Scrollen Sie nach unten zum Bereich 'Erweiterte Einstellungen'.",
                "Schalten Sie 'Zusätzliche Infos' ein, wenn Sie technische Details sehen möchten – oder lassen Sie den Schalter für eine möglichst übersichtliche Darstellung einfach aus."
            ),
            gestureTip = "Was wird dadurch gesteuert? Ausgeblendet werden u. a. die Eintragsanzahl oben auf der Startseite, die Themenanzahl in dieser Hilfe, die Budget-Anzahl im Budget-Fenster, Datenbank-Statistiken & 'Vollständige Metadaten anzeigen' in den Einstellungen, die Benachrichtigungs-IDs sowie Regelanzahl und erkannter Roh-Text beim Kassenzettel-Scanner.",
            example = "Sie möchten nach einem Backup-Import genau prüfen, wie groß die Datenbank ist oder wie viele Buchungen gespeichert sind: Schalten Sie kurz 'Zusätzliche Infos' ein, prüfen Sie die Metadaten und schalten Sie den Punkt danach einfach wieder aus.",
            navigationPath = "Unten 'Optionen' → 'Erweiterte Einstellungen' → Schalter 'Zusätzliche Infos'",
            targetRoute = "settings",
            targetButtonLabel = "Zu den Einstellungen",
            keywords = listOf(
                "zusätzliche infos", "erweiterte einstellungen", "eintragsanzahl", "themenanzahl",
                "anzahl einträge", "entwickler", "technische infos", "metadaten", "rohtext",
                "verstecken", "ausblenden", "einblenden", "aufgeräumt", "übersichtlich", "zähler"
            ),
            demoType = HelpDemoType.SETTINGS_EXTRA_INFO_SWITCH
        ),
        HelpArticle(
            id = "backup_export_inspect_share",
            category = HelpCategory.TRASH_BACKUP,
            title = "Datensicherung: Speichern, vorher prüfen, teilen & wiederherstellen",
            summary = "Ihre Finanzdaten gehören Ihnen und bleiben lokal auf Ihrem Gerät. In den Einstellungen sichern Sie Ihre komplette Datenbank als einzelne Datei, können jede Sicherung vorab gefahrlos einsehen, per Teilen-Menü verschicken oder auf einem neuen Handy wiederherstellen.",
            steps = listOf(
                "Öffnen Sie unten rechts 'Optionen' und scrollen Sie zum Bereich 'Datensicherung & Import'.",
                "Tippen Sie auf 'Backup exportieren', um eine vollständige, sofort lesbare Kopie Ihrer gesamten Datenbank im gewünschten Ordner zu speichern.",
                "Tippen Sie auf 'Backup einsehen', um eine vorhandene Sicherungsdatei erst in Ruhe anzuschauen (Buchungszahl, Kontostand, Zeitraum), ohne Ihre aktuellen Daten zu verändern.",
                "Über 'Backup teilen' schicken Sie die Sicherung direkt weiter (z. B. in Ihren Cloud-Speicher oder per E-Mail); über 'Datenbank-Backup importieren' spielen Sie eine Sicherung wieder ein."
            ),
            gestureTip = "Tipp zur Bedienung: Wenn Sie über 'Backup einsehen' eine Datei geprüft haben, können Sie direkt aus dem Vorschau-Fenster heraus auf 'Importieren' tippen.",
            example = "Sie wechseln auf ein neues Smartphone: Tippen Sie auf dem alten Gerät auf 'Backup teilen' und speichern Sie die Datei in Ihrer Cloud. Auf dem neuen Handy wählen Sie 'Datenbank-Backup importieren' – alle Daten sind 1:1 wieder da.",
            navigationPath = "Unten 'Optionen' → Bereich 'Datensicherung & Import'",
            targetRoute = "settings",
            targetButtonLabel = "Zur Datensicherung",
            keywords = listOf(
                "backup", "datensicherung", "sicherung", "export", "exportieren", "import",
                "importieren", "wiederherstellen", "backup einsehen", "vorschau", "teilen",
                "neues handy", "umzug", "datenbank", "wal"
            ),
            demoType = HelpDemoType.BACKUP_EXPORT_INSPECT_SHARE
        ),
        HelpArticle(
            id = "app_updates_one_click",
            category = HelpCategory.TRASH_BACKUP,
            title = "App-Updates einfach mit einem Tipp herunterladen & installieren",
            summary = "EasyLife prüft beim Start automatisch, ob es eine neuere Version mit Verbesserungen oder neuen Funktionen gibt. Sie können neue Versionen direkt in der App herunterladen und installieren – Ihre gespeicherten Buchungen bleiben dabei vollständig erhalten.",
            steps = listOf(
                "Wenn eine neue Version verfügbar ist, erscheint beim Öffnen der App automatisch ein übersichtliches Hinweis-Fenster.",
                "Sie können aber auch jederzeit selbst nachsehen: Tippen Sie unten rechts auf 'Optionen' und dort im Bereich 'App-Updates' auf 'Nach App-Updates suchen'.",
                "Tippen Sie im Update-Fenster auf 'Jetzt herunterladen und installieren'. Ein Fortschrittsbalken zeigt Ihnen, wie schnell die neue Version geladen wird.",
                "Falls Ihr Smartphone beim allerersten Mal nach einer Erlaubnis fragt ('Aus dieser Quelle zulassen'), schalten Sie den Schalter einmal kurz ein und tippen anschließend auf 'Installieren'."
            ),
            gestureTip = "Tipp zur Bedienung: Nach der Installation können Sie die App einfach wieder öffnen – alle Ihre Buchungen, Zwecke, Budgets und Farben bleiben unverändert erhalten.",
            example = "Ihr Sohn hat eine neue Verbesserung für den Kassenzettel-Scanner veröffentlicht: Sobald Sie EasyLife öffnen, melden sich die App-Updates automatisch – ein Tipp auf 'Jetzt herunterladen und installieren' genügt.",
            navigationPath = "Automatisch beim App-Start oder unten 'Optionen' → 'App-Updates' → 'Nach App-Updates suchen'",
            targetRoute = "settings",
            targetButtonLabel = "Zu den App-Updates",
            keywords = listOf(
                "update", "updates", "app-updates", "app update", "aktualisieren", "aktualisierung",
                "neue version", "version", "herunterladen", "installieren", "verbesserungen", "github"
            ),
            demoType = HelpDemoType.APP_UPDATES_ONE_CLICK
        ),

        // ============================================================
        // 7. FARBEN & AUSSEHEN (2 Karten)
        // ============================================================
        HelpArticle(
            id = "styling_theme_templates",
            category = HelpCategory.STYLING,
            title = "Farbschema & Schnell-Vorlagen (Hell & Dunkel) wechseln",
            summary = "Mögen Sie es lieber hell und luftig oder augenschonend dunkel? EasyLife bietet 8 liebevoll abgestimmte Farb-Vorlagen mit starker Lesbarkeit – alle Texte, Karten und Hintergründe passen sich sofort sichtbar an.",
            steps = listOf(
                "Öffnen Sie unten rechts 'Optionen' und tippen Sie auf 'Benutzerdefinierte Farben / Stylingprofile'.",
                "Scrollen Sie zu den 'Schnell-Vorlagen (Themes)' und tippen Sie einfach eine Vorlage an (z. B. 'Modernes Dunkelblau / Midnight', 'Smaragd / Waldgrün', 'Warmes Anthrazit / Gold' oder 'OLED Dark').",
                "Sie sehen die Veränderung sofort live in der gesamten App. Gefällt sie Ihnen, tippen Sie ganz oben auf 'Profil anlegen' bzw. 'Speichern'.",
                "Mit 'Material 3 Standard' oder dem Zurücksetzen-Pfeil oben rechts kehren Sie jederzeit zur Werkseinstellung zurück."
            ),
            gestureTip = "Tipp zur Bedienung: Sie können beliebig viele eigene Profile (z. B. eines für tagsüber und eines für abends) speichern und oben mit einem Tipp umschalten.",
            example = "Abends im Bett ist Ihnen ein weißer Bildschirm zu hell: Wählen Sie 'Modernes Dunkelblau / Midnight' oder 'OLED Dark' – alle Überschriften, Karten und Schriftfarben bleiben gestochen scharf lesbar.",
            navigationPath = "Unten 'Optionen' → 'Benutzerdefinierte Farben / Stylingprofile' → Schnell-Vorlagen",
            targetRoute = "styling_color",
            targetButtonLabel = "Zu den Farb-Vorlagen",
            keywords = listOf(
                "farben", "farbschema", "vorlagen", "schnell-vorlagen", "dunkel", "hell",
                "schriftfarbe", "hintergrundfarbe", "nachtmodus", "oled", "midnight", "gold",
                "smaragd", "design", "aussehen", "theme", "dark mode"
            ),
            demoType = HelpDemoType.STYLING_THEME_TEMPLATES
        ),
        HelpArticle(
            id = "styling_color_picker",
            category = HelpCategory.STYLING,
            title = "Eigene Farben mit dem visuellen Farbwähler anpassen",
            summary = "Neben den fertigen Vorlagen können Sie jede einzelne Farbe (wie Akzentfarbe, App-Hintergrund oder Kartenfarbe) selbst bestimmen. Der visuelle Farbwähler und das Farbcode-Textfeld arbeiten dabei direkt Hand in Hand.",
            steps = listOf(
                "Öffnen Sie unter Optionen → 'Benutzerdefinierte Farben / Stylingprofile' die Liste 'Farbwerte einzeln anpassen'.",
                "Tippen Sie das gewünschte Element an (z. B. 'Primär- & Akzentfarbe' oder 'App-Hintergrund').",
                "Schieben Sie Ihren Finger über den Regenbogen-Balken für den Grundfarbton und über die große Farbfläche für Helligkeit & Sättigung – oder tippen Sie direkt eine der fertigen Farbkacheln an.",
                "Alternativ können Sie unten direkt einen 6-stelligen Farbcode (z. B. #1D5CC4) eintippen; der visuelle Farbwähler springt sofort an die passende Stelle. Tippen Sie auf 'Übernehmen' und anschließend oben auf 'Speichern'."
            ),
            gestureTip = "Tipp zur Bedienung: Sie können auf der Farbfläche und dem Regenbogen-Balken sowohl kurz antippen als auch den Finger gedrückt halten und flüssig ziehen, bis der Farbton perfekt passt.",
            example = "Sie möchten als Akzentfarbe genau Ihr Lieblings-Tannengrün: Tippen Sie auf 'Primär- & Akzentfarbe', fahren Sie auf dem Regenbogen-Balken ins Grün, ziehen Sie den Punkt auf der Farbfläche leicht ins Dunklere und tippen Sie auf 'Übernehmen'.",
            navigationPath = "Unten 'Optionen' → 'Stylingprofile' → Beliebiges Farbfeld antippen",
            targetRoute = "styling_color",
            targetButtonLabel = "Farbwähler öffnen",
            keywords = listOf(
                "farbwähler", "farbpicker", "eigene farbe", "schriftfarbe", "akzentfarbe",
                "farbcode", "hex", "regenbogen", "gedrückt halten", "ziehen", "anpassen", "stylingprofil"
            ),
            demoType = HelpDemoType.STYLING_COLOR_PICKER
        ),
        HelpArticle(
            id = "icons_auto_offline",
            category = HelpCategory.STYLING,
            title = "Automatische Buchungs-Icons (320+ Original-Logos & Ämter, offline)",
            summary = "Jede Buchung auf der Startseite, im Papierkorb und im Vergleich erhält automatisch ein detailgetreues Original-Firmenlogo oder Themen-Symbol – ganz ohne Internetverbindung. EasyLife erkennt 320 bekannte Marken, Firmen, Energieversorger, Wohnungsunternehmen, Banken, Versicherungen, Streaming-Dienste & Behörden (z. B. Kaufland, REWE, Netflix, Telekom, Allianz, Vonovia, E.ON, ELSTER, GEZ) sowie 13 kommunale Ämter und 25 Alltagsthemen.",
            steps = listOf(
                "Tragen Sie wie gewohnt eine Buchung ein oder scannen Sie einen Kassenbon – die App prüft blitzschnell Zweck und Notiz.",
                "Bei einem allgemeinen Zweck wie 'Einkauf' oder 'Sonstiges' und einem bekannten Geschäft in der Notiz (z. B. 'Kaufland') erscheint automatisch das originale Firmenlogo auf weißer Kachel.",
                "Bei einem klaren Spezial-Zweck wie 'Tiere' bleibt das passende Themen-Icon (Katze) erhalten – selbst wenn Sie das Katzenstreu bei Kaufland gekauft haben. Passende Fachanbieter (z. B. Fressnapf, Futterhaus, Aral beim Tanken, Allianz bei Versicherungen oder Vonovia bei Miete) zeigen dort ihr eigenes Original-Logo."
            ),
            gestureTip = "Tipp zur Bedienung: Alle über 515 Icons (320 Original-Logos, 13 kommunale Ämter & über 180 Themen-Symbole) sind direkt in der App verpackt und funktionieren jederzeit komplett offline.",
            example = "Ihr gescannter Kaufland-Bon wird in 'Einkauf' (Notiz: 'Kaufland: Milch, Brot') und 'Tiere' (Notiz: 'Kaufland: Katzenstreu') aufgeteilt: Die erste Buchung zeigt automatisch das originale rote Kaufland-Logo auf weißem Grund, die zweite Buchung die niedliche Katze.",
            navigationPath = "Automatisch sichtbar in jeder Buchungszeile auf Startseite, Papierkorb & Vergleich",
            targetRoute = "home",
            targetButtonLabel = "Zur Startseite",
            keywords = listOf(
                "icons", "icon", "symbole", "logo", "logos", "marken", "geschäfte", "firmen",
                "behörden", "ämter", "finanzamt", "elster", "gez", "vonovia", "sachsenenergie",
                "kaufland", "rewe", "lidl", "aldi", "edeka", "dm", "rossmann", "zalando", "hm",
                "ikea", "obi", "amazon", "otto", "netflix", "spotify", "telekom", "allianz",
                "katze", "tiere", "offline", "automatisch"
            ),
            demoType = HelpDemoType.ICONS_AUTO_OFFLINE
        ),
        HelpArticle(
            id = "icons_custom_rules_colors",
            category = HelpCategory.STYLING,
            title = "Eigene Icons, Mehrfach-Stichwörter, eigene Bilder, Web-Suche & Farbkreis",
            summary = "Ordnen Sie einem Icon beliebig viele Zwecke und Stichwörter gleichzeitig zu, wählen Sie aus über 515 Offline-Icons, laden Sie eigene Bilder aus Ihrer Galerie oder suchen Sie fehlende Logos direkt im Web – inklusive interaktivem Format- & Zuschnitt-Editor sowie freiem Farbkreis.",
            steps = listOf(
                "Öffnen Sie unten rechts 'Optionen' → 'Verwaltung & Module' → 'Transaktions-Icons & Regeln verwalten' und tippen Sie auf 'Neue Icon-Regel hinzufügen' (oder 'Standard-Icons anpassen').",
                "Mehrere Zwecke & Stichwörter zuordnen: Tippen Sie mehrere Ihrer vorhandenen Zwecke an (mit Häkchen) und fügen Sie zusätzliche Stichwörter im Eingabefeld per '+', Enter oder Komma hinzu (z. B. 'Bäcker, Kamps, BackWerk'). Einzelne Begriffe entfernen Sie jederzeit über das '×'.",
                "Icon wählen, eigenes Bild laden oder im Web suchen: Tippen Sie oben auf die große Icon-Vorschau. Neben den über 515 Offline-Icons finden Sie oben 'Aus Galerie' (eigenes Foto/Logo) und 'Im Web suchen' (sucht direkt nach Firmenlogos bei Wikipedia, im App Store und über Websites wie dvb.de).",
                "Format zuschneiden & dauerhaft speichern: Im Bild-Editor verschieben und zoomen Sie das Bild direkt im Quadrat-Rahmen, passen Innenabstand, Drehung (90°) und Hintergrund (Weiß/Transparent) an und speichern es mit Namen – es steht ab sofort 100 % offline unter 'Eigene' bereit und kann dort jederzeit nachbearbeitet oder gelöscht werden.",
                "Farbe bestimmen: Wählen Sie im runden Farbkreis (samt Helligkeits-Regler), aus 24 Farbvorlagen, per Hex-Code oder 'Standardfarbe' die gewünschte Farbe bzw. den farbigen Akzentrahmen und tippen Sie auf 'Speichern'."
            ),
            gestureTip = "Tipp zur Bedienung: Wenn Sie zuerst ein Stichwort (z. B. 'DVB') eintragen und dann im Icon-Wähler auf 'Im Web suchen' tippen, sucht die App automatisch direkt nach diesem Begriff. Im Bild-Editor sehen Sie neben dem großen Zuschnitt-Quadrat sofort die echte Listengröße.",
            example = "Für Ihren regionalen Verkehrsbetrieb fehlt noch ein Logo: Tippen Sie im Regel-Editor auf das Icon → 'Im Web suchen' → 'DVB' → passendes Logo antippen → im Format-Editor zentrieren und speichern → Stichwörter 'DVB, Straßenbahn, Ticket' zuordnen – sofort tragen alle passenden Buchungen das echte Logo.",
            navigationPath = "Unten 'Optionen' → 'Transaktions-Icons & Regeln verwalten'",
            targetRoute = "settings",
            targetButtonLabel = "Zu den Icon-Regeln",
            keywords = listOf(
                "icon ändern", "icon bearbeiten", "icon erstellen", "icon löschen", "icon-regel",
                "icon regeln", "icons verwalten", "farbkreis", "icon farbe", "farbe ändern",
                "mehrere stichwörter", "mehrere zwecke", "eigenes bild", "galerie", "bild zuschneiden",
                "zuschnitt", "format bearbeiten", "web-suche", "im web suchen", "logo suchen",
                "200 icons", "400 icons", "500 icons", "zuordnung", "marken", "symbol ändern", "eigenes icon"
            ),
            demoType = HelpDemoType.ICONS_CUSTOM_RULES_COLOR_WHEEL
        ),
        HelpArticle(
            id = "beta_fixed_costs_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Fixkosten & Vertrags-Übersicht",
            summary = "Sieht alle laufenden Daueraufträge, Abos und Versicherungen automatisch gebündelt, rechnet Jahresverträge anteilig pro Monat um und zeigt, was bis Monatsende noch frei verfügbar ist.",
            steps = listOf(
                "Öffnen Sie unten rechts 'Optionen' → 'Beta-Features' und tippen Sie auf 'Fixkosten & Vertrags-Übersicht'.",
                "Oben sehen Sie sofort Ihre monatlichen Gesamt-Fixkosten (inkl. anteiliger Quartals- und Jahresverträge), die Jahresbelastung sowie den Restbetrag nach offenen Terminen dieses Monats.",
                "Filtern Sie über die Chips nach 'Alle', 'Ausgaben', 'Einnahmen' oder 'Noch offen' und tippen Sie auf das Glocken-Symbol an einem Vertrag, um eine Kündigungs-Notiz oder Erinnerung zu hinterlegen.",
                "Über das Stift-Symbol springen Sie direkt in die Bearbeitung des jeweiligen Dauerauftrags."
            ),
            gestureTip = "Tipp zur Bedienung: Alle Daten stammen direkt aus Ihren bestehenden Daueraufträgen – Sie müssen nichts doppelt pflegen.",
            example = "Eine Kfz-Versicherung über 600 € jährlich wird automatisch mit 50,00 €/Monat in Ihre monatlichen Fixkosten eingerechnet.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Fixkosten & Vertrags-Übersicht'",
            targetRoute = "beta_fixed_costs",
            targetButtonLabel = "Fixkosten öffnen",
            keywords = listOf(
                "fixkosten", "verträge", "vertragsübersicht", "abo", "abos", "kündigung",
                "monatsprognose", "frei verfügbar", "beta", "beta-features", "jahresvertrag"
            ),
            demoType = HelpDemoType.BETA_FIXED_COSTS
        ),
        HelpArticle(
            id = "beta_fixed_costs_reminders_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Kündigungs-Notizen & Monatsprognose („Frei verfügbar“)",
            summary = "Berechnet, wie viel Geld nach allen noch offenen Fixkosten bis zum Monatsende frei bleibt, und merkt sich Kündigungsfristen direkt am jeweiligen Vertrag.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Fixkosten & Vertrags-Übersicht'.",
                "Prüfen Sie in der oberen Karte 'Frei verfügbar bis Monatsende' Ihren verbleibenden Spielraum sowie das berechnete Tagesbudget bis zum Monatsletzten.",
                "Tippen Sie bei einem Vertrag auf das Glocken-Symbol, um eine Kündigungs-Notiz oder Frist (z. B. '3 Monate vor Jahresende') dauerhaft zu hinterlegen.",
                "Über den Filter-Chip 'Noch offen' blenden Sie gezielt nur die Abbuchungen ein, die in diesem Monat noch bevorstehen."
            ),
            gestureTip = "Tipp zur Bedienung: Alle Kündigungs-Notizen werden separat gespeichert – Ihre normalen Datenbank-Backups bleiben zu 100 % unverändert kompatibel.",
            example = "Beim Fitnessstudio tragen Sie die Kündigungsfrist 'Bis 30.09. kündbar' ein und sehen sie jederzeit direkt unter dem Vertrag.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Fixkosten & Vertrags-Übersicht'",
            targetRoute = "beta_fixed_costs",
            targetButtonLabel = "Verträge & Fristen öffnen",
            keywords = listOf(
                "kündigungsfrist", "kündigungs-notiz", "erinnerung vertrag", "tagesbudget",
                "frei verfügbar", "noch offen", "monatsende", "fixkosten prognose"
            ),
            demoType = HelpDemoType.BETA_FIXED_COSTS_REMINDERS
        ),
        HelpArticle(
            id = "beta_spending_insights_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Top-Händler & Wochentags-Auswertung",
            summary = "Zeigt Ihre häufigsten Geschäfte mit echten Markenlogos, Anzahl der Besuche, Durchschnittsbon und an welchem Wochentag Sie am meisten ausgeben.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Top-Händler & Ausgaben-Insights'.",
                "Wählen Sie oben den Zeitraum (Aktueller Monat, Letzter Monat, Letzte 6 Monate oder Dieses Jahr).",
                "Prüfen Sie in der Top-10-Liste Gesamtsumme, Besuchsanzahl, Durchschnittsbon und Prozentanteil pro Händler.",
                "Scrollen Sie nach unten zum Wochentags-Balkendiagramm (Mo–So) oder tippen Sie auf einen Händler, um alle zugehörigen Einzelbuchungen im Detail anzusehen."
            ),
            gestureTip = "Tipp zur Bedienung: Je klarer Händler in der Notiz stehen (z. B. durch den Kassenbon-Scanner), desto treffsicherer ordnet EasyLife2 die echten Firmenlogos zu.",
            example = "Sie sehen auf einen Blick: 'Kaufland – 6 Besuche – Ø 41,20 €' und dass Samstag Ihr ausgabenstärkster Einkaufstag ist.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Top-Händler & Ausgaben-Insights'",
            targetRoute = "beta_spending_insights",
            targetButtonLabel = "Top-Händler öffnen",
            keywords = listOf(
                "top-händler", "händler", "ausgaben-insights", "insights", "wochentag",
                "wochentagsverteilung", "durchschnittsbon", "statistik", "auswertung", "beta-features"
            ),
            demoType = HelpDemoType.BETA_SPENDING_INSIGHTS
        ),
        HelpArticle(
            id = "beta_insights_forecast_chart_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Zweck-Trend & graue Zukunfts-Prognosebalken",
            summary = "Stellt den Ausgabenverlauf für jeden beliebigen Zweck als Balkendiagramm dar und zeigt mit grauen Zukunfts-Balken, wie sich Ihre Ausgaben nach aktuellem Trend weiterentwickeln.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Top-Händler & Ausgaben-Insights' und schauen Sie auf die Karte 'Verlauf & Zukunfts-Prognose'.",
                "Tippen Sie oben auf einen Zweck-Chip (z. B. 'Alle', 'Einkauf', 'Tanken' oder 'Freizeit'), um das Balkendiagramm sofort für genau diese Kategorie umzuschalten.",
                "Bei einem Einzelmonat wechseln Sie oben rechts per Chip bequem zwischen 'Monate' (6-Monats-Verlauf) und 'Wochen' (W1–W4 im gewählten Monat).",
                "Die farbigen Balken zeigen Ihre bisherigen Ausgaben, die grauen umrandeten Balken (*) die berechnete Prognose für die nächsten 2 Zeitschritte – auch beim Antippen jeder Trend-Karte unten im Detail-Dialog."
            ),
            gestureTip = "Tipp zur Bedienung: Einzelne Ausreißer werden bei der Trend-Berechnung automatisch sanft gedämpft, damit die grauen Prognosebalken realistisch bleiben.",
            example = "Steigen Ihre Einkaufs-Ausgaben über mehrere Monate von 120 € auf 160 €, zeigt der graue Prognosebalken für den nächsten Monat direkt den steigenden Trend (~180 €).",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Top-Händler & Ausgaben-Insights'",
            targetRoute = "beta_spending_insights",
            targetButtonLabel = "Trend-Prognose öffnen",
            keywords = listOf(
                "zukunfts-prognose", "prognose", "zukunftsbalken", "graue balken", "balkendiagramm",
                "zweck trend", "verlauf", "trends", "durchschnitt", "steigender trend", "fallender trend"
            ),
            demoType = HelpDemoType.BETA_INSIGHTS_FORECAST_CHART
        ),
        HelpArticle(
            id = "beta_receipt_archive_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Beleg- & Garantie-Archiv (Offline-Fotos & Zoom)",
            summary = "Speichert Kassenbons, Rechnungen und PDF-Seiten platzsparend und 100 % offline auf Ihrem Gerät – inklusive stufenlosem Vollbild-Zoom.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Beleg- & Garantie-Archiv' und tippen Sie unten rechts auf das Kamera-Symbol, um einen Beleg über Kamera, Galerie oder PDF hinzuzufügen.",
                "Alternativ setzen Sie bereits beim Kassenbon-Scannen im Prüffenster das Häkchen bei 'Foto im Beleg-Archiv speichern'.",
                "Auch direkt beim Bearbeiten einer bestehenden Buchung finden Sie unterhalb der Notiz den Bereich 'Beleg & Garantie' zum Anhängen oder Ansehen.",
                "Tippen Sie auf einen gespeicherten Beleg, um ihn im Vollbild zu öffnen und mit zwei Fingern beliebig heranzuzoomen."
            ),
            gestureTip = "Tipp zur Bedienung: Jeder Beleg wird automatisch platzsparend komprimiert (~80–150 KB), sodass selbst hunderte Rechnungen kaum Speicherplatz verbrauchen.",
            example = "Nach dem Kauf einer neuen Kaffeemaschine fotografieren Sie den Kassenbon direkt im Archiv ab – selbst wenn das Thermopapier verblasst, bleibt Ihr Beleg dauerhaft lesbar.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Beleg- & Garantie-Archiv'",
            targetRoute = "beta_receipt_archive",
            targetButtonLabel = "Beleg-Archiv öffnen",
            keywords = listOf(
                "beleg", "beleg-archiv", "rechnung", "foto anhängen", "quittung speichern",
                "zoom", "vollbild", "offline beleg", "beta-features"
            ),
            demoType = HelpDemoType.BETA_RECEIPT_ARCHIVE
        ),
        HelpArticle(
            id = "beta_receipt_warranty_tracking_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Garantie-Fristen prüfen, Belege teilen & aufräumen",
            summary = "Überwacht laufende Garantien farbig nach Restlaufzeit, teilt Belege in Sekunden für Reklamationen oder Steuer und hält Ihren Speicher automatisch sauber.",
            steps = listOf(
                "Wählen Sie beim Speichern oder Bearbeiten eines Belegs die Garantie-Laufzeit (Keine, 12, 24, 36 oder 60 Monate) und ergänzen Sie optional Seriennummer oder Hinweise.",
                "Nutzen Sie oben im Beleg-Archiv die Filter-Chips 'Mit Garantie', 'Bald ablaufend' (unter 60 Tage Restzeit) und 'Abgelaufen' sowie die Freitextsuche.",
                "Tippen Sie im Vollbild-Beleg oben auf das Teilen-Symbol, um das Belegfoto direkt per E-Mail, Messenger oder an Ihre Steuer-App weiterzuleiten.",
                "Über das Besen-Symbol oben rechts räumen Sie verwaiste Dateien auf – zusätzlich löscht EasyLife2 verknüpfte Belege automatisch, wenn eine Buchung endgültig aus dem Papierkorb entfernt wird."
            ),
            gestureTip = "Tipp zur Bedienung: Farbige Garantie-Hinweise (Grün = aktiv, Orange = läuft bald ab, Rot = abgelaufen) zeigen wichtige Fristen sofort in der Liste.",
            example = "Bei einem defekten Kopfhörer suchen Sie im Archiv nach 'MediaMarkt', sehen 'Garantie bis 10/2027' und teilen den Beleg sofort für die Reklamation.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Beleg- & Garantie-Archiv'",
            targetRoute = "beta_receipt_archive",
            targetButtonLabel = "Garantien prüfen",
            keywords = listOf(
                "garantie", "garantie-archiv", "garantiefrist", "bald ablaufend", "reklamation",
                "beleg teilen", "steuer", "aufräumen", "speicherplatz", "seriennummer"
            ),
            demoType = HelpDemoType.BETA_RECEIPT_WARRANTY_TRACKING
        ),
        HelpArticle(
            id = "beta_widget_quick_booking_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Startbildschirm-Widget mit Restgeld, Budget & Schnellbuchungen",
            summary = "Zeigt Ihren aktuellen Kontostand, Ihr wichtigstes Budget, Direkt-Buttons für '+ Buchung' / 'Bon scannen' sowie bis zu 3 Ihrer 1-Tipp-Schnellbuchungen direkt auf dem Android-Startbildschirm.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Startbildschirm-Widget & 1-Tipp'.",
                "Wählen Sie unter 'Widget-Einstellungen', welcher Kontostand (Konto & Bar, Briefumschlag oder Gesamt) und welches Budget im Widget angezeigt werden sollen.",
                "Tippen Sie auf 'Auf Startbildschirm' (oder fügen Sie 'EasyLife2' durch Gedrückthalten einer freien Stelle auf Ihrem Startbildschirm → Widgets hinzu).",
                "Ziehen Sie das Widget bei Bedarf etwas größer, damit unter '+ Buchung' und 'Bon scannen' auch Ihre bis zu 3 '⚡'-Schnellbuchungen komplett sichtbar sind."
            ),
            gestureTip = "Tipp zur Bedienung: Über das kleine '↻'-Symbol oben rechts im Widget aktualisieren Sie Zahlen und Schnellbuchungen jederzeit manuell. Im Diskret-Modus maskiert sich das Widget automatisch mit.",
            example = "Ein Blick auf Ihren Startbildschirm zeigt sofort das verbleibende Monatsbudget – und ein Tipp auf '⚡ Bäcker · 3,50€' öffnet das fertig vorausgefüllte Buchungsformular.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Startbildschirm-Widget & 1-Tipp'",
            targetRoute = "beta_widget_quick_actions",
            targetButtonLabel = "Widget einrichten",
            keywords = listOf(
                "widget", "startbildschirm", "homescreen", "restgeld widget", "budget balken",
                "widget hinzufügen", "widget aktualisieren", "beta-features"
            ),
            demoType = HelpDemoType.BETA_WIDGET_QUICK_BOOKING
        ),
        HelpArticle(
            id = "beta_quick_templates_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "1-Tipp-Schnellbuchungen anlegen & auf der Startseite nutzen",
            summary = "Speichert wiederkehrende Alltags-Einkäufe wie Bäcker, Kantine oder Tanken als Vorlage, damit ein einziger Tipp das komplette Buchungsformular vorausfüllt.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Startbildschirm-Widget & 1-Tipp' und tippen Sie unten rechts auf '+' (oder auf 'Beispiele laden' für 3 fertige Start-Vorlagen).",
                "Vergeben Sie einen kurzen Namen (z. B. 'Bäcker'), wählen Sie den Zweck, tragen Sie Betrag und optionale Notiz ein und speichern Sie die Vorlage.",
                "Aktivieren Sie '1-Tipp-Leiste auf der Startseite', um Ihre Vorlagen zusätzlich als kompakte Schnell-Chips direkt über Ihrer Buchungsliste anzuzeigen.",
                "Tippen Sie eine Vorlage auf der Startseite, im Widget oder in der Vorlagen-Liste an – das Formular öffnet sich sofort fertig ausgefüllt zum Speichern."
            ),
            gestureTip = "Tipp zur Bedienung: Die ersten 3 Vorlagen Ihrer Liste erscheinen automatisch auch direkt im Android-Startbildschirm-Widget.",
            example = "Nach dem Mittagessen tippen Sie einfach auf 'Kantine · 6,50 €', passen den Betrag bei Bedarf kurz an und speichern in unter 3 Sekunden.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Startbildschirm-Widget & 1-Tipp'",
            targetRoute = "beta_widget_quick_actions",
            targetButtonLabel = "Vorlagen verwalten",
            keywords = listOf(
                "1-tipp", "schnellbuchung", "schnellbuchungen", "vorlagen", "favoriten",
                "bäcker", "kantine", "tanken", "schnellleiste", "vorausfüllen"
            ),
            demoType = HelpDemoType.BETA_QUICK_TEMPLATES
        ),
        HelpArticle(
            id = "beta_privacy_security_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Biometrie- & PIN-App-Sperre + Screenshot-Schutz",
            summary = "Sichert EasyLife2 beim Öffnen per Fingerabdruck, Gesichtserkennung oder Geräte-PIN ab und blockiert Screenshots sowie Einblicke im App-Switcher.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Privatsphäre & Sicherheit'.",
                "Aktivieren Sie 'Biometrie- & PIN-App-Sperre' – EasyLife2 prüft Ihre Entsperrung direkt einmal live, damit Sie sich niemals aussperren können.",
                "Wählen Sie die gewünschte Sperr-Verzögerung beim App-Wechsel (Sofort, Nach 1 Min. oder Nach 5 Min.).",
                "Schalten Sie 'Screenshot- & App-Switcher-Schutz' ein: Android blockiert Screenshots ab sofort bereits vor der Aufnahme und verdeckt Ihre Finanzdaten im App-Switcher."
            ),
            gestureTip = "Tipp zur Bedienung: Falls Biometrie einmal nicht verfügbar ist, springt EasyLife2 automatisch auf Ihre gewohnte Android-Geräte-PIN zurück.",
            example = "Wenn Sie Ihr Handy kurz jemandem zum Fotos-Anschauen geben, bleibt EasyLife2 per Fingerabdruck gesperrt und zeigt im App-Switcher keinerlei Zahlen.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Privatsphäre & Sicherheit'",
            targetRoute = "beta_privacy_security",
            targetButtonLabel = "Sicherheit öffnen",
            keywords = listOf(
                "privatsphäre", "sicherheit", "app-sperre", "fingerabdruck", "biometrie", "pin",
                "screenshot", "screenshot-schutz", "app-switcher", "schutzschild", "beta-features"
            ),
            demoType = HelpDemoType.BETA_PRIVACY_SECURITY
        ),
        HelpArticle(
            id = "beta_discrete_mode_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Diskret-Modus: Alle Beträge mit 1 Tipp ausblenden",
            summary = "Verwandelt sämtliche Euro-Beträge in der gesamten App und im Widget sofort in '•••,•• €' – perfekt, wenn unterwegs jemand mit aufs Display schaut.",
            steps = listOf(
                "Tippen Sie in der oberen Leiste auf Startseite, Bilanz, Vergleich, Fixkosten, Insights oder Papierkorb einfach auf das Auge-Symbol.",
                "Sofort werden Kontostand, Briefumschlag, Budgets, Buchungszeilen, Summenrechner, Fixkosten, Insights, Backup-Vorschau und das Startbildschirm-Widget diskret maskiert.",
                "Ein weiterer Tipp auf das durchgestrichene Auge-Symbol zeigt alle echten Beträge augenblicklich wieder an.",
                "Alternativ finden Sie den Schalter inklusive Live-Vorschau auch unter 'Optionen' → 'Beta-Features' → 'Privatsphäre & Sicherheit'."
            ),
            gestureTip = "Tipp zur Bedienung: Der Diskret-Modus merkt sich Ihren Zustand über alle Reiter hinweg – Sie müssen ihn nicht auf jeder Seite neu drücken.",
            example = "Sie möchten jemandem das App-Design oder ein Firmenlogo zeigen, ohne Ihr Gehalt oder Ihren Kontostand preiszugeben: Ein Tipp aufs Auge-Symbol genügt.",
            navigationPath = "Auge-Symbol oben rechts (Startseite, Bilanz, Vergleich, Papierkorb, Fixkosten, Insights)",
            targetRoute = "beta_privacy_security",
            targetButtonLabel = "Diskret-Modus öffnen",
            keywords = listOf(
                "diskret", "diskret-modus", "beträge ausblenden", "zahlen verstecken", "auge",
                "blickschutz", "maskieren", "privatsphäre", "geheim"
            ),
            demoType = HelpDemoType.BETA_DISCRETE_MODE
        ),
        HelpArticle(
            id = "beta_auto_backup_alerts_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Automatisches Ordner-Backup & Backup-Erinnerung",
            summary = "Erinnert Sie regelmäßig an Datensicherungen oder speichert Ihre komplette Datenbank automatisch in einen von Ihnen gewählten Ordner – inklusive intelligenter Rotation.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Automatische Backup-Erinnerung & Budget-Warnung'.",
                "Wählen Sie Ihr gewünschtes Intervall (Wöchentlich, Alle 14 Tage oder Monatlich).",
                "Tippen Sie optional auf 'Ordner wählen', um dauerhaft einen Sicherungsordner auf Ihrem Gerät festzulegen, und bestimmen Sie die Rotation (letzte 3, 5 oder 10 Sicherungen behalten).",
                "Über 'Jetzt ins Auto-Backup sichern' testen Sie den Ordner sofort – ältere Sicherungen über dem gewählten Limit werden automatisch aufgeräumt."
            ),
            gestureTip = "Tipp zur Bedienung: Ohne gewählten Ordner erhalten Sie stattdessen rechtzeitig eine höfliche lokale Erinnerung (maximal einmal pro Tag).",
            example = "Mit 'Wöchentlich' und 'Letzte 5' haben Sie jederzeit 5 aktuelle Sicherungen im gewählten Ordner, ohne selbst daran denken zu müssen.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Automatische Backup-Erinnerung & Budget-Warnung'",
            targetRoute = "beta_automation_settings",
            targetButtonLabel = "Auto-Backup öffnen",
            keywords = listOf(
                "auto-backup", "backup-erinnerung", "ordner-backup", "automatisch sichern",
                "rotation", "datensicherung", "ordner wählen", "beta-features"
            ),
            demoType = HelpDemoType.BETA_AUTO_BACKUP_ALERTS
        ),
        HelpArticle(
            id = "beta_budget_alerts_rollover_guide",
            category = HelpCategory.BETA_FEATURES,
            title = "Budget-Warnungen (80 % / 100 %) & Restbudget-Übertrag",
            summary = "Warnt Sie nach dem Speichern einer Buchung rechtzeitig bei 80 % oder 100 % Budget-Auslastung und nimmt unverbrauchtes Restbudget auf Wunsch in den Folgemonat mit.",
            steps = listOf(
                "Öffnen Sie 'Optionen' → 'Beta-Features' → 'Automatische Backup-Erinnerung & Budget-Warnung'.",
                "Aktivieren Sie 'Intelligente Budget-Warnungen' und legen Sie getrennt fest, ob Sie ab 80 % (Vorwarnung) und/oder ab 100 % (überschritten) benachrichtigt werden möchten.",
                "Prüfen Sie bei Bedarf über 'Budgets jetzt prüfen' den aktuellen Stand – jede Schwelle meldet sich pro Budget und Monat höchstens einmal, damit kein Benachrichtigungs-Spam entsteht.",
                "Aktivieren Sie darunter 'Restbudget-Übertrag (Rollover)', damit positives unverbrauchtes Vormonats-Budget live auf Ihr aktuelles Monatsbudget aufgeschlagen wird (ohne Ihr Grundlimit zu überschreiben)."
            ),
            gestureTip = "Tipp zur Bedienung: Bei negativem Vormonats-Saldo wird kein Minus übertragen – der Übertrag belohnt ausschließlich gespartes Restbudget.",
            example = "Bleiben im Mai 45 € vom Einkaufs-Budget übrig, stehen Ihnen im Juni mit aktiviertem Übertrag live 445 € statt 400 € zur Verfügung.",
            navigationPath = "Unten 'Optionen' → 'Beta-Features' → 'Automatische Backup-Erinnerung & Budget-Warnung'",
            targetRoute = "beta_automation_settings",
            targetButtonLabel = "Budget-Warnungen öffnen",
            keywords = listOf(
                "budget-warnung", "budget warnung", "80%", "100%", "vorwarnung",
                "rollover", "übertrag", "restbudget", "folgemonat", "benachrichtigung budget"
            ),
            demoType = HelpDemoType.BETA_BUDGET_ALERTS_ROLLOVER
        )
    )

    /**
     * Echtzeit-Suche über Titel, Keywords/Synonyme, Schritte, Gesten-Tipp, Erklärung, Beispiel & Pfad
     * mit Relevanz-Ranking (Titel > exaktes Keyword > Keyword-Teil > Rest).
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
            val stepsLower = article.steps.joinToString(" ").lowercase(Locale.GERMAN)
            val gestureLower = article.gestureTip.orEmpty().lowercase(Locale.GERMAN)
            val exampleLower = article.example.lowercase(Locale.GERMAN)
            val pathLower = article.navigationPath.lowercase(Locale.GERMAN)
            val categoryLower = article.category.title.lowercase(Locale.GERMAN)

            // Bonus bei exaktem Phrasen-Treffer in Titel-Anfang oder Keywords (z. B. "Quersuche", "gedrückt halten")
            var totalScore = 0
            if (titleLower.startsWith(normalizedQuery)) totalScore += 60
            if (keywordsLower.firstOrNull() == normalizedQuery) totalScore += 40
            if (keywordsLower.any { it.contains(normalizedQuery) }) totalScore += 120

            for (token in tokens) {
                val tokenScore = when {
                    titleLower.contains(token) -> 100
                    keywordsLower.any { it == token } -> 90
                    keywordsLower.any { it.contains(token) } -> 75
                    categoryLower.contains(token) -> 50
                    pathLower.contains(token) -> 40
                    gestureLower.contains(token) -> 38
                    stepsLower.contains(token) -> 32
                    exampleLower.contains(token) -> 28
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
