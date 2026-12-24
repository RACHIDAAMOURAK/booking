# ADR-0012: Student upcoming booking cap is advisory by typed name and transactionally enforced

- **Status:** Accepted
- **Date:** 2026-12-24

## Context

A change request adds a rule that a Student cannot have more than 2 upcoming Bookings. The existing plan has no login, self-asserted Roles (ADR-0001), stores booker names only for attribution and shows them only on the reference-holder booking page (ADR-0007), and explicitly has no name-based rules. The change request was previously noted as out of scope for later. We need to decide what “a Student” and “upcoming” mean without verified identity, whether the cap is a hard concurrent invariant, how existing Bookings and the UI are affected, and how the cap coexists with the double-booking rule (ADR-0009).

## Decision

- Keep no login. ADR-0001 and ADR-0007 are not reopened. A “Student” means a Booking made with Role Student; the same Student means the same trimmed typed booker name matched case-sensitively. This is the single explicit exception to the no-name-rule principle. The typed name remains unverified and self-asserted.
- **Upcoming Booking** means an active (not cancelled) Booking whose start Slot is after the current time in the Campus timezone using the injected Clock. A Booking in progress or already past is not an Upcoming Booking.
- A Student may hold at most 2 Upcoming Bookings with the same trimmed typed name. The cap counts Bookings, not Slots, regardless of duration. Staff has no cap, and Staff Role Bookings do not count toward the Student Booking cap.
- Cancelling an Upcoming Booking frees its place immediately. Existing Bookings are grandfathered: no retroactive deletion, cancellation, or data migration. A Booker already at or over 2 Upcoming Student Bookings under the same trimmed name cannot create another until Cancellation or time passing reduces the count to 1 or fewer; existing Bookings stay stored, viewable, and cancellable with their original references.
- The cap is advisory and not a security boundary: it can be deliberately bypassed by changing the name (including case) or selecting Staff. This accepted bypass is distinct from an accidental concurrency race, which the cap must not allow.
- Enforce the cap only on the server on `POST /bookings`. The booking form shows the static text “Students may hold at most 2 upcoming bookings.” The public Availability view stays anonymous and Role-free (ADR-0007), with no cap count, disabled Slots, pre-check, or client-side logic.
- Validation and enforcement order on `POST /bookings`:
  1. Request validation (trimmed name max 100 characters, Role, Room, date, start/end Slot, Bookable window, Booking horizon, duration 1–8 Slots, non-consecutive end, Staff-only restriction).
  2. Acquire the per-name lock and check the Student Booking cap.
  3. Insert the Booking and its occupancy rows under the ADR-0009 unique constraint.
- One clear blocking message per failed submission: field errors are reported together as today; if the cap fails, the user sees “A Student cannot have more than 2 upcoming bookings”; if the Slot is taken, the user sees the Double-booking message. The cap is not reported alongside field or conflict errors. A cap rejection returns HTTP 200 with the form re-rendered, valid inputs preserved, end choices regenerated, and no Booking or occupancy rows created.
- Make the cap a transactional invariant: serialize creation per (trimmed booker name + Role = Student), not with a global lock (for example a per-name cap row locked with `SELECT ... FOR UPDATE` or a serializable transaction). Cap check, Booking creation, and occupancy rows happen in the same transaction. Under two concurrent submissions by the same Student with 1 existing Upcoming Booking, exactly one succeeds and the other gets the cap rejection. Add a concurrency test following the ADR-0009 pattern. ADR-0009’s Double-booking unique constraint remains in force and coexists with the cap.

## Consequences

- `GLOSSARY.md` adds **Upcoming Booking** and **Student Booking cap**, and **Student** now references the cap.
- The spec updates affected user stories, identity wording, validation, testing decisions, and Out of Scope; “no rule uses the Booker name” becomes “except for the Student Booking cap, no rule uses the Booker name”.
- The same trimmed typed name can still hold overlapping Bookings in different Rooms, subject to the cap; there is no cross-Room overlap check and no cap for Staff.
- ADR-0001, ADR-0007, and ADR-0009 are unchanged except for cross-references from this ADR.
- Implementation needs per-name serialization, cap and concurrency tests, grandfathering tests, and the static booking-form note. No retroactive data migration or deletion is required.
- This planning session changes documentation only; no application code is changed here.
