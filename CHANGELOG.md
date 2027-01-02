# Changelog

Tutte le modifiche rilevanti al progetto **APPieno** vengono documentate in questo file.
Il formato segue [Keep a Changelog](https://keepachangelog.com/it-IT/1.1.0/) e il progetto adotta [Semantic Versioning](https://semver.org/lang/it/).

## [Unreleased]

### Changed
- **Librerie:** aggiornate alle versioni più recenti compatibili con Android 16 (API 36), con Kotlin 2.3.21 e Android Gradle Plugin 8.13.2. MapLibre 11.13.5 include HarfBuzz e FreeType per disegnare i testi della mappa: le loro licenze sono nell'app.

### Security
- **OkHttp 4.12.1:** rifiuta otto certificati non più affidabili (CVE-2026-111943).

## [0.5.0] - 2026-12-31

### Changed
- **Android Auto:** passaggio da `PlaceListMapTemplate` a lista pura (`ListTemplate`) a schermo intero con badge colorati (`Più economico`, `Più vicino`, `Più economico · Vicino`, `Conviene`, fascia prezzo), normalizzazione Title Case dei nomi MIMIT e nuova schermata `Ordina e filtri` (`AutoOptionsScreen`) per cambiare rapidamente ordinamento, preferiti, servizio e raggio (2, 5, 10, 20 o 50 km, come sul telefono). I badge confrontano tutti i distributori trovati, non solo quelli visibili.

### Removed
- **Android Auto:** rimossa la mappa bloccata di `PlaceListMapTemplate` e il permesso `androidx.car.app.MAP_TEMPLATES`; le indicazioni continuano ad aprirsi nel navigatore dell'auto tramite `CarContext.ACTION_NAVIGATE`.

### Fixed
- **Android Auto:** corretto il blocco dell'app con preferiti senza GPS o elenco vuoto, presente dalla 0.4.0: la barra delle azioni conteneva due pulsanti con testo, ma `ListTemplate` e `MessageTemplate` ne ammettono uno solo.
- **Android Auto:** *Riprova* e il ritorno da un elenco vuoto non esauriscono più il limite di cinque schermate imposto da Android Auto.
- **Sincronizzazione MIMIT:** retry automatico sui reset di connessione transienti durante il download dei CSV giornalieri (non su timeout o rete assente) e rimozione dei file parziali dei download interrotti.

## [0.4.1] - 2026-12-31

### Fixed
- **Android Auto:** dichiarato il permesso `androidx.car.app.MAP_TEMPLATES` richiesto da `PlaceListMapTemplate`, che impediva l'avvio dell'app sullo schermo dell'auto.

## [0.4.0] - 2026-12-30

### Added
- **Android Auto:** elenco dei distributori vicini (`PlaceListMapTemplate`), preferiti accessibili anche senza GPS (`ListTemplate`), scelta del carburante attivo, dettaglio stazione con data MIMIT, gestione preferiti e avvio indicazioni verso il navigatore dell'auto.
- **Release:** i tag con suffisso (es. `-beta.1`) vengono pubblicati come pre-release su GitHub.

### Changed
- L'avviso di sicurezza invita a non usare il *telefono* mentre si guida, così da essere coerente con Android Auto.
- Informativa privacy e schermata *Privacy, fonti e licenze* spiegano quali dati delle stazioni passano ad Android Auto (Google) e al navigatore dell'auto.

### Fixed
- Il caricamento su Android Auto riusa `FilterStationsUseCase` (raggio Haversine e regola GPL solo servito), gestisce il database vuoto ed evita race condition sul ciclo di vita.

## [0.3.3] - 2026-12-29

### Removed
- **Verifica dell'ultimo prezzo** nella scheda della stazione. Il servizio del ministero che usava non ha condizioni d'uso pubblicate. Restano i prezzi del file giornaliero.

### Changed
- **Privacy, fonti e licenze:** la schermata dichiara le posizioni corrette con OpenStreetMap e il copyright. L'informativa aggiunge la copia locale della mappa, i dati tecnici ricevuti dai servizi e i diritti di chi scrive un'email.
- I testi pubblici non chiamano più "ufficiali" i prezzi: li comunicano i gestori al ministero.

### Fixed
- Le richieste di rete dichiarano la versione reale dell'app, non sempre la 0.1.

## [0.3.2] - 2026-12-29

### Fixed
- **Altri 74 distributori nel posto giusto:** il ministero li pubblica a più di 1 km dal punto reale, in alcuni casi in un altro comune o in mare. Ora mappa, distanza, percorso e indicazioni usano la posizione confermata dall'indirizzo.

## [0.3.1] - 2026-12-29

### Security
- Ogni APK pubblicato ha un'attestazione firmata che dimostra che è stato compilato da questo repository.

### Fixed
- **Distributore IP di Suello (SS 36, km 41+650):** il ministero lo pubblica a 4,8 km dal punto reale. Ora mappa, distanza, percorso e indicazioni usano la posizione giusta, dal primo aggiornamento dei dati.

## [0.3.0] - 2026-12-28

### Added
- **Cerca un luogo:** un pulsante sulla mappa trova un paese, una frazione, una via o un'isola e mostra i prezzi lì intorno, senza calcolare un percorso. Il testo va a Photon (komoot), con un avviso al primo uso; la posizione non viene mai inviata.

### Fixed
- **La posizione è quella di adesso.** La centratura e la partenza del percorso non riusano più una posizione di minuti prima. Se il telefono non risponde o ha la posizione spenta, l'app lo dice invece di mostrare un punto vecchio.
- **La mappa resta sull'Italia.** Spostandola oltre il confine torna indietro da sola: il limite segue la forma del Paese, isole comprese, al posto di un rettangolo che includeva parti di Francia, Croazia e Tunisia.

## [0.2.0] - 2026-12-27

### Added
- **Mappa a tutto schermo con pannello trascinabile:** prezzo minimo, carburante, filtri e percorso in basso, elenco nello stesso pannello.
- **Solo mappa:** il pannello si abbassa fino a una barra sottile con la data dei prezzi, trascinandolo o con un pulsante.
- **"Cerca in questa zona" cerca in tutta l'area inquadrata.** Senza posizione l'app ricorda sul telefono l'ultima zona cercata.
- Avvisi distinti per permesso negato, posizione spenta e posizione fuori dall'Italia, con il collegamento alle impostazioni.
- **Prezzo in evidenza** in Esplora, nel percorso e nel dettaglio, con un pannello ispirato al totem dei distributori.
- Font Overpass (OFL-1.1) incorporato nell'app.
- Numero di risultati nel pulsante dei filtri e pulsante Chiudi in tutti i fogli.
- Data dei dati e avviso sul prezzo alla pompa anche nei preferiti.
- Test JVM sui contrasti dei colori in chiaro e scuro.

### Changed
- Il permesso di posizione si chiede una volta, alla prima apertura, invece che dal pulsante di centratura.
- Senza posizione l'app mostra l'Italia e invita a scegliere una zona, invece di partire da Roma.
- La mappa si ferma poco oltre i confini italiani, e l'app dichiara che copre solo l'Italia.
- Nuova grafica di tutte le schermate, in chiaro e scuro, con stati selezionati più evidenti.
- Sulla mappa, quando i prezzi si sovrappongono, resta visibile il più basso; gli altri sono punti colorati da toccare.
- "Includi carburanti speciali" si trova nei filtri e si azzera con loro.
- Badge delle insegne neutri, senza colori che richiamano le compagnie.
- Nelle Impostazioni la scheda "Ricerca" si chiama "Distributori".
- Compose BOM `2026.03.01`.

### Removed
- **Ricerca nella schermata Esplora.** Luoghi e distributori si cercano solo come destinazione, in Percorso.

## [0.1.1] - 2026-12-26

### Added
- **Avvisi di licenza nell'APK:** `THIRD_PARTY_NOTICES.txt` e il testo della GPL, con un link nella schermata legale.
- **Attribuzione della mappa sempre leggibile**, senza toccare l'icona (i).
- Link per segnalare gli errori della mappa, chiesto dai termini FOSSGIS.
- Informativa sulla privacy in francese.
- Email di contatto in README, informativa, sicurezza e descrizioni degli store.
- `scripts/bump-version.sh` calcola la nuova versione dai commit.
- `scripts/protect-repo.sh` riserva al proprietario `main` e i tag di release su GitHub.

### Changed
- Licenza precisata: `GPL-3.0-only`, copyright `fralaltro-ai`.
- Schermate di elenco e dettaglio con distributori e prezzi inventati.

### Fixed
- **Privacy:** corretta la frase secondo cui la posizione esce solo con un percorso. Anche la zona della mappa, che all'apertura può essere quella intorno a te, arriva a OpenFreeMap.
- **Data dei prezzi:** i testi dicono ora che il file riporta i prezzi in vigore alle 8 del giorno prima.
- Documenti: termini FOSSGIS, requisiti di F-Droid e IzzyOnDroid, bozza Data Safety e avviso sulla chiave di firma.

## [0.1.0] - 2026-12-25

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

- **Italiano, inglese e francese** in tutta l'app, compresi formati di numeri e date e i nomi dei luoghi sulla mappa. La lingua segue il telefono oppure si sceglie nelle Impostazioni; per le altre lingue si usa l'inglese.
- **Tema chiaro, scuro o di sistema**, mappa compresa, senza riavviare l'app.
- **Destinazione libera nel percorso:** ricerca di luoghi, con numero civico, oppure di distributori, scelti con un selettore. In alternativa, pressione prolungata sulla mappa. I suggerimenti durante la digitazione si attivano nelle Impostazioni.
- **Posizione lungo il tragitto:** ogni stazione mostra a che chilometro si trova e quanto dista dal percorso. L'ordinamento "Distanza" segue l'ordine di marcia.
- Condivisione di una stazione dalla sua scheda.
- **APK firmati nelle GitHub Release**, pubblicati a ogni tag, e `scripts/create-signing-key.sh` per creare la chiave di firma.
- Livello di prezzo indicato anche a parole, non solo con il colore.
- Test per Photon, OSRM, verifica live, geometria del percorso e formati.

### Changed
- **Impostazioni divise in due schede:** Ricerca e App.
- **Nuova veste grafica:** palette unica crema, inchiostro e arancio, contrasto dei testi di almeno 4,5:1, prezzo in evidenza, pulsante Percorso accanto a Lista sulla mappa, filtri separati dalle impostazioni.
- **Indicazioni verso l'indirizzo:** Google Maps riceve l'indirizzo del distributore quando ha via e numero civico, altrimenti le coordinate. Un pulsante permette di usare comunque le coordinate.
- **Percorso più preciso:** si usa la geometria completa di OSRM. Prima la linea poteva distare oltre 2 km dalla strada e il corridoio sceglieva stazioni sbagliate.
- La scelta "Google Maps, se installato" è quella predefinita per le indicazioni.
- Nuova dipendenza Conscrypt per Android 8 e 9: il server dei percorsi accetta solo TLS 1.3.
- **Nuovo nome:** l'app si chiama **APPieno** (`io.github.fralaltro_ai.appieno`). Il nome precedente, PrezzoPieno, coincideva con un servizio già attivo sugli stessi dati. Preferiti e impostazioni della vecchia app non vengono trasferiti.
- **Nuovo logo:** una A il cui foro interno è un serbatoio pieno quasi fino all'orlo. Icona adattiva con livello monocromatico, sorgenti in `design/`.
- Android 16 (API 36) come piattaforma di compilazione e di destinazione, con Android Gradle Plugin 8.9.3.
- UI `ExploreScreen` ottimizzata: barra di ricerca compatta da 44 dp, filtro compatto con badge contatore, riga unica scorrevole di chip (carburanti, standard/speciali, percorso), barra rapida di ordinamento in vista lista (`Prezzo`, `Distanza`, `Convenienza`, `Recenti`), toggle flottante centrale Mappa/Lista e pulsante *"Cerca in questa zona"* visibile solo dopo spostamento reale (> 0.4 km).
- `StationDetailSheet`: visualizzazione delle coordinate MIMIT esatte per verifica immediata.
- Aggiornati `AboutLegalScreen`, `PRIVACY_POLICY.md`, `docs/COMPLIANCE_AND_LICENSES.md`, `docs/ARCHITECTURE.md` e `docs/DECISIONS.md` (ADR-006) per documentare l'uso opzionale di OSRM.

### Fixed
- **Partenza del percorso:** parte dalla posizione GPS e non più dal centro della mappa. Senza posizione l'app lo dice, chiede il permesso oppure propone di partire dal centro della mappa.
- **GPS mai attivato** sui telefoni senza servizio di posizione di rete: ora si interrogano insieme tutti i provider disponibili.
- **Errori del percorso spiegati:** niente rete, servizio occupato e nessuna strada hanno messaggi diversi. La linea retta è dichiarata come stima, tratteggiata, con "Riprova".
- **Verifica live:** le date usano i campi realmente restituiti dal servizio.
- **Scheda del distributore:** nome, condivisione e preferito restano visibili anche dopo la verifica dell'ultimo prezzo.
- **Telefono in orizzontale:** la tastiera non copre più il campo della destinazione e il pulsante della posizione non è più tagliato.
- **Testo molto grande:** i pulsanti non coprono più l'attribuzione della mappa, ora in alto, e le voci del menu restano su una riga.
- **Tema scuro:** Lista e Percorso hanno colori diversi.
- **Indirizzi sporchi:** in 116 stazioni una parte del nome finiva nell'indirizzo.
- **Insegne:** non vengono più confuse quelle che contengono per caso "ip", "rep" o "erg".
- **Privacy:** corretta l'affermazione secondo cui la posizione non lascia mai il telefono. Quando si chiede un percorso, partenza e arrivo vanno al server OSRM.
- **Lista ferma nel posto sbagliato:** quando cambiano filtri, carburante, ordinamento, zona o percorso, la lista torna alla prima stazione. Preferiti e aggiornamento dei prezzi non spostano la vista.
- **Google Maps:** il pulsante "Indicazioni" (prima "Naviga qui") mostra il percorso e non avvia più la navigazione. Se l'app scelta manca, si apre un'altra app di mappe oppure il browser.
- **Pin sulla mappa:** risolti il mancato rendering del font (impostato `Noto Sans Regular` fornito da OpenFreeMap `liberty`/`fiord` su `SymbolLayer`) e la visualizzazione delle pillole prezzo (sostituiti `CircleLayer` + `SymbolLayer` separati con pillole vettoriali disegnate via `Canvas` registrate nello `Style` MapLibre).
- **Navigazione esterna errata:** sanitizzata l'etichetta URI `geo:` rimuovendo caratteri che interferivano con il parsing di Google Maps (parentesi, virgole, slash, `+`, `&`, `.`), formattazione coordinate `Locale.US`.
- Sostituita l'icona deprecata `Icons.Outlined.List` con `Icons.AutoMirrored.Outlined.List` in `ExploreScreen`.
