# Log

# Journal de session

## Journal (une ligne par session)

| Date | Qui | Étape / ticket | Temps | Ce qui a mal tourné |
|---|---|---|---|---|
| 2026-12-23 | A | Étape 0 — installation, skills, CI, AGENTS.md | ~1 h 30 | `gh` absent du PATH au début ; installé via winget puis PATH rechargé. `find-skills` bloqué par audit Snyk (non installé). |
| 2026-12-23 | A + B | Étape 1 — brief + échauffement (branche essai) | ~15 min | L'agent a inventé ~8 règles sans demander (annulation oubliée). Branche supprimée, note dans `docs/essai-echec-echauffement.md`. |
| 2026-12-23 | A + B | Étape 1 — grilling du brief | ~1 h 15 | 23 questions, 11 ADR, 15 termes au glossaire. Rien de cassé ; session un peu longue mais pas de handoff nécessaire. |
| 2026-12-23 | A + B | Étape 2 — spécification (@to-spec) | ~20 min | Spec générée puis relue à deux. Corrections : suppression de `optional location`, suppression de la route `lookup`, max 100 caractères confirmé, ajout des 5 core user stories. Prototype refusé (optionnel). |
| 2026-12-23 | A + B | Étape 3 — découpage en tickets (@to-tickets) | ~20 min | 10 tickets publiés sur GitHub Issues, tous ready-for-agent, #1 walking skeleton sans bloqueur. Tous vérifiés contre spec/ADR/glossaire : conformes. |
| 2026-12-23 | A | Ticket #1 — suppression du prototype d'échauffement | ~5 min | Aucun blocage. Suppression du prototype et de ses tests dans le commit dédié `a7cb5d9` ; `.\mvnw.cmd verify` passe (2 tests restants). |
| 2026-12-23 | A + B | Ticket #1 — Remove warm-up prototype | ~15 min | Suppression seule, pas de cycle TDD applicable (ADR-0011). PR #11 fusionnée ; fusion faite avant la fin du check mais run Verify #8 sur main vert. |
| 2026-12-23 | A + B | Ticket #2 — Availability view + Clock | ~25 min | TDD local vert (8 tests). CI rouge (run #10) : tzdata différente entre JDK 23 local et JDK 21 du runner (Casablanca UTC+0 vs UTC+1). Log envoyé à l'agent, cause diagnostiquée et corrigée (fixture en décembre 2025), CI vert (run #11), PR fusionnée. |
| 2026-12-23 | A + B | Ticket #3 — Book one Slot + Booking page | 8m 12s (agent) / ~20 min (binôme) | TDD rouge→vert, 14 tests verts, CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #4 — Book 1–8 consecutive Slots | 10m 6s (agent) + revue | TDD, 27 tests verts. Revue Standards+Spec a trouvé 2 violations (past slots bookable, pas d'erreur par champ), corrigées TDD. CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #5 — Enforce Staff-only rooms | 2m 24s (agent) / ~10 min (binôme) | TDD rouge→vert, CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #6 — Server validation + error-preserving form | ~9m 23s (agent) / ~20 min | TDD, tous les cas de validation couverts, CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #7 — Guarantee no Double-booking under concurrent Booking attempts | 54s (agent) / ~15 min (binôme) | TDD, 47 tests verts, 2 commits. Revues Standards (0 violation) et Spec (0 finding). CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #8 — Cancel an active Booking with its Cancellation reference | 4m 7s (agent) / ~15 min (binôme) | TDD, 54 tests verts, commit edd4ab6. CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #9 — Cancel-lookup field on the home page and past Booking retention | 1m 47s (agent) / ~10 min (binôme) | TDD, 60 tests verts, CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Ticket #10 — Persist Rooms, Bookings, and Cancellation references across restarts | 7.8s (agent, revue) / ~15 min (binôme) | TDD, 64 tests verts. Revue Standards : 0 hard violation (duplication mineure, `fixedLocalTime` trompeur, raw SQL justifié). Revue Spec : 0 findings. CI vert, PR fusionnée. |
| 2026-12-24 | A + B | Demande de changement — Student Booking cap | 2m 55s (grilling) + Xm Ys (impl) / ~25 min | Grilling, spec/glossaire/ADR-0012 mis à jour, ticket #11, TDD, CI vert, PR fusionnée. |

## Rétrospective (étape 5)

Deux suggestions retenues par l'équipe pour le rapport :

1. **Rendre la porte de fusion mécanique — CI + les deux axes de revue.**
   - Ajouter `pull_request:` à `.github/workflows/verify.yml` (garder `push` aussi).
   - Activer la protection de branche sur `main` exigeant le statut `Verify / verify` ; fusionner avec `gh pr merge --auto` pour qu'une fusion ne puisse pas précéder le check.
   - Rendre les revues Standards et Spec obligatoires pour chaque ticket touchant du code ; ne pas ouvrir ni fusionner une PR si une revue de sous-agent est en échec (relancer). Enregistrer les deux résultats dans le corps de la PR. Un petit modèle de PR ou une Action exigeant les deux lignes de revue et `Closes #<issue>` éviterait aussi l'erreur de fermeture #11/#21.
   - Raison : c'est la seule suggestion qui traite directement l'oubli du ticket #11 et les revues sautées sur #5/#6/#8.

2. **Corriger et documenter l'environnement d'exécution avant la semaine 1.**
   - Mettre `C:\Program Files\GitHub CLI` dans le PATH utilisateur et redémarrer OpenCode pour que chaque sous-shell l'hérite ; vérifier avec `gh --version` et `gh repo view` avant de commencer.
   - Ajouter une section `## Environment` de trois lignes à `AGENTS.md` : shell PowerShell 5.1 (pas `&&`, pas `2>$null` mais pas `2>/dev/null`, pas de heredocs), `gh` dans le PATH, et la commande de vérification canonique `.\mvnw.cmd verify`. Aligner le prompt par ticket sur cette même commande.
   - Optionnel : ajouter un script `scripts/preflight` qui vérifie `gh auth status` et `.\mvnw.cmd -v`, et standardiser le harness shell sur Git Bash si cela reste possible.
   - Raison : élimine les 26 échecs de shell observés sur l'ensemble du run et évite que les sous-agents de revue perdent l'accès à `gh issue view`.

## Notes de décision

### 2026-12-23 — Planning decision (implemented)

- Accepted ADR-0011: the warm-up code and tests are a disposable prototype.
- When implementation starts, replace/remove the old `/` redirect, standalone `/bookings/new` form, old non-occupancy booking service, and conflicting warm-up tests in one dedicated commit with a clear message, then record that commit here.
- Implemented in dedicated commit `a7cb5d9` — "Remove warm-up prototype in favor of clean baseline". The warm-up `/` redirect, `/bookings/new` form, old Booking model/service/controller/form/templates, and `BookingPageTest` were removed; the Spring Boot setup, Room seed, `room`/`booking` package structure, CSS shell, and remaining tests were kept.
- No application code has been changed during this planning session.                                                                        