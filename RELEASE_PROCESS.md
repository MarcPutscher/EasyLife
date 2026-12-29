# EasyLife – Release- & Update-Prozess

> **Wichtig für Entwickler und KI-Agenten:** Diese Datei beschreibt verbindlich, wie neue Versionen von **EasyLife** gebaut, signiert, über GitHub Actions veröffentlicht und per 1-Klick-In-App-Updater an Nutzer ausgeliefert werden. Bitte vor jedem Release vollständig beachten.

---

## 1. Architektur-Überblick

1. **Git-Tag (`vMAJOR.MINOR.PATCH`)** wird auf GitHub (`MarcPutscher/EasyLife`) gepusht.
2. **GitHub Actions** (`.github/workflows/release.yml`) startet automatisch bei jedem Tag, der mit `v` beginnt:
   - Berechnet `versionName` (`MAJOR.MINOR.PATCH`) und `versionCode` (`MAJOR * 10000 + MINOR * 100 + PATCH`).
   - Stellt den Release-Keystore temporär aus dem GitHub Secret `SIGNING_KEY` wieder her.
   - Führt alle lokalen Unit-Tests (`./gradlew testDebugUnitTest --no-daemon`) aus.
   - Baut die signierte Release-APK (`./gradlew assembleRelease -PappVersionName=... -PappVersionCode=... --no-daemon`).
   - Löscht den Keystore garantiert sofort danach (`if: always()`).
   - Veröffentlicht ein **GitHub Release** mit der fertig signierten Datei **`EasyLife-vX.Y.Z.apk`**.
3. **1-Klick-In-App-Updater** (`app/src/main/java/com/example/easylife/data/util/AppUpdateManager.kt`):
   - Fragt beim App-Start (einmal pro Sitzung) sowie manuell unter **Optionen → App-Updates → Nach App-Updates suchen** die GitHub API ab:
     `https://api.github.com/repos/MarcPutscher/EasyLife/releases/latest`
   - Vergleicht `tag_name` semantisch mit `BuildConfig.VERSION_NAME`.
   - Ist das GitHub Release **strikt neuer** und enthält ein `.apk`-Asset, erscheint der Update-Dialog (`AppUpdateDialog.kt`), lädt die APK in `cacheDir/updates/` herunter und startet den Android-Installer über `FileProvider`.

---

## 2. Versionierungsregeln (SemVer & `versionCode`)

- **Tag-Format:** Immer `vMAJOR.MINOR.PATCH` (z. B. `v1.0.1`, `v1.1.0`, `v2.0.0`).
  - `PATCH` (`v1.0.1`): Bugfixes, kleine Korrekturen, Test-Releases.
  - `MINOR` (`v1.1.0`): Neue Funktionen oder größere UI-Verbesserungen.
  - `MAJOR` (`v2.0.0`): Grundlegende Architektur-/Versionssprünge.
- **`versionCode`-Formel (automatisch im Workflow):**
  ```text
  versionCode = MAJOR * 10000 + MINOR * 100 + PATCH
  ```
  Beispiele:
  - `v1.0.0` → `versionName = "1.0.0"`, `versionCode = 10000`
  - `v1.0.1` → `versionName = "1.0.1"`, `versionCode = 10001`
  - `v1.1.0` → `versionName = "1.1.0"`, `versionCode = 10100`
  - `v2.3.4` → `versionName = "2.3.4"`, `versionCode = 20304`
- **Updater-Regel:** Der In-App-Updater zeigt ein Update **nur** an, wenn das veröffentlichte GitHub Release **strikt neuer** als die auf dem Gerät installierte `BuildConfig.VERSION_NAME` ist (`v1.0.1 > 1.0.0`).

---

## 3. Signatur- & Sicherheitsregeln (Kritisch!)

### 3.1 Derselbe Release-Keystore für alle Versionen
Android erlaubt In-Place-Updates (unter Erhalt aller Nutzerdaten/Datenbanken) **nur**, wenn die neue APK mit **exakt demselben Signaturschlüssel** signiert wurde wie die installierte Version (`CN=EasyLife, OU=Private, O=MarcPutscher, L=Dresden, C=DE`, Alias `easylife-release`).
- **Debug vs. Release:** Eine über Android Studio installierte **Debug**-Build-App hat eine andere Signatur als die Release-APK und kann **nicht** direkt durch ein Release-Update überschrieben werden. Für produktive Geräte (und zum Testen des Updaters) muss die Erstinstallation immer eine **signierte Release-APK** (z. B. `v1.0.0`) sein.

### 3.2 Geheimnisse NIEMALS in Git speichern
Folgende Dateien sind über `.gitignore` ausgeschlossen und dürfen **niemals** committet, gepusht oder im Klartext in Markdown-/Code-Dateien gespeichert werden:
- `*.jks` / `*.keystore` (z. B. `easylife-release.jks`)
- `keystore.properties`
- `*.b64` (z. B. `easylife-release.jks.b64`)

### 3.3 Erforderliche GitHub Repository Secrets
In GitHub unter **Settings → Secrets and variables → Actions** müssen genau diese 4 Repository Secrets hinterlegt sein:
1. `SIGNING_KEY` – Base64-codierter Inhalt von `easylife-release.jks`
2. `KEY_ALIAS` – Key-Alias (`easylife-release`)
3. `KEY_STORE_PASSWORD` – Keystore-Passwort
4. `KEY_PASSWORD` – Key-Passwort

---

## 4. Schritt-für-Schritt Release-Checkliste (für Entwickler & Agenten)

### Schritt 1: Code-Qualität & lokale Tests prüfen
1. Sicherstellen, dass alle Änderungen sauber implementiert und in `PORTING_PROGRESS.md` dokumentiert/abgehakt sind.
2. Unit-Tests lokal grün ausführen (auf schwächeren Laptops zwingend mit `--max-workers=1`):
   ```bash
   ./gradlew --max-workers=1 testDebugUnitTest
   ```
3. Prüfen, dass `git status` sauber ist und **keine** Keystore-/Passwort-Dateien gestaged sind.

### Schritt 2: Branch committen & pushen
```bash
git push origin <aktueller-branch>
```
*(Aktueller Haupt-Entwicklungsbranch: `kotlin-migration`.)*

### Schritt 3: Nächsten Tag wählen & veröffentlichen
1. Bisherige Tags prüfen, damit keine Versionsnummer doppelt vergeben wird:
   ```bash
   git tag -l --sort=-v:refname
   ```
2. Annotierten Tag mit kurzer Beschreibung anlegen und pushen:
   ```bash
   git tag -a v1.0.1 -m "EasyLife v1.0.1 – Beschreibung der Änderungen"
   git push origin v1.0.1
   ```

### Schritt 4: GitHub Actions & Release verifizieren
1. Workflow-Lauf prüfen unter:
   `https://github.com/MarcPutscher/EasyLife/actions`
   (oder per API: `https://api.github.com/repos/MarcPutscher/EasyLife/actions/runs?per_page=3`)
2. Sobald der Workflow grün ist, Release prüfen unter:
   `https://github.com/MarcPutscher/EasyLife/releases/latest`
   - Enthält das Release die signierte Datei `EasyLife-vX.Y.Z.apk`?
   - Stimmt der `tag_name` (`vX.Y.Z`)?

### Schritt 5: In-App-Updater auf dem Gerät testen
1. Auf dem Testgerät ist eine ältere **signierte Release-APK** installiert (z. B. `v1.0.0`).
2. EasyLife öffnen (automatischer Check beim Start) **oder** in **Optionen → App-Updates → Nach App-Updates suchen** tippen.
3. Im Dialog auf **„Jetzt herunterladen und installieren“** tippen.
4. Beim allerersten Update auf einem Android-Gerät einmalig **„Aus dieser Quelle zulassen“** aktivieren und anschließend auf **„Installieren“** tippen.
5. Nach dem Neustart unter **Optionen → App-Updates** prüfen, dass die neue Version (`vX.Y.Z`) angezeigt wird und alle bestehenden Buchungen unverändert vorhanden sind.

---

## 5. Lokaler Release-Build (optional / für Erstinstallation)

Falls eine signierte Release-APK lokal (mit vorhandener `easylife-release.jks` und `keystore.properties`) gebaut werden soll:

```bash
./gradlew --max-workers=1 assembleRelease \
  -PappVersionName=1.0.0 \
  -PappVersionCode=10000
```

Ausgabepfad:
`app/build/outputs/apk/release/app-release.apk`

Signatur verifizieren (Android Build-Tools `apksigner`):
```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```
Erwarteter Zertifikats-DN: `CN=EasyLife, OU=Private, O=MarcPutscher, L=Dresden, C=DE`.

---

## 6. Verbindliche Regeln für KI-Agenten

- **Nur auf ausdrücklichen Auftrag releasen:** Kein Agent darf eigenmächtig `git push` oder `git tag` ausführen, ohne dass der Nutzer eine Veröffentlichung bzw. einen Push anfordert.
- **Keine Tags wiederverwenden:** Wurde eine Version bereits veröffentlicht und auf Geräten installiert, darf der Tag **niemals** überschrieben werden – für Korrekturen immer die nächste Patch-Version (z. B. `v1.0.2`) taggen.
- **Workflow-Umgebung beachten:** Dieses Projekt nutzt Gradle `9.6.0` und AGP `9.5.3` – der GitHub-Actions-Workflow muss daher mit **Java 21** laufen (`compileOptions` / `jvmTarget` bleiben kompatibel auf `17`).
- **Ressourcen schonen:** Lokale Gradle-Befehle immer sequenziell und mit `--max-workers=1` ausführen; das private Produktiv-Handy des Nutzers (`A015`) nicht ungefragt für Live-Debug-Tests verwenden.
- **App-Updater-Kompatibilität erhalten:** `AppUpdateManager.kt` erwartet zwingend ein `.apk`-Asset im neuesten GitHub Release (`releases/latest`) und das Tag-Schema `vMAJOR.MINOR.PATCH`. Änderungen an `FileProvider`-Authorities (`${applicationId}.fileprovider`) oder `res/xml/file_paths.xml` (`updates/`) dürfen den APK-Installer nicht brechen.
