# Tests supplémentaires

Les trois tests suivants sont proposés à l'équipe pour répartition et validation par chaque membre. Ils ne remplacent pas les tests déjà présents.

- `trip/ZeroFaresTest` : vérifier qu'un trajet gratuit reste gratuit, même après une heure. Cas limite : prix de base et prix par minute à zéro.
- `agent/MovementIdleTest` : vérifier que la position précédente est égale à la position actuelle à l'arrêt. Cas limite : aucun déplacement.
- `settings/KeysInvalidNumberTest` : vérifier qu'un nombre mal écrit est refusé et que le message nomme la clé. Cas limite : valeur « abc ».

Bug et test de non-régression : [absence d'arrêt ordinaire](bugs/absence-arret-ordinaire.md).
