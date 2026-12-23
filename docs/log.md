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

## Notes de décision

### 2026-12-23 — Planning decision (not yet implemented)

- Accepted ADR-0011: the warm-up code and tests are a disposable prototype.
- When implementation starts, replace/remove the old `/` redirect, standalone `/bookings/new` form, old non-occupancy booking service, and conflicting warm-up tests in one dedicated commit with a clear message, then record that commit here.
- No application code has been changed during this planning session.                                                                        