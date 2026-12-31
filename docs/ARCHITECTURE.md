# Architettura — APPieno

APPieno adotta una Clean Architecture pragmatica a 3 layer (`data`, `domain`, `ui`) con MVVM + `StateFlow` (Unidirectional Data Flow) e dependency injection manuale tramite `AppContainer`.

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
    LOC --> AUTO["ApPienoCarAppService\n(Android Auto)"]
    UC --> AUTO
    DB --> AUTO
    PREFS --> AUTO
    UI -.->|on-demand| PHOTON["PhotonGeocoder\n(Komoot OSM)"]
    UI -.->|on-demand| OSRM["OsrmRouteClient\n(router.project-osrm.org)"]
```

## Layer

### `domain/`
- **Modelli:** `FuelCategory`, `ServiceFilter`, `RoadTypeFilter`, `FreshnessFilter`, `SortMode`, `PriceTier`, `Station`, `FuelPrice`, `StationWithPrice`, `ZoneStats`, `FilterResult`, `UserPreferences`, `GeocodingResult`, `RoutePoint`, `ActiveRoute`, `ThemeMode`, `NetworkError`. Nessuna etichetta: i testi stanno in `ui/components/Labels.kt`.
- **Utility pure:**
  - `GeoMath`: distanza Haversine (km), `BoundingBox`, semplificazione della linea a 50 m, distanza dal percorso e chilometro progressivo, linea retta di ripiego.
  - `NavigationUriBuilder`: etichette per URI `geo:`, collegamento Google Maps Directions con coordinate `Locale.US` e `postalAddress`, che ricava dall'indirizzo MIMIT una forma cercabile oppure `null` se mancano via o numero civico.
  - `Coverage`: area coperta (Italia), contorno semplificato del Paese e punto in cui riportare la mappa dopo un gesto. Mappa, posizione e `PhotonGeocoder` lo usano.
  - `SearchArea`: zona cercata, un centro con il raggio dei filtri oppure il rettangolo inquadrato (massimo 150 km di diagonale). `needsNewSearch` decide quando mostrare "Cerca in questa zona".
  - `resultsKey`: chiave di ricerca che riporta la lista in cima quando cambiano i risultati.
  - `ConvenienceCalculator`: costo stimato del pieno inclusa deviazione A/R (`prezzo * litri + (distanza * 2 * 1.25 / consumo) * prezzo`).
- **Use case:**
  - `FilterStationsUseCase`: applica filtri radiali, sul rettangolo inquadrato o su corridoio percorso (`routePolyline` / `routeCorridorKm`), regola GPL Italia (`SELF_ONLY` -> `SERVED_ONLY` automatico), calcolo media/delta/percentili colore (`<=25%` conveniente, `>=75%` caro) e ordinamento.

### `data/`
- **Parser streaming (`data/parser/`):**
  - `FuelNormalizer`: mappa `descCarburante` in `(FuelCategory, isSpecial)` preservando la stringa originale.
  - `MimitCsvParser`: legge riga per riga in memoria costante, estrae `Estrazione del YYYY-MM-DD`, auto-rileva delimitatore (`;` / `|`), ricongiunge indirizzi con delimitatori extra, valida bounding box Italia (`lat 35.0..47.5`, `lon 6.0..19.0`), scarta prezzi anomali (`<= 0.1` o `> 5.0`), fallback ISO-8859-1.
- **Database locale (`data/local/`):** Room SQLite (`FuelDatabase`).
- **Rete (`data/remote/`):**
  - `FuelSyncRepository`: download condizionale con `If-None-Match` / `If-Modified-Since` e gestione `304 Not Modified`. Se download o parsing falliscono, i dati locali precedenti restano intatti.
  - `PhotonGeocoder`: indirizzi per il percorso (`searchAddress`, `bbox` Italia) e luoghi per la mappa (`searchPlace`: solo città, frazioni, vie e isole dentro il contorno), su richiesta; durante la digitazione solo se l'utente attiva i suggerimenti. `lang` solo per inglese e francese, perché Photon rifiuta `it`.
  - `OsrmRouteClient`: calcolo percorso gratuito opzionale su `router.project-osrm.org` (geometria completa), al massimo una richiesta al secondo, solo quando l'utente chiede un percorso. Se fallisce si mostra una linea retta dichiarata come stima.
  - `HttpJson.kt`: richieste annullabili ed errori tipizzati (`NetworkError`), tradotti dalla UI.
  - Sotto Android 10 `ApPienoApp` registra Conscrypt, perché OSRM accetta solo TLS 1.3.
- **Posizione (`data/location/`):** `DeviceLocationProvider` basato esclusivamente su `LocationManager` / `LocationManagerCompat`; interroga insieme tutti i provider attivi.
- **Preferenze & Sync (`data/preferences/`, `data/sync/`):** Jetpack DataStore + `DailySyncWorker` (WorkManager opzionale su Wi-Fi dopo le 08:30).

### `ui/`
- **Lingua e tema:** `AppAppearance.kt` applica le scelte tramite AppCompat. Testi in `res/values` (inglese, riserva), `values-it`, `values-fr`.
- **Design System (`ui/theme/`, `ui/components/`):** palette crema, inchiostro e arancio, colori dei prezzi con varianti chiare e scure, font Overpass, molle comuni in `Motion.kt`. `Totem` mostra il prezzo chiave di una schermata; `PriceText` usa `tnum` e riduce il terzo decimale; `BrandBadge` è un monogramma neutro; `StationRow` è comune a lista e preferiti. `Controls.kt` e `SegmentedSelector` contengono pulsanti, chip, intestazioni dei fogli e stati vuoti. `ThemeContrastTest` controlla i contrasti WCAG.
- **Schermate:** `OnboardingScreen`; `ExploreScreen` con `ApPienoMap` a tutto schermo (MapLibre, stili `positron` e `dark` di OpenFreeMap, pillole prezzo disegnate con `Canvas`; la più economica vince quando si sovrappongono) e un pannello trascinabile (`ExploreSheet.kt`): chiuso mostra prezzo minimo o percorso, carburante, azioni e data dei dati; aperto aggiunge ordinamento ed elenco, nascosto lascia la mappa con una barra sottile per la data MIMIT. Da qui si aprono `FilterBottomSheet`; `RoutePlannerSheet` (destinazione di un percorso); `PlaceSearchSheet` (un luogo da guardare, con la logica in `PlaceSearch`); `StationDetailSheet`; `FavoritesScreen`; `SettingsScreen` (schede Distributori e App); `AboutLegalScreen`.
- **Qualità dei dati:** alcune stazioni hanno coordinate errate già nel file del ministero (circa lo 0,5% dista oltre 25 km dal proprio comune). L'app mostra sempre il comune dichiarato, ma corregge la posizione solo dei casi verificati a mano in `data/parser/StationCorrections.kt` (ADR-030).
- **Android Auto (`ui/auto/`):** basato su `androidx.car.app:app` (`minCarApiLevel = 5`, categoria `POI`, zero GMS, senza permesso `MAP_TEMPLATES`). `ApPienoCarAppService` accetta qualsiasi host in debug e solo gli host ufficiali in release (`HostValidator`). `NearbyStationsScreen` osserva il ciclo di vita, rispetta il limite del `ConstraintManager` e usa solo `ListTemplate` a schermo intero con badge smart (`AutoStationBadge`) calcolati da `AutoStationLoader` su tutti i risultati prima del troncamento, riusando `FilterStationsUseCase` (Haversine e regola GPL). `AutoOptionsScreen` offre selettori rapidi per ordinamento, preferiti, servizio e raggio. `StationDetailCarScreen` mostra prezzo, età, badge, indirizzo, avviso MIMIT, preferiti e avvia la navigazione dell'auto (`CarContext.ACTION_NAVIGATE`). `FuelPickerScreen` permette di cambiare il carburante attivo.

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
- MapLibre conserva le tessere della mappa in `mbgl-offline.db`, con il limite predefinito di 50 MB. L'app non lo cambia e non scarica zone in anticipo.
- Senza rete restano utilizzabili elenco, filtri e preferiti sulla cache locale.
- Senza permesso di posizione si cerca nella zona inquadrata. L'ultima cercata si salva in DataStore e si riapre all'avvio.
