# Conformità Legale, Licenze e Requisiti di Distribuzione

## 1. Open Data MIMIT — IODL 2.0
- Fonte obbligatoria citata in-app e nei documenti: *"Ministero delle Imprese e del Made in Italy – Osservaprezzi Carburanti, licenza IODL 2.0"*.
- La data ufficiale di estrazione del dataset (`Estrazione del YYYY-MM-DD`) viene mostrata nell'interfaccia.
- Disclaimer esplicito: PrezzoPieno è un'applicazione indipendente non affiliata né patrocinata dal MIMIT; i prezzi pubblicati alle 8:00 possono subire scostamenti infragiornalieri presso il singolo impianto.

## 2. Mappe & Geocoding
- **OpenStreetMap (ODbL):** attribuzione `© OpenStreetMap contributors` visibile e cliccabile direttamente sulla mappa e nella schermata *Informazioni, Privacy e Licenze*.
- **OpenFreeMap:** utilizzo soggetto a fair use; nessun download massivo o pre-caching di tile cartografiche.
- **Photon / Komoot:** servizio pubblico invocato **esclusivamente** su conferma esplicita dell'utente quando la ricerca locale offline non produce risultati (mai autocomplete a ogni tasto).
- **OSRM (Project OSRM / OpenStreetMap):** server demo pubblico gratuito senza API key invocato **esclusivamente** su azione esplicita dell'utente nella funzione *"Trova sul percorso"*; in assenza di rete usa fallback locale in linea d'aria.

## 3. Proprietà Intellettuale & Marchi
- Nessun logo ufficiale di compagnie petrolifere è presente nel codice o nelle risorse dell'app.
- Il componente `BrandBadge` mostra esclusivamente monogrammi geometrici e colori generici per orientamento visivo.
- I nomi delle bandiere e dei gestori sono riportati a scopo strettamente descrittivo/nominativo dai dataset pubblici MIMIT.

## 4. GDPR & Privacy
- Vedere [PRIVACY_POLICY.md](../PRIVACY_POLICY.md).
- Nessuna raccolta, trasmissione o profilazione verso server dello sviluppatore.
- Posizione GPS elaborata solo sul dispositivo tramite `LocationManager` nativo Android; nessun log di coordinate nelle build release.
- `android:allowBackup="false"` e `data_extraction_rules.xml` configurati per evitare backup cloud involontari.

## 5. Sicurezza alla Guida
- L'app include un avviso discreto in Onboarding e Impostazioni che ricorda di consultare i prezzi esclusivamente a veicolo fermo.

## 6. Requisiti per Canale di Distribuzione

| Canale | Requisiti chiave verificati |
|---|---|
| **GitHub Releases** | Firma stabile con keystore offline dedicato (backup cifrato), file `SHA256SUMS.txt` per ogni release, note da `CHANGELOG.md`. |
| **F-Droid / IzzyOnDroid** | Licenza GPL-3.0, zero GMS/Firebase/analytics, `dependenciesInfo` disabilitato (`includeInApk = false`, `includeInBundle = false`), metadati Fastlane `it-IT`, build riproducibile da sorgente. |
| **Google Play (opzionale)** | Android App Bundle (`.aab`), `targetSdk = 35`, sola localizzazione in foreground (mai `ACCESS_BACKGROUND_LOCATION`), modulo *Data Safety* coerente con `PRIVACY_POLICY.md`, requisito test chiuso (12 tester / 14 giorni) per account personali. |
