# Architettura — ApPieno

ApPieno adotta una Clean Architecture pragmatica a 3 layer (`data`, `domain`, `ui`) con MVVM + `StateFlow` (Unidirectional Data Flow) e dependency injection manuale tramite `AppContainer`.

## Flusso Dati Principale

```mermaid
flowchart LR
    MIMIT["CSV MIMIT (HTTPS)\nanagrafica + prezzo_alle_8"] --> SYNC["FuelSyncRepository\n(OkHttp ETag/Last-Modified)"]
    SYNC --> PARSER["MimitCsvParser\n(streaming UTF-8 / ISO-8859-1)"]
    PARSER --> DB["FuelDatabase (Room / SQLite)\ntransazione atomica"]
    DB --> UC["FilterStationsUseCase\n(bounding box, Haversine, GPL rule,\npercentili, convenienza)"]
    LOC["DeviceLocationProvider\n(LocationManager nativo)"] --> UC
    PREFS["UserPreferencesRepository\n(DataStore)"] --> UC
    UC --> VM["ExploreViewModel\n(StateFlow)"]
    VM --> UI["Jetpack Compose UI\n+ MapLibre (OpenFreeMap)"]
    UI -.->|on-demand| LIVE["LiveStationClient\n(ospzApi by idImpianto)"]
    UI -.->|on-demand| PHOTON["PhotonGeocoder\n(Komoot OSM)"]
    UI -.->|on-demand| OSRM["OsrmRouteClient\n(router.project-osrm.org)"]
```

## Layer

### `domain/`
- **Modelli:** `FuelCategory`, `ServiceFilter`, `RoadTypeFilter`, `FreshnessFilter`, `SortMode`, `PriceTier`, `Station`, `FuelPrice`, `StationWithPrice`, `ZoneStats`, `FilterResult`, `UserPreferences`, `GeocodingResult`, `LiveStationInfo`, `RoutePoint`, `ActiveRoute`.
- **Utility pure:**
  - `GeoMath`: distanza Haversine (km), `BoundingBox`, `polylineBoundingBox`, `distanceToPolylineKm` (proiezione equirettangolare locale per ricerca lungo corridoio percorso) e `interpolateLine` (fallback offline).
  - `NavigationUriBuilder`: etichette per URI `geo:` e indirizzo Google Maps Directions, con coordinate `Locale.US`.
  - `resultsKey`: chiave di ricerca che riporta la lista in cima quando cambiano i risultati.
  - `ConvenienceCalculator`: costo stimato del pieno inclusa deviazione A/R (`prezzo * litri + (distanza * 2 * 1.25 / consumo) * prezzo`).
- **Use case:**
  - `FilterStationsUseCase`: applica filtri radiali o su corridoio percorso (`routePolyline` / `routeCorridorKm`), regola GPL Italia (`SELF_ONLY` -> `SERVED_ONLY` automatico), calcolo media/delta/percentili colore (`<=25%` conveniente, `>=75%` caro) e ordinamento.

### `data/`
- **Parser streaming (`data/parser/`):**
  - `FuelNormalizer`: mappa `descCarburante` in `(FuelCategory, isSpecial)` preservando la stringa originale.
  - `MimitCsvParser`: legge riga per riga in memoria costante, estrae `Estrazione del YYYY-MM-DD`, auto-rileva delimitatore (`;` / `|`), ricongiunge indirizzi con delimitatori extra, valida bounding box Italia (`lat 35.0..47.5`, `lon 6.0..19.0`), scarta prezzi anomali (`<= 0.1` o `> 5.0`), fallback ISO-8859-1.
- **Database locale (`data/local/`):** Room SQLite (`FuelDatabase`).
- **Rete (`data/remote/`):**
  - `FuelSyncRepository`: download condizionale con `If-None-Match` / `If-Modified-Since` e gestione `304 Not Modified`. Se download o parsing falliscono, i dati locali precedenti restano intatti.
  - `LiveStationClient`: verifica live opzionale via `idImpianto`.
  - `PhotonGeocoder`: geocoding opzionale con `bbox` Italia, invocato solo dopo conferma esplicita.
  - `OsrmRouteClient`: calcolo percorso gratuito opzionale su `router.project-osrm.org` (GeoJSON semplificato), invocato solo su azione esplicita *"Percorso"* con fallback offline in linea d'aria.
- **Posizione (`data/location/`):** `DeviceLocationProvider` basato esclusivamente su `LocationManager` / `LocationManagerCompat`.
- **Preferenze & Sync (`data/preferences/`, `data/sync/`):** Jetpack DataStore + `DailySyncWorker` (WorkManager opzionale su Wi-Fi dopo le 08:30).

### `ui/`
- **Design System (`ui/theme/`, `ui/components/`):** palette editoriale stradale Material 3 light/dark, `PriceText` (`tnum`, terzo decimale ridotto/rialzato), `BrandBadge` vettoriale senza loghi trademark, icone vettoriali.
- **Schermate:** `OnboardingScreen`, `ExploreScreen` (barra compatta, chip scorrevoli, mappa MapLibre + OpenFreeMap con pillole prezzo disegnate via `Canvas` e font `Noto Sans Regular` + layer polyline percorso, toggle flottante Mappa/Lista, quick sort bar in lista, `RoutePlannerSheet`, `FilterBottomSheet`), `StationDetailSheet` (con coordinate MIMIT visibili), `FavoritesScreen`, `SettingsScreen`, `AboutLegalScreen`.

## Schema Database Room (SQLite)

| Tabella | Colonne principali | Indici |
|---|---|---|
| `stations` | `idImpianto` (PK), `gestore`, `bandiera`, `tipoImpianto`, `nomeImpianto`, `indirizzo`, `comune`, `provincia`, `lat`, `lon`, `isWhitePump` | `(lat, lon)`, `comune`, `provincia`, `bandiera` |
| `fuel_prices` | `id` (PK auto), `idImpianto`, `descCarburante`, `fuelCategory`, `isSpecial`, `price`, `isSelf`, `updatedAtMillis` | `idImpianto`, `(fuelCategory, isSpecial, price)` |
| `favorites` | `idImpianto` (PK), `addedAtMillis` | — |
| `sync_metadata` | `id` (PK = 1), `extractionDate`, `syncedAtMillis`, `anagraficaEtag`, `anagraficaLastModified`, `prezziEtag`, `prezziLastModified`, `stationCount`, `priceCount` | — |

## Strategia Caching & Offline
- I due CSV MIMIT vengono importati in una singola transazione SQLite atomica (`replaceDataset`).
- Gli header HTTP `ETag` e `Last-Modified` evitano download inutili (`304 Not Modified`).
- In assenza di rete o permesso GPS, l'app resta 100% utilizzabile su cache locale, ricerca testuale e preferiti.
