# Conformità Legale, Licenze e Requisiti di Distribuzione

## 1. Open Data MIMIT — IODL 2.0
- Fonte obbligatoria citata in-app e nei documenti: *"Ministero delle Imprese e del Made in Italy – Osservaprezzi Carburanti, licenza IODL 2.0"*.
- La data di estrazione del dataset (`Estrazione del YYYY-MM-DD`) viene mostrata nell'interfaccia.
- Disclaimer esplicito: APPieno è un'applicazione indipendente non affiliata né patrocinata dal MIMIT; il file riporta i prezzi in vigore alle 8 del **giorno precedente** alla pubblicazione, quindi vale sempre quello esposto alla pompa. Il ministero definisce il dataset sperimentale.
- La licenza vieta un riuso che suggerisca carattere di ufficialità, e una violazione la fa cessare. I testi pubblici non chiamano quindi "ufficiali" i prezzi.
- L'app corregge alcune posizioni con OpenStreetMap (ADR-030) e lo dichiara nella schermata informativa, nel README e negli store.

## 2. Mappe & Geocoding
| Servizio | Condizioni verificate il 26 dicembre 2026 |
|---|---|
| OpenFreeMap | Uso libero senza chiave, anche commerciale, attribuzione obbligatoria. Chi integra il servizio deve avere almeno 18 anni |
| Photon | Uso equo, nessuna garanzia di disponibilità. L'uso commerciale non è trattato |
| OSRM (FOSSGIS) | [Termini FOSSGIS](https://www.fossgis.de/arbeitsgruppen/osm-server/nutzungsbedingungen/): attribuzione, link a [fixthemap](https://www.openstreetmap.org/fixthemap), email del gestore visibile sul sito e negli store, User-Agent valido, massimo 1 richiesta/s. Uso commerciale solo se il servizio non è parte sostanziale dell'offerta. Accesso revocabile in ogni momento. Email in `README.md`, `PRIVACY_POLICY.md` e descrizioni degli store |
| Google Maps URLs | Nessuna chiave richiesta |

- **OpenStreetMap (ODbL):** attribuzione `© OpenStreetMap contributors` scritta e cliccabile sulla mappa, accanto all'icona (i), e nella schermata *Informazioni, Privacy e Licenze*.
- **OpenFreeMap:** attribuzione a OpenFreeMap, OpenMapTiles e OpenStreetMap; nessun download massivo o pre-caching di tile cartografiche. MapLibre conserva sul telefono le tessere già viste, fino a 50 MB.
- **Photon / Komoot:** usato per la destinazione di un percorso e per cercare un luogo sulla mappa (solo paesi, frazioni, vie e isole). Parte premendo Cerca, dopo l'avviso mostrato al primo uso di ciascuna delle due ricerche. La posizione non viene inviata. I suggerimenti durante la digitazione partono solo se attivati nelle Impostazioni, con almeno 3 caratteri, pausa di 400 ms e annullamento della richiesta precedente.
- **OSRM (Project OSRM / OpenStreetMap):** server pubblico gratuito senza API key invocato **esclusivamente** su azione esplicita dell'utente nella funzione Percorso; se non risponde, l'app mostra una linea retta dichiarata come stima. Prima di accettare donazioni conviene scrivere a FOSSGIS: la vecchia policy OSRM avverte che l'accesso può essere tolto. Con un'app commerciale basata sui percorsi servirebbe un altro server.

## 3. Proprietà Intellettuale & Marchi
- Nessun logo ufficiale di compagnie petrolifere è presente nel codice o nelle risorse dell'app.
- Il componente `BrandBadge` mostra solo monogrammi su fondo neutro, senza forme o colori delle compagnie.
- **Nome e logo "APPieno":** i registri UIBM ed EUIPO non sono ancora stati consultati. L'app è già pubblica su GitHub: il controllo va fatto al più presto e comunque prima di Google Play.
- I nomi delle bandiere e dei gestori sono riportati a scopo strettamente descrittivo/nominativo dai dataset pubblici MIMIT.
- Negli screenshot con elenco e dettaglio di una stazione usare solo nomi, gestori, indirizzi e prezzi inventati.

## 4. GDPR & Privacy
- Vedere [PRIVACY_POLICY.md](../PRIVACY_POLICY.md).
- Nessuna raccolta, trasmissione o profilazione verso server dello sviluppatore.
- Posizione elaborata sul dispositivo tramite `LocationManager`, tranne la zona della mappa richiesta a OpenFreeMap, che all'apertura è centrata sul GPS se c'è il permesso, e partenza e arrivo inviati a OSRM quando l'utente chiede un percorso; il testo cercato va a Photon e non viene salvato; nessun log di coordinate nelle build release.
- Permesso chiesto una sola volta, alla prima apertura di Esplora, dopo la spiegazione nell'onboarding. Dopo un rifiuto l'app non lo chiede più da sola.
- Senza permesso, l'ultima zona cercata a mano, sulla mappa o scegliendo un luogo, resta solo sul telefono (DataStore) e si cancella quando arriva il permesso. Non deriva mai dal GPS.
- `android:allowBackup="false"` e `data_extraction_rules.xml` configurati per evitare backup cloud involontari.
- **Android Auto:** usa `androidx.car.app:app` (Apache-2.0, zero GMS) con sola posizione in foreground. I dati mostrati sul display dell'auto (nomi, prezzi, indirizzi e distanze delle stazioni) vengono passati ad Android Auto (Google), come dichiarato in `PRIVACY_POLICY.md` e nei testi dell'app.

## 5. Sicurezza alla Guida
- L'app include un avviso discreto in Onboarding e Impostazioni che chiede di non usare il telefono mentre si guida. Su Android Auto l'interfaccia usa solo template ufficiali `Car App Library` per limitare la distrazione.

## 6. Requisiti per Canale di Distribuzione

| Canale | Requisiti chiave verificati |
|---|---|
| **GitHub Releases** | Solo APK firmati, sempre con la stessa chiave (backup cifrato), `SHA256SUMS.txt` per ogni release, note da `CHANGELOG.md`. Il repository deve essere pubblico: solo così chi riceve l'APK può ottenere i sorgenti. |
| **F-Droid** | [Almeno 6 mesi di sviluppo in pubblico](https://f-droid.org/docs/Inclusion_Policy/), salvo eccezioni. Licenza GPL-3.0, zero GMS/Firebase/analytics, `dependenciesInfo` disabilitato (`includeInApk = false`, `includeInBundle = false`), metadati Fastlane `it-IT`, `en-US`, `fr-FR`, build riproducibile da sorgente. |
| **IzzyOnDroid** | **Oggi non ammissibile** secondo la sua [policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/): esclude le app con codice creato anche in parte da IA generativa e indica un limite di circa 30 MB per APK (la 0.1.0 pesa 56,6 MB). |
| **Google Play (opzionale)** | Android App Bundle (`.aab`), `targetSdk = 36`, sola localizzazione in foreground (mai `ACCESS_BACKGROUND_LOCATION`), modulo *Data Safety* coerente con `PRIVACY_POLICY.md`, fattore di forma Android Auto con revisione Car App Quality, dichiarazione sulle informazioni governative, dichiarazione trader o non trader, email pubblica, test chiuso (12 tester / 14 giorni) per account personali recenti, nome legale nell'informativa, stessa chiave di GitHub in Play App Signing, nessun aggiornamento dall'interno dell'app. Vedi `RELEASE_GUIDE.md`. |

## 7. Rischi aperti
Nessun testo può eliminarli. Verifica del 29 dicembre 2026; non è un parere legale.

| Tema | Che cosa resta incerto | Che cosa fare |
|---|---|---|
| Server OSRM | La [pagina di OSRM](https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server) ammette solo un uso ragionevole e **non commerciale**. I termini FOSSGIS sono più permissivi, ma il 29 dicembre non è stato possibile rileggerli | Niente donazioni, pubblicità o versioni a pagamento senza un altro server o un consenso scritto. Rileggere i termini FOSSGIS nel browser prima di Google Play |
| Titolare con pseudonimo | L'art. 13 del GDPR chiede l'identità del titolare. `fralaltro-ai` potrebbe non bastare | Inserire il nome legale nell'informativa prima di Google Play, che lo mostra comunque |
| Dati inviati a mappa, ricerca e percorsi | Per analogia con la sentenza Fashion ID (C-40/17), lo sviluppatore potrebbe essere considerato contitolare della sola trasmissione, anche se non riceve i dati | Tenere informativa e avvisi completi. Chiedere un parere se l'app cresce |
| Marchio "APPieno" | Un marchio simile potrebbe già esistere | Cercare nei registri UIBM ed EUIPO |
| Codice scritto con IA | La tutela d'autore di quelle parti è incerta, e con essa la forza della GPL | Vedi ADR-031 |
| Continuità dei servizi | Photon, OSRM e OpenFreeMap possono limitare o togliere l'accesso | L'elenco funziona anche senza |
