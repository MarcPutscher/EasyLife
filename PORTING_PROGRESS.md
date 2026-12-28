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
- [ ] Schritt 17: Budget-System (`BudgetEntity`, `BudgetService` mit `+`-Serialisierung, `Budget_Popup`) – Budgets anlegen/bearbeiten/löschen, Zwecke zuordnen & Fortschrittsbalken (`Load_Ratio_Methode`) auf Hauptliste
- [ ] Schritt 18: Bilanz-Erweiterungen (`Balance_Page`) – Diagramm-Ansicht (`Chart 1` Gesamter Zeitraum & `Chart 2` Spezieller Zweck) & echter Bilanz-PDF-Export (`PdfDocument` + SAF `CreateDocument`)
- [ ] Schritt 19: Dauerauftrag-Feinschliff (`Add_Order` / `Edit_Order` / `Edit_Item_With_Order`) – Enddatum (`Option = 3`) in Erstellen & Bearbeiten, `Balance_Visibility`-Schalter, `Revive_Switch` (EditID = 2) & Entfernen verbleibender Platzhalter-Dateien
- [ ] Schritt 20: Benachrichtigungen (`NotificationEntity`, `NotificationService`, lokale Android-Notifications & Verwaltung in Einstellungen) & detaillierter Metadaten-Dialog (`MetaData_Popup`)
- [ ] Schritt 21: Stylingprofile (`StylingprofileEntity`, `StylingService` mit `key=value+`-Serialisierung & Live-Theme in Compose), Backup-Vorschau (`Show_Content_of_Backup`) & Backup-Teilen (`FileProvider`) + finaler Gesamt-Testlauf
