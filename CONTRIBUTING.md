# Contribuire ad APPieno

*Issues and pull requests are welcome in Italian or English.*

## Segnalare un problema
Indica versione dell'app, versione di Android, che cosa hai fatto e che cosa è successo. Togli posizione e altri dati personali da testi e schermate: le segnalazioni sono pubbliche.

Per domande e idee usa le [Discussions](https://github.com/fralaltro-ai/appieno/discussions), per le vulnerabilità segui [SECURITY.md](SECURITY.md).

Un prezzo o una posizione sbagliati vengono quasi sempre dai dati del ministero. APPieno non può correggere i prezzi e corregge solo le posizioni verificate una per una (vedi [ADR-030](docs/DECISIONS.md#adr-030-correzioni-verificate-delle-posizioni)). Gli errori della mappa si correggono su [OpenStreetMap](https://www.openstreetmap.org/fixthemap).

## Proporre una modifica
1. Per i cambiamenti grandi apri prima una segnalazione.
2. Prepara l'ambiente seguendo [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).
3. Prima della pull request esegui `./gradlew testDebugUnitTest lintDebug assembleDebug`.
4. Aggiorna `CHANGELOG.md` e, se serve, `docs/ARCHITECTURE.md` e `docs/DECISIONS.md`.

Solo il proprietario può unire modifiche in `main` e pubblicare le versioni. La CI delle pull request esterne parte dopo la sua approvazione. Per l'unione servono anche la sua revisione e la CI verde. I commit vengono riuniti in uno solo, che prende il titolo della pull request.

## Regole
- Titolo della pull request e commit in formato [Conventional Commits](https://www.conventionalcommits.org/): il tipo decide il prossimo numero di versione (`feat:` per una funzione nuova, `fix:` per una correzione, `!` per una modifica incompatibile).
- Codice, commenti e commit in inglese. I testi dell'app stanno nelle risorse e vanno aggiunti in inglese, italiano e francese.
- Nessun servizio che richieda chiavi, account o tracciamento, nessuna libreria proprietaria.
- Nessuna nuova richiesta di rete senza un'azione dell'utente e senza aggiornare `PRIVACY_POLICY.md`.
- Durante lo sviluppo rispetta i server pubblici: niente richieste automatiche o ripetute a Photon e OSRM.
- Nei rapporti con gli altri vale il [codice di condotta](CODE_OF_CONDUCT.md).
- I contributi sono rilasciati con licenza GPL-3.0, come il resto del progetto.
