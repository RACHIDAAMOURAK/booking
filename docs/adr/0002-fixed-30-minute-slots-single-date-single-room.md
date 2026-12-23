# ADR-0002: Fixed 30-minute slots on a single date and room

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The brief requires users to see when rooms are free and to book them without double-booking. The plan needs a time model that keeps availability and conflict checks simple.

## Decision

- Time is divided into fixed 30-minute slots.
- A booking occupies one or more consecutive slots on a single date in a single room.
- The minimum booking duration is 1 slot (30 minutes).
- The maximum booking duration is 8 consecutive slots (4 hours).
- A request shorter than 30 minutes, longer than 4 hours, or spanning multiple dates or midnight is rejected with a clear message.

## Consequences

- Bookings are always start- and end-aligned to 30-minute boundaries.
- Availability can be represented as a grid of slots per room and date.
- Overlap checks operate on occupied slots.
- A single booking cannot cover multiple rooms or multiple dates.
