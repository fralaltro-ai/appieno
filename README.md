# APPieno

**Prezzi dei carburanti in Italia, intorno a te o lungo il percorso.** I prezzi sono quelli che i gestori comunicano al ministero. App Android libera, senza account, pubblicità o tracciamento.

*APPieno shows the fuel prices that Italian stations report to the ministry, around you or along a route, in Italy only. Free Android app in Italian, English and French, with no account, ads or tracking.*

<p>
  <img src="fastlane/metadata/android/it-IT/images/phoneScreenshots/1.png" width="24%" alt="Mappa con i prezzi della benzina a Milano">
  <img src="fastlane/metadata/android/it-IT/images/phoneScreenshots/2.png" width="24%" alt="Elenco delle stazioni in ordine di prezzo">
  <img src="fastlane/metadata/android/it-IT/images/phoneScreenshots/4.png" width="24%" alt="Stazioni lungo il percorso da Milano a Bologna">
  <img src="fastlane/metadata/android/it-IT/images/phoneScreenshots/5.png" width="24%" alt="Lo stesso percorso con il tema scuro">
</p>

*Mappe: OpenFreeMap © OpenMapTiles, dati © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright). Distributori e prezzi nelle immagini sono inventati.*

## Che cosa fa
- Benzina, gasolio, GPL e metano su mappa ed elenco, con ordinamento per prezzo, distanza, costo totale o data.
- Ricerca intorno a te oppure, anche senza posizione, nella zona inquadrata sulla mappa.
- Ricerca di un paese o di una via, per vedere i prezzi lì intorno.
- **Stazioni lungo il percorso** dalla tua posizione a qualsiasi destinazione, entro 1, 2 o 5 km.
- Costo totale del pieno, deviazione compresa, in base al consumo del tuo veicolo.
- Elenco e preferiti disponibili anche senza rete, dopo il primo scaricamento.
- Indicazioni in Google Maps, Organic Maps, OsmAnd, Waze o altre app di mappe.
- Tema chiaro e scuro; italiano, inglese e francese.

Richiede Android 8.0 o successivo. Non usa Google Play Services né chiavi API.

## Scaricare
L'APK firmato è nella pagina [Releases](https://github.com/fralaltro-ai/appieno/releases/latest). Android chiede di autorizzare l'installazione dal browser. Per gli aggiornamenti basta installare la versione nuova sopra quella vecchia: preferiti e impostazioni restano. `SHA256SUMS.txt` permette di controllare che il file sia integro.

## Da sapere
- **APPieno copre solo i distributori in Italia**, gli unici presenti nei dati del ministero. La mappa mostra anche le zone di confine, senza prezzi.
- I prezzi li comunicano i gestori al ministero e il file esce una volta al giorno, con i prezzi in vigore alle 8 del giorno prima. **Vale sempre il prezzo esposto alla pompa.**
- Alcune stazioni hanno una posizione sbagliata già nei dati del ministero. L'app corregge solo quelle [verificate una per una](docs/DECISIONS.md#adr-030-correzioni-verificate-delle-posizioni) con OpenStreetMap. Per le altre controlla il comune indicato.
- La distanza dal percorso è in linea d'aria: in autostrada una stazione può trovarsi sull'altra carreggiata.
- Mappe, indirizzi e percorsi dipendono da servizi pubblici gratuiti, senza garanzia di continuità.
- APPieno è un'app indipendente, non affiliata al ministero né ad altri enti pubblici.

## Privacy
La ricerca intorno a te avviene sul telefono. La posizione non viene salvata né inviata allo sviluppatore. OpenFreeMap riceve la zona della mappa che guardi, che all'apertura può essere quella intorno a te. Se cerchi un luogo, il testo va al servizio di ricerca. Se chiedi un percorso, partenza e arrivo vanno al server che lo calcola. Dettagli in [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Compilare
Servono JDK 17 o 21, `curl`, `unzip` e `git`; Android Studio non è necessario.

```bash
./scripts/setup-dev-env.sh --isolated   # SDK Android in .local/
source .local/env.sh
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew --stop
```

Altri dettagli: [sviluppo](docs/DEVELOPMENT.md), [architettura](docs/ARCHITECTURE.md), [decisioni](docs/DECISIONS.md), [rilascio](docs/RELEASE_GUIDE.md), [come contribuire](CONTRIBUTING.md), [sicurezza](SECURITY.md).

## Fonti
- **Prezzi e stazioni:** Ministero delle Imprese e del Made in Italy, Osservaprezzi Carburanti, licenza [IODL 2.0](https://www.dati.gov.it/iodl/2.0/).
- **Mappe:** [OpenFreeMap](https://openfreemap.org), [© OpenMapTiles](https://www.openmaptiles.org), dati [© OpenStreetMap contributors](https://www.openstreetmap.org/copyright) con licenza ODbL.
- **Luoghi e indirizzi:** [Photon](https://photon.komoot.io) di komoot.
- **Percorsi:** [OSRM](https://project-osrm.org) su server [FOSSGIS](https://routing.openstreetmap.de/about.html).
- **Posizioni corrette dall'app:** OpenStreetMap, licenza ODbL.
- **Errori della mappa:** si correggono su [OpenStreetMap](https://www.openstreetmap.org/fixthemap).

## Contatti
[fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). Per problemi e proposte vedi [come contribuire](CONTRIBUTING.md).

## Licenza
Copyright (C) 2026 fralaltro-ai. Codice con licenza [GNU GPL, solo versione 3](LICENSE) (`SPDX-License-Identifier: GPL-3.0-only`), senza alcuna garanzia. Librerie di terze parti in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
