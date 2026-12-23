# ADR-0006: Rooms are fixed, idempotent startup seed data

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

There is no login or admin identity (ADR-0001), so an in-app room editor would be unauthenticated. The brief does not ask for room management.

## Decision

- The room list is fixed startup seed data. The app provides no create, edit, or delete UI for rooms, no import file, and no admin screen.
- Each seeded room has a unique name, display details (capacity; optional location), and a `staffOnly` flag defaulting to `false`.
- The initial seed contains Room A101 (capacity 12, not staff-only), Room B202 (capacity 24, not staff-only), and Room C300 (capacity 60, staff-only). Room C300 is the only staff-only room in the seed.
- Capacity is display-only: it is shown in the availability grid and booking form but never validated. No rule depends on capacity and there is no “capacity exceeded” error.
- Seeding is idempotent: restarting the app against an existing database must neither duplicate nor overwrite rooms. Rooms are seeded only when the room table is empty; no upsert.
- The seed is the single source of truth for the room list.
- Changing the room list means editing the seed and redeploying.
- Booking rules (30-minute slots, 4-hour maximum, 90-day horizon, staff-only restriction) are independent of seed contents; changing the room list must not require changing those rules.

## Consequences

- Adding, removing, or re-flagging rooms requires a deployment.
- Restarting the app must preserve the existing room list without duplicates or overwrites.
- The initial room list is Room A101, Room B202, and Room C300 (staff-only); changing it means changing the seed and redeploying.
- The room list is not editable at runtime, so its consistency depends on the seed.
- Seed changes that remove or rename rooms need care if existing bookings reference them; booking rules themselves stay unchanged.
