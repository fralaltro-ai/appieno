# Changelog

Tutte le modifiche rilevanti al progetto **ApPieno** vengono documentate in questo file.
Il formato segue [Keep a Changelog](https://keepachangelog.com/it-IT/1.1.0/) e il progetto adotta [Semantic Versioning](https://semver.org/lang/it/).

## [Unreleased]

### Added
- Struttura iniziale progetto Android (`io.github.fralaltro_ai.appieno`) con Gradle Kotlin DSL, Version Catalog (`gradle/libs.versions.toml`), profilo a bassa RAM in `gradle.properties` e `dependenciesInfo` disabilitato per build FOSS.
- Script di ambiente isolato e replicabile: `scripts/setup-dev-env.sh`, `scripts/teardown-dev-env.sh`, `scripts/build-and-install.sh`.
- Governance e documentazione: `GEMINI.md`, `LICENSE` (GPL-3.0), `PRIVACY_POLICY.md`, `README.md`, `THIRD_PARTY_LICENSES.md`, `docs/ARCHITECTURE.md`, `docs/DECISIONS.md`, `docs/DEVELOPMENT.md`, `docs/RELEASE_GUIDE.md`, `docs/COMPLIANCE_AND_LICENSES.md`.
- Pipeline CI/CD GitHub Actions: `.github/workflows/ci.yml` e `.github/workflows/release.yml`.
- Data layer completo: `MimitCsvParser` streaming (UTF-8 / ISO-8859-1, auto-rilevazione `;` / `|`, validazione Italia e prezzi), `FuelNormalizer`, database Room `FuelDatabase`, `FuelSyncRepository` (OkHttp condizionale `ETag`/`Last-Modified` e transazione atomica), `LiveStationClient` e `PhotonGeocoder` on-demand.
- Location & preferenze: `DeviceLocationProvider` basato su `LocationManager` nativo (zero GMS), `UserPreferencesRepository` (DataStore), `DailySyncWorker` (WorkManager Wi-Fi dopo le 08:35).
- Domain layer: `GeoMath`, `ConvenienceCalculator`, `FilterStationsUseCase` (regola GPL Italia, percentili, media di zona, ordinamenti) con suite di unit test JVM.
- UI Jetpack Compose Material 3: design system chiaro/scuro editoriale, adaptive icon e `BrandBadge` 100% vettoriali, `PriceText` (`tnum`, terzo decimale ridotto/rialzato), `OnboardingScreen`, `ExploreScreen` (mappa MapLibre + OpenFreeMap + clustering + lista + ricerca offline-first + `FilterBottomSheet`), `StationDetailSheet`, `FavoritesScreen`, `SettingsScreen` e `AboutLegalScreen`.
- Metadati Fastlane `fastlane/metadata/android/it-IT/` pronti per F-Droid / IzzyOnDroid.
- Funzione **"Trova sul percorso"** (`RoutePlannerSheet` + `OsrmRouteClient` gratuito senza API key su OpenStreetMap/OSRM) con layer polyline su mappa, filtro corridoio (`1`/`2`/`5` km) calcolato in locale con `GeoMath.distanceToPolylineKm` e fallback offline in linea d'aria.
- Helper `NavigationUriBuilder` puro e testato per URI `geo:` e test JVM aggiuntivi (`OsrmRouteClientTest`, corridoio percorso in `FilterStationsUseCaseTest`, `GeoMath` polyline e `NavigationUriBuilder`).

### Changed
- **Nuovo nome:** l'app si chiama **ApPieno** (`io.github.fralaltro_ai.appieno`). Il nome precedente, PrezzoPieno, coincideva con un servizio già attivo sugli stessi dati. Preferiti e impostazioni della vecchia app non vengono trasferiti.
- **Nuovo logo:** una A il cui foro interno è un serbatoio pieno quasi fino all'orlo. Icona adattiva con livello monocromatico, sorgenti in `design/`.
- Android 16 (API 36) come piattaforma di compilazione e di destinazione, con Android Gradle Plugin 8.9.3.
- UI `ExploreScreen` ottimizzata: barra di ricerca compatta da 44 dp, filtro compatto con badge contatore, riga unica scorrevole di chip (carburanti, standard/speciali, percorso), barra rapida di ordinamento in vista lista (`Prezzo`, `Distanza`, `Convenienza`, `Recenti`), toggle flottante centrale Mappa/Lista e pulsante *"Cerca in questa zona"* visibile solo dopo spostamento reale (> 0.4 km).
- `StationDetailSheet`: visualizzazione delle coordinate MIMIT esatte per verifica immediata.
- Aggiornati `AboutLegalScreen`, `PRIVACY_POLICY.md`, `docs/COMPLIANCE_AND_LICENSES.md`, `docs/ARCHITECTURE.md` e `docs/DECISIONS.md` (ADR-006) per documentare l'uso opzionale di OSRM.

### Fixed
- **Lista ferma nel posto sbagliato:** quando cambiano filtri, carburante, ordinamento, zona o percorso, la lista torna alla prima stazione. Preferiti e aggiornamento dei prezzi non spostano la vista.
- **Google Maps:** il pulsante "Indicazioni" (prima "Naviga qui") mostra il percorso e non avvia più la navigazione. Se l'app scelta manca, si apre un'altra app di mappe oppure il browser.
- **Pin sulla mappa:** risolti il mancato rendering del font (impostato `Noto Sans Regular` fornito da OpenFreeMap `liberty`/`fiord` su `SymbolLayer`) e la visualizzazione delle pillole prezzo (sostituiti `CircleLayer` + `SymbolLayer` separati con pillole vettoriali disegnate via `Canvas` registrate nello `Style` MapLibre).
- **Navigazione esterna errata:** sanitizzata l'etichetta URI `geo:` rimuovendo caratteri che interferivano con il parsing di Google Maps (parentesi, virgole, slash, `+`, `&`, `.`), formattazione coordinate `Locale.US`.
- Sostituita l'icona deprecata `Icons.Outlined.List` con `Icons.AutoMirrored.Outlined.List` in `ExploreScreen`.
