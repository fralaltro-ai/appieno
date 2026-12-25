# Architecture Decision Records (ADR)

## ADR-001: Download CSV ufficiali locali vs API remote geolocalizzate
- **Stato:** Accettato
- **Contesto:** Inviare coordinate GPS verso endpoint remoti espone la posizione dell'utente e introduce dipendenza da servizi terzi.
- **Decisione:** Scaricare i due CSV ufficiali MIMIT (`anagrafica_impianti_attivi.csv` e `prezzo_alle_8.csv`) e indicizzarli localmente in Room. Le query geografiche avvengono solo sul dispositivo.
- **Conseguenze:** Privacy totale, funzionamento offline completo, zero backend; richiede ~1 import atomico giornaliero in streaming.

## ADR-002: MapLibre Native + OpenFreeMap vs OSMDroid raster
- **Stato:** Accettato
- **Contesto:** Servono mappe nitide (light/dark), clustering fluido e pillole prezzo vettoriali senza chiavi API né server proprietari.
- **Decisione:** Usare `org.maplibre.gl:android-sdk` con stili vettoriali OpenFreeMap (`liberty` / `fiord`) e GeoJSON Source (`CircleLayer` + `SymbolLayer`).
- **Conseguenze:** Rendering vettoriale scalabile, ottimo dark mode notturno, zero API key; dimensione APK maggiore di una libreria solo raster ma ampiamente bilanciata dalla fluidità.

## ADR-003: `LocationManager` nativo vs Google Play Services (`FusedLocationProviderClient`)
- **Stato:** Accettato
- **Contesto:** Google Play Services viola il requisito di indipendenza da SDK proprietari e impedisce la pubblicazione su F-Droid.
- **Decisione:** Usare esclusivamente `LocationManager` / `LocationManagerCompat` nativo Android con solo `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` in foreground.
- **Conseguenze:** 100% FOSS e compatibile con telefoni de-Googled; gestione esplicita di provider disponibili, ultimo valore noto e timeout.

## ADR-004: Room + Bounding Box indicizzato + Haversine in Kotlin
- **Stato:** Accettato
- **Contesto:** SQLite su Android non include estensioni geospaziali standard (SpatiaLite) senza aumentare molto peso e complessità nativa.
- **Decisione:** Indice composito su `(lat, lon)` per il pre-filtro rettangolare veloce in SQL, seguito da calcolo esatto della distanza Haversine in Kotlin.
- **Conseguenze:** Query rapidissime su ~22.000 impianti italiani con zero dipendenze native aggiuntive.

## ADR-005: Dependency Injection manuale (`AppContainer`) vs Hilt/Dagger
- **Stato:** Accettato
- **Contesto:** I framework DI basati su annotation processing aumentano tempi di build e consumo RAM in ambienti leggeri CLI.
- **Decisione:** Usare un semplice `AppContainer` inizializzato in `ApPienoApp`; l'unico annotation processor del progetto è KSP per Room.
- **Conseguenze:** Build più rapide, minore uso di memoria, codice esplicito e immediato da leggere.

## ADR-006: Ricerca sul percorso via OSRM pubblico on-demand + fallback linea d'aria
- **Stato:** Accettato
- **Contesto:** L'utente vuole cercare i distributori lungo un tragitto verso una destinazione senza API key, backend proprietario né servizi a pagamento.
- **Decisione:** Usare il server demo pubblico gratuito OSRM (`router.project-osrm.org`, dati OpenStreetMap) solo su azione esplicita dell'utente (`OsrmRouteClient`), filtrando in locale gli impianti in Room entro un corridoio selezionabile (`1`, `2`, `5` km) calcolato con `GeoMath.distanceToPolylineKm`. Se offline o in errore, ripiegare automaticamente su un segmento interpolato in linea d'aria contrassegnato dal badge `Offline`.
- **Conseguenze:** Zero chiavi API e zero costi; il server demo OSRM non garantisce SLA elevati, quindi il fallback offline mantiene la funzione sempre utilizzabile.

## ADR-007: Nome ApPieno, identificativo definitivo e API 36
- **Stato:** Accettato
- **Contesto:** "PrezzoPieno" è già il nome di un servizio attivo sugli stessi dati MIMIT. Google Play chiede API 36 dal 31 agosto 2026.
- **Decisione:** Rinominare l'app in ApPieno con `applicationId` `io.github.fralaltro_ai.appieno`; compilare e puntare ad API 36 con AGP 8.9.3 e Gradle 8.11.1.
- **Conseguenze:** Dopo la pubblicazione l'identificativo non si può più cambiare. ApPieno si installa come app separata dalla precedente.

## ADR-008: Google Maps tramite Maps URLs
- **Stato:** Accettato
- **Contesto:** `google.navigation:` avvia subito la navigazione, mentre l'utente vuole prima vedere il percorso.
- **Decisione:** Usare `https://www.google.com/maps/dir/?api=1`, senza chiave API e senza `dir_action=navigate`. Le app si aprono gestendo `ActivityNotFoundException`, senza elencarle tutte in `<queries>`.
- **Conseguenze:** Senza Google Maps installato, lo stesso indirizzo si apre nel browser.

## ADR-009: Posizione della lista legata a una chiave dei risultati
- **Stato:** Accettato
- **Contesto:** Con chiavi stabili, `LazyColumn` segue la prima stazione visibile nella sua nuova posizione: dopo un cambio di filtro la vista restava a metà elenco.
- **Decisione:** `ExploreViewModel` pubblica insieme ai risultati una chiave (`resultsKey`) che descrive la ricerca. Quando cambia, `ScrollToTopOnChange` chiama `requestScrollToItem(0)` prima della misura successiva.
- **Conseguenze:** Nessuno sfarfallio. Le stazioni conservano chiavi stabili, quindi preferiti e nuovi prezzi non spostano la vista.
