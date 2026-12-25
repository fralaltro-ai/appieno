# Licenze di Terze Parti — ApPieno

Elenco delle librerie dichiarate in `gradle/libs.versions.toml` e relative licenze open source.

| Libreria / Artefatto | Versione | Licenza | Note |
|---|---|---|---|
| `androidx.core:core-ktx` | `1.15.0` | Apache-2.0 | Estensioni Kotlin AndroidX |
| `androidx.activity:activity-compose` | `1.9.3` | Apache-2.0 | Integrazione Activity + Compose |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.8.7` | Apache-2.0 | Lifecycle coroutine helpers |
| `androidx.lifecycle:lifecycle-runtime-compose` | `2.8.7` | Apache-2.0 | `collectAsStateWithLifecycle` |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.8.7` | Apache-2.0 | ViewModel per Compose |
| `androidx.compose:compose-bom` (UI, Graphics, Material 3, Material Icons Core, Tooling) | `2024.12.01` | Apache-2.0 | Toolkit UI Jetpack Compose |
| `androidx.navigation:navigation-compose` | `2.8.5` | Apache-2.0 | Navigazione Compose |
| `androidx.room:room-runtime`, `room-ktx`, `room-compiler` | `2.6.1` | Apache-2.0 | Database SQLite locale (KSP) |
| `androidx.datastore:datastore-preferences` | `1.1.1` | Apache-2.0 | Preferenze locali async |
| `androidx.work:work-runtime-ktx` | `2.10.0` | Apache-2.0 | Sincronizzazione opzionale Wi-Fi |
| `androidx.appcompat:appcompat` | `1.7.1` | Apache-2.0 | Lingua e tema scelti nell'app |
| `org.conscrypt:conscrypt-android` | `2.10.0` | Apache-2.0 (include BoringSSL) | TLS 1.3 su Android 8 e 9 |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | Apache-2.0 | Client HTTP leggero |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.9.0` | Apache-2.0 | Coroutine Kotlin |
| `org.maplibre.gl:android-sdk` | `11.8.0` | BSD-2-Clause | Rendering mappe vettoriali |
| `junit:junit` *(solo test)* | `4.13.2` | EPL-1.0 | Unit test JVM |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` *(solo test)* | `1.9.0` | Apache-2.0 | Test coroutine |
| `org.json:json` *(solo test)* | `20240303` | JSON License | Parsing JSON nei test JVM |

## Servizi Open Data & Dati Cartografici
- **Ministero delle Imprese e del Made in Italy — Osservaprezzi Carburanti**: Italian Open Data License v2.0 (IODL 2.0).
- **OpenStreetMap**: Open Database License (ODbL). `© OpenStreetMap contributors`.
- **OpenFreeMap**: tessere vettoriali pubbliche senza chiave. Attribuzione: OpenFreeMap, © OpenMapTiles, dati OpenStreetMap.
- **Photon (komoot)**: ricerca di indirizzi su dati OpenStreetMap, uso equo.
- **OSRM su server FOSSGIS**: calcolo dei percorsi su dati OpenStreetMap, uso ragionevole e non commerciale.
