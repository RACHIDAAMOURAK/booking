# Échauffement — Build a page to book a room (branche essai, supprimée)

## Ce que l'agent a décidé sans nous demander
- Modèle : Student / Staff (rôles)
- Champs du formulaire : nom, rôle, salle, date, heure début, heure fin
- Règles de validation : champs requis, date >= aujourd'hui, fin > début
- Double réservation : créneaux qui se chevauchent interdits, créneaux adjacents autorisés
- Salles spéciales : Room C300 réservée au Staff
- 3 salles pré-remplies : A101 (12 places), B202 (24), C300 (60, staff only)
- Redirection après réservation vers une page de confirmation
- CSS responsive
- 10 tests d'intégration

## Ce que le brief ne disait pas et que l'agent a tranché seul
- Durée max d'une réservation : non définie
- Qu'est-ce qu'une "salle spéciale" : décidé = salle staff-only
- Qui est "staff" : décidé = champ rôle dans le formulaire
- Réservation à l'année prochaine : non traitée
- Annulation : mentionnée dans le brief mais pas implémentée dans cet essai