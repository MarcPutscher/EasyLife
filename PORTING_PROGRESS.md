# EasyLife Android Portierung – Fortschritts-Checkliste

- [x] Schritt 0–4: Datenbank-Migration, Hauptliste (Paging 3), Einzelbuchung erstellen/bearbeiten & Daueraufträge anlegen
- [x] Schritt 6: Löschlogik (3 Modi), Notification-Anpassung & Papierkorb-Verwaltung
- [x] Schritt 5 (Feinschliff): Dirty-Field-Tracking beim Serien-Bearbeiten (EditID = 2 & 3) – nur tatsächlich geänderte Felder überschreiben, ohne individuelle Beträge anderer Termine zu verändern
- [x] Schritt 7: Kategorien (Zweck) & Bilanzprofile (HelperBalanceprofile) verwalten (inkl. 7 Eimer, #-Serialisierung, SharedPreferences-Key "Blanceprofile" ohne 'a' & Check_for_Changes)
- [x] Schritt 8: Bilanz-Screen (Balance_Page / Balance_PageModel) – Berechnung von Rest Konto, Rest Bar, Rest Briefumschlag & Gesamt-Restgeld über SQL/Room
- [x] Schritt 9: Vergleichs- & Statistik-Screen (Compare_Page / Compare_PageModel) – Monats- und Jahresvergleiche mit Diagrammen/Balken in Jetpack Compose
- [x] Schritt 10: To-Do-Verwaltung (To_Do_Item / ToDo_Page) – Erstellen, Bearbeiten, Abhaken & Löschen
- [x] Schritt 11: Einstellungen, Backup-Export (CreateDocument inkl. WAL-Checkpoint) & Datenbank-Import (OpenDocument -> importExternalDatabase)
- [ ] Schritt 12: Finales Aufräumen (.fallbackToDestructiveMigration() entfernen, Build-Check & Release-Vorbereitung; _legacy_maui erst löschen, wenn ich final grünes Licht gebe)
