# Expérimentation

Mesures du code actuel, graine 42, 6000 ticks (6 h à 16 h simulées), avec les réglages de chaque scénario. Lancer `mvn test`, puis `java -cp target/classes:target/test-classes com.transit.engine.ScenarioMeasurements`. Les ticks sont calculés sans limitation de vitesse ni interface graphique : le rythme est un débit de calcul maximal mesuré, pas le rythme affiché en ×16 (cible 320 ticks/s). La concurrence peut changer légèrement les résultats.

| Scénario | Heure | Nœuds | Attente bus/Uber | Bus FULL | Attente min | Trajet min | Prix $ | Ticks/s sans limite | Arrivées | Abandons |
|---|---|---|---|---|---|---|---|---|---|---|
| defaut | 16:00 | 811 | 30/1 | 0 | 21.67 | 68.01 | 7.00 | 5903.7 | 220 | 106 |
| gros-bus | 16:00 | 811 | 23/1 | 0 | 21.01 | 67.59 | 6.68 | 8029.4 | 212 | 108 |
| plus-de-bus | 16:00 | 811 | 18/1 | 0 | 11.92 | 57.30 | 6.65 | 11168.4 | 279 | 52 |
| sans-uber | 16:00 | 811 | 38/0 | 0 | 22.38 | 80.59 | 3.50 | 12767.8 | 180 | 131 |
| damier | 16:00 | 813 | 21/2 | 1 | 26.24 | 82.13 | 7.63 | 10190.1 | 207 | 138 |

## Discussion
- Défaut : 30 personnes attendent le bus à 16 h contre 1 pour Uber, 106 abandons. Une seule photo finale ne permet pas de conclure que la file se stabilise ni à quels arrêts elle se forme.
- Gros-bus : 23 clients attendent le bus au lieu de 30. La capacité ne réduit l'attente moyenne que de 21,67 à 21,01 minutes. Un bus de 40 places est donc probablement excessif pour cette demande. Le seuil minimal reste à mesurer.
- Plus-de-bus : 11,92 minutes d'attente au lieu de 21,67 ; 18 personnes attendent au lieu de 30. Plus de passages améliore la fréquence ; tester des bus de 10 places permettrait d'isoler la comparaison à places égales.
- Sans Uber : 3,50 $ au lieu de 7 $ par trajet, mais 80,59 min au lieu de 68,01. Les clients hors réseau disparaissent de ce scénario : on ne mesure pas leurs trajets perdus.
- Damier (scénario créé par l'équipe) : 813 nœuds contre 811, attente de 26,24 min, 138 abandons contre 106. Des rues régulières ne garantissent pas un meilleur service ; la disposition des lignes et des arrêts joue aussi.

## Limites du modèle
1. Pas de trafic : une minute pour chaque tronçon. On sous-estime l'attente des véhicules en congestion. Ajouter une vitesse liée au trafic par tronçon.
2. Pas de marche : les clients loin d'un arrêt utilisent Uber au lieu de marcher. Ajouter une distance et un temps de marche admissibles.
3. Le trajet est choisi une fois : un client peut attendre longtemps malgré une alternative. Recalculer le trajet après plusieurs bus pleins.
4. Tarifs constants : impossible de conclure sur l'effet de prix dynamiques. Ajouter des prix variables selon la demande.

La mesure exacte du rythme du moteur avec l'interface en ×16 et les expériences complémentaires restent à faire visuellement.
