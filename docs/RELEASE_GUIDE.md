# Guida al Rilascio — ApPieno

## 1. Generazione keystore di rilascio (una sola volta)
Non committare mai il file `.jks` né le password nel repository.

```bash
keytool -genkeypair -v \
  -keystore appieno-release.jks \
  -alias appieno \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

**Backup:** conserva una copia cifrata offline del keystore e delle password in almeno due posizioni sicure. Perdere la chiave impedisce di aggiornare l'app già installata dagli utenti.

## 2. Configurazione GitHub Secrets (per `release.yml`)
In *Repository Settings → Secrets and variables → Actions*:
- `KEYSTORE_BASE64`: output di `base64 -i appieno-release.jks | tr -d '\n'` (Linux: `base64 -w 0 appieno-release.jks`)
- `KEYSTORE_PASSWORD`: password del keystore
- `KEY_ALIAS`: alias della chiave (es. `appieno`)
- `KEY_PASSWORD`: password della chiave

Se i secret non sono presenti, `.github/workflows/release.yml` compila comunque un APK release **unsigned** segnalandolo esplicitamente.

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
Il workflow `release.yml` genera APK, AAB (se firmato), `SHA256SUMS.txt` e pubblica la GitHub Release con le note estratte da `CHANGELOG.md`.

## 5. Verifica integrità
```bash
shasum -a 256 -c SHA256SUMS.txt
```

## 6. Pubblicazione F-Droid / IzzyOnDroid
- Verifica che `dependenciesInfo { includeInApk = false; includeInBundle = false }` resti attivo.
- Verifica assenza di dipendenze proprietarie/GMS in `gradle/libs.versions.toml`.
- Mantieni aggiornati i metadati in `fastlane/metadata/android/`.
- Apri una richiesta di inclusione sul repository `fdroiddata` (o IzzyOnDroid) puntando al tag pubblico.

## 7. Pubblicazione su Google Play (facoltativa)
Il pacchetto da caricare è il `.aab` di `bundleRelease`. Testi, icona, banner e schermate sono in `fastlane/metadata/android/`. Google Play richiede API 36, già impostata.

Prima di pubblicare:
1. Controlla "ApPieno" nei registri dei marchi UIBM ed EUIPO.
2. Apri l'account sviluppatore e verifica l'identità.
3. Se l'account è personale e creato dopo il 13 novembre 2023, svolgi un test chiuso con almeno 12 persone per 14 giorni consecutivi.
4. Registra package e impronta della chiave per la verifica degli sviluppatori Android. Riguarda anche gli APK distribuiti da GitHub.
5. Compila la dichiarazione sulle app che riportano informazioni governative: ApPieno non rappresenta un ente pubblico; la fonte è il MIMIT, con collegamento agli open data nella descrizione e nell'app.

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
