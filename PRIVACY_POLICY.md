# Informativa sulla privacy di APPieno

**Ultimo aggiornamento:** 28 dicembre 2026. [English](#privacy-policy-english) · [Français](#politique-de-confidentialité-français)

APPieno è un'app Android open source con licenza GPL-3.0, sviluppata da `fralaltro-ai`. Lo sviluppatore non gestisce server e l'app non gli invia alcun dato.

## In breve
- Nessun account, nessuna pubblicità, nessuna statistica d'uso.
- La ricerca delle stazioni intorno a te avviene sul telefono.
- **La posizione non viene salvata né inviata allo sviluppatore.** OpenFreeMap riceve la zona della mappa che guardi: se hai dato il permesso, all'apertura è quella intorno a te.
- Se cerchi un luogo, il testo che scrivi va al servizio di ricerca.
- Se chiedi un percorso, le coordinate di partenza e arrivo vanno al server che lo calcola.

## Posizione
L'app chiede il permesso una volta, alla prima apertura. È facoltativo e vale solo mentre la usi. La posizione viene letta con il servizio nativo di Android (`LocationManager`), senza Google Play Services, e non viene salvata né scritta nei log. Senza permesso puoi cercare nella zona che inquadri sulla mappa, cercare un luogo o una destinazione e usare i preferiti. In questo caso l'app ricorda sul telefono l'ultima zona che hai cercato, sulla mappa o scegliendo un luogo, per ripartire da lì. La cancella quando dai il permesso.

## Servizi contattati
Ogni servizio vede il tuo indirizzo IP, come accade con qualsiasi sito.

| Servizio | Quando | Che cosa riceve |
|---|---|---|
| Ministero (MIMIT), `www.mimit.gov.it` | Primo avvio, aggiornamento manuale o aggiornamento giornaliero se lo attivi | Solo la richiesta dei file pubblici dei prezzi |
| Ministero (MIMIT), `carburanti.mise.gov.it` | Quando tocchi la verifica nella scheda di una stazione | Il codice pubblico della stazione |
| OpenFreeMap, `tiles.openfreemap.org` | Quando guardi la mappa | Le tessere richieste, quindi la zona visualizzata |
| Photon (komoot), `photon.komoot.io` | Quando cerchi un luogo, per vedere i prezzi intorno o come destinazione di un percorso, e premi Cerca. Se attivi i suggerimenti, anche mentre scrivi | Il testo digitato, non la posizione |
| OSRM (FOSSGIS), `router.project-osrm.org` | Quando chiedi un percorso | Le coordinate di partenza e di arrivo. La partenza può essere la tua posizione precisa |

La ricerca di un luogo e il percorso mostrano ciascuno un avviso al primo uso. Prima che tu risponda, la ricerca di un luogo non invia nulla a Photon e il percorso non invia nulla a Photon e OSRM. I suggerimenti sono disattivati: puoi attivarli in Impostazioni, scheda Distributori. Il testo che cerchi non viene salvato sul telefono.

Quando tocchi **Indicazioni**, APPieno passa l'indirizzo o le coordinate della stazione all'app di mappe o al browser. Da quel momento vale la loro informativa. Lo stesso accade con **Condividi** e con l'app che scegli.

Lo sviluppatore non riceve i dati inviati a questi servizi e non può consultarli né cancellarli. Valgono le loro informative: [komoot](https://www.komoot.com/privacy), [FOSSGIS](https://www.fossgis.de/datenschutzerklärung), [OpenFreeMap](https://openfreemap.org/privacy/).

## Dati salvati sul telefono
Prezzi e stazioni del ministero, preferiti, impostazioni, dati del veicolo inseriti da te e, senza il permesso di posizione, l'ultima zona cercata, sulla mappa o scegliendo un luogo. Il backup di Android è disattivato. Per cancellare tutto, svuota i dati dell'app o disinstallala.

## Minori
L'app non è rivolta ai bambini e non raccoglie dati di nessuno.

## Contatti
Per domande sulla privacy scrivi a [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). Lo sviluppatore riceve il tuo indirizzo e quello che scrivi; la casella è su Gmail, un servizio di Google.

Per gli altri temi puoi aprire una segnalazione nel repository del progetto. Non scrivere dati personali: le segnalazioni sono pubbliche.

---

# Privacy policy (English)

**Last updated:** 28 December 2026.

APPieno is an open source Android app under the GPL-3.0 licence, developed by `fralaltro-ai`. The developer runs no servers and the app sends the developer no data.

## In short
- No account, no ads, no usage statistics.
- The search for stations around you happens on the phone.
- **Your location is neither stored nor sent to the developer.** OpenFreeMap receives the map area you view: if you granted the permission, on opening it is the one around you.
- If you search for a place, the text you type goes to the search service.
- If you ask for a route, the coordinates of departure and destination go to the server that calculates it.

## Location
The app asks for the permission once, when you first open it. It is optional and applies only while you use the app. The location is read with Android's own service (`LocationManager`), without Google Play Services, and is neither stored nor logged. Without it you can search the area you frame on the map, look for a place or a destination and use your favourites. In that case the app remembers on the phone the last area you searched, on the map or by choosing a place, to start from there. It deletes it when you grant the permission.

## Services contacted
Every service sees your IP address, as any website does.

| Service | When | What it receives |
|---|---|---|
| Italian ministry (MIMIT), `www.mimit.gov.it` | First start, manual update, or daily update if you turn it on | Only the request for the public price files |
| Italian ministry (MIMIT), `carburanti.mise.gov.it` | When you tap the live check on a station | The public code of the station |
| OpenFreeMap, `tiles.openfreemap.org` | When you look at the map | The tiles requested, so the area shown |
| Photon (komoot), `photon.komoot.io` | When you search for a place, to see the prices around it or as the destination of a route, and press Search. If you turn suggestions on, also while you type | The text you type, not your location |
| OSRM (FOSSGIS), `router.project-osrm.org` | When you ask for a route | The coordinates of departure and destination. The departure can be your precise location |

The search for a place and the route planner each show a notice on first use. Until you answer it, the search for a place sends nothing to Photon and the route planner sends nothing to Photon or OSRM. Suggestions are off: you can turn them on in Settings, under Stations. The text you search for is not stored on the phone.

When you tap **Directions**, APPieno hands the address or the coordinates of the station to your maps app or browser, whose own policy then applies. The same goes for **Share** and the app you pick.

The developer does not receive the data sent to these services and cannot view or delete it. Their own policies apply: [komoot](https://www.komoot.com/privacy), [FOSSGIS](https://www.fossgis.de/datenschutzerklärung), [OpenFreeMap](https://openfreemap.org/privacy/).

## Data stored on the phone
Prices and stations from the ministry, favourites, settings, the vehicle details you enter and, without the location permission, the last area you searched, on the map or by choosing a place. Android backup is turned off. To delete everything, clear the app's data or uninstall it.

## Children
The app is not aimed at children and collects nobody's data.

## Contact
For privacy questions write to [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). The developer receives your address and what you write; the mailbox is on Gmail, a Google service.

For anything else you can open an issue in the project repository. Please leave out personal data: issues are public.

---

# Politique de confidentialité (français)

**Dernière mise à jour :** 28 décembre 2026.

APPieno est une application Android open source sous licence GPL-3.0, développée par `fralaltro-ai`. Le développeur ne gère aucun serveur et l'application ne lui envoie aucune donnée.

## En bref
- Pas de compte, pas de publicité, pas de statistiques d'utilisation.
- La recherche des stations autour de vous se fait sur le téléphone.
- **Votre position n'est ni enregistrée ni envoyée au développeur.** OpenFreeMap reçoit la zone de la carte affichée : si vous avez donné l'autorisation, à l'ouverture c'est celle autour de vous.
- Si vous cherchez un lieu, le texte saisi est envoyé au service de recherche.
- Si vous demandez un itinéraire, les coordonnées de départ et d'arrivée vont au serveur qui le calcule.

## Position
L'application demande l'autorisation une seule fois, à la première ouverture. Elle est facultative et ne vaut que pendant l'utilisation de l'application. La position est lue avec le service natif d'Android (`LocationManager`), sans Google Play Services, et n'est ni enregistrée ni inscrite dans les journaux. Sans autorisation, vous pouvez chercher dans la zone affichée sur la carte, chercher un lieu ou une destination et utiliser vos favoris. Dans ce cas, l'application garde sur le téléphone la dernière zone cherchée, sur la carte ou en choisissant un lieu, pour repartir de là. Elle l'efface quand vous donnez l'autorisation.

## Services contactés
Chaque service voit votre adresse IP, comme n'importe quel site.

| Service | Quand | Ce qu'il reçoit |
|---|---|---|
| Ministère italien (MIMIT), `www.mimit.gov.it` | Premier démarrage, mise à jour manuelle, ou mise à jour quotidienne si vous l'activez | Seulement la demande des fichiers publics des prix |
| Ministère italien (MIMIT), `carburanti.mise.gov.it` | Quand vous touchez la vérification en direct d'une station | Le code public de la station |
| OpenFreeMap, `tiles.openfreemap.org` | Quand vous regardez la carte | Les tuiles demandées, donc la zone affichée |
| Photon (komoot), `photon.komoot.io` | Quand vous cherchez un lieu, pour voir les prix autour ou comme destination d'un itinéraire, et appuyez sur Chercher. Si vous activez les suggestions, aussi pendant la saisie | Le texte saisi, pas votre position |
| OSRM (FOSSGIS), `router.project-osrm.org` | Quand vous demandez un itinéraire | Les coordonnées de départ et d'arrivée. Le départ peut être votre position précise |

La recherche d'un lieu et l'itinéraire affichent chacun un avis à la première utilisation. Tant que vous n'y avez pas répondu, la recherche d'un lieu n'envoie rien à Photon et l'itinéraire n'envoie rien à Photon ni à OSRM. Les suggestions sont désactivées : vous pouvez les activer dans les Réglages, section Stations. Le texte recherché n'est pas enregistré sur le téléphone.

Quand vous touchez **Itinéraire** dans la fiche d'une station, APPieno transmet l'adresse ou les coordonnées de la station à votre application de cartes ou au navigateur, dont la politique s'applique alors. Il en va de même pour **Partager** et l'application que vous choisissez.

Le développeur ne reçoit pas les données envoyées à ces services et ne peut ni les consulter ni les supprimer. Leurs politiques s'appliquent : [komoot](https://www.komoot.com/privacy), [FOSSGIS](https://www.fossgis.de/datenschutzerklärung), [OpenFreeMap](https://openfreemap.org/privacy/).

## Données enregistrées sur le téléphone
Prix et stations du ministère, favoris, réglages, données du véhicule que vous saisissez et, sans l'autorisation de position, la dernière zone cherchée, sur la carte ou en choisissant un lieu. La sauvegarde Android est désactivée. Pour tout supprimer, effacez les données de l'application ou désinstallez-la.

## Mineurs
L'application ne s'adresse pas aux enfants et ne collecte les données de personne.

## Contact
Pour toute question sur la confidentialité, écrivez à [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). Le développeur reçoit votre adresse et ce que vous écrivez ; la boîte est hébergée par Gmail, un service de Google.

Pour le reste, vous pouvez ouvrir un signalement dans le dépôt du projet. N'y mettez pas de données personnelles : les signalements sont publics.
