# Informativa sulla privacy di APPieno

**Ultimo aggiornamento:** 30 dicembre 2026. [English](#privacy-policy-english) · [Français](#politique-de-confidentialité-français)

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
Ogni servizio vede il tuo indirizzo IP, come accade con qualsiasi sito, e il nome e la versione dell'app.

| Servizio | Quando | Che cosa riceve |
|---|---|---|
| Ministero (MIMIT), `www.mimit.gov.it` | Primo avvio, aggiornamento manuale o aggiornamento giornaliero se lo attivi | Solo la richiesta dei file pubblici dei prezzi |
| Ministero (MIMIT), `carburanti.mise.gov.it`. **Solo fino alla versione 0.3.2 e nella prova 0.4.0-beta.1:** poi la funzione è stata tolta | Quando tocchi la verifica nella scheda di una stazione | Il codice pubblico della stazione |
| OpenFreeMap, `tiles.openfreemap.org` | Quando guardi la mappa | Le tessere richieste, quindi la zona visualizzata, la versione di Android e il tipo di processore |
| Photon (komoot), `photon.komoot.io` | Quando cerchi un luogo, per vedere i prezzi intorno o come destinazione di un percorso, e premi Cerca. Se attivi i suggerimenti, anche mentre scrivi | Il testo digitato, non la posizione. Se usi l'app in inglese o francese, anche la lingua |
| OSRM (FOSSGIS), `router.project-osrm.org` | Quando chiedi un percorso | Le coordinate di partenza e di arrivo. La partenza può essere la tua posizione precisa |

La ricerca di un luogo e il percorso mostrano ciascuno un avviso al primo uso. Prima che tu risponda, la ricerca di un luogo non invia nulla a Photon e il percorso non invia nulla a Photon e OSRM. I suggerimenti sono disattivati: puoi attivarli in Impostazioni, scheda Distributori. Il testo che cerchi non viene salvato sul telefono.

Quando tocchi **Indicazioni**, APPieno passa l'indirizzo o le coordinate della stazione all'app di mappe o al browser. Da quel momento vale la loro informativa. Lo stesso accade con **Condividi** e con l'app che scegli.

Quando usi **Android Auto**, l'app passa ad Android Auto (Google) i nomi, i prezzi, gli indirizzi e le distanze dei distributori da mostrare sullo schermo dell'auto. Quando avvii le indicazioni dall'auto, le coordinate della stazione vengono passate all'app di navigazione dell'auto. Da quel momento valgono le rispettive informative.

Lo sviluppatore non riceve i dati inviati a questi servizi e non può consultarli né cancellarli. Valgono le loro informative:
- [OpenFreeMap](https://openfreemap.org/privacy/) dichiara che i registri degli errori possono contenere indirizzo IP e richiesta e si cancellano dopo 7 giorni.
- [FOSSGIS](https://www.fossgis.de/datenschutzerklärung) dichiara che le richieste di percorso finiscono nei registri del server.
- [komoot](https://www.komoot.com/privacy) non indica una durata specifica per Photon.

## Dati salvati sul telefono
Prezzi e stazioni del ministero, preferiti, impostazioni, dati del veicolo inseriti da te e, senza il permesso di posizione, l'ultima zona cercata, sulla mappa o scegliendo un luogo. La mappa conserva anche una copia delle parti già scaricate, circa 50 MB al massimo, per non chiederle di nuovo: può rivelare le zone che hai guardato. Il backup di Android è disattivato. Per cancellare tutto, svuota i dati dell'app o disinstallala.

## Minori
L'app non è rivolta ai bambini.

## Contatti e diritti
Per domande sulla privacy scrivi a [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). Lo sviluppatore, `fralaltro-ai`, è il titolare del trattamento di queste email: riceve il tuo indirizzo e quello che scrivi.
- **Perché:** per risponderti, in base al legittimo interesse a gestire la richiesta (art. 6.1.f del GDPR). Scrivere è facoltativo.
- **Per quanto tempo:** finché serve a gestire la richiesta, poi l'email viene cancellata.
- **Chi altro la riceve:** la casella è su Gmail. Google può trattare i dati anche fuori dall'Unione europea, secondo la sua [informativa](https://policies.google.com/privacy).
- **I tuoi diritti:** puoi chiedere accesso, correzione, cancellazione o limitazione e opporti al trattamento, scrivendo allo stesso indirizzo. Puoi presentare un reclamo al [Garante per la protezione dei dati personali](https://www.garanteprivacy.it).

Per gli altri temi puoi aprire una segnalazione nel repository del progetto. Non scrivere dati personali: le segnalazioni sono pubbliche.

---

# Privacy policy (English)

**Last updated:** 30 December 2026.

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
Every service sees your IP address, as any website does, and the name and version of the app.

| Service | When | What it receives |
|---|---|---|
| Italian ministry (MIMIT), `www.mimit.gov.it` | First start, manual update, or daily update if you turn it on | Only the request for the public price files |
| Italian ministry (MIMIT), `carburanti.mise.gov.it`. **Only up to version 0.3.2 and in the trial 0.4.0-beta.1:** the feature was then removed | When you tap the live check on a station | The public code of the station |
| OpenFreeMap, `tiles.openfreemap.org` | When you look at the map | The tiles requested, so the area shown, the Android version and the type of processor |
| Photon (komoot), `photon.komoot.io` | When you search for a place, to see the prices around it or as the destination of a route, and press Search. If you turn suggestions on, also while you type | The text you type, not your location. If you use the app in English or French, also the language |
| OSRM (FOSSGIS), `router.project-osrm.org` | When you ask for a route | The coordinates of departure and destination. The departure can be your precise location |

The search for a place and the route planner each show a notice on first use. Until you answer it, the search for a place sends nothing to Photon and the route planner sends nothing to Photon or OSRM. Suggestions are off: you can turn them on in Settings, under Stations. The text you search for is not stored on the phone.

When you tap **Directions**, APPieno hands the address or the coordinates of the station to your maps app or browser, whose own policy then applies. The same goes for **Share** and the app you pick.

When you use **Android Auto**, the app passes station names, prices, addresses and distances to Android Auto (Google) to show them on the car display. When you start directions from the car, the station coordinates are handed to the car's navigation app. Their own policies then apply.

The developer does not receive the data sent to these services and cannot view or delete it. Their own policies apply:
- [OpenFreeMap](https://openfreemap.org/privacy/) states that error logs may contain the IP address and the request, and are deleted after 7 days.
- [FOSSGIS](https://www.fossgis.de/datenschutzerklärung) states that route requests are saved in the server's logs.
- [komoot](https://www.komoot.com/privacy) gives no specific retention time for Photon.

## Data stored on the phone
Prices and stations from the ministry, favourites, settings, the vehicle details you enter and, without the location permission, the last area you searched, on the map or by choosing a place. The map also keeps a copy of the parts already downloaded, about 50 MB at most, so as not to request them again: it can reveal the areas you looked at. Android backup is turned off. To delete everything, clear the app's data or uninstall it.

## Children
The app is not aimed at children.

## Contact and rights
For privacy questions write to [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). The developer, `fralaltro-ai`, is the controller for these emails and receives your address and what you write.
- **Why:** to reply to you, based on the legitimate interest in handling the request (Art. 6(1)(f) GDPR). Writing is optional.
- **For how long:** as long as it takes to handle the request, then the email is deleted.
- **Who else receives it:** the mailbox is on Gmail. Google may process the data outside the European Union too, under its own [policy](https://policies.google.com/privacy).
- **Your rights:** you can ask for access, correction, deletion or restriction and object to the processing, by writing to the same address. You can lodge a complaint with your data protection authority, in Italy the [Garante](https://www.garanteprivacy.it).

For anything else you can open an issue in the project repository. Please leave out personal data: issues are public.

---

# Politique de confidentialité (français)

**Dernière mise à jour :** 30 décembre 2026.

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
Chaque service voit votre adresse IP, comme n'importe quel site, ainsi que le nom et la version de l'application.

| Service | Quand | Ce qu'il reçoit |
|---|---|---|
| Ministère italien (MIMIT), `www.mimit.gov.it` | Premier démarrage, mise à jour manuelle, ou mise à jour quotidienne si vous l'activez | Seulement la demande des fichiers publics des prix |
| Ministère italien (MIMIT), `carburanti.mise.gov.it`. **Seulement jusqu'à la version 0.3.2 et dans l'essai 0.4.0-beta.1 :** la fonction a ensuite été supprimée | Quand vous touchez la vérification en direct d'une station | Le code public de la station |
| OpenFreeMap, `tiles.openfreemap.org` | Quand vous regardez la carte | Les tuiles demandées, donc la zone affichée, la version d'Android et le type de processeur |
| Photon (komoot), `photon.komoot.io` | Quand vous cherchez un lieu, pour voir les prix autour ou comme destination d'un itinéraire, et appuyez sur Chercher. Si vous activez les suggestions, aussi pendant la saisie | Le texte saisi, pas votre position. Si vous utilisez l'application en anglais ou en français, aussi la langue |
| OSRM (FOSSGIS), `router.project-osrm.org` | Quand vous demandez un itinéraire | Les coordonnées de départ et d'arrivée. Le départ peut être votre position précise |

La recherche d'un lieu et l'itinéraire affichent chacun un avis à la première utilisation. Tant que vous n'y avez pas répondu, la recherche d'un lieu n'envoie rien à Photon et l'itinéraire n'envoie rien à Photon ni à OSRM. Les suggestions sont désactivées : vous pouvez les activer dans les Réglages, section Stations. Le texte recherché n'est pas enregistré sur le téléphone.

Quand vous touchez **Itinéraire** dans la fiche d'une station, APPieno transmet l'adresse ou les coordonnées de la station à votre application de cartes ou au navigateur, dont la politique s'applique alors. Il en va de même pour **Partager** et l'application que vous choisissez.

Quand vous utilisez **Android Auto**, l'application transmet à Android Auto (Google) les noms, prix, adresses et distances des stations pour les afficher sur l'écran de la voiture. Lorsque vous lancez un itinéraire depuis la voiture, les coordonnées de la station sont transmises à l'application de navigation du véhicule. Leurs propres politiques s'appliquent alors.

Le développeur ne reçoit pas les données envoyées à ces services et ne peut ni les consulter ni les supprimer. Leurs politiques s'appliquent :
- [OpenFreeMap](https://openfreemap.org/privacy/) indique que les journaux d'erreurs peuvent contenir l'adresse IP et la requête, et sont supprimés après 7 jours.
- [FOSSGIS](https://www.fossgis.de/datenschutzerklärung) indique que les demandes d'itinéraire sont enregistrées dans les journaux du serveur.
- [komoot](https://www.komoot.com/privacy) n'indique pas de durée précise pour Photon.

## Données enregistrées sur le téléphone
Prix et stations du ministère, favoris, réglages, données du véhicule que vous saisissez et, sans l'autorisation de position, la dernière zone cherchée, sur la carte ou en choisissant un lieu. La carte garde aussi une copie des parties déjà téléchargées, environ 50 Mo au maximum, pour ne pas les redemander : elle peut révéler les zones que vous avez regardées. La sauvegarde Android est désactivée. Pour tout supprimer, effacez les données de l'application ou désinstallez-la.

## Mineurs
L'application ne s'adresse pas aux enfants.

## Contact et droits
Pour toute question sur la confidentialité, écrivez à [fralaltrodev@gmail.com](mailto:fralaltrodev@gmail.com). Le développeur, `fralaltro-ai`, est le responsable du traitement de ces e-mails : il reçoit votre adresse et ce que vous écrivez.
- **Pourquoi :** pour vous répondre, sur la base de l'intérêt légitime à traiter la demande (art. 6.1.f du RGPD). Écrire est facultatif.
- **Combien de temps :** le temps de traiter la demande, puis l'e-mail est supprimé.
- **Qui d'autre le reçoit :** la boîte est hébergée par Gmail. Google peut traiter les données aussi hors de l'Union européenne, selon sa [politique](https://policies.google.com/privacy).
- **Vos droits :** vous pouvez demander l'accès, la rectification, l'effacement ou la limitation et vous opposer au traitement, en écrivant à la même adresse. Vous pouvez introduire une réclamation auprès de votre autorité de protection des données, en Italie le [Garante](https://www.garanteprivacy.it).

Pour le reste, vous pouvez ouvrir un signalement dans le dépôt du projet. N'y mettez pas de données personnelles : les signalements sont publics.
