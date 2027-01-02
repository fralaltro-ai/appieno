# GEMINI.md — Guida Operativa APPieno

## Identità del Progetto
- **Nome:** APPieno
- **Package:** `io.github.fralaltro_ai.appieno`
- **Licenza:** GPL-3.0 (`LICENSE`)
- **Obiettivo:** app Android nativa open source, privacy-first, zero backend e zero API key per consultare i prezzi dei carburanti comunicati al ministero in Italia (Open Data MIMIT). Non scrivere "prezzi ufficiali" nei testi pubblici: la IODL 2.0 vieta di suggerire ufficialità.

## Struttura Repository
- `app/src/main/java/io/github/fralaltro_ai/appieno/`
  - `data/` — parser streaming CSV MIMIT (`parser/`), database Room (`local/`), client OkHttp MIMIT/OSpz/Photon (`remote/`), DataStore (`preferences/`), `LocationManager` nativo (`location/`), WorkManager (`sync/`).
  - `domain/` — modelli (`model/`), utilità matematiche/geografiche (`util/`), use case (`usecase/`).
  - `ui/` — design system (`theme/`), componenti vettoriali (`components/`), schermate (`explore/`, `detail/`, `favorites/`, `settings/`, `onboarding/`, `navigation/`).
- `app/src/test/java/io/github/fralaltro_ai/appieno/` — unit test JVM (parser CSV, normalizzatore, Haversine, convenienza, filtri/regola GPL).
- `scripts/` — `setup-dev-env.sh`, `teardown-dev-env.sh`, `build-and-install.sh`, `bump-version.sh`, `create-signing-key.sh`, `protect-repo.sh` (tutte le impostazioni GitHub: si cambiano qui, non dal browser), `check-invariants.sh` (regole FOSS e Play, eseguito dalla CI).
- `docs/` — `ARCHITECTURE.md`, `DECISIONS.md`, `DEVELOPMENT.md`, `RELEASE_GUIDE.md`, `COMPLIANCE_AND_LICENSES.md`.
- `fastlane/metadata/android/` (`it-IT`, `en-US`, `fr-FR`) — metadati per F-Droid / IzzyOnDroid / store.
- `.github/workflows/` — `ci.yml` (invarianti, test, lint, APK debug, dipendenze delle PR) e `release.yml` (tag `v*.*.*`, approvazione del proprietario, APK/AAB, SHA256SUMS, attestazione, GitHub Release). Action sempre fissate allo SHA del commit.

## Comandi Principali
```bash
# 1. Prepara SDK isolato e .local/env.sh (riutilizza SDK valido se presente, oppure --isolated)
./scripts/setup-dev-env.sh --isolated

# 2. Carica JDK 17/21 e ANDROID_HOME nella shell corrente
source .local/env.sh

# 3. Verifica task Gradle
./gradlew tasks --console=plain

# 4. Unit test JVM
./gradlew testDebugUnitTest --console=plain

# 5. Lint
./gradlew lintDebug --console=plain

# 6. Build APK debug e release (R8)
./gradlew assembleDebug --console=plain
./gradlew assembleRelease --console=plain

# 7. Build + installa su dispositivo adb + arresta daemon
./scripts/build-and-install.sh

# 8. Arresto immediato daemon Gradle (sempre a fine sessione)
./gradlew --stop

# 9. Rimozione totale ambiente isolato, cache e build (codice intatto)
./scripts/teardown-dev-env.sh
```

> **Nota JDK:** Gradle 8.14.9 richiede JDK 17 o 21 (non JDK 25+). `scripts/setup-dev-env.sh` rileva automaticamente JDK 17/21 e salva `JAVA_HOME` in `.local/env.sh`.

## Vincoli Architetturali & Privacy (Non Negoziabili)
1. **Zero Backend & Zero API Key:** nessun server proprietario, nessun login, nessun token.
2. **Zero Google Play Services / Analytics / Crashlytics / Pubblicità:** usa esclusivamente `LocationManager` / `LocationManagerCompat` nativo Android.
3. **Posizione:** le coordinate GPS restano sul dispositivo, tranne la zona della mappa richiesta a OpenFreeMap (all'apertura centrata sul GPS) e partenza e arrivo inviati a OSRM quando l'utente chiede un percorso. Mai scriverle nei log. Il permesso si chiede da solo una volta, alla prima apertura; poi solo su azione dell'utente. L'unica zona salvata è l'ultima cercata a mano (sulla mappa o scegliendo un luogo) senza permesso, mai il GPS.
4. **Unico traffico di rete ammesso:**
   - CSV open data MIMIT (`anagrafica_impianti_attivi.csv`, `prezzo_alle_8.csv`) via HTTPS.
   - Tile vettoriali OpenFreeMap (`tiles.openfreemap.org`).
   - On-demand su azione esplicita: geocoding Photon (`photon.komoot.io`) per la destinazione di un percorso o per cercare un luogo sulla mappa. Le ricerche di testo sono solo queste due.
   - Percorsi OSRM (`router.project-osrm.org`), massimo una richiesta al secondo, solo nel percorso. Ogni ricerca Photon parte solo dopo il proprio avviso al primo uso; i suggerimenti durante la digitazione solo se attivati nelle Impostazioni (spenti all'inizio). La posizione non va mai a Photon.
   - App gratuita e senza pubblicità: i termini FOSSGIS ammettono l'uso commerciale del server OSRM solo se non è parte sostanziale dell'offerta.
5. **Sicurezza build FOSS:** `android:allowBackup="false"`, `dependenciesInfo { includeInApk = false; includeInBundle = false }`, nessun segreto/keystore nel repository.
6. **UI solo vettoriale:** zero immagini raster/AI, zero gradienti neon, zero glassmorphism, zero emoji come icone UI. Palette Ink, Cream e Orange su Material 3, con il totem dei prezzi come elemento guida; l'arancione indica una sola azione principale per schermata e non è mai testo su fondo chiaro. Font Overpass incorporato (OFL-1.1), con `fontFeatureSettings = "tnum"` sui prezzi. `ThemeContrastTest` controlla i contrasti.

## Convenzioni di Codice
- Kotlin idiomatico, Clean Architecture 3-layer pragmatica (`data`, `domain`, `ui`), MVVM + `StateFlow` (UDF).
- DI manuale tramite `AppContainer` (unico annotation processor: KSP per Room).
- Testi utente solo nelle risorse, sempre in inglese (`values`), italiano e francese; codice, commenti tecnici e commit in inglese.
- Copertura solo Italia: i limiti di dati, mappa e geocoding stanno in `domain/util/Coverage.kt`, da nessun'altra parte.
- Regola GPL Italia obbligatoria: se il filtro servizio è `SELF_ONLY` e il carburante attivo è `GPL`, applicare automaticamente `SERVED_ONLY` con avviso informativo `GPL: solo servito`.

## Versioni
Il numero lo calcola `./scripts/bump-version.sh` dai commit dopo l'ultimo tag: `feat:` incrementa minor, ogni altra modifica all'app patch, `!` o `BREAKING CHANGE:` major (minor prima di 1.0.0). `versionCode` cresce sempre di 1. Mai modificare i due valori a mano. Regole complete in `docs/RELEASE_GUIDE.md`, sezione 4.

## Regola di Documentazione Autoprogressiva (Obbligatoria)
Ogni modifica a contratti dati, dipendenze, architettura, schermate o flussi di rilascio **deve** aggiornare nello stesso ciclo di lavoro:
1. `CHANGELOG.md` (sezione `[Unreleased]`, formato Keep a Changelog + SemVer);
2. `docs/ARCHITECTURE.md` (se cambiano layer, DB, flussi o dipendenze);
3. `docs/DECISIONS.md` (nuovo ADR sintetico per ogni scelta tecnica rilevante).
