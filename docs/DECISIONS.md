# Architecture Decision Records (ADR)

## ADR-001: Download CSV ufficiali locali vs API remote geolocalizzate
- **Stato:** Accettato
- **Contesto:** Inviare coordinate GPS verso endpoint remoti espone la posizione dell'utente e introduce dipendenza da servizi terzi.
- **Decisione:** Scaricare i due CSV ufficiali MIMIT (`anagrafica_impianti_attivi.csv` e `prezzo_alle_8.csv`) e indicizzarli localmente in Room. Le query geografiche avvengono solo sul dispositivo.
- **Conseguenze:** La ricerca delle stazioni non invia la posizione a nessuno, funzionamento offline completo, zero backend; richiede ~1 import atomico giornaliero in streaming.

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

## ADR-007: Nome APPieno, identificativo definitivo e API 36
- **Stato:** Accettato
- **Contesto:** "PrezzoPieno" è già il nome di un servizio attivo sugli stessi dati MIMIT. Google Play chiede API 36 dal 31 agosto 2026.
- **Decisione:** Rinominare l'app in APPieno con `applicationId` `io.github.fralaltro_ai.appieno`; compilare e puntare ad API 36 con AGP 8.9.3 e Gradle 8.11.1.
- **Conseguenze:** Dopo la pubblicazione l'identificativo non si può più cambiare. APPieno si installa come app separata dalla precedente.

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
- **Stato:** Sostituito in parte da ADR-016 (i suggerimenti si attivano solo nelle Impostazioni) e da ADR-020 (nessuna ricerca nella schermata Esplora)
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

## ADR-015: Indicazioni verso l'indirizzo quando è affidabile
- **Stato:** Accettato
- **Contesto:** Alcune coordinate del ministero sono sbagliate. Gli indirizzi però non sono tutti cercabili: molti hanno solo la chilometrica, "SNC" o il nome senza "Via".
- **Misura:** Su campioni del file del 24/12/2026 cercati in Google Maps, 57 indirizzi su 60 con via e numero civico sono stati trovati, 49 entro 300 m dalle coordinate. Fra le chilometriche ne sono stati trovati 3 su 15 e in autostrada 4 su 15. Aggiungere il marchio peggiora il risultato.
- **Decisione:** Google Maps riceve l'indirizzo se contiene via e numero civico (circa il 38% delle stazioni), altrimenti le coordinate. Quando si usa l'indirizzo, la scheda offre anche "Usa le coordinate". Le altre app ricevono sempre le coordinate, perché spesso cercano senza rete.
- **Conseguenze:** Il punto sulla mappa e il calcolo del percorso usano ancora le coordinate del ministero.

## ADR-016: Destinazione divisa in luoghi e distributori
- **Stato:** Accettato
- **Contesto:** Nel percorso comparivano insieme indirizzi e distributori mentre si scriveva, e i distributori distraevano dalla ricerca di un luogo.
- **Decisione:** Un selettore a due voci, con "Luoghi" già scelto. La ricerca parte con il pulsante Cerca. I risultati durante la digitazione valgono per entrambe le voci, ma sono spenti finché non si attivano nelle Impostazioni. L'avviso sui servizi online ha una preferenza separata.
- **Conseguenze:** Un tocco in più per cercare, ma nulla parte senza una richiesta esplicita.

## ADR-017: Grafia "APPieno"
- **Stato:** Accettato
- **Contesto:** Il nome scelto in ADR-007 era scritto "ApPieno". Con le due P maiuscole si legge meglio e richiama la parola "app".
- **Decisione:** Usare "APPieno" ovunque l'utente veda il nome: app, testi, store, documenti e banner.
- **Conseguenze:** Identificativo, nome del repository e nomi interni del codice (`ApPienoApp`, `ApPienoMap`, `Theme.ApPieno`) non cambiano.

## ADR-018: APK firmati su GitHub, compatibili con Google Play
- **Stato:** Accettato
- **Contesto:** Gli APK devono essere scaricabili da GitHub senza ostacolare una futura pubblicazione su Google Play. Android aggiorna un'app solo se la firma non cambia.
- **Decisione:** Pubblicare su GitHub soltanto APK di release firmati con una chiave stabile, da usare poi anche in Play App Signing. Il workflow fallisce se la chiave manca. L'AAB resta un artifact. Nessun aggiornamento dall'interno dell'app, vietato dalle norme di Play.
- **Conseguenze:** La chiave va creata e custodita dal proprietario (`scripts/create-signing-key.sh`). Perderla impedisce ogni aggiornamento. Gli APK di debug della CI servono solo ai test, perché la loro firma cambia a ogni esecuzione.

## ADR-019: Numero di versione calcolato dai commit
- **Stato:** Accettato
- **Contesto:** Versione e `versionCode` si aggiornavano a mano, con il rischio di dimenticarli o di scegliere un incremento sbagliato.
- **Decisione:** `scripts/bump-version.sh` ricava l'incremento dai Conventional Commits che toccano file destinati all'APK. Uno script locale, senza nuove dipendenze. Commit, tag e push restano manuali.
- **Conseguenze:** Il tipo del commit deve essere corretto. Le modifiche ai soli documenti non generano versioni. Il livello si può forzare con un argomento.

## ADR-020: Ricerca di testo solo nel percorso
- **Stato:** Sostituito in parte da ADR-028
- **Contesto:** La barra di ricerca in Esplora occupava la parte dello schermo più scomoda da raggiungere e ripeteva quella del percorso, con regole diverse per l'invio del testo a Photon.
- **Decisione:** Togliere la ricerca da Esplora. L'unica ricerca dell'app è quella della destinazione, in Percorso, con l'avviso iniziale e i suggerimenti spenti all'inizio.
- **Conseguenze:** Un comune si raggiunge spostando la mappa, tenendo premuto un punto o con un percorso. Si perde la ricerca senza rete di comuni e distributori da Esplora; i distributori si cercano ancora come destinazione. Photon riceve testo da un solo punto dell'app.

## ADR-021: Sistema visivo ispirato al totem dei prezzi
- **Stato:** Accettato
- **Contesto:** Un elemento selezionato si distingueva dallo sfondo solo 1,14:1 in chiaro, il prezzo minimo era un testo piccolo e i badge richiamavano i colori delle compagnie.
- **Decisione:** Conservare Ink, Cream e Orange. Il prezzo chiave sta in un pannello scuro con cifre grandi, l'arancione segna una sola azione per schermata, la selezione ha riempimento pieno e, nei chip, un segno di spunta. Font Overpass incorporato (OFL-1.1), nato dai caratteri della segnaletica stradale. Compose BOM `2026.03.01` (Material 3 `1.4.0`), l'ultimo compatibile con Kotlin 2.0.21 e `compileSdk` 36.
- **Alternative scartate:** Material 3 `1.5.0` richiede AGP 9.1, `compileSdk` 37 e Kotlin 2.2.20: è un aggiornamento separato. I font scaricabili passano da Google Play Services.
- **Conseguenze:** Circa 319 KB in più nel sorgente per il font. Overpass assegna larghezza zero a "·": nei testi si usa "•".

## ADR-022: Mappa a tutto schermo con pannello inferiore
- **Stato:** Accettato
- **Contesto:** Mappa ed elenco si escludevano a vicenda e i controlli stavano in alto.
- **Decisione:** Mappa da bordo a bordo e pannello trascinabile. L'altezza del pannello chiuso segue il suo contenuto, fino al 60% dello schermo, così regge anche testi molto grandi. Il pannello si apre anche con un pulsante e si chiude con Indietro. La mappa riceve come margine l'area coperta, quindi posizione e percorso restano visibili.
- **Conseguenze:** Il dettaglio è un foglio sopra il pannello, che conserva il punto dell'elenco. Data del file MIMIT e avviso sul prezzo alla pompa stanno nel pannello chiuso.

## ADR-023: Mappa da sola con barra dei dati
- **Stato:** Accettato (completa ADR-022)
- **Contesto:** Il pannello si apriva sull'elenco ma non si poteva abbassare: la mappa non aveva mai tutto lo schermo.
- **Decisione:** Il pannello ha tre posizioni: elenco, riepilogo e solo mappa. Nella terza resta una barra sottile con maniglia, data MIMIT e avviso sul prezzo alla pompa, perché i prezzi sono ancora sulla mappa. Un pulsante fa lo stesso per chi non può trascinare. Il pannello torna da solo con un punto scelto, un percorso o una ricerca senza risultati. Se il riepilogo non entra nello schermo, la data passa in cima.
- **Conseguenze:** Material 3 `1.4.0` scambia per un trascinamento un cambio di altezza oltre 56 dp. `ExploreScreen` legge quindi la posizione prima che la nuova altezza sia applicata e la ripristina.

## ADR-024: Permesso all'avvio e ricerca nella zona inquadrata
- **Stato:** Accettato
- **Contesto:** La posizione si chiedeva solo dal pulsante di centratura. Fino ad allora l'app mostrava i prezzi entro 10 km da Roma, e "Cerca in questa zona" ignorava ciò che era inquadrato.
- **Decisione:** Chiedere il permesso una volta, alla prima apertura di Esplora, dopo una frase nell'onboarding. Senza posizione si mostra l'Italia, senza prezzi, e si cerca nel rettangolo inquadrato, fino a 150 km di diagonale. L'ultima zona cercata a mano si salva sul telefono e si cancella quando arriva il permesso. Fra raggio e rettangolo vale l'ultima scelta.
- **Alternative scartate:** La ricerca automatica a ogni spostamento cambia elenco e prezzo minimo senza che nessuno lo chieda. Salvare l'ultima posizione GPS contraddice l'informativa.
- **Conseguenze:** Dopo due rifiuti Android non mostra più la finestra: l'app lo riconosce e porta alle impostazioni. Data Safety non cambia, perché la zona non lascia il telefono.

## ADR-025: Copertura limitata all'Italia
- **Stato:** Accettato; il limite della mappa è sostituito da ADR-027
- **Contesto:** I dati del ministero riguardano solo l'Italia, ma la mappa scorreva su tutto il mondo e una zona estera sembrava senza risultati per colpa dei filtri.
- **Decisione:** Il centro della mappa resta entro 1° di latitudine e 1,5° di longitudine dall'area coperta. Lo zoom minimo inquadra l'Italia intera. Oltre confine la mappa si vede, senza prezzi, e i percorsi possono partire dall'estero. I valori stanno solo in `domain/util/Coverage.kt`.
- **Conseguenze:** Per aggiungere un Paese servono una fonte di dati, il suo parser e un'area nuova. Nessuna struttura per più Paesi finché non ce n'è un secondo.

## ADR-026: Solo la posizione di adesso
- **Stato:** Accettato (completa ADR-013)
- **Contesto:** La centratura riusava una posizione di 10 minuti prima e, se il GPS non rispondeva, l'ultima nota di qualsiasi età. In viaggio indicava un punto lontano chilometri, anche come partenza di un percorso.
- **Decisione:** Chiedere sempre una posizione nuova. Dopo 20 secondi si accetta l'ultima nota solo se ha meno di 60 secondi. Con la posizione spenta compare l'avviso con le impostazioni.
- **Conseguenze:** La prima posizione al chiuso può richiedere più tempo o mancare; il pulsante mostra l'attesa e resta la ricerca di un luogo.

## ADR-027: Contorno dell'Italia
- **Stato:** Accettato (sostituisce il limite di ADR-025)
- **Contesto:** Il rettangolo con circa 110 km di margine comprendeva Corsica, Costa Azzurra, Croazia e Tunisia, dove non ci sono prezzi.
- **Decisione:** Un contorno semplificato, disegnato a mano, circa 15 km oltre il confine di terra, con mari e isole. Dopo un gesto la mappa torna al punto ammesso più vicino; con una vista ampia l'Italia resta inquadrata. I movimenti decisi dall'app non vengono corretti. Un limite rettangolare ferma i lanci veloci. Il contorno sta solo in `domain/util/Coverage.kt` e non è il confine di nessuno Stato.
- **Alternative scartate:** Un confine geografico preciso richiede dati e una licenza in più. Un velo sull'estero appesantisce la mappa.
- **Conseguenze:** Vicino al confine si vede sempre un tratto estero. Un utente oltre il contorno legge "Sei fuori dall'Italia" e cerca il luogo per nome.

## ADR-028: Ricerca di un luogo sulla mappa
- **Stato:** Accettato (sostituisce in parte ADR-020)
- **Contesto:** Per vedere i prezzi in un paese bisognava trascinare la mappa o calcolare un percorso.
- **Decisione:** Un pulsante sulla mappa apre la ricerca di un luogo, senza percorso. Photon riceve solo il testo, con un avviso proprio al primo uso e i suggerimenti spenti all'inizio. Si chiedono solo città, frazioni, vie e isole dentro il contorno: niente distributori né altri punti di interesse, e niente aree industriali o commerciali, che spesso portano nomi di aziende.
- **Alternative scartate:** L'elenco dei comuni ricavato dai dati MIMIT funziona senza rete, ma non trova vie, frazioni senza distributori e isole, e richiede una seconda logica di ricerca.
- **Conseguenze:** Serve la rete. Photon riceve testo da due punti dell'app. Il luogo scelto diventa la zona salvata solo senza il permesso di posizione.

## ADR-029: Governance del repository su GitHub
- **Stato:** Accettato (completa ADR-018)
- **Contesto:** Il repository è pubblico e deve accettare contributi esterni senza cedere il controllo su `main` e sulle release. I secret di firma erano leggibili da ogni workflow e le action seguivano tag che possono cambiare.
- **Decisione:** Pull request aperte a tutti, unite solo con l'approvazione del proprietario, la CI verde e un unico commit. Il proprietario può ancora fare push diretti, da cui dipende `bump-version.sh`. Chiave di firma in un environment con approvazione, separata dal job che pubblica. Action fissate allo SHA, APK con attestazione di provenienza, Dependabot mensile e raggruppato. `scripts/protect-repo.sh` contiene tutte le impostazioni.
- **Alternative scartate:** Le release immutabili impediscono di togliere gli APK dalle versioni vecchie. Un bot che chiude le segnalazioni ferme è solo rumore con pochi volumi. Le donazioni restano ferme finché non sono chiariti i termini FOSSGIS e le regole di Google Play.
- **Conseguenze:** Ogni release richiede un'approvazione in più. Con un solo proprietario nessun altro può approvare le sue modifiche: la sicurezza del suo account resta decisiva.

## ADR-030: Correzioni verificate delle posizioni
- **Stato:** Accettato
- **Contesto:** Alcune stazioni hanno coordinate sbagliate nel file del ministero. Mappa, distanza e percorso ne risentono. Se l'indirizzo è una progressiva chilometrica, anche le indicazioni portano nel punto sbagliato, perché usano le coordinate.
- **Decisione:** Un elenco breve in `data/parser/StationCorrections.kt`, per `idImpianto`, controllato a mano e applicato durante la lettura del file. Ogni correzione vale solo finché il ministero pubblica le stesse coordinate errate. La fonte della posizione è scritta accanto a ogni voce.
- **Criterio:** Il controllo del 2026-12-29 ha confrontato le stazioni che OpenStreetMap collega al ministero con `ref:mise`: 131 distano più di 1 km. Una entra nell'elenco solo se comune, via, civico, progressiva o un'altra scheda del ministero confermano il punto di OpenStreetMap e smentiscono quello pubblicato. Se la via è la stessa in entrambi i punti e nient'altro decide, la stazione resta com'è.
- **Limite:** L'elenco resta sotto i 100 punti. Le linee guida della licenza ODbL considerano non sostanziale un estratto di OpenStreetMap sotto quella soglia.
- **Alternative scartate:** La sostituzione automatica con le posizioni di OpenStreetMap: quando le due fonti non concordano, non è sempre OpenStreetMap ad avere ragione.
- **Conseguenze:** Nessun nuovo traffico di rete. Una correzione nuova arriva con una nuova versione dell'app e ha effetto al primo file aggiornato del ministero o con l'aggiornamento manuale dei prezzi.

## ADR-031: Licenza GPL-3.0-only
- **Stato:** Accettato (registra una scelta presente dalla prima versione)
- **Contesto:** APPieno è pubblico e distribuito come APK. La licenza deve essere compatibile con le librerie incluse e mantenere libere le versioni modificate che vengono distribuite.
- **Decisione:** GNU GPL, solo versione 3. Chi distribuisce l'app, anche modificata, deve offrire i sorgenti con la stessa licenza. È compatibile con le librerie Apache-2.0, mentre la GPL-2.0 da sola non lo è. È una licenza libera ammessa da F-Droid e non impedisce la pubblicazione su Google Play. Esclude garanzie e responsabilità nei limiti della legge.
- **Perché "solo versione 3":** Con "o successiva" chi riceve il codice potrebbe usare anche una futura GPL che oggi nessuno conosce.
- **Alternative scartate:** MIT e Apache-2.0 permettono versioni chiuse. La AGPL aggiunge obblighi per chi offre il programma in rete, ma APPieno non ha un server.
- **Conseguenze:** Chiunque può vendere una copia, purché rispetti la licenza. Per cambiare licenza servirà il consenso di chi ha contribuito, perché non c'è un accordo di cessione dei diritti. La licenza copre il codice, non il nome "APPieno". Parte del codice è scritta con l'aiuto dell'IA: la tutela d'autore di quelle parti è incerta, e con essa la possibilità di farvi valere la GPL.

## ADR-032: Rimozione della verifica dell'ultimo prezzo
- **Stato:** Accettato
- **Contesto:** Un pulsante nella scheda della stazione chiedeva i prezzi più recenti a `carburanti.mise.gov.it/ospzApi`, il servizio usato dal sito Osservaprezzi. Non sono state trovate condizioni d'uso, e la licenza IODL 2.0 è dichiarata per i file CSV, non per questo servizio.
- **Decisione:** Togliere la funzione. I prezzi vengono solo dai CSV pubblicati come open data.
- **Alternative scartate:** Tenere il pulsante dichiarando il rischio: l'autorizzazione resterebbe mancante.
- **Conseguenze:** Un servizio esterno in meno. I prezzi non sono mai più recenti del file giornaliero. La funzione può tornare solo con un'autorizzazione o con condizioni pubblicate.

## ADR-033: Integrazione Android Auto con Jetpack Car App Library
- **Stato:** Accettato (la scelta di `PlaceListMapTemplate` è superata da ADR-034)
- **Contesto:** L'app serve a confrontare i prezzi mentre si è in viaggio. Lo spike iniziale (`LocationProbeScreen`) contava solo le stazioni senza elenco, prezzi o navigazione e non rispettava i requisiti di qualità Android Auto.
- **Decisione:** Integrare Android Auto sullo stesso APK/AAB usando `androidx.car.app:app:1.8.0` (Apache-2.0, zero Google Play Services), `minCarApiLevel = 5` e categoria `POI`. `ApPienoCarAppService` usa `ALLOW_ALL_HOSTS_VALIDATOR` solo sulle build debug e `hosts_allowlist_sample` in release. Le schermate (`NearbyStationsScreen`, `StationDetailCarScreen`, `FuelPickerScreen`) riusano `FilterStationsUseCase` (incluso raggio Haversine e regola GPL solo servito), rispettano `ConstraintManager`, gestiscono il database vuoto e usano solo la posizione in foreground senza `ACCESS_BACKGROUND_LOCATION`. Le indicazioni partono tramite `CarContext.ACTION_NAVIGATE`.
- **Alternative scartate:** Mantenere la schermata di solo conteggio (rifiutata in review Google Play) o aggiungere Google Play Services (`FusedLocationProviderClient`), vietato dalla policy FOSS del progetto.
- **Conseguenze:** Una sola versione dell'app per GitHub, F-Droid e Google Play. L'avviso sulla sicurezza invita a non usare il *telefono* mentre si guida. Informativa privacy e testi in-app dichiarano che nomi, prezzi, indirizzi e distanze vengono passati ad Android Auto (Google).

## ADR-034: Android Auto a lista pura (`ListTemplate`) con filtri rapidi
- **Stato:** Accettato (supera la scelta di `PlaceListMapTemplate` in ADR-033)
- **Contesto:** Nei test su DHU in modalità Coolwalk la mappa gestita dall'host in `PlaceListMapTemplate` risulta rigida e poco utile: nessuna interazione libera (pan/zoom), nessun controllo sulla camera né prezzi sui pin e porzione di mappa coperta dalla lista. Google ammette una mappa disegnata dall'app anche per la categoria `POI` (`MapWithContentTemplate` con i permessi `MAP_TEMPLATES` e `ACCESS_SURFACE`), ma richiederebbe di disegnare MapLibre su una `Surface`, con gestione propria di gesti, tema scuro e area visibile.
- **Decisione:** Rimuovere `PlaceListMapTemplate` e il permesso `androidx.car.app.MAP_TEMPLATES`, sostituendoli con un `ListTemplate` puro a schermo intero. Arricchire le righe con badge colorati (`Più economico`, `Più vicino`, `Più economico · Vicino`, `Conviene`, fascia prezzo) e aggiungere `AutoOptionsScreen` (ordinamento prezzo/distanza/costo totale, preferiti, servizio, raggio 2/5/10/20/50 km). Le indicazioni aprono direttamente il navigatore dell'auto tramite `CarContext.ACTION_NAVIGATE`.
- **Alternative scartate:** Mappa propria con `MapWithContentTemplate` (costo e complessità sproporzionati per scegliere un distributore); dichiarare la categoria `NAVIGATION` (rifiutata in review Play senza navigazione turn-by-turn) oppure rimuovere del tutto Android Auto.
- **Conseguenze:** Schermata auto rapida, leggibile e con un permesso in meno (`MAP_TEMPLATES`). Mappa e anteprima percorso restano nell'app telefono e nel navigatore esterno. `ListTemplate` ammette una sola azione con testo nella barra (le opzioni sono un'icona) e conta come nuova schermata ogni cambio nei titoli delle righe (i valori delle opzioni stanno nel testo secondario).

## ADR-035: Dipendenze ferme all'ultimo insieme compatibile con API 36
- **Stato:** Accettato
- **Contesto:** La richiesta mensile di Dependabot non compilava. `core-ktx` 1.19 e successive, `navigation-compose` 2.10 e Compose 1.12 (BOM 2026.08) chiedono `compileSdk 37` e Android Gradle Plugin 9, una versione maggiore che Dependabot non propone. L'R8 incluso in AGP 8.13 è documentato solo fino a Kotlin 2.3.
- **Decisione:** Aggiornare alle ultime versioni che funzionano con `compileSdk 36`: AGP 8.13.2, Kotlin 2.3.21, `core-ktx` 1.18.0, BOM Compose 2026.06.01, `navigation-compose` 2.9.8. Le altre librerie prendono la versione proposta. `dependabot.yml` ignora le versioni che chiedono AGP 9, così le richieste future possono compilare.
- **Nota su OkHttp:** La 4.12.1 è firmata con una chiave diversa dalla 4.12.0, perché nel giugno 2026 il progetto è passato da Square alla fondazione Commonhaus (`lysine-dev`). Il passaggio è annunciato dalla fondazione e da Jake Wharton, e il confronto dei due jar mostra una sola classe nuova, l'elenco dei certificati rifiutati.
- **Alternative scartate:** Passare subito ad AGP 9 e `compileSdk 37`: tocca Gradle, plugin e comportamento dell'app, e va provato a parte. Aggiornare solo OkHttp: lascerebbe Dependabot sempre in errore.
- **Conseguenze:** L'APK pesa circa 6,6 MB in più, per la nuova libreria della mappa nelle quattro architetture. Lint e R8 chiedono più metaspace a Gradle: il limite passa da 512 MB a 1 GB. Le righe aggiunte a `dependabot.yml` vanno tolte con la migrazione ad AGP 9, da fare prima che Google Play chieda `targetSdk 37`. La versione del database Room resta 1: con la migrazione distruttiva, aumentarla cancellerebbe i preferiti.
