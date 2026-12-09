# Développement — niveau 1

## Q1 — Plus longue attente · Karlens Joakym Jadotte

Deux threads lisent un record de 10 ticks. Le premier propose 30, le second 20.
Avec un `long` ordinaire, les deux jugent leur valeur supérieure à 10 et le second peut écraser 30 avec 20.
Avec `AtomicLong.accumulateAndGet`, un compare-and-set refait le calcul si le record a changé entre la lecture et l'écriture.
Le `LongAdder` additionne des valeurs entre plusieurs cellules. Ici, on a besoin d'un seul maximum partagé.
La mise à jour utilise O(1) mémoire et O(1) temps sans contention, avec des réessais possibles sous contention.

## Q2 — Clients par ligne · Karlens Joakym Jadotte

Le moteur compte les clients qui attendent un bus dans une `HashMap`, pendant la construction du snapshot.
La clé est le numéro de ligne et la valeur est le nombre de clients. Seules les lignes avec des clients en attente s'affichent.
Pour n clients et k lignes présentes, le comptage coûte O(n) en moyenne et O(k) mémoire supplémentaire.
La map est copiée en lecture seule. L'interface trie ses k entrées en O(k log k).
Une `TreeMap` donne l'ordre directement, au prix d'un coût O(log k) pour chaque mise à jour.

## Q3 — Occupation des bus · Karlens Joakym Jadotte

Le moteur fait un passage sur les véhicules et retient seulement les bus.
Il divise le nombre total de passagers par le nombre total de places. Avec 2/2 et 0/8, la flotte est à 20 %. La moyenne des deux taux donnerait 50 %.
Le bus le plus chargé est celui qui transporte le plus de passagers. En cas d'égalité, le premier rencontré est retenu.
Le snapshot contient les résultats et l'interface les affiche. Sans bus, le taux vaut 0 %.
Le calcul prend O(v) temps pour v véhicules et O(1) mémoire supplémentaire.

## Q4 — Enregistrer la séance · Karlens Joakym Jadotte

Le clic capture le snapshot affiché et déclenche une écriture SQLite sur un thread de travail.
Écrire chaque tick ajouterait des entrées et du travail disque sur le chemin critique de la simulation.
Le `PreparedStatement` transmet les données séparément du SQL. Une apostrophe dans une valeur reste un caractère de cette valeur.
Le `try`-with-resources ferme la connexion et les statements, y compris si une opération échoue.
Une sauvegarde manipule un nombre fixe de champs et ajoute une ligne. La mémoire applicative par clic est O(1), hors coûts internes de SQLite.

## Q5 — Portrait du graphe · Karlens Joakym Jadotte

Le degré est la longueur du tableau des voisins. On compte les intersections et on utilise le degré 1 pour les culs-de-sac.
Sur `TestMaps.street()`, les quatre intersections ont les degrés 1, 3, 1 et 1, pour une moyenne de 1,5.
Le parcours prend O(V) temps, avec O(I) mémoire pour la liste des I intersections renvoyée par la carte.
Les listes d'adjacence prennent O(V + E) mémoire. Pour 811 nœuds et 900 tronçons non orientés, elles stockent environ 1 800 identifiants.
Une matrice prend O(V²) mémoire et aurait 657 721 cases. Ce graphe a peu de tronçons par rapport au nombre de cases.
