# Informativa sulla privacy di APPieno

**Ultimo aggiornamento:** 25 dicembre 2026. [English version below](#privacy-policy-english).

APPieno è un'app Android open source con licenza GPL-3.0. Lo sviluppatore non gestisce server e non riceve alcun dato da chi usa l'app.

## In breve
- Nessun account, nessuna pubblicità, nessuna statistica d'uso.
- La ricerca delle stazioni intorno a te avviene sul telefono.
- **La posizione resta sul telefono, tranne quando chiedi un percorso:** in quel caso le coordinate di partenza e arrivo vanno al server che lo calcola.

## Posizione
Il permesso è facoltativo e vale solo mentre usi l'app. La posizione viene letta con il servizio nativo di Android (`LocationManager`), senza Google Play Services, e non viene salvata né scritta nei log. Senza permesso puoi cercare un comune, spostare la mappa e usare i preferiti.

## Servizi contattati
Ogni servizio vede il tuo indirizzo IP, come accade con qualsiasi sito.

| Servizio | Quando | Che cosa riceve |
|---|---|---|
| Ministero (MIMIT), `www.mimit.gov.it` | Primo avvio, aggiornamento manuale o aggiornamento giornaliero se lo attivi | Solo la richiesta dei file pubblici dei prezzi |
| Ministero (MIMIT), `carburanti.mise.gov.it` | Quando tocchi la verifica nella scheda di una stazione | Il codice pubblico della stazione |
| OpenFreeMap, `tiles.openfreemap.org` | Quando guardi la mappa | Le tessere richieste, quindi la zona visualizzata |
| Photon (komoot), `photon.komoot.io` | Quando cerchi un indirizzo. Se attivi i suggerimenti, anche mentre scrivi un luogo come destinazione di un percorso | Il testo digitato, non la posizione |
| OSRM (FOSSGIS), `router.project-osrm.org` | Quando chiedi un percorso | Le coordinate di partenza e di arrivo. La partenza può essere la tua posizione precisa |

Prima che tu risponda all'avviso mostrato al primo percorso, la schermata del percorso non invia nulla a Photon e OSRM. I suggerimenti sono disattivati: puoi attivarli in Impostazioni, scheda Ricerca.

Quando tocchi **Indicazioni**, APPieno passa l'indirizzo o le coordinate della stazione all'app di mappe o al browser. Da quel momento vale la loro informativa. Lo stesso accade con **Condividi** e con l'app che scegli.

Informative dei servizi: [komoot](https://www.komoot.com/privacy), [FOSSGIS](https://www.fossgis.de/datenschutzerklärung), [OpenFreeMap](https://openfreemap.org/privacy/).

## Dati salvati sul telefono
Prezzi e stazioni del ministero, preferiti, impostazioni e dati del veicolo inseriti da te. Il backup di Android è disattivato. Per cancellare tutto, svuota i dati dell'app o disinstallala.

## Minori
L'app non è rivolta ai bambini e non raccoglie dati di nessuno.

## Contatti
Apri una segnalazione nel repository del progetto. Non scrivere dati personali: le segnalazioni sono pubbliche.

---

# Privacy policy (English)

**Last updated:** 25 December 2026.

APPieno is an open source Android app under the GPL-3.0 licence. The developer runs no servers and receives no data from the people who use the app.

## In short
- No account, no ads, no usage statistics.
- The search for stations around you happens on the phone.
- **Your location stays on the phone, except when you ask for a route:** the coordinates of departure and destination then go to the server that calculates it.

## Location
The permission is optional and applies only while you use the app. The location is read with Android's own service (`LocationManager`), without Google Play Services, and is neither stored nor logged. Without it you can search for a town, move the map and use your favourites.

## Services contacted
Every service sees your IP address, as any website does.

| Service | When | What it receives |
|---|---|---|
| Italian ministry (MIMIT), `www.mimit.gov.it` | First start, manual update, or daily update if you turn it on | Only the request for the public price files |
| Italian ministry (MIMIT), `carburanti.mise.gov.it` | When you tap the live check on a station | The public code of the station |
| OpenFreeMap, `tiles.openfreemap.org` | When you look at the map | The tiles requested, so the area shown |
| Photon (komoot), `photon.komoot.io` | When you search for an address. If you turn suggestions on, also while you type a place as the destination of a route | The text you type, not your location |
| OSRM (FOSSGIS), `router.project-osrm.org` | When you ask for a route | The coordinates of departure and destination. The departure can be your precise location |

Until you answer the notice shown with your first route, the route planner sends nothing to Photon or OSRM. Suggestions are off: you can turn them on in Settings, under Search.

When you tap **Directions**, APPieno hands the address or the coordinates of the station to your maps app or browser, whose own policy then applies. The same goes for **Share** and the app you pick.

## Data stored on the phone
Prices and stations from the ministry, favourites, settings and the vehicle details you enter. Android backup is turned off. To delete everything, clear the app's data or uninstall it.

## Children
The app is not aimed at children and collects nobody's data.

## Contact
Open an issue in the project repository. Please leave out personal data: issues are public.
