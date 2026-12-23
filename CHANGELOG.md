# Changelog

Tutte le modifiche rilevanti al progetto **PrezzoPieno** vengono documentate in questo file.
Il formato segue [Keep a Changelog](https://keepachangelog.com/it-IT/1.1.0/) e il progetto adotta [Semantic Versioning](https://semver.org/lang/it/).

## [Unreleased]

### Added
- Struttura iniziale progetto Android (`io.github.prezzopieno`) con Gradle Kotlin DSL, Version Catalog (`gradle/libs.versions.toml`), profilo a bassa RAM in `gradle.properties` e `dependenciesInfo` disabilitato per build FOSS.
- Script di ambiente isolato e replicabile: `scripts/setup-dev-env.sh`, `scripts/teardown-dev-env.sh`, `scripts/build-and-install.sh`.
- Governance e documentazione: `GEMINI.md`, `LICENSE` (GPL-3.0), `PRIVACY_POLICY.md`, `README.md`, `THIRD_PARTY_LICENSES.md`, `docs/ARCHITECTURE.md`, `docs/DECISIONS.md`, `docs/DEVELOPMENT.md`, `docs/RELEASE_GUIDE.md`, `docs/COMPLIANCE_AND_LICENSES.md`.
- Pipeline CI/CD GitHub Actions: `.github/workflows/ci.yml` e `.github/workflows/release.yml`.
- Data layer completo: `MimitCsvParser` streaming (UTF-8 / ISO-8859-1, auto-rilevazione `;` / `|`, validazione Italia e prezzi), `FuelNormalizer`, database Room `FuelDatabase`, `FuelSyncRepository` (OkHttp condizionale `ETag`/`Last-Modified` e transazione atomica), `LiveStationClient` e `PhotonGeocoder` on-demand.
- Location & preferenze: `DeviceLocationProvider` basato su `LocationManager` nativo (zero GMS), `UserPreferencesRepository` (DataStore), `DailySyncWorker` (WorkManager Wi-Fi dopo le 08:35).
- Domain layer: `GeoMath`, `ConvenienceCalculator`, `FilterStationsUseCase` (regola GPL Italia, percentili, media di zona, ordinamenti) con suite di unit test JVM.
- UI Jetpack Compose Material 3: design system chiaro/scuro editoriale, adaptive icon e `BrandBadge` 100% vettoriali, `PriceText` (`tnum`, terzo decimale ridotto/rialzato), `OnboardingScreen`, `ExploreScreen` (mappa MapLibre + OpenFreeMap + clustering + lista + ricerca offline-first + `FilterBottomSheet`), `StationDetailSheet`, `FavoritesScreen`, `SettingsScreen` e `AboutLegalScreen`.
- Metadati Fastlane `fastlane/metadata/android/it-IT/` pronti per F-Droid / IzzyOnDroid.
