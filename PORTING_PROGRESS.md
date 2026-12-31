# EasyLife Android Portierung – Fortschritts-Checkliste

## Phase 1: Kern-Portierung (Schritte 0–12)

- [x] Schritt 0–4: Datenbank-Migration, Hauptliste (Paging 3), Einzelbuchung erstellen/bearbeiten & Daueraufträge anlegen
- [x] Schritt 6: Löschlogik (3 Modi), Notification-Anpassung & Papierkorb-Verwaltung
- [x] Schritt 5 (Feinschliff): Dirty-Field-Tracking beim Serien-Bearbeiten (EditID = 2 & 3) – nur tatsächlich geänderte Felder überschreiben, ohne individuelle Beträge anderer Termine zu verändern
- [x] Schritt 7: Kategorien (Zweck) & Bilanzprofile (HelperBalanceprofile) verwalten (inkl. 7 Eimer, #-Serialisierung, SharedPreferences-Key "Blanceprofile" ohne 'a' & Check_for_Changes)
- [x] Schritt 8: Bilanz-Screen (Balance_Page / Balance_PageModel) – Berechnung von Rest Konto, Rest Bar, Rest Briefumschlag & Gesamt-Restgeld über SQL/Room
- [x] Schritt 9: Vergleichs- & Statistik-Screen (Compare_Page / Compare_PageModel) – Monats- und Jahresvergleiche mit Diagrammen/Balken in Jetpack Compose
- [~] Schritt 10: ~~To-Do-Verwaltung~~ *(gestrichen – To-Do & Überminuten werden auf Wunsch nicht implementiert)*
- [x] Schritt 11: Einstellungen, Backup-Export (CreateDocument inkl. WAL-Checkpoint) & Datenbank-Import (OpenDocument -> importExternalDatabase)
- [x] Schritt 12: Finales Aufräumen (.fallbackToDestructiveMigration() entfernen, Build-Check & Release-Vorbereitung; _legacy_maui erst löschen, wenn ich final grünes Licht gebe)

## Phase 2: 100 % Legacy Financial-Book Feature-Parität (Schritte 13–21)

> Hinweis: **To-Do** (`To_Do_*`) und **Überminuten** (`Overtime_*`) sind bewusst aus dem Projekt gestrichen und werden nicht implementiert.

- [x] Schritt 13: Bereinigung – To-Do-UI/Code/Navigation & Überminuten-Verweise aus dem Projekt streichen (DB-Backup-Kompatibilität erhalten)
- [x] Schritt 14: Hauptliste (`Home_Page`) Feinschliff – Zeitraum-Blättern (Monat/Jahr/Alle), Gruppierung (Datum vs. Zweck), Saldo-Stichtag ändern (`Change_Saldo_Date_Popup`) & Detail-Ansicht (`More_Detail_Transaktion`)
- [x] Schritt 15: Erweiterte Suche – 7-Schalter-Suchfilter (`Filter_Popup` inkl. `Quersuche` & `Filter_Activity`) & persistente Suchvorschläge (`Suggestion` / `SearchSuggestionService`)
- [x] Schritt 16: Summenrechner & Rechenliste (`Calculator` + `CalculateListe_Popup`) – Transaktionen addieren/subtrahieren, letzten Schritt entfernen, Rechenliste inspizieren
- [x] Schritt 17: Budget-System (`BudgetEntity`, `BudgetService` mit `+`-Serialisierung, `Budget_Popup`) – Budgets anlegen/bearbeiten/löschen, Zwecke zuordnen & Fortschrittsbalken (`Load_Ratio_Methode`) auf Hauptliste
- [x] Schritt 18: Bilanz-Erweiterungen (`Balance_Page`) – Diagramm-Ansicht (`Chart 1` Gesamter Zeitraum & `Chart 2` Spezieller Zweck) & echter Bilanz-PDF-Export (`PdfDocument` + SAF `CreateDocument`)
- [x] Schritt 19: Dauerauftrag-Feinschliff (`Add_Order` / `Edit_Order` / `Edit_Item_With_Order`) – Enddatum (`Option = 3`) in Erstellen & Bearbeiten, `Balance_Visibility`-Schalter, `Revive_Switch` (EditID = 2) & Entfernen verbleibender Platzhalter-Dateien
- [x] Schritt 20: Benachrichtigungen (`NotificationEntity`, `NotificationService`, lokale Android-Notifications & Verwaltung in Einstellungen) & detaillierter Metadaten-Dialog (`MetaData_Popup`)
- [x] Schritt 21: Stylingprofile (`StylingprofileEntity`, `StylingService` mit `key=value+`-Serialisierung & Live-Theme in Compose), Backup-Vorschau (`Show_Content_of_Backup`) & Backup-Teilen (`FileProvider`) + finaler Gesamt-Testlauf

## Phase 3: UI/UX-Feinschliff & Optimierungen

- [x] UX 1: Kompakter, aufgeräumter Home-Screen – Fokus auf Stand, Zeitraum, Budget & Transaktionsliste; Suche einklappbar & sekundäre Filter/Werkzeuge platzsparend im TopAppBar-Menü
- [x] UX 2: Standard-Zeitraum auf aktuellen Monat (`HomeViewPeriod.currentMonth()`) & automatischer Fokus/Scroll aller Jahres-/Monats-Auswahllisten (Home, Bilanz, Vergleichen) auf das aktuelle bzw. ausgewählte Jahr
- [x] UX 3: Vergleichen-Screen (`CompareScreen`) Drilldown – Kategorien & einzelne Zweck-Chips öffnen ein `ModalBottomSheet` mit allen zugehörigen Einzeltransaktionen (Zeitraum 1 vs. 2)
- [x] UX 4: Doppeltes „+“ in der Zweck-Auswahlliste (`EditTransactionBottomSheet` & `AddOrderScreen`) auf sauberes `Neuer Zweck` mit einzelnem Plus-Icon bereinigt
- [x] UX 5: Stylingprofile – interaktiver visueller HSV-Farbpicker (2D-Sättigungs-/Helligkeitsfläche + Farbton-Regler + Swatches) live synchronisiert mit Hex-Texteingabe
- [x] UX 6: Stylingprofile – 8 harmonische, kontrastgeprüfte Schnell-Vorlagen (Hell & Dunkel) mit vollständiger Material-3-Kontrast-Ableitung in `EasyLifeTheme`
- [x] UX 7: TopBar auf dem Home-Screen deutlich kompakter machen (geringere Höhe & Paddings für mehr Listenplatz)
- [x] UX 8: Datum & wischbare Budgets (`HorizontalPager` inkl. Seitenindikator-Punkten) nebeneinander in einer Zeile auf dem Home-Screen
- [x] UX 9: Eintrag „Mehr Details anzeigen“ aus dem Home-Optionenmenü entfernen
- [x] UX 10: Einstellung „Diagramme bei den Bilanzen“ unter Erweiterte Einstellungen entfernen
- [x] UX 11: Info-Icon (i) oben rechts in der TopAppBar der Einstellungen entfernen
- [x] UX 12: Bilanz-Screen – Datums-/Zeitraumauswahl als standardmäßig eingeklappte ausklappbare Karte (Accordion) gestalten
- [x] UX 13: Vergleichs-Screen (`CompareScreen`) – Bugfix bei Zweck-Klick (Transaktionen zuverlässig anzeigen inkl. Suffix-Normalisierung)
- [x] UX 14: Vergleichs-Screen (`CompareScreen`) – 2-stufiger visueller Drilldown (Kategorie → visueller Zweck-Vergleich mit Balken & Prozent → Einzeltransaktionen)
- [x] UX 15: Moderne, schwebende Bottom-Navigationsleiste (Floating Pill BottomBar) mit flüssigen Tab-Wechsel-Animationen
- [x] UX 16: Einheitliche, kompakte & kontraststarke TopBar (`EasyLifeTopBar`) auf allen Pages – konsistente Schriftgröße, Theme-Farben ohne Kontrastfehler (Papierkorb/Home) und ohne doppeltes StatusBar-Padding
- [x] UX 17: Schwebende BottomBar nahtlos über dem Seiteninhalt (Listen laufen bis ganz unten durch, mit sanftem Verlauf & Bottom-ContentPadding sodass das letzte Item vollständig hochscroll- und antippbar bleibt)

## Phase 4: Benutzerführung & Interaktive Anleitung

- [x] Phase 4.1: Interaktive App-Anleitung & Hilfe-Center (`HelpGuideScreen.kt`) – prominenter Einstieg in den Einstellungen, Echtzeit-Suche mit Synonym-/Keyword-Index, vollständige Funktions-Karten (Erklärung, Alltags-Beispiel, Navigations-Pfad & Direkt-Sprung), interaktive Compose-Mini-Demos pro Thema & Unit-Tests
- [x] Phase 4.2: Vollständiges Hilfe-Center für Einsteiger & alle App-Features – lückenloses Audit aller Screens/Gesten, 24 leicht verständliche Karten ohne englische Fachbegriffe (Wofür ist das gut, Schritt-für-Schritt 1-2-3, Gesten-Hinweise, Alltags-Beispiel), interaktive Mini-Demos mit visuellen Finger-/Bedienhilfen für jede Karte & erweiterte Unit-Tests
- [x] Bugfix: Absturz (`IllegalStateException: Database is closed`) nach Backup-Import beim Öffnen von Papierkorb, Home, Bilanz oder Vergleich beheben (dynamische DB-Referenzen in allen ViewModels + automatischer Reload via `databaseVersion`)
- [x] UX 18: Original App-Icon aus der alten App (`_legacy_maui`) in die Android-App übernehmen (inkl. Mipmap-Auflösungen, Adaptive Icon & `AndroidManifest.xml`)
- [x] Phase 4.3: Mehr Praxistipps & Themen in der interaktiven Hilfe – neuer Bereich „Tipps, Tricks & Erste Schritte“, 10 zusätzliche Alltags- & Fehlerhilfe-Karten (insgesamt 34 Themen mit je eigener interaktiver Mini-Demo), wischbares Tipps-Karussell oben in `HelpGuideScreen.kt` & erweiterte Unit-Tests

## Phase 5: Neue Komfort-Funktionen

- [x] Phase 5.1: Offline Kassenzettel-Scanner (OCR) für Betrag, Datum & Notiz – ML Kit Text Recognition (`16.0.1`), Kamera- & Galerie-Import im Hinzufügen-Screen (`EditTransactionBottomSheet.kt`), deutscher `ReceiptParser.kt` (Betrag, Händler, Artikel-Notiz & Datum), editierbarer Vorschau-Dialog, neue Hilfe-Karte + Mini-Demo & `ReceiptParserUnitTest.kt`
- [x] Phase 5.2: Digitale Kassenbons (PDF, Galerie & Teilen aus anderen Apps wie Kaufland) – `ACTION_SEND` / `ACTION_VIEW` Intent-Filter (`image/*`, `application/pdf`, `text/plain`), Offline-PDF-Renderer (`PdfRenderer` + ML Kit), „PDF oder Datei wählen“-Option im Scanner, automatischer Vorschau-Dialog & Vorausfüllung neuer Buchungen nach „Teilen → EasyLife“ sowie Hilfe-Update & Tests
- [x] Phase 5.3: Split-Kassenzettel-Scanner mit Artikelauswahl, Mengen & merkbarer Zweck-Zuordnung – erweiterter Einzelartikel-Parser (`ReceiptLineItem` inkl. Mengen, Preisen, Rabatt & Pfand), Room-Tabelle `ReceiptItemRuleEntity` inkl. `MIGRATION_1_2`, interaktiver Split-Bon-Dialog (Checkbox, Menge/Preis, Zweck pro Artikel, „Für zukünftige Bons merken“), Regel-Verwaltung (Dialog + Einstellungen), atomares `@Transaction`-Aufteilen pro Zweck-Gruppe, aktualisierte Hilfe-Mini-Demo & umfassende Unit-Tests
- [x] Phase 5.4: Split-Bon-Feinschliff – Regel-Editor, Notiz-Auswahl & schrittweise Formular-Prüfung – Regeln bearbeiten & manuell neu anlegen (`replaceRule` + Dialog), Hauptschalter „Alle Artikel in Notizen übernehmen“ + individuelle „In Notiz“-Auswahl pro Artikel, Prüf-Warteschlange (Queue-Workflow `Buchung 1 von N` inkl. „Diese Buchung überspringen“ im regulären Hinzufügen-Formular), Hilfe-Update & Unit-Tests
- [x] Phase 5.5: Härtung des Kassenzettel-Parsers gegen 100 realistische deutsche Kassenbons (Mehrzeiler, Rabatte, Pfand & OCR-Fehler) – mehrstufiger Zustands-Parser (`ReceiptParser.kt`) mit Vorzeilen-/Folgezeilen-Kontext, OCR-Ziffernreparatur (`O`/`l`), Rabatt-Zweck-Kopplung (`SplitReceiptCalculator.kt`), striktem Footer-Stopp, Summen-Plausibilitätsprüfung & 100-Bon-Benchmark-Testsuite (`ReceiptParser100BenchmarkTest.kt`)
- [x] Phase 5.6: Echt-Bon-Härtung (echter Kaufland-Bon 69,81 € + 20 weitere reale deutsche Kassenbons) – strikte ML-Kit `boundingBox.top`-Sortierung mit Spalten-Schutz & hochauflösendem PDF-Rendering (`RGB_565`), `Zwischensumme` → globaler Rabatt → `Summe`, Inline-`*`/Gewichte (`0,380 kg 1,33 B`), `-K-U-N-D-E-N-B-E-L-E-G-`-Footer-Stopp, verrauschte OCR-Wiederherstellung & Erweiterung auf 122+ Bons in `ReceiptParser100BenchmarkTest.kt`
- [x] Phase 5.7: Kachel-OCR für lange Kassenbons & mathematische OCR-Ziffern-Selbstheilung – Weißzeilen-Schnitt-Kachelung für lange PDFs/Bilder (`ReceiptScannerHelper.kt`, verhindert ML-Kit-Downscaling), mathematische 1-Ziffer-Selbstheilung (`-9,32 → -0,32` gegen Bon-Summe in `ReceiptParser.kt`), Abweichungs-Warnhinweis im Split-Bon-Dialog (`ReceiptScannerButton.kt`) & Unit-Tests
- [x] Phase 5.8: Mehr-Foto-Kassenzettel-Scanner für lange Papierbons – schrittweise Mehrteil-Aufnahme („Weiteres Foto aufnehmen“ / „Aus Galerie hinzufügen“), Galerie-Mehrfachauswahl (`PickMultipleVisualMedia`), `ACTION_SEND_MULTIPLE` aus anderen Apps, intelligente Überlappungs-Deduplizierung (`ReceiptParser.mergeMultiPartReceiptTexts`), Hilfe-Update & Unit-Tests (2-Teil- & 3-Teil-Kaufland-Bon)
- [x] Phase 5.9: Fehlende Artikel im Split-Bon-Dialog nachträglich hinzufügen – `+ Artikel` / `Fehlenden Artikel hinzufügen` (inkl. Differenz-Vorschlag zur Bon-Summe, Lern-Regel-Erkennung, Rabatt/Pfand-Unterstützung & Live-Betragsupdate in `SplitReceiptCalculator.addManualItem` & `ReceiptScannerButton.kt`) sowie Parallelinstallation als `EasyLife2` (`applicationId = "com.example.easylife2"`)

## Phase 6: Release-Pipeline & In-App-Updates

- [x] Phase 6.1: Vollautomatischer GitHub-Release-Pipeline & In-App-Updater – dauerhafter Release-Keystore (`easylife-release.jks` + `keystore.properties` in `.gitignore`), Gradle-Release-Signatur (`app/build.gradle.kts`), GitHub-Actions-Workflow (`.github/workflows/release.yml`), 1-Klick-In-App-Updater (`AppUpdateManager.kt`, Start-Dialog & Einstellungen-Button, `FileProvider`), Hilfe-Karte, Versionsvergleich-Unit-Tests & erster signierter `assembleRelease`-Build
- [x] Phase 6.2: Release-Prozess dokumentieren (`RELEASE_PROCESS.md` für Entwickler & Agenten), CI-Workflow auf Java 21 (passend zu Gradle 9.6 / AGP 9.5) absichern & erstes Test-Release (`v1.0.1`) über GitHub Actions veröffentlichen
- [x] Phase 6.3: Release `v1.0.2` – Patchnotes aus annotiertem Git-Tag automatisch ins GitHub Release & den In-App-Updater übernehmen
- [x] Phase 6.4: Release `v1.0.3` – Übersichtlichkeit, Aufklapp-Bereiche & „Zusätzliche Infos“:
  - Budget-Popup (`BudgetDialog.kt`): Doppelten Hinzufügen-Button bereinigt – nur noch ein klarer `+ Budget`-Button unten
  - Jahresauswahl (`TransaktionViewModel.kt`, `BalanceViewModel.kt`, `CompareViewModel.kt`): Alle Jahreslisten sortieren einheitlich von links nach rechts aufsteigend (weiterhin mit Auto-Scroll zum aktuellen/gewählten Jahr)
  - Split-Bon-Prüfung (`ReceiptScannerButton.kt`): „Alle Artikel in Notizen übernehmen“ standardmäßig ausgeschaltet (`includeAllInNote = false`) & Artikelliste standardmäßig eingeklappt („Artikel anzeigen & anpassen“)
  - Startseite (`TransaktionenScreen.kt`): Datums- & Budget-Leiste unter der Stand-Karte ausklappbar gemacht (standardmäßig kompakt eingeklappt mit Zeitraum- & Budget-Prozentvorschau)
  - Erweiterte Einstellungen – Schalter „Zusätzliche Infos“ (`ExtraInfoState`, `SettingsScreen.kt`, `TransaktionenScreen.kt`, `HelpGuideScreen.kt`, `BudgetDialog.kt`, `ReceiptScannerButton.kt`): Blendet technische/Entwickler-Angaben (Eintragszähler, Themenzähler, Budget-Anzahl, Datenbank-Statistiken & Metadaten, Benachrichtigungs-IDs, Regelzähler & OCR-Rohtext) standardmäßig aus
  - Interaktive Hilfe (`HelpGuideData.kt`, `HelpGuideScreen.kt`, `Phase4HelpGuideSearchUnitTest.kt`): Neue Guides + interaktive Mini-Demos für versteckte Funktionen & Aufklapp-Bereiche (`tip_hidden_features_and_expandables`) sowie „Zusätzliche Infos“ (`settings_extra_info`), neue Praxis-Tipps & aktualisierte Karten
- [x] Phase 6.5: Release `v1.0.4` – Split-Bon-Endbetrag, Händler-Regeln, Perspektiv-Deskew & Bild-Box-Benchmark:
  - Split-Bon-Prüfung – Echter Endbetrag zuerst & direkt bearbeitbar (`SplitReceiptCalculator.applyTotalOverride`, `ReceiptScannerButton.kt`): Es wird immer zuerst der erkannte Bon-Endbetrag vorausgefüllt und lässt sich direkt im Feld „Endbetrag (€)“ ohne Ausgleichs-Item anpassen; bei fehlenden Artikeln erscheint ein Hinweis mit der berechneten Artikel-Summe sowie dem Hinweis, dass dennoch der Endbetrag verwendet wird (inkl. 1-Tipp-Option zur Übernahme der Artikel-Summe)
  - Händler-Regeln in den Kassenzettel-Erkennungsregeln (`SplitReceiptCalculator.kt`, `ReceiptParser.kt`, `ReceiptScannerButton.kt`): Einzelne Händler (z. B. `Deutsche Post → Sonstiges`) können als Händler-Regel (`Händler (ganzer Bon)` vs. `Artikel`) gespeichert, bearbeitet und direkt beim Scannen gemerkt werden; erkannte Händler (inkl. Deutsche Post, DHL, Hermes, DPD, GLS, Fressnapf, Futterhaus sowie lokale Händler) setzen den Haupt-Zweck des gesamten Bons automatisch
  - Perspektiv- & Neigungskorrektur bei schrägen Kassenbon-Fotos (`ReceiptScannerHelper.reconstructLinesFromBoxes`): Automatische 2-stufige Baseline-Deskew-Schätzung (`s(y) = s0 + s1 * normY`) verhindert verrutschte Zeilen/Preise bei schrägen Fotos (Endbetrag-Accuracy im 60-Bon-Bild-Benchmark von 96,7 % auf 100,0 % gesteigert)
  - OCR-Parser-Verbesserungen (`ReceiptParser.kt`): Unterstützung für Unicode-Multiplikationszeichen `×`, Steuerklassen vor `EUR`/`€` (`6,98B EUR`, `19,98 BEUR`, `12,99 1EUR`), angeklebte EUR-Preise (`SRFCS1,49 EUR`) und Artikelnamen mit führendem Datumsmuster (Artikel-Anzahl-Accuracy im 60-Bon-Bild-Benchmark von 81,7 % auf 98,3 % gesteigert)
  - Kassenbon-Bild-Box-Benchmark (`scripts/extract_receipt_boxes.py`, `app/src/test/resources/receipt_image_boxes/`, `ReceiptImageBoxesBenchmarkUnitTest.kt`): Laptop-schonende & CI-kompatible 2-stufige JVM-Benchmark-Suite mit 60 echten RapidOCR-Box-Fixtures (30 `clean` + 30 `photo-degraded` deutsche Kassenbons) sowie JVM-testbarer Weißzeilen-Kachel-Logik (`findCleanWhitespaceSplitYFromDarkCounts`)
- [x] Phase 6.6: Offline Marken- & Behörden-Icons, Eigene Bild-Icons mit Web-Suche, Bon-Fehler-Markierung, Seitenwechsel-Performance & Beta-Features-Gerüst:
  - Datenbank-Asset bereinigt (`app/src/main/assets/database/EasyLife-Empty.db`, `EasyLifeDatabase.kt`): Persönliche Test-Datenbank entfernt und durch leere, schema-konforme Room-v2-Datenbank ersetzt
  - 320 Original-Firmen- & Behördenlogos + 13 kommunale Ämter (`TransactionIconResolver.kt`, `TransactionIconBadge.kt`, `TransactionIconCatalog.kt`, `res/drawable-nodpi/ic_brand_*.webp`): 100 % offline verpackte `128×128`-WebP-Logos (~807 KB gesamt) aus allen Alltagsbereichen inkl. aller Einträge aus `Alltagsmarken_und_Firmen_Uebersicht.xlsx` & `Alltagsinstitutionen_Vertraege_Behoerden.xlsx` (gesamt über 515 Offline-Icons)
  - Icon-Manager mit Mehrfach-Stichwörtern, Farbkreis, eigenen Galerie-Bildern & In-App-Web-Logo-Suche (`TransactionIconRulesDialog.kt`, `CustomIconStorage.kt`, `CustomIconWebSearch.kt`, `CustomIconEditorDialogs.kt`): Mehrere Zwecke & Stichwörter pro Icon-Regel, HSV-Farbkreis, eigene Bilder aus Galerie oder direkt per Web-Suche inkl. interaktivem Format-/Zuschnitt-Editor (`128×128`-WebP offline gespeichert & nachbearbeitbar)
  - Kassenzettel-Prüfung – Farbige Fehler- & Unsicherheits-Markierung (`ReceiptParser.kt`, `SplitReceiptCalculator.kt`, `ReceiptScannerButton.kt`): Rote/gelbe Hervorhebung auffälliger Artikel mit Grund, Zähler-Badges am eingeklappten Header & 1-Tipp-Filter „Nur auffällige“
  - Performance-Optimierung beim Seitenwechsel (`MasterFinancialBookScreen.kt`, `TransactionIconResolver.kt`, `TransactionIconBadge.kt`, `BalanceViewModel.kt`, `CompareViewModel.kt`, `TrashcanViewModel.kt`, `TransaktionenScreen.kt`, `TrashcanScreen.kt`): 110ms/80ms `NavHost`-Übergänge, O(1)-Icon-Cache + Bigram-Fast-Index, Icon-Renderer Fast-Path, gehoistete Flows, `contentType` & flackerfreies Hintergrund-Laden
  - Interaktive Hilfe aktualisiert (`HelpGuideData.kt`, `HelpGuideScreen.kt`, `Phase4HelpGuideSearchUnitTest.kt`) & neuer Bereich „Beta-Features“ in `SettingsScreen.kt` angelegt

## Phase 7: Laufende Neuerungen & Bugfixes

### Neuerungen
<!-- Neue Funktionen & Verbesserungen hier ergänzen -->

### Bugfixes
<!-- Behobene Fehler hier ergänzen -->

---

## Phase 8: Geplante Beta-Features (Architektur-Plan & Unterfunktionen)

Alle 6 folgenden Funktionen sind bereits als eigener Einstiegs-Bereich **„Beta-Features“** in den Optionen (`SettingsScreen.kt`) angelegt und werden schrittweise unter Erhalt voller 100-%-Offline-Fähigkeit und SQLite-Backup-Kompatibilität umgesetzt.

### 1. Fixkosten & Vertrags-Übersicht
- **Status:** [x] Fertiggestellt (`FixedCostsCalculator.kt`, `FixedCostsViewModel.kt`, `FixedCostsScreen.kt`, `FixedCostsCalculatorUnitTest.kt`, verdrahtet in `SettingsScreen.kt` & `MasterFinancialBookScreen.kt`)
- **Unterfunktionen:**
  - Automatische Auswertung aller bestehenden Daueraufträge (`AuftragsID` / `OrderEntity`) gruppiert nach Rhythmus (monatlich, vierteljährlich, halbjährlich, jährlich)
  - Monatliche Gesamt-Fixkosten inkl. anteiliger Umrechnung von Quartals-/Jahresverträgen (z. B. Kfz-Versicherung ÷ 12) + Jahres-Gesamtbelastung
  - Anzeige mit den 320+ echten Offline-Firmen- & Behördenlogos (z. B. Vonovia, Telekom, Allianz, Netflix, E.ON, GEZ)
  - Nächster Fälligkeitstermin & „Noch offen in diesem Monat“-Prognose (inkl. *„Frei verfügbar bis Monatsende“* nach offenen Fixkosten)
  - Optionale Kündigungs- / Verlängerungs-Erinnerung pro Vertrag (z. B. 30 Tage vor Jahresverlängerung über bestehende lokale `NotificationService`-Infrastruktur)
  - Filter nach Typ (Alle / Ausgaben / Einnahmen) und direkter Sprung zum Bearbeiten des jeweiligen Dauerauftrags
- **Geplante technische Umsetzung:**
  - Reine, JVM-testbare Berechnungslogik `FixedCostsCalculator.kt` (gruppiert aktive Serien über `AuftragsID`, erkennt Intervall aus den Terminabständen/Order-Metadaten, berechnet Monats-/Jahresanteil via `BigDecimal` und ermittelt den nächsten offenen Termin)
  - `FixedCostsViewModel.kt` & `FixedCostsScreen.kt` (Navigation-Route `beta_fixed_costs`), gespeicherte Kündigungs-Notizen/Erinnerungsdaten schema-frei in `EasyLifePreferences` (`FixedCostsMetadataPrefs`), damit bestehende `.db`-Backups zu 100 % kompatibel bleiben
  - Unit-Tests: `FixedCostsCalculatorUnitTest.kt`

### 2. Top-Händler & Ausgaben-Insights
- **Status:** [x] Fertiggestellt (`SpendingInsightsCalculator.kt`, `SpendingInsightsViewModel.kt`, `SpendingInsightsScreen.kt`, Route `beta_spending_insights`, `SpendingInsightsCalculatorUnitTest.kt`)
- **Unterfunktionen:**
  - Top-5 / Top-10 Händler & Unternehmen des ausgewählten Monats oder Jahres (mit echten Marken-Logos, Anzahl Besuche, Gesamtsumme & Durchschnittsbetrag pro Einkauf)
  - Automatische Trend-Hinweise gegen den eigenen 3- bzw. 6-Monats-Durchschnitt (z. B. *„Einkauf liegt diesen Monat 12 % unter deinem Schnitt“* oder *„Tanken +18 % über dem Schnitt“*)
  - Wochentags- & Wochen-Ausgabenverteilung (wann im Monat/in der Woche wird am meisten ausgegeben?)
  - Direkt-Drilldown: Tipp auf einen Händler oder Trend öffnet alle zugehörigen Einzeltransaktionen
- **Geplante technische Umsetzung:**
  - Reine Aggregations-Engine `SpendingInsightsCalculator.kt`: nutzt `TransactionIconResolver.resolve(...)` (inkl. O(1)-Cache & Bigram-Index), um jede Buchung zuverlässig ihrem erkannten Händler (`BRAND_*`) oder Zweck zuzuordnen, berechnet Top-Händler-Ranking, Mehr-Monats-Baselines und prozentuale Abweichungen
  - `SpendingInsightsViewModel.kt` & `SpendingInsightsScreen.kt` (Route `beta_spending_insights`), nutzt bestehende Room-Queries (`getBalanceTransactionsInRange`) auf `Dispatchers.IO` ohne Schema-Änderung
  - Unit-Tests: `SpendingInsightsCalculatorUnitTest.kt`

### 3. Beleg- & Garantie-Archiv
- **Status:** [x] Fertiggestellt (`ReceiptArchiveStorage.kt`, `ReceiptArchiveScreen.kt`, Route `beta_receipt_archive`, Buchungs- & Scanner-Integration, `ReceiptArchiveUnitTest.kt`)
- **Unterfunktionen:**
  - Optionale Schaltfläche beim Kassenbon-Scannen & in den Buchungsdetails: *„Bon-Foto als Beleg anhängen“* (auch nachträglich aus Kamera, Galerie oder PDF-Seite)
  - Platzsparende lokale WebP-Kompression (~80–150 KB pro Beleg) im internen App-Ordner (`files/receipts/`), 100 % offline
  - Vollbild-Belegansicht mit Zoom & Teilen-Funktion (`FileProvider`, z. B. für Garantie-Reklamation oder Steuer)
  - Garantie-Flag & optionales Garantie-Ablaufdatum (z. B. 24 Monate ab Kaufdatum) mit Übersicht aller laufenden Garantien & Suchfilter (nach Händler, Zweck, Datum)
  - Speicherplatz-Anzeige & Aufräumen verwaister Belege (automatische Bereinigung bei endgültigem Löschen im Papierkorb)
- **Geplante technische Umsetzung:**
  - Lokaler Datei-Manager `ReceiptArchiveStorage.kt` (speichert Bilder als `receipt_<transaktionId>_<uuid>.webp` in `context.filesDir/receipts/`, Metadaten wie Garantie-Ende & Zuordnung `transaktionId -> fileName` zunächst schema-frei in `EasyLifePreferences` / JSON-Index; optional ZIP-Backup-Export mit Belegen zusätzlich zum klassischen `.db`-Export)
  - Integration in `ReceiptScannerButton.kt` (optionaler Haken „Foto im Beleg-Archiv speichern“), `EditTransactionBottomSheet.kt` (Beleg-Vorschau/Anhängen) und `ReceiptArchiveScreen.kt` (Route `beta_receipt_archive`)
  - Unit-Tests: `ReceiptArchiveCalculatorUnitTest.kt`

### 4. Startbildschirm-Widget & 1-Tipp
- **Status:** [x] Fertiggestellt (`EasyLifeAppWidgetProvider.kt`, `widget_easylife.xml`, `QuickBookingTemplateState.kt`, `WidgetAndQuickBookingScreen.kt`, Route `beta_widget_quick_actions`, `QuickBookingTemplateUnitTest.kt`)
- **Unterfunktionen:**
  - **Android-Startbildschirm-Widget (Jetpack Glance):** Kompakte & mittlere Widget-Größen mit aktuellem Restgeld (Konto / Bar / Gesamt), Fortschrittsbalken des wichtigsten Budgets sowie Direkt-Buttons für *„+ Buchung“* und *„Bon scannen“*
  - **1-Tipp-Schnellbuchungen (Vorlagen / Favoriten):** Eigene Vorlagen anlegen (z. B. *„Bäcker – 3,50 € – Bar“*, *„Kantine – 6,50 €“*, *„Tanken – 60 €“*) inkl. Icon-Vorschau; 1 Tipp öffnet vorausgefülltes Formular oder bucht direkt
  - Konfigurierbare Widget-Optionen in den Beta-Einstellungen (welcher Saldo/welches Budget angezeigt wird, Diskret-Modus im Widget, manuelle Aktualisierung)
- **Geplante technische Umsetzung:**
  - Jetpack Glance (`androidx.glance:glance-appwidget` + `glance-material3`) mit `EasyLifeGlanceWidget.kt`, `EasyLifeWidgetReceiver.kt`, `res/xml/easylife_widget_info.xml` und `WorkManager`- / Transaktions-Trigger-Aktualisierung via `updateAppWidgetState` (kein `ForegroundService`, streng nach Android-Widget-Memory-Guidelines)
  - Schnellbuchungs-Vorlagen in `QuickBookingTemplateState.kt` (persistiert in `EasyLifePreferences`, schema-frei) + Schnellleiste optional auf dem Home-Screen & Verwaltung unter `beta_widget_quick_actions`
  - Deep-Link-Intent-Extras (`EXTRA_OPEN_ADD_BOOKING`, `EXTRA_OPEN_SCANNER`, `EXTRA_TEMPLATE_ID`) in `MainActivity.kt`

### 5. Privatsphäre & Sicherheit
- **Status:** [x] Fertiggestellt (`PrivacySettingsState.kt`, `PrivacySecurityScreen.kt`, Route `beta_privacy_security`, Biometrie/PIN-Sperre, `FLAG_SECURE`, Diskret-Modus-Auge auf Home/Bilanz/Vergleich, `PrivacySettingsUnitTest.kt`)
- **Unterfunktionen:**
  - **Biometrie- & PIN-App-Sperre:** Fingerabdruck, Gesichtserkennung oder Geräte-PIN beim Öffnen der App (mit konfigurierbarer Sperr-Verzögerung beim App-Wechsel: sofort / nach 1 Min / nach 5 Min)
  - **Diskret-Modus (Beträge verschleiern):** 1-Tipp-Schalter (Auge-Icon in der TopBar auf Home/Bilanz/Vergleich), der alle Euro-Summen und Salden sofort als `•••,•• €` maskiert — ideal, wenn jemand kurz mit aufs Handy schaut
  - **Screenshot- & App-Switcher-Schutz:** Optionales `FLAG_SECURE` auf dem `Activity`-Fenster, sodass die App-Vorschau im Multitasking keine sensiblen Finanzdaten zeigt
- **Geplante technische Umsetzung:**
  - `androidx.biometric:biometric` (`BiometricPrompt` mit `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` Fallback auf Geräte-PIN/Muster; erfordert Wechsel `ComponentActivity` -> `FragmentActivity` für `MainActivity`)
  - Globaler `PrivacySettingsState.kt` (`StateFlow`s für `biometricLockEnabled`, `lockTimeoutSeconds`, `discreteModeEnabled`, `secureScreenEnabled` in `EasyLifePreferences`)
  - Lifecycle-Observer (`ProcessLifecycleOwner` / `onStop`+`onStart`) für den Sperr-Overlay und `window.setFlags(FLAG_SECURE, FLAG_SECURE)` in `MainActivity.kt`

### 6. Automatische Backup-Erinnerung & Budget-Warnung
- **Status:** [x] Fertiggestellt (`BudgetAlertEvaluator.kt`, `BackupAndBudgetAutomationHelper.kt`, `AutomationSettingsScreen.kt`, Route `beta_automation_settings`, SAF-Auto-Backup mit Rotation, 80 %/100 % Budget-Warnungen, Live-Rollover in `BudgetRepository.kt`, Papierkorb-Beleg-Cleanup in `TrashcanViewModel.kt`, 6 interaktive Beta-Hilfekarten in `HelpGuideData.kt` / `HelpGuideScreen.kt`, `BudgetAlertEvaluatorUnitTest.kt`)
- **Unterfunktionen:**
  - **Regelmäßige Backup-Erinnerung:** Konfigurierbares Intervall (z. B. wöchentlich / alle 14 Tage / monatlich) mit lokaler Benachrichtigung & 1-Tipp-Sprung direkt zum Backup-Export
  - **Optionales automatisches Ordner-Backup:** Einmalig vom Nutzer gewählter Zielordner über Android SAF (`OpenDocumentTree` + `takePersistableUriPermission`), in den EasyLife im Hintergrund regelmäßig eine saubere WAL-gecheckpointete `.db`-Sicherung ablegt (inkl. Rotation, z. B. letzte 5 Backups behalten)
  - **Intelligente Budget-Warnungen:** Lokale Benachrichtigung, sobald ein Budget beim Speichern einer Buchung **80 %** (Vorwarnung) oder **100 %** (überschritten) erreicht — pro Budget & Monat maximal einmal je Schwelle, damit kein Spam entsteht
  - **Optionaler Budget-Übertrag (Rollover):** Nicht verbrauchtes Monats-Restbudget auf Wunsch in den Folgemonat mitnehmen
- **Geplante technische Umsetzung:**
  - `androidx.work:work-runtime-ktx` (`PeriodicWorkRequest` für Backup-Erinnerung / SAF-Auto-Backup mit `DatabaseBackupHelper` auf `Dispatchers.IO`)
  - `BudgetAlertEvaluator.kt` (reine JVM-testbare Schwellenprüfung 80 % / 100 % mit Monats-Dedup-Keys in `EasyLifePreferences`, aufgerufen nach jedem Speichern/Scannen einer Buchung)
  - Konfigurations-Dialog/Screen `BetaAutomationSettingsDialog.kt` (erreichbar über den Beta-Button) + Unit-Tests (`BudgetAlertEvaluatorUnitTest.kt`)






