# Architecture Decision Records (ADR)

## ADR-001: Download CSV ufficiali locali vs API remote geolocalizzate
- **Stato:** Accettato
- **Contesto:** Inviare coordinate GPS verso endpoint remoti espone la posizione dell'utente e introduce dipendenza da servizi terzi.
- **Decisione:** Scaricare i due CSV ufficiali MIMIT (`anagrafica_impianti_attivi.csv` e `prezzo_alle_8.csv`) e indicizzarli localmente in Room. Le query geografiche avvengono solo sul dispositivo.
- **Conseguenze:** Privacy totale, funzionamento offline completo, zero backend; richiede ~1 import atomico giornaliero in streaming.

## ADR-002: MapLibre Native + OpenFreeMap vs OSMDroid raster
- **Stato:** Accettato
- **Contesto:** Servono mappe nitide (light/dark), clustering fluido e pillole prezzo vettoriali senza chiavi API né server proprietari.
- **Decisione:** Usare `org.maplibre.gl:android-sdk` con stili vettoriali OpenFreeMap (oggi `positron` / `dark`) e GeoJSON Source (`CircleLayer` + `SymbolLayer`).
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

## ADR-010: Lingua e tema tramite AppCompat
- **Stato:** Accettato
- **Contesto:** Servono lingua e tema scelti nell'app da Android 8 in poi, con la mappa allineata al tema.
- **Decisione:** `AppCompatDelegate.setApplicationLocales` con `autoStoreLocales` per la lingua e `setDefaultNightMode` per il tema. Il tema è salvato in DataStore e letto prima della prima finestra. Non si usa `UiModeManager.setApplicationNightMode`: Android 16 salva per ogni app solo uno dei due valori e dopo un riavvio si perdeva la lingua.
- **Conseguenze:** `isSystemInDarkTheme()` segue la scelta ovunque, mappa compresa. La schermata di avvio disegnata dal sistema segue ancora il tema del telefono.

## ADR-011: Geometria completa del percorso, semplificata sul telefono
- **Stato:** Accettato
- **Contesto:** Con `overview=simplified` la Roma-Milano aveva 29 punti e si allontanava dalla strada fino a 2,09 km, più del corridoio da 1 km.
- **Decisione:** Chiedere `overview=full` e semplificare in locale con tolleranza di 50 m, solo per il filtro. La mappa disegna la linea completa.
- **Conseguenze:** Circa 100 KB per un viaggio lungo. La distanza dal percorso resta in linea d'aria: una stazione vicina può trovarsi sull'altra carreggiata, e l'app lo dichiara.

## ADR-012: Suggerimenti di indirizzi solo dopo il consenso
- **Stato:** Accettato
- **Contesto:** I suggerimenti inviano a Photon il testo mentre viene digitato. Prima la ricerca partiva solo su richiesta.
- **Decisione:** Al primo uso del percorso un avviso spiega chi riceve cosa e offre due scelte: suggerimenti durante la digitazione oppure solo premendo Cerca. Fino ad allora non parte alcuna richiesta. Minimo 3 caratteri, pausa di 400 ms, annullamento della richiesta precedente. La posizione non viene inviata.
- **Conseguenze:** La scelta si cambia nelle Impostazioni. La ricerca nella schermata Esplora resta locale, con Photon solo su richiesta.

## ADR-013: Posizione chiesta a tutti i provider insieme
- **Stato:** Accettato
- **Contesto:** Senza un servizio di posizione di rete, come sui telefoni senza Google, il provider `fused` non accende il GPS e la posizione non arrivava mai.
- **Decisione:** Interrogare insieme i provider attivi e usare la prima risposta, entro 20 secondi.
- **Conseguenze:** La prima risposta può essere meno precisa di quella GPS, ma è sufficiente per cercare stazioni.

## ADR-014: Conscrypt per TLS 1.3 su Android 8 e 9
- **Stato:** Accettato
- **Contesto:** `router.project-osrm.org` rifiuta TLS 1.2. Android supporta TLS 1.3 solo dalla versione 10, quindi su Android 8 e 9 il percorso reale non era mai disponibile.
- **Decisione:** Aggiungere `org.conscrypt:conscrypt-android` (Apache-2.0) e registrarlo come provider solo sotto API 29.
- **Alternative scartate:** `minSdk` 29 esclude telefoni ancora in uso; un altro server richiede una chiave API.
- **Conseguenze:** Circa 2,8 MB in più per architettura. Conscrypt va tenuto aggiornato perché contiene una copia di BoringSSL.
