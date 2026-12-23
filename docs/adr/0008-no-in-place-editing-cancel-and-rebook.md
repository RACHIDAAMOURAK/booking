# ADR-0008: No in-place editing; changing a booking means cancel and rebook

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

Bookers may want to change the room, date, time, or name on an existing booking. Supporting in-place edits adds a second mutation path and conflict cases when a booking is moved.

## Decision

- There is no in-place editing: no edit endpoint, no edit button, and no edit method on the service.
- The service exposes create, cancel, and read; nothing mutates an existing booking.
- To change room, date, time, or name, the booker cancels using the reference, then creates a new booking through the normal booking flow.
- Cancelling invalidates the old reference: it cannot cancel anything further and cannot be reused to look up the cancelled booking.
- The new booking receives a new reference generated like any other booking.
- Cancellation frees the slots immediately, so the new booking may reuse the same room and slot if it satisfies all booking rules.

## Consequences

- All new reservations go through the same booking validation.
- A change is two user actions, not one.
- References are single-use: each booking has its own reference, and a cancelled booking's reference is dead.
- There is no way to revive or modify a cancelled booking.
