# Licenze di Terze Parti — APPieno

Elenco delle librerie dichiarate in `gradle/libs.versions.toml` e relative licenze open source. I testi completi e gli avvisi di copyright sono in [THIRD_PARTY_NOTICES.txt](app/src/main/assets/THIRD_PARTY_NOTICES.txt), incluso nell'APK.

| Libreria / Artefatto | Versione | Licenza | Note |
|---|---|---|---|
| `androidx.core:core-ktx` | `1.18.0` | Apache-2.0 | Estensioni Kotlin AndroidX |
| `androidx.activity:activity-compose` | `1.9.3` | Apache-2.0 | Integrazione Activity + Compose |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.8.7` | Apache-2.0 | Lifecycle coroutine helpers |
| `androidx.lifecycle:lifecycle-runtime-compose` | `2.8.7` | Apache-2.0 | `collectAsStateWithLifecycle` |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.8.7` | Apache-2.0 | ViewModel per Compose |
| `androidx.compose:compose-bom` (UI, Graphics, Material 3, Material Icons Core, Tooling) | `2026.06.01` | Apache-2.0 | Toolkit UI Jetpack Compose |
| `androidx.navigation:navigation-compose` | `2.9.8` | Apache-2.0 | Navigazione Compose |
| `androidx.room:room-runtime`, `room-ktx`, `room-compiler` | `2.8.5` | Apache-2.0 | Database SQLite locale (KSP) |
| `androidx.datastore:datastore-preferences` | `1.1.1` | Apache-2.0 | Preferenze locali async |
| `androidx.work:work-runtime-ktx` | `2.12.0` | Apache-2.0 | Sincronizzazione opzionale Wi-Fi |
| `androidx.appcompat:appcompat` | `1.8.0` | Apache-2.0 | Lingua e tema scelti nell'app |
| `androidx.car.app:app` | `1.8.0` | Apache-2.0 | Schermate per Android Auto |
| `org.conscrypt:conscrypt-android` | `2.10.0` | Apache-2.0 (include BoringSSL) | TLS 1.3 su Android 8 e 9 |
| `com.squareup.okhttp3:okhttp` | `4.12.1` | Apache-2.0 | Client HTTP leggero |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.11.0` | Apache-2.0 | Coroutine Kotlin |
| `org.maplibre.gl:android-sdk` | `11.13.5` | BSD-2-Clause, con parti di terzi | Rendering mappe vettoriali |
| `junit:junit` *(solo test)* | `4.13.2` | EPL-1.0 | Unit test JVM |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` *(solo test)* | `1.11.0` | Apache-2.0 | Test coroutine |
| `org.json:json` *(solo test)* | `20240303` | Pubblico dominio | Parsing JSON nei test JVM |

### Dipendenze transitive nell'APK
| Libreria | Licenza |
|---|---|
| Altri moduli `androidx.*` | Apache-2.0 |
| Kotlin stdlib | Apache-2.0 |
| Okio, Gson, Timber, Guava | Apache-2.0 |
| MapLibre Gestures `0.0.4` | BSD-2-Clause, con parti di terzi |
| MapLibre Java (GeoJSON, Turf) `6.0.1` | MIT nel repository, Apache-2.0 nel POM |
| Public Suffix List, dentro OkHttp | MPL-2.0 |
| HarfBuzz, dentro MapLibre Native | MIT (testo "Old MIT") |
| FreeType, dentro MapLibre Native | FreeType License, compatibile con GPL-3.0 |

Servono solo alla compilazione, perché R8 le toglie dall'APK (controllato in `mapping.txt` il 29 dicembre 2026): `kotlinx-serialization-core`, runtime `parcelize` di Kotlin, JetBrains annotations e JSpecify, tutte Apache-2.0.

### Font nell'APK
| Font | Versione | Licenza | Note |
|---|---|---|---|
| [Overpass](https://github.com/RedHatOfficial/Overpass) variabile | `4.000` | OFL-1.1 | Copyright 2021 The Overpass Project Authors. File di Google Fonts, non modificato, in `res/font/overpass.ttf` |

Tutte sono compatibili con la GPL-3.0. Quando cambi una versione, aggiorna anche `THIRD_PARTY_NOTICES.txt`.

## Servizi Open Data & Dati Cartografici
- **Ministero delle Imprese e del Made in Italy — Osservaprezzi Carburanti**: Italian Open Data License v2.0 (IODL 2.0). L'app corregge alcune posizioni, vedi ADR-030.
- **OpenStreetMap**: Open Database License (ODbL). `© OpenStreetMap contributors`. Fonte della mappa e delle posizioni corrette in `StationCorrections.kt`.
- **OpenFreeMap**: tessere vettoriali pubbliche senza chiave. Attribuzione: OpenFreeMap, © OpenMapTiles, dati OpenStreetMap.
- **Photon (komoot)**: ricerca di indirizzi su dati OpenStreetMap, uso equo.
- **OSRM su server FOSSGIS**: calcolo dei percorsi su dati OpenStreetMap, uso equo secondo i [termini FOSSGIS](https://www.fossgis.de/arbeitsgruppen/osm-server/nutzungsbedingungen/). L'uso commerciale è ammesso solo se il servizio non è parte sostanziale dell'offerta; la [pagina di OSRM](https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server) parla di solo uso non commerciale. Vale la regola più severa.
