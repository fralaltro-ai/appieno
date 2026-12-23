# Informativa sulla Privacy — PrezzoPieno

**Ultimo aggiornamento:** 23 dicembre 2026

PrezzoPieno è un'applicazione Android open source (licenza GPL-3.0) progettata secondo il principio **privacy-by-design** e **local-first**. Lo sviluppatore non gestisce alcun server proprietario e non raccoglie dati personali.

## 1. Dati raccolti dallo sviluppatore
**Nessuno.** PrezzoPieno non include:
- account, login o registrazioni;
- analytics, telemetria o strumenti di crash reporting;
- SDK pubblicitari o di tracciamento;
- Google Play Services o Firebase;
- cookie o identificativi pubblicitari.

Il backup automatico Android (`android:allowBackup`) e l'estrazione cloud sono disabilitati.

## 2. Posizione geografica (GPS)
- L'accesso alla posizione (`ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`) è facoltativo e richiesto solo in **foreground** mentre l'app è aperta.
- La posizione viene letta tramite il `LocationManager` nativo del sistema operativo Android.
- **Le coordinate GPS non lasciano mai il dispositivo**: vengono usate esclusivamente in locale per calcolare distanze e filtrare i distributori sul database SQLite sul telefono.
- Nelle build di rilascio non vengono prodotti log contenenti coordinate GPS.
- Se neghi il permesso di posizione, l'app continua a funzionare tramite ricerca manuale (Comune/via/mappa) e Preferiti.

## 3. Connessioni di rete effettuate dal dispositivo
L'app si connette direttamente dal dispositivo dell'utente **solo** ai seguenti servizi esterni pubblici:

1. **Open Data MIMIT (Osservaprezzi Carburanti)**
   - `https://www.mimit.gov.it/images/exportCSV/anagrafica_impianti_attivi.csv`
   - `https://www.mimit.gov.it/images/exportCSV/prezzo_alle_8.csv`
   - Scopo: scaricare i prezzi pubblici ufficiali e l'anagrafica dei distributori in Italia. Nessun dato personale o posizione viene inviato.

2. **OpenFreeMap (tile vettoriali mappa)**
   - `https://tiles.openfreemap.org/...`
   - Scopo: visualizzare le mappe OpenStreetMap nella vista Esplora. Non richiede API key né tracking applicativo. Come per ogni richiesta HTTPS, il server può ricevere l'indirizzo IP e le coordinate dell'area di mappa visualizzata.

3. **Verifica live singolo impianto MIMIT (solo su azione esplicita)**
   - `https://carburanti.mise.gov.it/ospzApi/registry/servicearea/{idImpianto}`
   - Scopo: ricaricare i dati aggiornati del singolo impianto quando l'utente tocca *"Verifica scheda live MIMIT"*. Viene inviato solo l'identificativo pubblico dell'impianto, mai la posizione GPS.

4. **Photon / Komoot (solo su azione esplicita)**
   - `https://photon.komoot.io/api/...`
   - Scopo: cercare un indirizzo quando la ricerca locale offline non restituisce risultati e l'utente preme esplicitamente *"Cerca indirizzo su OpenStreetMap (Photon)"*. Non viene mai eseguito autocomplete automatico a ogni carattere.

5. **OSRM / OpenStreetMap (solo su azione esplicita)**
   - `https://router.project-osrm.org/route/v1/driving/...`
   - Scopo: calcolare la geometria stradale del percorso quando l'utente usa la funzione *"Trova sul percorso"*. Vengono trasmesse solo le coordinate di partenza e destinazione scelte dall'utente per quella singola richiesta; senza connessione, l'app ripiega su un corridoio stimato in linea d'aria senza traffico di rete.

## 4. Dati salvati localmente sul dispositivo
Sul telefono vengono memorizzati esclusivamente:
- la copia locale del dataset carburanti MIMIT e relativi `ETag` / `Last-Modified` (Room/SQLite);
- i distributori contrassegnati come Preferiti;
- le preferenze dell'app (carburante selezionato, filtri, parametri veicolo per calcolo convenienza, app di navigazione preferita).

Puoi cancellare tutti i dati in qualsiasi momento disinstallando l'app o svuotando i dati dalle impostazioni Android.

## 5. Sicurezza e minori
L'app non raccoglie intenzionalmente dati di minori né effettua profilazione.

## 6. Contatti e trasparenza
Il codice sorgente è completamente ispezionabile pubblicamente su GitHub secondo i termini della licenza GPL-3.0. Per segnalazioni relative alla privacy, apri una issue nel repository pubblico del progetto.
