# ADR-0011: Warm-up prototype code and tests are disposable

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The repository still contains the earlier warm-up prototype. Its code and tests encode assumptions later rejected in this plan: `/` redirects to `/bookings/new`, a standalone `/bookings/new` form, no cancellation reference, no slot occupancy, and in-memory behavior. The project rule says tests must not be deleted or weakened without asking; explicit permission was given in planning to rewrite or delete conflicting warm-up tests.

## Decision

- Treat the warm-up code and tests as a disposable prototype, not a compatibility contract.
- Keep:
  - the Spring Boot project setup, Maven wrapper, CI workflow, `AGENTS.md`, and `docs/`;
  - the room names A101, B202, and C300 as the seed (ADR-0006);
  - any static layout shell that still fits;
  - the package-by-feature structure (`room`, `booking`).
- Replace or remove:
  - the old `/` → `/bookings/new` redirect and the standalone `/bookings/new` form;
  - any `BookingService` without slot occupancy; replace it with the occupancy model (ADR-0009);
  - warm-up tests that assert rejected behavior, including no reference, no occupancy, or the old endpoints.
- The final test suite must reflect the spec and ADRs, including the tests required for slot states/dates (Q18, Q19), concurrency/adjacency (Q10, ADR-0009), and validation failures (Q22).
- The removal/replacement is made in a dedicated commit with a clear message and noted in `docs/log.md` when implementation happens.

## Consequences

- There is no requirement to preserve the old endpoints, request shapes, or tests.
- Implementation should replace the warm-up in a coherent change rather than layering the new flow beside contradictory behavior.
- This planning session records the decision only; no application code is changed here.
