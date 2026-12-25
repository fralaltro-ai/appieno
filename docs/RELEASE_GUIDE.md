# Guida al Rilascio — APPieno

## 1. Chiave di firma (una sola volta)
```bash
./scripts/create-signing-key.sh
```
Lo script crea la chiave e una password casuale in `~/appieno-signing`, fuori dal repository, e le salva come secret di GitHub Actions (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Serve `gh` già autenticato. Rilanciarlo non sostituisce la chiave: aggiorna soltanto i secret.

**Copia di sicurezza:** conserva l'intera cartella in almeno due posti sicuri, cifrati e separati. GitHub non permette di rileggere i secret. Senza la chiave l'app già installata non si può più aggiornare.

## 2. Che cosa pubblica `release.yml`
Il workflow parte con un tag `vX.Y.Z` e si ferma se manca la chiave, se il tag non coincide con `versionName` o se `CHANGELOG.md` non ha la sezione della versione. Non pubblica mai un APK senza firma, perché Android non lo installerebbe.

| File | Dove | A che cosa serve |
|---|---|---|
| `appieno-X.Y.Z.apk` e `SHA256SUMS.txt` | GitHub Release | Installazione diretta |
| `.aab` e `mapping.txt` | Artifact del workflow, per 90 giorni | Caricamento su Google Play |

Finché il repository è privato, le release le scarica solo chi vi ha accesso.

## 3. Build locale firmata (opzionale)
```bash
source .local/env.sh
KEYSTORE_PATH=/percorso/sicuro/appieno-release.jks \
KEYSTORE_PASSWORD='...' \
KEY_ALIAS='appieno' \
KEY_PASSWORD='...' \
./gradlew assembleRelease bundleRelease --console=plain
./gradlew --stop
```

## 4. Tag e pubblicazione su GitHub Releases
1. Aggiorna `versionCode` e `versionName` in `app/build.gradle.kts`.
2. Sposta le voci da `[Unreleased]` alla nuova sezione `[x.y.z] - YYYY-MM-DD` in `CHANGELOG.md`.
3. Aggiorna `changelogs/<versionCode>.txt` in ogni lingua di `fastlane/metadata/android/`.
4. Commit e push del tag:
```bash
git tag -a v0.1.0 -m "Release v0.1.0"
git push origin v0.1.0
```
`versionCode` deve crescere a ogni rilascio, su qualunque canale. Le note della release vengono da `CHANGELOG.md`.

## 5. Verifica integrità
```bash
shasum -a 256 -c SHA256SUMS.txt
```
L'impronta del certificato, stampata da `apksigner verify --print-certs`, deve essere sempre la stessa.

## 6. Pubblicazione F-Droid / IzzyOnDroid
- Verifica che `dependenciesInfo { includeInApk = false; includeInBundle = false }` resti attivo.
- Verifica assenza di dipendenze proprietarie/GMS in `gradle/libs.versions.toml`.
- Mantieni aggiornati i metadati in `fastlane/metadata/android/`.
- Apri una richiesta di inclusione sul repository `fdroiddata` (o IzzyOnDroid) puntando al tag pubblico.

## 7. Pubblicazione su Google Play (facoltativa)
Il pacchetto da caricare è il `.aab` di `bundleRelease`. Testi, icona, banner e schermate sono in `fastlane/metadata/android/`. Google Play richiede API 36, già impostata.

Prima di pubblicare:
1. Controlla "APPieno" nei registri dei marchi UIBM ed EUIPO.
2. Apri l'account sviluppatore e verifica l'identità.
3. Se l'account è personale e creato dopo il 13 novembre 2023, svolgi un test chiuso con almeno 12 persone per 14 giorni consecutivi.
4. In Play App Signing scegli **Change key** e carica la chiave di `~/appieno-signing` **prima** di pubblicare in test aperto o in produzione. Con la chiave generata da Google, le installazioni da GitHub e da Play avrebbero firme diverse e non si aggiornerebbero a vicenda.
5. Crea una chiave di caricamento separata e firma con quella solo i pacchetti per Play. Gli APK di GitHub restano firmati con la chiave dell'app.
6. Registra package e impronta della chiave per la [verifica degli sviluppatori Android](https://developer.android.com/developer-verification). Riguarda anche gli APK distribuiti da GitHub; l'estensione a tutti i Paesi è prevista dal 2027.
7. Compila la dichiarazione sulle app che riportano informazioni governative: APPieno non rappresenta un ente pubblico; la fonte è il MIMIT, con collegamento agli open data nella descrizione e nell'app.

### Convivenza tra GitHub e Google Play
- Google Play non vieta di distribuire la stessa app anche altrove. Vieta all'app installata da Play di [aggiornarsi con altri metodi](https://support.google.com/googleplay/android-developer/answer/9888379): APPieno non deve quindi scaricare né installare APK, e non contiene inviti a farlo.
- Chi installa da GitHub non riceve aggiornamenti automatici, salvo passare a Play con la stessa firma e un `versionCode` più alto.

### Bozza per Data Safety
Da ricontrollare con le domande mostrate dalla console al momento della compilazione.

| Voce | Risposta proposta |
|---|---|
| L'app raccoglie o condivide dati? | Sì: "raccogliere" comprende i dati trasmessi fuori dal telefono, anche verso servizi di terzi |
| Posizione precisa e approssimativa | Trasmessa a OSRM solo quando l'utente chiede un percorso. Facoltativa, per il funzionamento dell'app |
| Altri contenuti generati dall'utente | Testo degli indirizzi cercati, inviato a Photon. Facoltativo, per il funzionamento dell'app |
| Trattamento temporaneo | Non dichiararlo: la conservazione dipende da server di terzi |
| Dati cifrati in transito | Sì, HTTPS |
| Cancellazione dei dati | Lo sviluppatore non conserva dati. Quelli sul telefono si cancellano svuotando l'app |
| Pubblicità e statistiche | Nessuna |

L'indirizzo dell'informativa è quello pubblico di `PRIVACY_POLICY.md`: funziona solo quando il repository è pubblico.
