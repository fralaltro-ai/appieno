# Conformità Legale, Licenze e Requisiti di Distribuzione

## 1. Open Data MIMIT — IODL 2.0
- Fonte obbligatoria citata in-app e nei documenti: *"Ministero delle Imprese e del Made in Italy – Osservaprezzi Carburanti, licenza IODL 2.0"*.
- La data ufficiale di estrazione del dataset (`Estrazione del YYYY-MM-DD`) viene mostrata nell'interfaccia.
- Disclaimer esplicito: APPieno è un'applicazione indipendente non affiliata né patrocinata dal MIMIT; i prezzi pubblicati alle 8:00 possono subire scostamenti infragiornalieri presso il singolo impianto.

## 2. Mappe & Geocoding
| Servizio | Condizioni verificate il 25 dicembre 2026 |
|---|---|
| OpenFreeMap | Uso libero senza chiave, attribuzione obbligatoria |
| Photon | Uso equo, nessuna garanzia di disponibilità |
| OSRM (FOSSGIS) | Uso ragionevole e non commerciale, massimo 1 richiesta/s, User-Agent valido, attribuzione. I termini tedeschi di FOSSGIS non sono stati esaminati per intero |
| Verifica live MIMIT | **Nessun termine pubblicato trovato: rischio aperto.** Si usa solo su tocco dell'utente, una stazione per volta |
| Google Maps URLs | Nessuna chiave richiesta |

- **OpenStreetMap (ODbL):** attribuzione `© OpenStreetMap contributors` visibile e cliccabile direttamente sulla mappa e nella schermata *Informazioni, Privacy e Licenze*.
- **OpenFreeMap:** attribuzione a OpenFreeMap, OpenMapTiles e OpenStreetMap; nessun download massivo o pre-caching di tile cartografiche.
- **Photon / Komoot:** nella schermata Esplora parte solo su richiesta. Nel percorso parte premendo Cerca, dopo l'avviso iniziale. I suggerimenti durante la digitazione partono solo se attivati nelle Impostazioni, con almeno 3 caratteri, pausa di 400 ms e annullamento della richiesta precedente.
- **OSRM (Project OSRM / OpenStreetMap):** server demo pubblico gratuito senza API key invocato **esclusivamente** su azione esplicita dell'utente nella funzione Percorso; se non risponde, l'app mostra una linea retta dichiarata come stima. Se l'app diventasse commerciale servirebbe un altro server.

## 3. Proprietà Intellettuale & Marchi
- Nessun logo ufficiale di compagnie petrolifere è presente nel codice o nelle risorse dell'app.
- Il componente `BrandBadge` mostra esclusivamente monogrammi geometrici e colori generici per orientamento visivo.
- **Nome e logo "APPieno":** i registri UIBM ed EUIPO non sono ancora stati consultati. Da fare prima della pubblicazione.
- I nomi delle bandiere e dei gestori sono riportati a scopo strettamente descrittivo/nominativo dai dataset pubblici MIMIT.

## 4. GDPR & Privacy
- Vedere [PRIVACY_POLICY.md](../PRIVACY_POLICY.md).
- Nessuna raccolta, trasmissione o profilazione verso server dello sviluppatore.
- Posizione elaborata sul dispositivo tramite `LocationManager`, tranne partenza e arrivo inviati a OSRM quando l'utente chiede un percorso; nessun log di coordinate nelle build release.
- `android:allowBackup="false"` e `data_extraction_rules.xml` configurati per evitare backup cloud involontari.

## 5. Sicurezza alla Guida
- L'app include un avviso discreto in Onboarding e Impostazioni che ricorda di consultare i prezzi esclusivamente a veicolo fermo.

## 6. Requisiti per Canale di Distribuzione

| Canale | Requisiti chiave verificati |
|---|---|
| **GitHub Releases** | Solo APK firmati, sempre con la stessa chiave (backup cifrato), `SHA256SUMS.txt` per ogni release, note da `CHANGELOG.md`. Il codice sorgente allegato al tag soddisfa la GPL-3.0. |
| **F-Droid / IzzyOnDroid** | Licenza GPL-3.0, zero GMS/Firebase/analytics, `dependenciesInfo` disabilitato (`includeInApk = false`, `includeInBundle = false`), metadati Fastlane `it-IT`, `en-US`, `fr-FR`, build riproducibile da sorgente. |
| **Google Play (opzionale)** | Android App Bundle (`.aab`), `targetSdk = 36`, sola localizzazione in foreground (mai `ACCESS_BACKGROUND_LOCATION`), modulo *Data Safety* coerente con `PRIVACY_POLICY.md`, dichiarazione sulle informazioni governative, test chiuso (12 tester / 14 giorni) per account personali recenti, stessa chiave di GitHub in Play App Signing, nessun aggiornamento dall'interno dell'app. Vedi `RELEASE_GUIDE.md`. |
