# Rapport — questions 6 à 10

## Q6 — Dispatch Uber FIFO

**Responsable** · Kaïss Sarragossa

- À chaque tick, `UberRequests` filtre les demandes encore ouvertes et les trie selon le tick d'arrivée. Le moteur passe cette liste au `Dispatcher`.
- Avec `fifo`, le dispatcher met les demandes dans une `ArrayDeque`. Il prend le client qui attend depuis le plus longtemps, puis lui donne l'Uber libre le plus proche. Le test du dispatcher vérifie l'ordre avec trois clients.
- Avec `nearest`, le dispatcher crée toutes les paires possibles entre Uber libres et demandes. Une `PriorityQueue` sort les paires de la plus proche à la plus éloignée. `tryClaim()` empêche qu'un client soit réservé deux fois.
- Pour C clients actifs et R demandes ouvertes, la préparation commune coûte O(C + R log(R + 1)) en temps au pire et O(R) en mémoire.
- Si F Uber sont libres parmi U Uber, `nearest` traite P = F × R paires en O(U + P log(P + 1)) en temps et O(P) en mémoire. Avec un seul Uber libre, le coût des paires est O(R log(R + 1)).
- `fifo` copie les R demandes en O(R), puis cherche dans les Uber libres pour chaque attribution. Pour A attributions, ça prend O(U + R + A × F) en temps et O(R + F) en mémoire sur le chemin normal. Avec un seul Uber libre, le traitement des demandes est O(R).
- Les deux stratégies calculent aussi une route BFS pour chaque réservation réussie. Chaque recherche prend au pire O(V + E) en temps et O(V) en mémoire de travail pour V nœuds et E tronçons.

### Mesures sur la version fusionnée

`flotte-uber`, graine 42, 5 Uber, 4 threads, 60 % de clients hors réseau et patience de 60 min. J'ai relevé les valeurs après **6 000 ticks** par essai. Un tick vaut un dixième de minute, donc ça fait **10 heures simulées**.

| Essai | Moyenne `nearest` | Plus longue attente dans la file Uber `nearest` | Moyenne `fifo` | Plus longue attente dans la file Uber `fifo` |
| --- | ---: | ---: | ---: | ---: |
| 1 | 25,03 min | 54,90 min | 30,79 min | 98,10 min |
| 2 | 24,64 min | 59,10 min | 30,54 min | 100,80 min |
| 3 | 23,10 min | 51,30 min | 31,17 min | 61,80 min |

La moyenne compte les montées en bus et en Uber. Le maximum de la file est l'attente du client qui attend depuis le plus longtemps un Uber à la fin de l'essai. Ça inclut les clients déjà réservés qui attendent encore leur voiture. Une réservation empêche l'abandon, ce qui explique pourquoi le maximum peut dépasser 60 minutes.

Dans ces trois essais, `nearest` a donné les plus petites valeurs. `fifo` respecte l'ordre d'arrivée même si une autre demande est plus proche. Les résultats peuvent bouger d'un essai à l'autre quand les agents travaillent en parallèle.

Pour refaire les mesures, `mvn test-compile` prépare les classes. Ensuite, la commande suivante lance seulement Q6. Dans PowerShell, utilise `"target/classes;target/test-classes"` pour le chemin des classes.

```sh
java -cp target/classes:target/test-classes com.transit.engine.DevelopmentMeasurements q6
```

## Q7 — Cache des itinéraires

**Responsable** · Kaïss Sarragossa

Le cache utilise une clé immuable `StopPair(origin, destination)` et une `HashMap` associant chaque paire à une liste immuable de `BusRide`. Dans la ville par défaut, environ 51 arrêts donnent au plus 51 × 51 = 2 601 paires, dont les paires identiques sont immédiatement rejetées par la méthode. La mémoire est O(P × R), où P est le nombre de paires effectivement calculées et R le nombre moyen de courses conservées par paire. `planByBus` est appelé par `CustomerSpawner.nextTrips()` depuis le thread du moteur ; le cache n'a donc pas besoin d'être thread-safe dans ce flux. Sur 10 000 appels répétés pour la même paire (0 → 79), le recalcul Dijkstra a pris 76 ms et le cache chaud 5 ms dans un essai local.

## Q8 — Abandon après échéance

**Responsable** · Kaïss Sarragossa

La `PriorityQueue` ordonne les clients par échéance, calculée comme le tick d'apparition plus la patience convertie en ticks. Le moteur ne consulte que la tête de file : sans échéance atteinte, le contrôle coûte O(1) par tick ; chaque insertion et chaque retrait coûte O(log n), et k échéances traitées coûtent O(k log n). Un parcours complet des clients coûterait O(n) à chaque tick, même lorsqu'aucun client ne peut abandonner. À l'échéance, `giveUp()` effectue un `compareAndSet` de `WAITING` vers `GAVE_UP` : un client déjà réservé (`ASSIGNED`) ou en trajet ne peut donc pas abandonner. Les entrées des clients déjà montés restent dans la file jusqu'à leur échéance puis sont simplement ignorées.

Les tests font avancer le moteur au tick 300, soit 10 minutes après l'apparition du client au tick 200. Le client qui attend encore quitte la simulation à ce moment. Dans l'autre essai, le client monte avant l'échéance et reste dans le bus au tick 300.

## Q9 — Statistiques SQL de la ville

**Responsable** · Kaïss Sarragossa

`CityReport` exécute les deux requêtes une seule fois après `MapStore.loadOrGenerate`. La jointure relie `bus_line_nodes` à `nodes`, car c'est la colonne `nodes.type` qui permet de distinguer une intersection des autres nœuds. `GROUP BY bln.line` regroupe les arrêts par ligne et `COUNT(*)` calcule chaque total ; la seconde requête compte les nœuds par ligne, trie en SQL et utilise `LIMIT 1` pour ne retourner que la ligne la plus longue. Les calculs et le tri restent dans SQLite, ce qui évite de transférer toutes les lignes de détail en Java. Les résultats sont convertis en records `LineStats` et `LongestLine`, puis affichés dans la console.

## Q10 — Zone accessible par BFS

**Responsable** · Kaïss Sarragossa

`ServiceArea.distancesFrom` utilise une `ArrayDeque` FIFO et un tableau de distances initialisé à -1. Un nœud reçoit sa distance dès son ajout à la file, ce qui garantit qu'il n'est ajouté qu'une seule fois et que les distances sont traitées dans l'ordre croissant. Le départ est l'intersection desservie par le plus grand nombre de lignes ; le calcul compte ensuite les intersections situées à 10 tronçons ou moins. Comme chaque nœud et chaque arête sont visités au plus un nombre constant de fois, la complexité est O(V + E) en temps et O(V) en mémoire. La zone est calculée une seule fois lors de la création de la fenêtre et transmise au `StudentPanel` ; aucun accès direct aux agents n'est fait depuis l'interface.
