# Rapport — Projet usine logicielle

**Université Abdelmalek Essaâdi — ENSA Al-Hoceima**  
**Module :** Ingénierie Logicielle — GL3  
**Enseignant :** M. Mohamed El Marouani  
**Binôme :** Safaa Bifkioun et Rachida Amourak  
**Dépôt :** [github.com/RACHIDAAMOURAK/booking](https://github.com/RACHIDAAMOURAK/booking)  
**Date :** 6 janvier 2027

Nous avons suivi la méthode de Matt Pocock : grilling, glossaire, ADR, spec, tickets, TDD, demande de changement. L’agent (OpenCode, surtout DeepSeek V4.1 Flash) a écrit le code. Nous avons tranché les règles, relu les diffs, et vérifié `.\mvnw.cmd verify`.

---

## a) Ce que nous avons construit

Une application web Spring Boot (Java 21, Thymeleaf, Spring Data JPA, H2) pour consulter, réserver et annuler des salles du campus.

La page d’accueil est l’Availability d’une date : Room A101 (12 places), Room B202 (24), Room C300 (60, Staff-only). Chaque Room a 24 Slots de 30 minutes entre 08:00 et 20:00, en `Europe/Casablanca`. Un Slot est free, occupied ou unavailable.

Un Booker réserve 1 à 8 Slots consécutifs (30 min à 4 h), dans un horizon de 90 jours, avec un nom tapé et un Role Student ou Staff. Pas de login. Chaque Booking reçoit une Cancellation reference opaque. L’annulation se fait par POST, depuis `/bookings/{reference}` ou le champ « Cancel a booking ».

Le Double-booking est bloqué par une contrainte unique `(room, date, slot)`. Un Student ne peut pas réserver une Staff-only room. Après la demande de changement, un Student ne peut plus détenir plus de 2 Upcoming Bookings sous le même nom. `.\mvnw.cmd verify` passe en local : **75 tests, 0 échec**. La CI GitHub Actions est verte sur `main` et sur le tag `final`.

---

## b) Par étape : ce qui a marché, ce qui n’a pas marché

| Étape | Ce qui a marché | Ce qui n’a pas marché |
|---|---|---|
| 0 — Installation | Skills Pocock commités, projet Spring Boot, CI Java 21, `AGENTS.md`, `docs/log.md`. Les deux comptes GitHub sont collaborateurs. | `gh` n’était pas dans le PATH. `find-skills` a été bloqué par l’audit Snyk. |
| 1 — Grilling | 23 questions, une à la fois, avec une recommandation. 11 ADR au départ, glossaire, brief entièrement tranché. L’échauffement a montré le désalignement : l’agent a inventé des règles et oublié l’annulation. | Le guide attendait 30 à 60 questions. `docs/grilling/session-1.md` commence à Q14 : Q1–Q13 n’ont pas été archivées. |
| 2 — Spécification | Spec relue à deux. Nous avons retiré `optional location` et la route `lookup`, confirmé le nom à 100 caractères, ajouté les core user stories. | L’agent avait glissé ces deux éléments sans qu’on les ait discutés. Sans relecture, ils seraient restés. |
| 3 — Tickets | 10 tickets GitHub, bloqueurs natifs, #1 sans bloqueur, tous `ready-for-agent`. | Le guide Windows visait 6 à 7 tickets. Nous en avons gardé 10, dans la fourchette 6–12 du cahier. |
| 4 — Implémentation | Un ticket, une branche, une PR, TDD. La revue du ticket #4 a trouvé deux vrais défauts : Slots passés encore réservables, pas d’erreur de champ sur l’end Slot. Ticket #2 : CI rouge tzdata, corrigée. | Revues sautées sur #5, #6 et #8. `verify.yml` ne tourne que sur `push`. Pas de protection de branche sur `main`. Ticket #4 coupé plusieurs fois par le quota gratuit. |
| 5 — Changement et livraison | Même boucle pour le Student Booking cap : 7 questions, glossaire, spec, ADR-0012, issue #21, TDD, 75 tests verts. Rétro faite, deux suggestions retenues. | La PR #22 dit `Closes #11` au lieu de `Closes #21`. L’issue #21 a été fermée à la main le 27 décembre. Le grilling du cap n’est pas dans `docs/grilling/`. Le journal écrit encore `Xm Ys` pour l’implémentation. Le tag `final` a été posé avant ce rapport. |

---

## c) Métriques

Les chiffres ci-dessous viennent de `docs/log.md`, de GitHub, et de `.\mvnw.cmd verify` relancé le 27 décembre 2026.

| Métrique | Valeur |
|---|---|
| Temps étape 0 | ~1 h 30 |
| Temps étape 1 (échauffement + grilling) | ~15 min + ~1 h 15 |
| Temps étape 2 | ~20 min |
| Temps étape 3 | ~20 min |
| Temps étape 4 (tickets #1 à #10) | environ 2 h 30 côté binôme, d’après le journal |
| Temps étape 5 (changement) | ~25 min côté binôme ; grilling agent 2 min 55 s ; durée d’implémentation notée `Xm Ys` dans le journal |
| Questions grilling initial | 23 |
| Questions grilling du changement | 7 |
| Tickets | 10 + 1 changement (issue GitHub **#21**) = 11 |
| ADR | 12 (0001 à 0012) |
| Termes du glossaire | 17 (15 après le grilling initial, 2 ajoutés pour le cap) |
| User stories | 6 core + 71 critères d’acceptation |
| Tests | **75** (`Tests run: 75, Failures: 0`) |
| Commits sur `main` | 53 |
| Commits `manual:` | 0 |
| Handoffs | 0 |
| Échecs CI | **1** run rouge : ticket #2, tzdata Casablanca (`51418488287`) |
| PR fusionnées | 11 (#11 à #20, puis #22) |
| Protection de `main` | absente (API GitHub : 404) |

Un premier brouillon de métriques, produit avec un assistant, indiquait 27 puis ~35 tests, 2 échecs CI, et des fusions avant la fin du check. Nous avons recoupé GitHub et Maven. Maven compte 75 tests. GitHub ne montre qu’un run rouge. La PR #11 a fusionné à 19:03:18Z, check vert à 19:03:09Z. La PR #22 a fusionné à 03:01:22Z, check vert à 03:00:20Z. L’horodatage 02:59:53Z de la rétro correspond au **début** du run Verify, pas à la fusion.

---

## d) Échauffement comparé au grilling

**Échauffement.** Prompt unique : *Build a page to book a room*, sur la branche `essai`, ensuite supprimée. En environ 3 minutes, l’agent a livré une page, 10 tests, et une dizaine de décisions qu’on ne lui avait pas demandées : Role Student/Staff, salles A101/B202/C300, C300 Staff-only, chevauchements interdits, créneaux adjacents autorisés, page de confirmation, CSS. Les tests passaient. Ils validaient **ses** règles. L’annulation, pourtant dans le brief, n’était pas là. La vue Availability non plus. Durée max, horizon, fuseau : non traités. Note : `docs/essai-echec-echauffement.md`.

**Grilling.** 23 questions. Chaque formule vague du brief a reçu une réponse précise : pas de login (ADR-0001), Slots de 30 minutes (0002), 08:00–20:00, pas de réservation dans le passé, horizon 90 jours, `Europe/Casablanca` (0003), Cancellation reference (0004), Staff-only visible (0005), seed fixe (0006), Availability anonyme (0007), pas d’édition (0008), occupancy unique en base (0009), H2 fichier (0010). Plus tard, ADR-0011 a traité le prototype d’échauffement comme jetable, et ADR-0012 a ajouté le cap.

Le grilling a coûté ~1 h 15, contre ~3 min pour l’échauffement. Il a évité de construire la mauvaise application. Les 75 tests actuels portent sur nos critères, pas sur ceux de l’essai.

---

## e) Ce que nous ferions autrement

1. **Rendre la fusion mécanique.** Ajouter `pull_request` dans `.github/workflows/verify.yml`. Protéger `main` avec le check `Verify / verify`. Exiger les revues Standards et Spec sur chaque ticket de code, et `Closes #<issue>` dans la PR. Ça aurait évité les revues sautées et l’erreur #11 / #21.

2. **Préparer l’environnement dès la semaine 1.** Mettre GitHub CLI dans le PATH. Écrire dans `AGENTS.md` que le shell est PowerShell et que la commande est `.\mvnw.cmd verify`. Un preflight `gh auth status` et `.\mvnw.cmd -v` aurait évité les échecs de shell et les sous-agents sans `gh`.

Nous ajouterions aussi : archiver le grilling en entier, y compris Q1–Q13 et la session du cap ; remplir le temps réel de chaque session dans le journal ; ne poser le tag `final` qu’après le rapport.

Hors de ces deux points de rétro, un écart de périmètre reste dans le dépôt : le commit docs `3faf222` a aussi activé `spring.h2.console.enabled=true`, sans que la spec le demande.

---

Safaa Bifkioun — Rachida Amourak  
Projet dirigé par M. Mohamed El Marouani
