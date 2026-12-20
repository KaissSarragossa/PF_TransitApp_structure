# Rapport — questions 6 à 10
Sarragossa Kaiss

## Q6 — Dispatch Uber FIFO

La stratégie `fifo` stocke les demandes dans une `ArrayDeque` reconstruite à chaque tick à partir des clients encore en attente, triés par `waitingSince()`. La reconstruction garantit que l'ordre d'arrivée est conservé sans devoir gérer les retraits de clients réservés entre les ticks. `nearest` reste la valeur par défaut et trie les demandes selon leur distance à l'Uber. `tryClaim()` demeure le mécanisme atomique qui empêche deux Uber de réserver le même client. Pour un Uber libre, `nearest` coûte O(n log n) à cause du tri, tandis que FIFO coûte O(n) dans l'implémentation actuelle pour parcourir les candidats jusqu'à une réservation réussie (la copie de la file est également O(n)). Sur le scénario `flotte-uber`, après 60 000 ticks (10 h simulées), un essai a donné : `nearest` 24,77 min d'attente moyenne et 51,3 min d'attente maximale dans la file Uber ; `fifo` 31,37 min et 82,2 min. Ces valeurs peuvent varier légèrement, car les agents sont exécutés en parallèle.

## Q7 — Cache des itinéraires

Le cache utilise une clé immuable `StopPair(origin, destination)` et une `HashMap` associant chaque paire à une liste immuable de `BusRide`. Dans la ville par défaut, environ 51 arrêts donnent au plus 51 × 51 = 2 601 paires, dont les paires identiques sont immédiatement rejetées par la méthode. La mémoire est O(P × R), où P est le nombre de paires effectivement calculées et R le nombre moyen de courses conservées par paire. `planByBus` est appelé par `CustomerSpawner.nextTrips()` depuis le thread du moteur ; le cache n'a donc pas besoin d'être thread-safe dans ce flux. Sur 10 000 appels répétés pour la même paire (0 → 79), le recalcul Dijkstra a pris 76 ms et le cache chaud 5 ms dans un essai local.

## Q8 — Abandon après échéance

La `PriorityQueue` ordonne les clients par échéance, calculée comme le tick d'apparition plus la patience convertie en ticks. Le moteur ne consulte que la tête de file : sans échéance atteinte, le contrôle coûte O(1) par tick ; chaque insertion et chaque retrait coûte O(log n), et k échéances traitées coûtent O(k log n). Un parcours complet des clients coûterait O(n) à chaque tick, même lorsqu'aucun client ne peut abandonner. À l'échéance, `giveUp()` effectue un `compareAndSet` de `WAITING` vers `GAVE_UP` : un client déjà réservé (`ASSIGNED`) ou en trajet ne peut donc pas abandonner. Les entrées des clients déjà montés restent dans la file jusqu'à leur échéance puis sont simplement ignorées.

## Q9 — Statistiques SQL de la ville

`CityReport` exécute les deux requêtes une seule fois après `MapStore.loadOrGenerate`. La jointure relie `bus_line_nodes` à `nodes`, car c'est la colonne `nodes.type` qui permet de distinguer une intersection des autres nœuds. `GROUP BY bln.line` regroupe les arrêts par ligne et `COUNT(*)` calcule chaque total ; la seconde requête compte les nœuds par ligne, trie en SQL et utilise `LIMIT 1` pour ne retourner que la ligne la plus longue. Les calculs et le tri restent dans SQLite, ce qui évite de transférer toutes les lignes de détail en Java. Les résultats sont convertis en records `LineStats` et `LongestLine`, puis affichés dans la console.

## Q10 — Zone accessible par BFS

`ServiceArea.distancesFrom` utilise une `ArrayDeque` FIFO et un tableau de distances initialisé à -1. Un nœud reçoit sa distance dès son ajout à la file, ce qui garantit qu'il n'est ajouté qu'une seule fois et que les distances sont traitées dans l'ordre croissant. Le départ est l'intersection desservie par le plus grand nombre de lignes ; le calcul compte ensuite les intersections situées à 10 tronçons ou moins. Comme chaque nœud et chaque arête sont visités au plus un nombre constant de fois, la complexité est O(V + E) en temps et O(V) en mémoire. La zone est calculée une seule fois lors de la création de la fenêtre et transmise au `StudentPanel` ; aucun accès direct aux agents n'est fait depuis l'interface.
