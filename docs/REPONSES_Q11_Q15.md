# CarNBus · Questions difficiles Q11 à Q15

**Auteur** · Mathieu Joseph

Pour reproduire les tests et les mesures avec Java 21, lancer ces commandes depuis la racine du projet.

```sh
mvn test
java -cp target/classes:target/test-classes com.transit.engine.DevelopmentMeasurements
```

## Q11 · Journal des événements

- Une montée, une correspondance ou une arrivée produit un événement contenant le tick et un court message.
- Les agents ajoutent leurs événements à une `ConcurrentLinkedQueue`. Au bilan, le moteur les retire et conserve les dix plus récents dans une `ArrayDeque`.
- Le moteur possède seul l’historique, ce qui permet d’utiliser une deque ordinaire. L’interface affiche une copie immuable issue du `Snapshot`, le dernier événement publié en haut.
- Une publication coûte O(1) en temps amorti. Vider E événements coûte O(E) en temps et le journal occupe O(E + 10) en mémoire.
- Le test à huit producteurs consomme les **80 000** publications et vérifie que dix événements sont conservés.
- Dans une copie temporaire avec une `ArrayList`, le moteur du scénario `stress-test` à ×16 a compté **26 242 tentatives de publication et 25 942 lectures** lors d’un essai de 15 secondes. Le relevé de fin peut inclure un tick interrompu.
- Deux ajouts simultanés à une `ArrayList` peuvent écrire dans la même case ou se disputer la mise à jour de sa taille. Le nombre d’événements lus peut donc varier d’un essai à l’autre.

**À montrer** · Lancer la simulation et ouvrir « Vos fonctionnalités ». Les lignes récentes apparaissent en haut au fil des montées et des arrivées.

## Q12 · Dispatcher des Uber

- À chaque tick, le moteur crée une paire pour chaque combinaison d’un Uber libre et d’un client en attente. La priorité est la distance directe entre le prochain nœud de l’Uber et le point de prise en charge.
- La `PriorityQueue` sort les paires de la plus proche à la plus éloignée. Une paire est acceptée si l’Uber et le client sont encore disponibles.
- Exemple sur la carte du test. U1 est à (0, 0), U2 à (80, 0), A attend à (80, 0) et B à (80, 40). Si U1 choisit d’abord A, le total est 80 + 40 = 120 px. Le dispatcher réserve A à U2, puis B à U1, pour environ 89,4 px.
- Ce choix glouton peut améliorer la répartition. Il ne garantit pas la distance totale minimale pour tous les placements.
- Le moteur applique les attributions en série. Plusieurs paires peuvent contenir le même client, mais une seule est acceptée. `tryClaim()` garde la transition `WAITING → ASSIGNED` et protège aussi les appels concurrents déjà couverts par les tests.
- Pour U Uber libres et C demandes, il y a P = U × C paires. La file coûte O(P log(P + 1)) en temps et O(P) en mémoire, en plus du calcul des itinéraires des Uber auxquels une demande est attribuée.

**À montrer** · Dans le test `DispatcherTest`, le second Uber prend immédiatement le client le plus proche, même s’il figure en deuxième dans la liste. Le scénario `flotte-uber` est aussi couvert par le test de démarrage des scénarios.

## Q13 · Phases parallèles et rythme du moteur

- La simulation réutilise un seul groupe de N threads, avec N défini par `engine.workerThreads`. Les Uber et les clients sont traités en tranches équilibrées.
- Le moteur soumet et attend une phase avec `invokeAll`, puis lit chaque résultat avec `Future.get`. Le contrat de `get` rend les écritures de chaque tâche visibles au moteur et lui permet de détecter les exceptions.
- Les déplacements des Uber se terminent avant les descentes des clients. Toutes les descentes se terminent avant la première montée. Le moteur ferme le groupe de threads à son arrêt.
- Une phase effectue O(A) mises à jour pour A agents et utilise O(min(A, N)) tâches temporaires, plus les N threads du groupe.
- En scénario `stress-test` à ×16, après 3 s de mise en route et sur une fenêtre de 5 s, le moteur a atteint les valeurs ci-dessous. La cible de 320 ticks/s est déjà atteinte avec un seul travailleur pendant cet essai.

| Travailleurs | Ticks/s mesurés |
| --- | ---: |
| 1 | 320,1 |
| 2 | 320,1 |
| 4 | 319,9 |
| 8 | 319,9 |

Le moteur régule son rythme. Ces mesures indiquent qu’il tient la cadence pendant la fenêtre observée. Elles ne mesurent pas son débit maximal.

## Q14 · Itinéraires Uber par parcours en largeur

- Chaque tronçon dure une minute. Le BFS visite d’abord les nœuds à un tronçon, puis à deux, et ainsi de suite. Le premier chemin trouvé minimise donc la durée.
- La file FIFO est une `ArrayDeque`. Un tableau `int[]` enregistre d’où vient chaque nœud dès sa découverte, ce qui empêche de l’ajouter deux fois.
- On remonte les prédécesseurs depuis l’arrivée puis on inverse la liste. Le départ et l’arrivée sont inclus. Sur la carte de test, la route 4 → 0 donne **4 → 2 → 1 → 0**.
- Avec des coûts différents, un tronçon A → C de 10 min serait trouvé avant A → B → C, même si chaque tronçon du détour dure seulement 1 min.
- Avec V nœuds et E tronçons, BFS utilise O(V + E) en temps et O(V) en mémoire. Sur ce réseau simple et connexe, le Dijkstra actuel utilise O((V + E) log V) en temps et jusqu’à O(V + E) en mémoire auxiliaire.
- Les 100 trajets de contrôle ont la même longueur avec les deux algorithmes. Sur 1 000 paires identiques, la médiane de cinq essais après échauffement est de **5,00 ms pour BFS** et de **35,32 ms pour Dijkstra**.

**À montrer** · Ouvrir `RoadsTest`. Le test compare la longueur des chemins et vérifie que chaque paire de nœuds consécutifs est reliée.

## Q15 · Ville en damier

- Dans le mode `damier`, les intersections sont placées par rangée et colonne dans le tableau `int[][]`. Un léger décalage aléatoire de 5 px au plus par axe est prévu dans les marges.
- Avec c colonnes, l’identifiant vaut `rangée × c + colonne`. À partir de l’identifiant, la division entière par c retrouve la rangée et le reste retrouve la colonne.
- Chaque case est reliée à la suivante à droite et à celle du dessous, lorsqu’elles existent. La grille compte donc **r(c − 1) + c(r − 1)** routes avant subdivision, pour r rangées.
- Construire la grille coûte O(rc) en temps et en mémoire. Le planificateur des lignes et le découpage des routes sont communs aux deux modes. Le mode fait partie de l’empreinte de la carte SQLite.
- Les deux cartes passent les contrôles de connexité et d’absence de croisement hors intersection. Le tableau donne un relevé à 10 000 ticks avec la même graine et les mêmes réglages, à l’exception du tracé des rues.

| Mode | Nœuds | Clients arrivés | Trajet moyen | Attente moyenne |
| --- | ---: | ---: | ---: | ---: |
| Organique | 811 | 564 | 96,31 min | 29,29 min |
| Damier | 813 | 521 | 108,75 min | 34,45 min |

La génération du réseau, les lignes de bus et les trajets observés diffèrent entre ces deux cartes. Le relevé décrit ces deux simulations. Les résultats peuvent aussi varier légèrement selon l’ordre des montées concurrentes.

**À montrer** · Lancer `mvn compile exec:java`, puis choisir le scénario `damier` dans la fenêtre.
