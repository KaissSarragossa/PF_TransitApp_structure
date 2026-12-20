# Rapport des questions 1 à 5

## Q1 — La plus longue attente

- **Responsable** · Karlens Joakym Jadotte
- J'ai utilisé un `AtomicLong` pour garder le record d'attente en ticks. Le tableau de bord reçoit le résultat en minutes.
- Si le record est 10 et que deux threads lisent 10 en même temps, l'un peut écrire 30, puis l'autre 20. On perdrait le vrai record.
- Avec `accumulateAndGet`, la comparaison et le changement se font ensemble. Si le record a changé pendant l'opération, Java refait le calcul avec la nouvelle valeur.
- Un `LongAdder` sert à additionner. Ici, je veux garder le plus grand nombre dans une seule valeur partagée.
- La mise à jour prend O(1) en temps sans conflits et O(1) en mémoire. Si des threads essaient de modifier le record en même temps, certains peuvent devoir réessayer.
- Le test lance 8 threads qui écrivent 100 000 valeurs chacun. Le record final correspond à la seule attente de 999 999 ticks.

## Q2 — Les clients par ligne

- **Responsable** · Karlens Joakym Jadotte
- J'utilise une `HashMap`. La clé est le numéro de ligne. La valeur est le nombre de clients qui attendent sur cette ligne.
- Je parcours les clients une fois. Pour chaque client qui attend un bus, j'ajoute 1 au compteur de sa ligne.
- Le moteur met une copie en lecture seule dans le `Snapshot`. Le tableau de bord trie les lignes par numéro et affiche celles où il y a de l'attente.
- Pour n clients et k lignes avec de l'attente, le comptage prend O(n) en temps en moyenne et O(k) en mémoire. L'affichage trie les k lignes en O(k log k).
- Une `TreeMap` garderait déjà les lignes triées. Chaque ajout au compteur prendrait alors O(log k).

## Q3 — Le taux d'occupation des bus

- **Responsable** · Karlens Joakym Jadotte
- Je parcours la liste des véhicules et j'additionne les passagers et les places des bus. Je garde aussi le bus qui transporte le plus de passagers.
- Je divise le total des passagers par le total des places. Si je n'ai aucun bus, le taux vaut 0 %.
- Avec un bus à 2/2 et un autre à 0/8, deux places sur dix sont occupées, donc le taux vaut 20 %. La moyenne des deux pourcentages donnerait 50 %.
- Le moteur fait le calcul dans `Snapshot.capture`. Le tableau de bord lit le résultat au même tick que les autres statistiques.
- Pour v véhicules, ça prend O(v) en temps et O(1) en mémoire supplémentaire. Je garde quelques compteurs et le bus le plus chargé.

## Q4 — Enregistrer la séance

- **Responsable** · Karlens Joakym Jadotte
- Quand je clique sur **Enregistrer la séance**, je prends le `Snapshot` du moment. Un `SwingWorker` fait l'écriture dans SQLite pendant que la simulation continue.
- J'enregistre une ligne dans `run_stats` avec la date, la graine, les minutes simulées, les arrivées, l'attente moyenne et les recettes totales.
- Le `PreparedStatement` remplit les champs de la requête. Une apostrophe dans une valeur reste du texte et ne change pas le SQL.
- Une sauvegarde par clic suffit pour comparer les séances. Écrire à chaque tick ferait beaucoup plus d'accès au disque.
- Java traite un nombre fixe de champs par clic, donc O(1) en temps et en mémoire de ce côté. L'insertion dans l'index SQLite coûte O(log n) pour n lignes, hors accès au disque.
- Le test sauvegarde deux fois dans une base temporaire et relit les deux lignes pour vérifier les valeurs.

## Q5 — Le portrait du graphe

- **Responsable** · Karlens Joakym Jadotte
- J'utilise les listes d'adjacence. Pour chaque intersection, `neighbors(id).length` me donne son nombre de voisins.
- J'additionne ces nombres pour calculer la moyenne. Je garde l'intersection avec le plus de voisins et je compte les culs-de-sac, qui ont un seul voisin.
- Sur la petite carte de test, les degrés des intersections sont 1, 3, 1 et 1. Ça donne une moyenne de 1,5 et trois culs-de-sac.
- Le calcul prend O(V) en temps pour V nœuds et O(I) en mémoire supplémentaire pour la liste des I intersections.
- Pour 811 nœuds et environ 900 tronçons, les listes gardent environ 1 800 identifiants de voisins, puisque chaque tronçon a deux sens. Une matrice aurait 657 721 cases.
- Les listes prennent O(V + E) en mémoire pour V nœuds et E tronçons. La matrice prend O(V²), même quand la majorité des nœuds ont peu de voisins.
