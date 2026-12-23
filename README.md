# PrezzoPieno

Applicazione Android nativa, open source (**GPL-3.0**), leggera e **privacy-first** per consultare i prezzi ufficiali dei carburanti in Italia (GPL, Benzina, Gasolio e Metano) dai dataset Open Data del MIMIT (Osservaprezzi Carburanti).

## Caratteristiche principali
- **Zero backend, zero account, zero API key:** funziona direttamente con i CSV pubblici ufficiali MIMIT e tile vettoriali gratuite OpenFreeMap.
- **Privacy-by-design:** la posizione GPS resta sul dispositivo; filtri, distanze, ricerca e preferiti girano 100% in locale su Room (SQLite).
- **Zero Google Play Services:** usa solo `LocationManager` nativo Android, compatibile con dispositivi de-Googled e F-Droid.
- **Profilo carburante e Bi-Fuel:** switch rapido 1-tap tra carburante principale e secondario (es. GPL / Benzina), toggle Standard / Speciali.
- **Regola GPL Italia:** quando attivi `Solo Self` su `GPL`, l'app mostra automaticamente gli impianti `Servito` con avviso non invasivo (`GPL: solo servito`).
- **Mappa vettoriale + Lista:** MapLibre + OpenFreeMap (temi chiaro/scuro), pillole prezzo colorate per percentile di zona, clustering, ordinamento per prezzo, distanza, convenienza reale ("Conviene deviare?") o freschezza.
- **Ricerca offline-first + Photon opzionale:** ricerca istantanea su Room; geocoding OpenStreetMap (Photon) solo su conferma esplicita.
- **Navigazione esterna universale:** apre qualsiasi app mappe compatibile tramite intent standard `geo:`.

## Sviluppo rapido (senza Android Studio)
Richiede solo **JDK 17 o 21**, `curl`, `unzip` e `git`:

```bash
# Configura Android Command-Line Tools isolati in .local/android-sdk
./scripts/setup-dev-env.sh --isolated

# Carica ambiente nella shell
source .local/env.sh

# Test, lint e build APK
./gradlew testDebugUnitTest lintDebug assembleDebug

# Oppure build + installazione automatica via adb + arresto daemon
./scripts/build-and-install.sh

# Per liberare tutto lo spazio su disco e RAM al termine
./scripts/teardown-dev-env.sh
```

Per dettagli vedi [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) e [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md).

## Fonti dati e attribuzioni
- **Prezzi e anagrafica carburanti:** *Ministero delle Imprese e del Made in Italy – Osservaprezzi Carburanti* (licenza **IODL 2.0**). App indipendente non affiliata al Ministero; i prezzi possono subire variazioni infragiornaliere rispetto al rilevamento ufficiale delle 8:00.
- **Mappe:** `© OpenStreetMap contributors` (licenza **ODbL**), distribuite tramite **OpenFreeMap**.
- **Geocoding opzionale:** **Photon / Komoot** (solo su richiesta esplicita dell'utente).

## Privacy e Licenza
- Informativa privacy completa: [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
- Conformità, marchi e requisiti store/F-Droid: [docs/COMPLIANCE_AND_LICENSES.md](docs/COMPLIANCE_AND_LICENSES.md)
- Licenze librerie di terze parti: [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)
- Codice sorgente distribuito sotto licenza [GNU General Public License v3.0](LICENSE).
