# Aucun arrêt ordinaire

**Trouvé et corrigé lors de la vérification finale.**

## Symptôme et reproduction
Une petite carte avec une ligne qui ne contient que ses deux terminus. Avec 100 clients/minute, un tick de génération sur un, et 0 % de trajets hors réseau, appeler `CustomerSpawner.nextTrips()` avec une graine de 42.

## Résultat attendu / obtenu
Aucun client ne doit partir d'un terminus. Avant la correction, la méthode lance une exception `IllegalArgumentException: bound must be positive` au lieu de retourner une liste vide.

## Recherche et cause
Le test réduit le problème à deux intersections. En suivant `busTrip()` puis `pick()`, on voit que `departureStops` est vide. `random.nextInt(0)` n'est pas permis.

## Correction
Ne pas créer de trajet de bus si aucun arrêt de départ n'est disponible. Pour un trajet Uber, choisir parmi les intersections hors réseau si aucun arrêt ordinaire n'existe.

## Test de non-régression
`CustomerSpawnerEmptyStopsTest.noOrdinaryStopMeansNoBusTripInsteadOfACrash` échoue avant la correction et doit réussir après.
