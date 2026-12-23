# ADR-0005: A special room is a visible, staff-only room

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The brief says some rooms are special and not everyone should be able to book them. The application has only two self-asserted roles and no auth (ADR-0001).

## Decision

- “Special room” means a staff-only room, represented by a boolean `staffOnly` room property (default `false`).
- There is no finer-grained permission model.
- Every room, including staff-only rooms, appears in the availability view with its slots.
- A staff-only room is visibly labelled “Staff only” in the availability view.
- The Student role cannot book a staff-only room. An attempt is rejected with a clear message naming the rule, such as “Room C300 is staff only”.
- The Staff role can book both rooms that are not staff-only and staff-only rooms.
- The `staffOnly` flag is property of seeded room data; there is no UI for editing it.

## Consequences

- Staff-only access is enforced as a business rule on the selected role, not as a security boundary. Because the role is self-asserted (ADR-0001), anyone can select Staff.
- Availability for a staff-only room remains publicly visible.
- Users are not told a room is missing; they are told why they cannot book it.
- Changing room restrictions requires changing seed data, not using the application UI.
