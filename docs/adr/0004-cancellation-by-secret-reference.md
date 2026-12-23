# ADR-0004: Cancellation is authorized by a secret booking reference

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

Bookings are not tied to accounts (ADR-0001), but the brief requires bookers to cancel when plans change. Cancellation therefore needs an authority rule that does not depend on verified identity.

## Decision

- Each booking receives a unique, opaque, random cancellation reference at booking time.
- The reference is the sole proof of ownership for cancellation. It must not be derived from the booker's name, room, date, or slot.
- The reference is shown on the booking page (confirmation/management page, `/bookings/{reference}`) and is never shown in the public schedule or availability grid.
- Only someone holding the reference can cancel the booking.
- After cancellation, the reference is invalidated: it cannot cancel again and cannot be reused to look up the cancelled booking.
- The public view shows availability only; it has no cancel controls.
- Cancelling frees the occupied slots immediately, so they become bookable again in the availability grid.
- A booking whose start slot is in the past can no longer be cancelled, consistent with the no-past rule.
- Staff get no special cancellation power; there is no verified staff identity, so there is no staff-cancel-any rule.

## Consequences

- Cancellation is protected by a shared secret, not by authentication. Anyone who obtains the reference can cancel the booking.
- Losing the reference means losing the ability to cancel through the application.
- The booking page must make it clear that the reference should be kept.
- Availability changes immediately after cancellation; no separate release or approval step exists.
- There is no administrative override for disputes or mistakes.
