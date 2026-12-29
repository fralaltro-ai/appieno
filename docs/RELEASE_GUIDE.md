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

Conta la modifica più importante. `versionCode` cresce sempre di 1, su qualunque canale: lo script parte dal più alto fra tutti i tag, comprese le versioni di prova di altri rami. Per scegliere tu il livello, per esempio per arrivare a 1.0.0: `./scripts/bump-version.sh major`.

1. Porta in un commit tutte le modifiche all'app e descrivile in `[Unreleased]` di `CHANGELOG.md`: diventano le note della release.
2. Scrivi le novità in `changelogs/<nuovo versionCode>.txt`, in ogni lingua di `fastlane/metadata/android/` (massimo 500 caratteri).
3. Esegui `./scripts/bump-version.sh`. Aggiorna `app/build.gradle.kts` e `CHANGELOG.md`, senza creare commit o tag. Se manca qualcosa si ferma senza modificare nulla.
4. Controlla il risultato ed esegui i comandi che lo script stampa. Il push del tag avvia la pubblicazione.
5. Apri il workflow *Release* nella scheda *Actions* e premi *Review deployments*, poi *Approve and deploy*.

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
Percorso completo, nell'ordine in cui va svolto. Regole controllate il 29 dicembre 2026: i nomi dei menu possono cambiare, le domande della console prevalgono su questa guida.

### Passo 1. Prima di aprire l'account
- [ ] Cerca "APPieno" nei registri dei marchi UIBM ed EUIPO.
- [ ] Rileggi nel browser i [termini FOSSGIS](https://www.fossgis.de/arbeitsgruppen/osm-server/nutzungsbedingungen/) sul server dei percorsi. Gli altri rischi sono in `COMPLIANCE_AND_LICENSES.md`, sezione 7.
- [ ] Inserisci il tuo nome legale come titolare in `PRIVACY_POLICY.md`, nelle tre lingue. Google Play lo mostra comunque.
- [ ] Pubblica su GitHub una versione successiva alla 0.3.2 (sezione 4). La 0.3.2 contiene ancora la verifica dell'ultimo prezzo, tolta con ADR-032.

### Passo 2. Account sviluppatore
1. Registrati su [Google Play Console](https://play.google.com/console/signup) e paga la quota una tantum.
2. Verifica identità, email e telefono.
3. Compila la [dichiarazione trader](https://support.google.com/googleplay/android-developer/answer/17594752). Finché l'app è un hobby senza ricavi, "non trader" è la risposta probabile, ma la valutazione è tua: una dichiarazione falsa può portare alla sospensione. Un trader con account personale rende pubblici indirizzo e telefono.
4. Usa `fralaltrodev@gmail.com` come contatto pubblico. Google mostra anche nome legale e Paese.

### Passo 3. App e chiave di firma
**La scelta della chiave viene prima di qualsiasi test aperto o produzione.** Con la chiave generata da Google, le installazioni da GitHub e da Play avrebbero firme diverse e non si aggiornerebbero a vicenda.

1. *Crea app*: nome `APPieno`, lingua predefinita italiano, tipo App, gratuita. Un'app gratuita non può diventare a pagamento.
2. Apri la pagina *Play app signing* e premi **Change key**.
3. Scegli di fornire una copia della tua chiave. La console offre lo strumento PEPK e il comando da eseguire: indica il file `appieno-release.jks` e l'alias `appieno`. Carica solo il file cifrato che lo strumento produce, mai il `.jks` o la password.
4. Controlla che l'impronta SHA-256 della *chiave di firma dell'app* sia questa. Se è diversa, fermati:

```text
d5004f0e9b35278b4497e8a0b6326aa3f52fec0ba873e6474c639bfcefaaf6d0
```

**Chiave di caricamento:** è la stessa chiave dell'app, perché `release.yml` firma con quella anche l'AAB. Google non lo vieta ma [consiglia due chiavi diverse](https://support.google.com/googleplay/android-developer/answer/9842756). Qui una seconda chiave protegge poco: quella dell'app deve comunque stare nei secret di GitHub per firmare gli APK. Se la console chiede una chiave diversa, l'AAB va firmato di nuovo con quella prima del caricamento.

### Passo 4. Pacchetto da caricare
L'AAB non è nella pagina Releases: è un artifact del workflow, disponibile per 90 giorni.

```bash
gh run list --workflow release.yml --limit 5
gh run download <id> --name play-bundle-X.Y.Z --dir <cartella>
```

Dentro ci sono il file `.aab` e `mapping.txt`. Il secondo serve a leggere gli errori: caricalo nella pagina del pacchetto, se la console non lo trova già nell'AAB.

### Passo 5. Contenuti dell'app
In *Contenuti dell'app* compila ogni modulo. Le risposte valgono per il codice attuale.

| Modulo | Risposta |
|---|---|
| Norme sulla privacy | `https://github.com/fralaltro-ai/appieno/blob/main/PRIVACY_POLICY.md` |
| Annunci | No |
| Accesso all'app | Tutte le funzioni sono disponibili senza credenziali |
| Pubblico di destinazione | 18 anni e oltre. L'app non è pensata per i bambini |
| Classificazione dei contenuti | Categoria utilità. Nessun contenuto sensibile, nessun acquisto, nessun contenuto creato o scambiato tra utenti. L'app non mostra la posizione ad altri utenti |
| Sicurezza dei dati | Vedi la tabella sotto |
| App governative | L'app **non** è sviluppata da un ente pubblico né per suo conto. Se è richiesta la fonte: MIMIT, con il link agli open data già presente nella descrizione e nell'app |
| Funzioni finanziarie | Nessuna. Il modulo è obbligatorio per tutte le app |
| App per la salute | Nessuna funzione |
| ID pubblicità | Non usato: il permesso `AD_ID` non c'è |

Nessuna dichiarazione per i permessi: l'app non chiede la posizione in background, non avvia servizi in primo piano di un tipo da dichiarare e non legge SMS, chiamate o tutti i file. `FOREGROUND_SERVICE`, `WAKE_LOCK` e `RECEIVE_BOOT_COMPLETED` compaiono nel pacchetto perché li aggiunge WorkManager, `ACCESS_WIFI_STATE` perché lo aggiunge MapLibre.

#### Sicurezza dei dati
Per Google "raccogliere" significa trasmettere dati fuori dal telefono, anche verso terzi. Quindi la risposta è sì, anche se lo sviluppatore non riceve nulla. "Condividere" [esclude](https://support.google.com/googleplay/android-developer/answer/10787469) i trasferimenti avviati da un'azione specifica dell'utente che se li aspetta.

| Dato | Raccolto | Condiviso | Perché |
|---|---|---|---|
| Posizione precisa | Sì, facoltativa | No | Va a OSRM solo quando l'utente chiede un percorso, dopo l'avviso |
| Posizione approssimativa | Sì, facoltativa | Sì | Con il permesso, all'apertura OpenFreeMap riceve la zona della mappa intorno all'utente. Non serve un tocco, quindi è più prudente dichiararla |
| Cronologia delle ricerche in-app | Sì, facoltativa | No | Il luogo o l'indirizzo cercato va a Photon dopo l'avviso. I suggerimenti partono solo se attivati |
| Ogni altro dato | No | No | Preferiti, veicolo e impostazioni restano sul telefono |

- **Finalità:** solo funzionamento dell'app.
- **Trattamento temporaneo:** no, perché la conservazione dipende dai server di terzi.
- **Cifratura in transito:** sì, sempre HTTPS.
- **Richiesta di cancellazione:** no. Lo sviluppatore non ha i dati e non può cancellarli dai server di terzi.

Da confermare con le domande della console:
- La soglia tra posizione approssimativa e precisa è 3 km². Una tessera della mappa al massimo dettaglio copre circa 3 km², poco meno nel Nord Italia. All'apertura la zona richiesta è molto più ampia.
- Se una domanda non considera "avviati dall'utente" i percorsi e le ricerche, dichiarali anche come condivisi.

### Passo 6. Scheda dello store
Tutto è in `fastlane/metadata/android/<lingua>/`, per `it-IT`, `en-US` e `fr-FR`.

| Campo | File |
|---|---|
| Nome, descrizione breve, descrizione completa | `title.txt`, `short_description.txt`, `full_description.txt` |
| Icona e immagine in evidenza | `images/icon.png`, `images/featureGraphic.png` |
| Schermate del telefono | `images/phoneScreenshots/` |
| Novità della versione | `changelogs/<versionCode>.txt` |

Categoria consigliata: *Mappe e navigazione*. Non togliere dalla descrizione la fonte dei dati e la frase che esclude legami con enti pubblici: servono per le regole sulle informazioni governative. Non chiamare "ufficiali" i prezzi e non aggiungere link a donazioni.

### Passo 7. Test
1. **Test interno**, fino a 100 persone: carica l'AAB e prova l'app installata da Play. Controlla anche che si installi sopra l'APK di GitHub senza perdere i preferiti.
2. **Test chiuso.** Se l'account è personale e creato dopo il 13 novembre 2023 servono [almeno 12 persone iscritte per 14 giorni consecutivi](https://support.google.com/googleplay/android-developer/answer/14151465). Il test interno non conta.
3. **Richiedi l'accesso alla produzione** e rispondi alle domande sul test. La risposta arriva di solito entro 7 giorni.

### Passo 8. Verifica degli sviluppatori Android
Nella pagina *Android developer verification* della console controlla che package `io.github.fralaltro_ai.appieno` e impronta del passo 3 siano registrati. [Vale anche per gli APK di GitHub](https://developer.android.com/developer-verification/guides/open-source-app-registration): stessa chiave, quindi una sola registrazione. Senza, nei Paesi in cui la regola è attiva chi installa da GitHub deve seguire una procedura avanzata. L'estensione a tutti i Paesi è prevista nel 2027.

### Passo 9. Produzione e versioni successive
1. Crea la release di produzione con lo stesso AAB provato. Scegli i Paesi: l'app copre solo l'Italia.
2. Per ogni versione nuova: sezione 4, poi passo 4, poi carica l'AAB e le novità. GitHub e Play devono avere lo stesso `versionCode`.
3. Se cambia un servizio di rete, un permesso o una libreria, ricontrolla informativa e *Sicurezza dei dati* **prima** di pubblicare.

### Scadenze
| Quando | Che cosa |
|---|---|
| 27 gennaio 2027 | Dichiarazione sulla posizione precisa, **solo** per le app con `targetSdk` 37 o superiore. APPieno è a 36 |
| 1 febbraio 2027 | Dichiarazione trader per tutti gli account; i nuovi la compilano subito |
| Nel 2027 | Verifica degli sviluppatori estesa a tutti i Paesi |

### Convivenza tra GitHub e Google Play
- Google Play non vieta di distribuire la stessa app anche altrove. Vieta all'app installata da Play di [aggiornarsi con altri metodi](https://support.google.com/googleplay/android-developer/answer/9888379): APPieno non deve quindi scaricare né installare APK, e non contiene inviti a farlo.
- Chi installa da GitHub non riceve aggiornamenti automatici, salvo passare a Play con la stessa firma e un `versionCode` più alto.

## 8. Android Auto: che cosa manca
**La versione stabile non supporta Android Auto.** Può andare su Google Play senza, e fino ad allora scheda, informativa e moduli non devono nominarlo. Il ramo `feat/android-auto` e la prova `0.4.0-beta.1` contengono solo una schermata che conta le stazioni intorno.

Nell'ordine:
1. **Prova in un'auto vera, con il telefono bloccato.** Blocca tutto il resto: dice se la posizione arriva. Se non arriva serve un servizio in primo piano, con permessi in più e una dichiarazione su Play. Mai la posizione in background.
2. **Funzioni reali.** Google richiede una funzione utile alla guida, e la schermata di prova non basta. Servono elenco, filtro per carburante, preferiti, dettaglio e avvio delle indicazioni.
3. **[Regole di qualità per le auto](https://developer.android.com/docs/quality-guidelines/car-app-quality).** Al massimo 5 schermate in sequenza, risposta ai tocchi entro 2 secondi, contenuti entro 10, nessun invito a guardare il telefono durante la guida.
4. **Testi.** L'avviso "Non usare l'app mentre guidi" va riscritto, perché in auto l'app si userebbe proprio lì.
5. **Privacy.** Android Auto, quindi Google, riceverebbe nomi, coordinate e distanze delle stazioni, da cui si può ricavare la posizione. Informativa, schermata sulle fonti, avviso iniziale e *Sicurezza dei dati* cambiano con la funzione, non prima.
6. **Unione con `main`.** Il ramo non ha le modifiche dalla 0.3.1 in poi. Il `versionCode` deve superare quello di ogni versione già pubblicata, prove comprese.
7. **Console.** *Impostazioni avanzate*, *Fattori di forma*, aggiungi *Android Auto*, accetta le condizioni e carica il pacchetto in un test. Il test interno non prevede la revisione per le auto; in quello chiuso non blocca la pubblicazione; in test aperto e produzione la blocca.
8. **Istruzioni per chi revisiona.** I dati coprono solo l'Italia: spiega come simulare una posizione italiana.

Le app non installate da Play di norma non compaiono nell'auto. Per provare un APK di GitHub vanno attivate le origini sconosciute nelle impostazioni sviluppatore di Android Auto.
