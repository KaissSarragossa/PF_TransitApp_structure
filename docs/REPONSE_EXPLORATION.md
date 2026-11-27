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