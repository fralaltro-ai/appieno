# Guida al Rilascio — PrezzoPieno

## 1. Generazione keystore di rilascio (una sola volta)
Non committare mai il file `.jks` né le password nel repository.

```bash
keytool -genkeypair -v \
  -keystore prezzopieno-release.jks \
  -alias prezzopieno \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

**Backup:** conserva una copia cifrata offline del keystore e delle password in almeno due posizioni sicure. Perdere la chiave impedisce di aggiornare l'app già installata dagli utenti.

## 2. Configurazione GitHub Secrets (per `release.yml`)
In *Repository Settings → Secrets and variables → Actions*:
- `KEYSTORE_BASE64`: output di `base64 -i prezzopieno-release.jks | tr -d '\n'` (Linux: `base64 -w 0 prezzopieno-release.jks`)
- `KEYSTORE_PASSWORD`: password del keystore
- `KEY_ALIAS`: alias della chiave (es. `prezzopieno`)
- `KEY_PASSWORD`: password della chiave

Se i secret non sono presenti, `.github/workflows/release.yml` compila comunque un APK release **unsigned** segnalandolo esplicitamente.

## 3. Build locale firmata (opzionale)
```bash
source .local/env.sh
KEYSTORE_PATH=/percorso/sicuro/prezzopieno-release.jks \
KEYSTORE_PASSWORD='...' \
KEY_ALIAS='prezzopieno' \
KEY_PASSWORD='...' \
./gradlew assembleRelease bundleRelease --console=plain
./gradlew --stop
```

## 4. Tag e pubblicazione su GitHub Releases
1. Aggiorna `versionCode` e `versionName` in `app/build.gradle.kts`.
2. Sposta le voci da `[Unreleased]` alla nuova sezione `[x.y.z] - YYYY-MM-DD` in `CHANGELOG.md`.
3. Aggiorna `fastlane/metadata/android/it-IT/changelogs/<versionCode>.txt`.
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
- Mantieni aggiornati i metadati in `fastlane/metadata/android/it-IT/`.
- Apri una richiesta di inclusione sul repository `fdroiddata` (o IzzyOnDroid) puntando al tag pubblico.

## 7. Pubblicazione Google Play (opzionale)
- Usa il file `.aab` generato da `bundleRelease`.
- Per account sviluppatore personali è richiesto il test chiuso (12 tester per 14 giorni consecutivi).
- Compila il modulo *Data Safety* in coerenza con `PRIVACY_POLICY.md` (nessun dato raccolto/condiviso; solo localizzazione in foreground elaborata sul dispositivo).
