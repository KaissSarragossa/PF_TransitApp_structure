# CarNBus --- Réponses aux questions d'exploration

Version complétée à partir de `docs/EXPLORATION.md`, du code du dépôt
`PF_TransitApp_structure` et des expériences réellement effectuées.

------------------------------------------------------------------------

## 1. model --- Les données de la ville

### 1. Voisins d'un nœud

`CityMap.neighbors` est un tableau `int[][]` : chaque index extérieur
correspond à un nœud et contient ses voisins.

La méthode `buildAdjacency` parcourt d'abord les arêtes pour compter le
degré de chaque nœud et allouer un tableau de taille exacte. Elle
parcourt ensuite les arêtes une deuxième fois pour remplir les voisins
dans les deux sens.

Une `List<List<Integer>>` créerait davantage d'objets et d'indirections.
Les tableaux primitifs sont donc plus compacts.

### 2. Immutabilité

`CityMap` copie ses listes avec `List.copyOf` et n'expose aucun setter.
Les données ne peuvent donc plus être modifiées après la construction.

`trip` en profite notamment : `BusNetwork` et `TripPlanner` lisent la
carte partagée pendant la planification. La carte peut être lue
simultanément par plusieurs threads sans verrou, puisqu'elle ne change
plus.

### 3. Arrêt, correspondance et terminus

Un arrêt est une intersection desservie par au moins une ligne
(`isStop`).

Une correspondance est un arrêt desservi par au moins deux lignes
(`isTransferStop`).

Les terminus sont le premier et le dernier arrêt de chaque ligne
(`terminals`).

### 4. Expérience CityMap

L'expérience a été réalisée en mode Debug dans VS Code, avec un point
d'arrêt dans le constructeur de `CityMap`.

-   Nombre de nœuds (`nodeCount()`) : **811**
-   Degré du nœud 0 (`neighbors(0).length`) : **5**

Le nœud 0 possède donc cinq voisins.

------------------------------------------------------------------------

## 2. settings --- Les réglages

### 1. Valeurs par défaut et gros-bus

Les valeurs par défaut se trouvent dans
`src/main/resources/simulation.properties`.

`ScenarioChooser.choose()` affiche les scénarios disponibles avec
`Scenarios.names()`. Le choix `gros-bus` appelle `Scenarios.load`, qui
ouvre la ressource du scénario.

`Settings.withOverrides` charge d'abord les valeurs par défaut, puis les
remplacements. `Settings.from` valide les valeurs avec `Keys` et
construit le record `Settings`.

### 2. Ressources

Les scénarios intégrés sont chargés depuis le classpath avec
`getResourceAsStream` (dans `Resources.open`).

Ils sont ainsi inclus dans le projet compilé et ne dépendent pas du
répertoire courant ni d'un chemin propre à un ordinateur. Le bouton Play
peut donc les charger de la même façon depuis IntelliJ, Maven ou un JAR.

### 3. Expérience capacité zéro

Un scénario a été créé avec la propriété :

``` properties
fleet.busCapacity=0
```

La valeur est rejetée par `Settings.from`, via `Keys.integer`, parce que
la plage permise est de 1 à 100.

Message observé :

``` text
fleet.busCapacity = 0 : hors plage [1 .. 100]
```

La validation empêche donc de créer une simulation avec une capacité de
bus invalide.

------------------------------------------------------------------------

## 3. graph --- Dijkstra générique

### 1. PriorityQueue

`ShortestPath.find` utilise une `PriorityQueue<Entry<N>>` triée par coût
cumulé.

Chaque entrée contient le nœud atteint et le coût provisoire depuis une
source. Le nœud ayant le coût le plus bas est traité en premier.

### 2. Entrées périmées

Une entrée devient périmée lorsqu'un chemin moins coûteux vers le même
nœud est découvert après son insertion dans la file.

La méthode ignore cette entrée si son coût est supérieur à la valeur
actuelle dans `cost`. Cette approche est plus simple que de rechercher
et retirer une entrée précise de la file.

### 3. Trois utilisations

-   `BusLinePlanner` cherche un tracé sur les intersections, avec un
    tronçon comme pas.
-   `TripPlanner` cherche sur `BusNetwork`, où un nœud est
    `Boarding(arrêt, ligne)` et un pas est un déplacement en bus ou une
    correspondance.
-   `Roads` calcule le trajet routier d'un Uber sur les intersections,
    un pas correspondant à une route.

### 4. Complexité

Pour `V` nœuds et `E` arêtes ou pas, Dijkstra avec une file binaire a
une complexité usuelle de `O((V + E) log V)`, souvent simplifiée en
`O(E log V)`.

La mémoire utilisée par la recherche est `O(V)`, sans compter le graphe.

------------------------------------------------------------------------

## 4. trip --- Les trajets

### 1. Boarding

`Boarding` représente un état « à cet arrêt, sur cette ligne ».

Le nœud doit inclure la ligne, car deux lignes au même arrêt n'offrent
pas les mêmes prochains déplacements et changer de ligne coûte
`transferMinutes`.

Par exemple, `(12, ligne 2)` et `(12, ligne 5)` sont deux états
distincts.

### 2. toRides

`TripPlanner.toRides` parcourt les `Boarding`.

Tant que la ligne ne change pas, le client reste sur la même course.
Lorsqu'il y a un changement de ligne, la méthode ferme un `BusRide` sur
l'ancienne ligne et démarre le suivant. Elle ajoute le dernier segment à
la fin.

### 3. Ride sealed

`Ride` n'autorise que `BusRide` et `UberRide`.

Le compilateur connaît ainsi les implémentations possibles.
`Snapshot.view` profite du `switch` typé pour construire une vue selon
le type exact de course.

### 4. Cents

Les montants sont stockés en cents dans des `long` pour éviter les
erreurs d'arrondi binaires des `double`.

Par exemple, des additions répétées de 0,10 \$ peuvent produire
`0,30000000000000004` au lieu de `0,30`. En cents, `10 + 10 + 10` donne
exactement `30`.

------------------------------------------------------------------------

## 5. agent --- Les acteurs

### 1. Bus au terminus

`Bus.update` fait avancer `Movement`, met à jour l'index lorsque le
tronçon est terminé et relance le temps d'arrêt à chaque arrêt.

`departToNextNode` vérifie si l'index suivant dépasse les bornes de la
ligne. Si c'est le cas, il inverse `direction`, puis repart dans l'autre
sens.

### 2. États Customer

`WAITING` est l'état initial.

`Uber.assign` appelle `tryClaim`, qui réserve atomiquement le client en
état `ASSIGNED`. `pickedUp` le passe ensuite en `IN_TRANSIT`.

Pour un bus, `tryToBoard` le passe en `IN_TRANSIT`. À la fin du dernier
segment, `finishRide` le passe en `ARRIVED`. Entre deux segments, il
revient en `WAITING`.

`giveUp` peut aussi faire passer le client de `WAITING` à `GAVE_UP`.

### 3. Composition

Bus et Uber possèdent chacun un objet `Movement` au lieu d'hériter d'un
`Vehicle`.

La logique de déplacement est ainsi réutilisée sans imposer une classe
mère commune contenant des comportements qui ne seraient pas identiques.
`Movement` peut évoluer indépendamment.

### 4. tryBoard

`Bus.tryBoard` lit le nombre de passagers, vérifie la capacité, puis
utilise `compareAndSet` pour incrémenter atomiquement le compteur.

Avec un simple test suivi de `passengers++`, deux threads pourraient
lire 4 passagers dans un bus de capacité 5. Ils pourraient tous deux
voir une place disponible et ajouter chacun un passager : le bus aurait
alors 6 passagers.

### 5. tryClaim

`Customer.tryClaim` fait `compareAndSet(WAITING, ASSIGNED)`.

Si deux Uber essaient de réserver le même client, un seul peut changer
son état. Le second CAS échoue. Le client n'est donc attribué qu'à un
seul Uber.

### 6. VehicleView / CustomerView

Ces vues ne contiennent que les informations utiles à l'affichage.

L'interface ne lit pas directement les agents, car ceux-ci sont modifiés
par le moteur et les workers. Les vues copiées dans un `Snapshot`
empêchent l'interface de voir un état partiellement mis à jour.

------------------------------------------------------------------------

## 6. metrics --- Les compteurs

### 1. long++

L'incrément `long++` se décompose en lecture, addition de 1, puis
écriture.

Deux threads peuvent lire la même valeur, calculer le même résultat et
l'écrire. Un incrément est alors perdu.

### 2. LongAdder / AtomicLong

`LongAdder` répartit les écritures sur plusieurs cellules et réduit la
contention lorsque beaucoup de threads incrémentent.

`AtomicLong` est préférable lorsqu'il faut une valeur atomique unique ou
effectuer un CAS.

Le projet utilise `AtomicLong.accumulateAndGet(waitTicks, Math::max)`
pour conserver la plus longue attente.

### 3. Expérience tests

Le test `MetricsRaceTest` a été exécuté avec le code original, puis
après avoir remplacé temporairement le compteur `delivered` de type
`LongAdder` par un `long` non synchronisé.

**Avec le `long` non synchronisé :**

-   Valeur attendue : **800 000**
-   Valeur obtenue : **514 434**
-   Incréments perdus : **285 566**
-   Résultat : **échec du test**

Cela montre que plusieurs threads peuvent perdre des mises à jour
lorsqu'ils modifient un simple `long` simultanément.

**Après restauration de `LongAdder` :**

-   Test exécuté : `MetricsRaceTest`
-   Tests réussis : **1**
-   Échecs : **0**
-   Erreurs : **0**
-   Résultat Maven : **BUILD SUCCESS**

Le code original a été restauré. `LongAdder` comptabilise correctement
les incréments concurrents dans cette expérience.

*Remarque : le résultat rapporté ici concerne `MetricsRaceTest`, qui est
le test effectivement exécuté lors de cette vérification.*

------------------------------------------------------------------------

## 7. engine --- Le moteur

### 1. Quatre phases

Dans `Simulation.advanceTick`, les bus avancent séquentiellement. Les
Uber sont ensuite attribués puis mis à jour en parallèle. Les clients
descendent puis montent en deux phases parallèles. Enfin, le moteur
traite les abandons et les événements, retire les clients terminés, crée
les nouveaux clients et publie le snapshot.

Les opérations indépendantes par agent sont parallélisées. Le bilan
reste séquentiel.

### 2. Rythme fixe

`runLoop` avance une échéance `nextTick` d'une durée de tick et attend
avec `LockSupport.parkNanos`.

En retard, il tente de rattraper l'échéancier. Si le retard dépasse
`MAX_LAG_NANOS` (250 ms), il réinitialise l'échéance au temps courant
pour éviter un rattrapage sans fin.

### 3. Rythme du moteur

Le tableau de bord compare les ticks réellement calculés récemment à la
cible `ticksPerSecond × speed`.

Si le résultat est sous la cible, le moteur ne calcule pas assez de
ticks dans le temps réel demandé. La simulation avance alors moins vite
que prévu.

### 4. Expérience Threads

Un point d'arrêt a été placé dans `Customer.update()` /
`boardIfPossible()` et l'application a été examinée en mode Debug dans
VS Code.

Le thread observé en pause dans `Customer.boardIfPossible(long)` était :

``` text
simulation-worker-4
```

Les autres rôles observés ou attendus sont :

-   `simulation-worker-*` : traitement des clients en parallèle.
-   `simulation-engine` : orchestration des phases de la simulation.
-   `AWT-EventQueue-0` : affichage de l'interface Swing.

### 5. Structures partagées

-   `Bus.passengers` : écrit par les montées et descentes, lu par le
    moteur et l'interface, protégé par `AtomicInteger`.
-   `Customer.state` : écrit par les transitions du client et d'Uber, lu
    par les agents et le moteur, protégé par `AtomicReference`.
-   `Metrics` : écrit par les workers, protégé par `LongAdder` et
    `AtomicLong`.
-   `Simulation.snapshot` : écrit par le moteur, lu par l'EDT, publié
    avec `volatile`.
-   `speed` et `paused` : écrits par l'interface, lus par le moteur,
    protégés par `volatile`.

Les vues contenues dans le snapshot sont immuables.

### 6. Snapshot volatile

Le moteur construit un nouveau `Snapshot` complet, avec des listes
copiées et des records, puis publie sa référence volatile.

Cela rend visibles les écritures précédentes et les objets ne sont plus
modifiés. Sans `volatile`, l'interface pourrait lire une ancienne
référence. Si le snapshot était mutable, elle pourrait observer des
champs incohérents.

------------------------------------------------------------------------

## 8. ui --- L'interface

### 1. Image de fond

`MapRenderer` dessine une fois les éléments statiques de la ville dans
une image. Les routes ne changent pas.

Les redessiner 60 fois par seconde gaspillerait du CPU et pourrait nuire
à la fluidité.

### 2. Alpha

Le moteur publie à 20 ticks/s, alors que Swing rafraîchit plus souvent.

`SimulationPanel` calcule `alpha` entre la position précédente et la
position actuelle, puis interpole entre les deux pour donner un
déplacement visuellement fluide.

### 3. Dashboard refresh

La boucle d'affichage de `MainWindow` rafraîchit les panneaux sur l'EDT
Swing environ toutes les 16 ms, soit environ 60 images/s.

Le tableau de bord lit le dernier snapshot. Il ne fait pas avancer la
simulation.

### 4. Ajouter une statistique

Il faut ajouter ou calculer la donnée dans `Metrics`, la copier dans
`Snapshot.capture`, ajouter un champ dans `Snapshot.Stats`, puis
l'afficher dans `StudentPanel`.

Le moteur calcule ; l'interface présente.

------------------------------------------------------------------------

## 9. map --- Génération et SQLite

### 1. Poisson

`RoadLayout.sampleIntersections` tire des positions candidates et
n'accepte un point que s'il est assez éloigné des intersections déjà
placées.

La distance minimale évite les amas et répartit les points.

### 2. Gabriel et tests

Deux intersections sont reliées si le disque ayant leur segment comme
diamètre ne contient aucune autre intersection.

`graphIsConnected` vérifie qu'un parcours peut atteindre tous les nœuds.

`roadsNeverCrossOutsideIntersections` vérifie que les routes ne se
croisent pas ailleurs qu'à une intersection commune.

### 3. Régénération / empreinte

`MapStore` compare l'empreinte enregistrée à celle des paramètres et de
la version de génération.

Si la base manque ou si l'empreinte diffère, la carte est régénérée et
sauvegardée.

L'empreinte dans `meta` identifie la configuration utilisée et permet de
détecter une carte devenue obsolète.

### 4. Pas de SQLite pendant l'exécution

SQLite sert au chargement ou à la sauvegarde au démarrage.

La carte est ensuite conservée en mémoire dans `CityMap` et ses graphes.
Éviter les accès disque pendant les ticks rend le moteur plus rapide et
prévisible.

------------------------------------------------------------------------

## 10. Questions transversales

### 1. Dépendances

`model` constitue la base ; `graph` fournit les algorithmes ; `map`
construit et persiste la ville ; `trip` utilise le modèle et le graphe ;
`agent` utilise le modèle et les trajets ; `metrics` compte ; `engine`
orchestre ; `settings` fournit les réglages ; `ui` dépend du moteur et
des vues pour afficher.

Aucune dépendance ne remonte vers `ui`, afin que le moteur puisse
fonctionner et être testé sans interface graphique.

### 2. Classe bien écrite / difficile

Exemple de classe bien écrite : `Movement`, dont la responsabilité est
précise et les méthodes sont courtes.

Exemple de classe plus difficile : `Simulation`, qui orchestre les
agents, les threads, les abandons, les événements et les snapshots.

Elle reste structurée en phases et en méthodes distinctes, mais sa
responsabilité est plus large.

Ces exemples peuvent être remplacés selon la lecture du code, en
justifiant avec les critères de `ETUDIANTS.md` : responsabilité unique,
méthodes courtes, noms explicites, immuabilité et absence de nombres
magiques.

### 3. Ajouter un vélo

Il faudrait créer un agent `Bike` et représenter les stations ainsi que
leur disponibilité.

Il faudrait ensuite ajouter un type de trajet `BikeRide` (ou étendre le
modèle `Ride`), intégrer les stations et les coûts au planificateur,
puis gérer la réservation, la prise et le dépôt dans le moteur.

Il faudrait aussi adapter les vues, le rendu, les métriques et les
réglages de flotte.

Enfin, il faudrait garantir qu'un vélo ne soit réservé que par un client
à la fois.

------------------------------------------------------------------------

## Vérifications avant la remise

-   [x] Section 1, Q4 : nombre de nœuds et degré du nœud 0 relevés dans
    le débogueur.
-   [x] Section 2, Q3 : scénario avec `fleet.busCapacity=0` testé et
    message exact noté.
-   [x] Section 6, Q3 : `MetricsRaceTest` exécuté avec et sans
    `LongAdder`, puis code original restauré.
-   [x] Section 7, Q4 : nom du thread relevé dans le débogueur.
-   [ ] Relire et reformuler les réponses en équipe avant la remise.

**Important :** les réponses conceptuelles ci-dessus sont fondées sur le
document d'exploration et le code du dépôt. Les résultats expérimentaux
sont ceux effectivement rapportés pendant les manipulations.
