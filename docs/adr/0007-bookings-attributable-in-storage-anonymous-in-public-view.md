# ADR-0007: Bookings are attributable in storage but anonymous in public view

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The brief says “nobody knows who has a room”. ADR-0001 removed verified identity, and ADR-0004 made the public schedule availability-only. The interpretation of that phrase therefore needs to be explicit.

## Decision

- “Nobody knows who has a room” means the double-booking problem: the same room and slot cannot be booked twice, and the schedule shows occupied versus free. It does not mean publishing a public roster of who booked what.
- The booking record stores booker name and role for attribution and traceability.
- Name and role are shown only to the holder of the booking reference, on the booking page.
- The public schedule shows availability only: free, occupied, or unavailable slots and the “Staff only” label, with no booker names and no cancel controls.
- There is no staff roster view; with self-asserted roles it would not actually be restricted.
- Identity remains out of scope (ADR-0001). A trustworthy roster would require authenticated accounts and is a separate project.

## Consequences

- Bookings can be attributed in storage, but public users cannot see who booked a room.
- The app has no trustworthy way to answer “who is using this room right now?” for a third party.
- A real staff roster would require revisiting ADR-0001 and adding authentication/authorization.
- The reference holder's page is the only place booking details are displayed.
