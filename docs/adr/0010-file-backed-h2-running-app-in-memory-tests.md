# ADR-0010: File-backed H2 for the running app, in-memory H2 for tests

- **Status:** Accepted
- **Date:** 2026-12-23

## Decision

- The running app uses file-backed H2, e.g. `jdbc:h2:file:./data/booking;DB_CLOSE_ON_EXIT=FALSE`, with Hibernate `ddl-auto=update`.
- Tests use in-memory H2, e.g. `jdbc:h2:mem:testdb`, so each test run starts clean and never touches `./data`; `create-drop` is acceptable only in tests.
- The `./data` directory is local and must be added to `.gitignore`.
- Bookings, cancellation references, and seeded rooms must survive a restart of the running app.
- The room seed remains idempotent: restarting against an existing file database must neither duplicate nor overwrite rooms.
- A booking made before a restart must still be cancellable after the restart with the same cancellation reference.
- There is no external database and no deployment concern in this project.

## Consequences

- Deleting the local data directory resets the application's rooms and bookings.
- The running app is a single local instance; multi-instance deployment is out of scope.
- Tests are isolated from local persistent data.
- Schema changes rely on `ddl-auto=update`, which is acceptable for this local project but is not a production migration strategy.
