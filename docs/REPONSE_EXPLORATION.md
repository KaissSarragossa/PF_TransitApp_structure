# Réponse aux questions d'exploration:

---

## 1. `model` — les données de la ville
1. Comment trouve-t-on les voisins d'un nœud ? Décrivez la structure de `CityMap.neighbors` et
   expliquez les deux passes de `buildAdjacency`. Pourquoi ne pas utiliser une `List<List<Integer>>` ?

$\color{green}{\text{
    Pour trouver les voisins d'n noeud, on parcourt tous les edges de la carte. Et sur chaque noeud on vérifie si il correspond a "edge.a()" ou "edge.b()". Si le noeud correspond a "edge.a()", alors "edge.b()" est voisin.

}}

2. `CityMap` n'a aucun *setter* et ses listes sont copiées avec `List.copyOf`. Qu'est-ce que ça
   garantit ? Quel autre paquetage en profite, et sur quel thread ?

3. Quelle est la différence entre un **arrêt**, un **arrêt de correspondance** et un **terminus** ?
   Pour chacun, quelle méthode de `CityMap` le reconnaît ?

4. *Expérience* : avec le débogueur, arrêtez-vous à la fin du constructeur de `CityMap` dans le
   scénario par défaut. Combien de nœuds ? Quel est le degré du nœud 0 ?
---

## Réponses complétées à partir du code actuel

### 1. model
1. `CityMap.buildAdjacency` compte d'abord les deux extrémités de chaque arête puis alloue des tableaux de taille exacte et les remplit. `neighbors[id]` donne les voisins sans objets Integer ni recherches dans toutes les arêtes.
2. Les listes ne peuvent plus être modifiées par l'appelant. Le moteur et l'interface Swing peuvent lire la même carte. Attention : le tableau retourné par `neighbors` est partagé et doit rester en lecture seule.
3. `isStop` indique un arrêt, `isTransferStop` un arrêt desservi par au moins deux lignes et `terminals` les extrémités des lignes.
4. En exécutant le générateur avec les réglages par défaut dans JShell : 811 nœuds et 5 voisins pour le nœud 0. Ce résultat a été mesuré sans débogueur.

### 2. settings
1. `simulation.properties` contient les valeurs de base. `ScenarioChooser` appelle `Scenarios.load` qui ouvre la ressource, puis `Settings.withOverrides` charge les valeurs par défaut, applique les changements et appelle `Settings.from` pour valider les clés.
2. Les ressources restent accessibles sur le classpath que l'on lance depuis IntelliJ, Maven ou un JAR, indépendamment du dossier courant.
3. `Keys.integer` refuse 0 pour `fleet.busCapacity` (minimum 1) à la création des réglages. On évite de lancer une simulation invalide. Le test `SettingsTest.outOfRangeValuesAreRefusedWithTheKeyName` vérifie le même mécanisme.

### 3. graph
1. La `PriorityQueue` de `ShortestPath.find` garde les entrées (nœud, coût cumulé) dans l'ordre du coût. On retire le moins cher à chaque tour.
2. Une entrée est périmée si un chemin moins cher a été trouvé après son insertion. On la saute au retrait au lieu de parcourir la file pour la supprimer.
3. `BusLinePlanner.drawCandidate` utilise les intersections, avec longueur et pénalité de réutilisation ; `TripPlanner.planByBus` utilise les paires arrêt/ligne, avec durée du trajet et coût de correspondance. La troisième utilisation d'origine était `Roads.fastestRoute` (nœuds routiers et 1 minute par tronçon), remplacée par BFS en Q14.
4. O((V+E) log(V+E)) en temps avec les entrées en double et O(V+E) en mémoire. Sur un graphe simple, log E est O(log V).

### 4. trip
1. `Boarding` est un arrêt associé à une ligne. Au croisement des lignes 5 et 7, rester sur la ligne 5 est différent de changer pour la ligne 7, qui coûte une attente.
2. `toRides` avance dans le chemin et ferme un `BusRide` à chaque changement de ligne. La dernière course se termine à la destination.
3. `Ride` est sealed : seulement `BusRide` et `UberRide`. Le switch de `Snapshot.view` couvre les deux types.
4. Les cents entiers évitent par exemple 0,1 + 0,2 = 0,30000000000000004. Les tarifs restent exacts après arrondi au cent.

### 5. agent
1. `Bus.update` fait avancer le véhicule, attend à un arrêt puis `departToNextNode` inverse la direction à un terminus.
2. WAITING → ASSIGNED par `tryClaim` (Uber) → IN_TRANSIT par `pickedUp` (Uber), puis ARRIVED par `droppedOff`/ `finishRide`. En bus : WAITING → IN_TRANSIT par `tryToBoard`, puis ARRIVED ou WAITING pour une correspondance via `getOffAtLastStop` et `finishRide`. Q8 ajoute WAITING → GAVE_UP par `giveUp`.
3. `Movement` partage le déplacement sans forcer Bus et Uber à partager leurs règles propres. On garde des classes simples et évite une hiérarchie rigide.
4. Avec une place restante, deux clients peuvent lire le même nombre et tous deux monter. `tryBoard` utilise compareAndSet : un seul réussit, l'autre relit et voit le bus plein.
5. Deux Uber peuvent voir WAITING. `tryClaim` passe atomiquement de WAITING à ASSIGNED ; seul le premier réussit.
6. Les vues contiennent les valeurs nécessaires au dessin ; l'interface utilise un snapshot au lieu des agents en pleine modification.

### 6. metrics
1. compteur++ = lire, ajouter 1, écrire. Deux threads peuvent lire la même valeur et n'ajouter qu'une fois au total.
2. LongAdder répartit les écritures concurrentes. AtomicLong est utile pour un maximum qui doit être comparé à une unique valeur (Q1).
3. Les tests MetricsRaceTest et BoardingRaceTest passent avec la synchronisation actuelle. Avec un long non protégé, le risque est de perdre des arrivées ; l'expérience de remplacement temporaire reste à reproduire dans IntelliJ.

### 7. engine
1. `advanceTick` : bus séquentiels ; dispatcher puis déplacements Uber ; clients descendent puis montent en parallèle (barrière entre les deux) ; bilan séquentiel avec abandon, événements, génération et snapshot. Les listes ne changent qu'au bilan.
2. `runLoop` calcule la prochaine échéance, attend via parkNanos et, au-delà de MAX_LAG_NANOS, se resynchronise avec l'heure actuelle.
3. `DashboardPanel.refresh` calcule la différence de ticks divisée par le temps réel écoulé. Sous la cible, le moteur n'arrive pas à maintenir le rythme demandé.
4. Les noms des threads dans le code sont simulation-engine et simulation-worker-1 à simulation-worker-4 par défaut ; Swing a son EDT. Les clients s'exécutent dans un worker. La vérification au débogueur reste à faire.
5. Structures partagées :
   - Bus.passengers : workers clients, lecteur moteur ; AtomicInteger.
   - Customer.state : moteur et workers Uber/client ; AtomicReference.
   - Metrics : surtout workers, lecture moteur ; LongAdder et AtomicLong.
   - Simulation.snapshot : moteur écrit, EDT lit ; volatile et valeurs immuables.
   - vitesse et pause : EDT écrit, moteur lit ; volatile.
6. Volatile publie une référence récente et les données déjà construites ; le snapshot ne change plus donc pas besoin de verrou. Sinon Swing pourrait garder une ancienne photo ou lire un état incohérent.

### 8. ui
1. MapRenderer rend le fond une fois. Redessiner les routes à chaque image gaspillerait du temps CPU.
2. SimulationPanel calcule alpha = temps écoulé depuis le snapshot / durée du tick, limité à [0,1], puis interpole entre ancienne et nouvelle position.
3. Le Timer de MainWindow appelle DashboardPanel.refresh sur l'EDT toutes les 16 ms (environ 60 fois/seconde).
4. On ajoute le compteur dans Metrics, on le copie dans Snapshot.capture et Stats, puis StudentPanel.refresh l'affiche.

### 9. map
1. RoadLayout.sampleIntersections rejette tout point trop proche d'un point existant. L'espacement minimal empêche les amas.
2. Le graphe de Gabriel relie deux points si aucun autre point n'est dans leur cercle de diamètre. Les tests vérifient la connexité en parcourant les voisins et l'absence de croisements hors intersections.
3. MapStore régénère si la version du schéma, la graine ou les réglages de ville changent. La table meta contient une empreinte de ces valeurs.
4. La carte est chargée en RAM avant la simulation. Le moteur ne fait pas de SQL à chaque tick ; Q4 peut enregistrer une séance à la demande en arrière-plan.

### 10. transversal
1. Les imports actuels donnent : model, graph, settings → rien ; trip → model, graph, settings ; map → model, graph, settings ; agent → model, trip, metrics, engine ; metrics → model, engine ; engine → agent, trip, metrics, model, settings ; ui → engine, agent, metrics, model, settings, trip. Aucun de ces paquetages ne dépend de ui. Les nouvelles fonctionnalités Q4 et Q11 ont créé des dépendances réciproques entre engine et metrics/agent : à améliorer plus tard.
2. Movement est clair : une classe pour un déplacement et de petites méthodes. Simulation est plus difficile parce qu'elle orchestre plusieurs phases et structures concurrentes. Les méthodes par phase facilitent la lecture.
3. Ajouter BikeRide à Ride, un agent Bike ou un système de stations, la planification dans TripPlanner, la génération des clients, les états et les compteurs ; adapter Snapshot, VehicleView et l'interface.
