# Guida al Rilascio — APPieno

## 1. Chiave di firma (una sola volta)
```bash
./scripts/create-signing-key.sh
```
Lo script crea la chiave e una password casuale nella cartella `appieno-signing` della home, fuori dal repository, e le salva come secret dell'environment `release` di GitHub (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Servono `gh` già autenticato e l'environment creato da `./scripts/protect-repo.sh`.

**Attenzione:** se la chiave esiste già nella cartella indicata, lo script aggiorna soltanto i secret. Se la chiave non è nella cartella ma GitHub ha già i secret, si ferma: una chiave nuova impedirebbe di aggiornare l'app già installata. Dopo il primo uso passa sempre la cartella in cui conservi la chiave: `./scripts/create-signing-key.sh /percorso/della/chiave`.

**Copia di sicurezza:** conserva l'intera cartella in almeno due posti sicuri, cifrati e separati. GitHub non permette di rileggere i secret. Senza la chiave l'app già installata non si può più aggiornare.

## 2. Che cosa pubblica `release.yml`
Il workflow parte con un tag `vX.Y.Z`, **aspetta la tua approvazione** e si ferma se manca la chiave, se il tag non coincide con `versionName`, se `CHANGELOG.md` non ha la sezione della versione o se fallisce `scripts/check-invariants.sh`. Il job che usa la chiave non può scrivere sul repository; quello che pubblica non vede la chiave. Non pubblica mai un APK senza firma, perché Android non lo installerebbe.

| File | Dove | A che cosa serve |
|---|---|---|
| `appieno-X.Y.Z.apk` e `SHA256SUMS.txt` | GitHub Release | Installazione diretta |
| `.aab` e `mapping.txt` | Artifact del workflow, per 90 giorni | Caricamento su Google Play |

Finché il repository è privato, le release le scarica solo chi vi ha accesso e i link dell'app a privacy, avvisi di licenza e codice non si aprono. Prima di distribuire l'APK rendi pubblico il repository ed esegui subito `./scripts/protect-repo.sh`.

Lo script contiene tutte le impostazioni GitHub: per cambiarne una modifica lo script ed eseguilo di nuovo. Imposta:
- `main` aggiornabile solo dal proprietario, con push diretto o unendo una pull request;
- pull request aperte a tutti, da unire solo con la tua approvazione, i controlli `verify` e `dependency-review` verdi e un unico commit; tu puoi forzare;
- divieto per tutti di cancellare `main` o riscriverne la cronologia;
- tag `v*`, quindi release automatiche, creati, spostati o cancellati solo dal proprietario;
- workflow delle pull request esterne fermi fino all'approvazione, con permessi di sola lettura;
- action ammesse solo se di GitHub o Gradle e fissate allo SHA di un commit;
- environment `release`, accessibile solo dai tag `v*` e con la tua approvazione;
- segnalazione privata delle vulnerabilità, avvisi Dependabot e blocco dei push che contengono segreti riconosciuti;
- descrizione, topic, etichette e Discussions.

I secret a livello di repository sono leggibili da ogni workflow, quelli dell'environment solo da una release approvata. Tieni i secret di firma solo nell'environment.

GitHub vede le librerie Gradle, e quindi avvisa se sono vulnerabili, solo con *Automatic dependency submission* attivo in *Settings, Advanced Security*. Si attiva dal browser.

Con il piano gratuito queste protezioni non sono disponibili finché il repository è privato. Chiunque può comunque aprire una pull request o fare un fork: la GPL lo consente.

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

## 4. Versione, tag e pubblicazione su GitHub Releases
`scripts/bump-version.sh` legge i commit dopo l'ultimo tag e considera solo quelli che toccano file destinati all'APK.

| Modifiche dall'ultimo tag | Incremento | Esempio |
|---|---|---|
| Solo documenti, test, CI, script o testi degli store | Nessuna nuova versione | |
| `fix:` e ogni altro tipo che tocca l'app | patch | 0.1.0, 0.1.1 |
| Almeno un `feat:` | minor | 0.1.1, 0.2.0 |
| Modifica incompatibile: `!` dopo il tipo o `BREAKING CHANGE:` nel testo | major; minor prima di 1.0.0 | 1.4.2, 2.0.0 |

Conta la modifica più importante. `versionCode` cresce sempre di 1, su qualunque canale. Per scegliere tu il livello, per esempio per arrivare a 1.0.0: `./scripts/bump-version.sh major`.

1. Porta in un commit tutte le modifiche all'app e descrivile in `[Unreleased]` di `CHANGELOG.md`: diventano le note della release.
2. Scrivi le novità in `changelogs/<nuovo versionCode>.txt`, in ogni lingua di `fastlane/metadata/android/` (massimo 500 caratteri).
3. Esegui `./scripts/bump-version.sh`. Aggiorna `app/build.gradle.kts` e `CHANGELOG.md`, senza creare commit o tag. Se manca qualcosa si ferma senza modificare nulla.
4. Controlla il risultato ed esegui i comandi che lo script stampa. Il push del tag avvia la pubblicazione.
5. Apri il workflow *Release* nella scheda *Actions* e premi *Review deployments*, poi *Approve and deploy*.

**Versione di prova:** su un ramo scrivi a mano un `versionName` come `0.4.0-beta.1`, aumenta `versionCode` di 1, aggiungi la sezione in `CHANGELOG.md` e crea il tag `v0.4.0-beta.1` su quel ramo. La release esce come *pre-release* e non diventa la più recente. Prima di unire il ramo a `main` rimetti il `versionName` dell'ultima versione stabile, ma lascia il `versionCode` raggiunto: `bump-version.sh` riparte da lì.

Nelle pull request il titolo diventa il commit: correggilo prima di unire, perché decide l'incremento. Le pull request di Dependabot sulle librerie cambiano l'APK e portano a una patch. Prima di unirle prova l'app e aggiorna `THIRD_PARTY_LICENSES.md` e `THIRD_PARTY_NOTICES.txt`.

## 5. Verifica integrità
```bash
shasum -a 256 -c SHA256SUMS.txt
gh attestation verify appieno-X.Y.Z.apk --repo fralaltro-ai/appieno
```
Il secondo comando dimostra che l'APK è stato compilato da questo repository; vale per le versioni successive alla 0.3.0.

L'impronta del certificato, stampata da `apksigner verify --print-certs`, deve essere sempre la stessa.

## 6. Pubblicazione su F-Droid
F-Droid chiede almeno 6 mesi di sviluppo in pubblico, salvo eccezioni. IzzyOnDroid oggi non è percorribile: vedi `COMPLIANCE_AND_LICENSES.md`, sezione 6.
- Verifica che `dependenciesInfo { includeInApk = false; includeInBundle = false }` resti attivo.
- Verifica assenza di dipendenze proprietarie/GMS in `gradle/libs.versions.toml`.
- Mantieni aggiornati i metadati in `fastlane/metadata/android/`.
- Apri una richiesta di inclusione sul repository `fdroiddata` puntando al tag pubblico.

## 7. Pubblicazione su Google Play (facoltativa)
Il pacchetto da caricare è il `.aab` di `bundleRelease`. Testi, icona, banner e schermate sono in `fastlane/metadata/android/`. Google Play richiede API 36, già impostata.

Prima di pubblicare:
1. Controlla "APPieno" nei registri dei marchi UIBM ed EUIPO.
2. Apri l'account sviluppatore e verifica l'identità.
3. Se l'account è personale e creato dopo il 13 novembre 2023, svolgi un test chiuso con almeno 12 persone per 14 giorni consecutivi.
4. In Play App Signing scegli **Change key** e carica la chiave di firma dell'app **prima** di pubblicare in test aperto o in produzione. Con la chiave generata da Google, le installazioni da GitHub e da Play avrebbero firme diverse e non si aggiornerebbero a vicenda.
5. Crea una chiave di caricamento separata e firma con quella solo i pacchetti per Play. Gli APK di GitHub restano firmati con la chiave dell'app.
6. Registra package e impronta della chiave per la [verifica degli sviluppatori Android](https://developer.android.com/developer-verification). Riguarda anche gli APK distribuiti da GitHub; l'estensione a tutti i Paesi è prevista dal 2027.
7. Compila la dichiarazione sulle app che riportano informazioni governative: APPieno non rappresenta un ente pubblico; la fonte è il MIMIT, con collegamento agli open data nella descrizione e nell'app.
8. Compila la [dichiarazione trader](https://support.google.com/googleplay/android-developer/answer/17594752), obbligatoria per tutti. "Non trader" vale solo finché l'app è un hobby senza ricavi. Un trader con account personale rende pubblici indirizzo e telefono. Google mostra comunque nome legale, Paese ed email.
9. Non inserire link a donazioni nell'app distribuita su Play.

### Convivenza tra GitHub e Google Play
- Google Play non vieta di distribuire la stessa app anche altrove. Vieta all'app installata da Play di [aggiornarsi con altri metodi](https://support.google.com/googleplay/android-developer/answer/9888379): APPieno non deve quindi scaricare né installare APK, e non contiene inviti a farlo.
- Chi installa da GitHub non riceve aggiornamenti automatici, salvo passare a Play con la stessa firma e un `versionCode` più alto.

### Bozza per Data Safety
Da ricontrollare con le domande mostrate dalla console al momento della compilazione.

| Voce | Risposta proposta |
|---|---|
| L'app raccoglie o condivide dati? | Sì: "raccogliere" comprende i dati trasmessi fuori dal telefono, anche verso servizi di terzi |
| Posizione precisa | Trasmessa a OSRM solo quando l'utente chiede un percorso. Facoltativa, per il funzionamento dell'app |
| Posizione approssimativa | Con il permesso, la zona della mappa intorno all'utente va a OpenFreeMap; partenza e arrivo vanno a OSRM. Facoltativa, per il funzionamento dell'app |
| Cronologia delle ricerche in-app | Testo cercato come luogo sulla mappa o come destinazione di un percorso, inviato a Photon. Facoltativo, per il funzionamento dell'app |
| Trattamento temporaneo | Non dichiararlo: la conservazione dipende da server di terzi |
| Dati cifrati in transito | Sì, HTTPS |
| Cancellazione dei dati | Lo sviluppatore non conserva dati. Quelli sul telefono si cancellano svuotando l'app |
| Pubblicità e statistiche | Nessuna |

L'ultima zona cercata a mano senza permesso resta sul telefono: non cambia le risposte, che riguardano i dati trasmessi.

L'indirizzo dell'informativa è quello pubblico di `PRIVACY_POLICY.md`: funziona solo quando il repository è pubblico.
