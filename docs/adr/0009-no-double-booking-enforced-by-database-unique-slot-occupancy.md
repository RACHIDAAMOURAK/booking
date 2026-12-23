# ADR-0009: No-double-booking is enforced by unique slot occupancy in the database

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

An application-level check followed by an insert can race: two simultaneous requests can both see a room as free and both save. The brief's central promise is that a room is never double-booked.

## Decision

- Each booking creates one occupancy row per 30-minute slot it covers.
- Occupancy rows carry a unique constraint on `(room_id, booking_date, slot_index or slot_start_time)`.
- Occupancy rows are written in the same transaction as the booking: booking and all occupancy rows commit together or nothing commits.
- A conflicting slot causes the transaction to roll back and the user to receive the validation message: “This room is already booked during that time.” It is not a 500 or a generic error.
- Adjacent bookings remain allowed: consecutive slots from different bookings in the same room do not conflict; only overlapping slots conflict.
- Cancelling a booking deletes its occupancy rows in the same transaction, freeing the slots immediately.
- Tests must cover both sides: a concurrency/integration test that attempts overlapping bookings and asserts exactly one succeeds while the other gets the validation message, and a test that adjacent slots both succeed.

## Consequences

- The invariant does not depend on application timing or on a prior availability check.
- A booking and its occupied slots are atomic; partial bookings cannot exist.
- Cancellation and slot release are atomic.
- Database constraint violations must be translated into the clear user-facing message, not allowed to surface as server errors.
- Slot occupancy is part of the stored model, not just derived from booking start/end times.
