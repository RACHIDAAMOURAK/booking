# Booking spec

This spec captures the user-facing flow. Detailed rules and accepted limitations live in `docs/adr/`; domain vocabulary lives in `GLOSSARY.md`.

## User stories

### See availability

- As a visitor, I want to choose a date and see which rooms and slots are free, so I can find a room without asking anyone.
- As a visitor, I want staff-only rooms to be clearly labelled, so I know which rooms I may not be able to book.
- As a visitor, I want to see that occupied slots are unavailable, so I do not waste time trying to book them.

### Book a room

- As a Student or Staff booker, I want to click a free slot, choose an end among the following free consecutive slots, enter my name and role, and confirm, so I can reserve a room in one short flow.
- As a booker, I want the successful booking to redirect to a booking page with my details and cancellation reference, so I know the booking succeeded and can cancel later.

### Cancel a booking

- As a booker with a cancellation reference, I want to open my booking and cancel it before it starts, so the room is released for someone else.
- As a booker with an unknown, invalid, or already-cancelled reference, I want the same “Booking not found” result, so the app does not reveal whether a reference ever existed.

## Availability grid

- The home page is a date-specific availability grid: every room with its 24 slots, 08:00–20:00 in 30-minute increments.
- Each room shows its name and capacity (and location if seeded) as information. Capacity is display-only; no booking rule uses it.
- Each slot in the grid has one of three states: free (clickable), occupied (not clickable, no form), or unavailable (greyed, not clickable). Unavailable covers today's slots that have already started and any slot outside 08:00–20:00.
- Precedence in the grid is: unavailable (past or outside the bookable window) > occupied > free. A past slot is always shown as unavailable, never as occupied.
- Occupied takes precedence only for slots that are still in the future or not yet started.
- Today's already-started slots are shown as unavailable, not hidden, so the grid stays readable and the user sees why they cannot book them.
- A past booking is not deleted and not cancelled. It remains stored, its occupancy rows remain, and its booking page by reference still shows its details without a Cancel button.
- Staff-only rooms show the label “Staff only”.
- The public grid never shows booker names or cancel controls.
- The date selector defaults to today in `Europe/Casablanca` and offers only today through today + 90 days inclusive. Changing the date reloads the grid for that date.
- A past, malformed, or beyond-horizon date supplied by hand (for example via URL query) shows a clear validation message and no bookable grid — not a 500 and not a silent clamp to another date. The message states why, for example: “Date must be between today and <today+90>”.
- Clicking an occupied slot does nothing or shows a short message: “This slot is already booked”.
- The grid has no role state: it does not disable staff-only slots and does not know whether the visitor is a Student or Staff.

## Booking flow

- Clicking a free slot, including a slot in a staff-only room, opens the booking form with room, date, and start slot prefilled.
- The form shows the room's capacity as information. Capacity is never validated and there is no “capacity exceeded” error.
- If the room is staff-only, the form shows a visible notice: “Staff only”.
- The form contains: end slot (among consecutive free slots, up to 8 slots / 4 hours), booker name, role (Student/Staff), and submit. Name and role live only in this form.
- On submit, the server is the single enforcement point: a Student booking a staff-only room is rejected with a clear message naming the room, such as “Room C300 is staff only” — not a 500 and not a generic error.
- A rejection re-renders the form with the error and keeps the user's inputs, so they can change role or pick another room.
- All validation happens on the server; no client-side validation is required and none is trusted.
- Every validation failure re-renders the booking form with a normal form response (HTTP 200, never a 500), shows field-level errors where possible plus a visible summary, and preserves the user's valid inputs (for example, a bad end slot does not wipe room, date, start, name, or role).
- End-slot choices are regenerated from the current room, date, and start so the user can pick a valid end after an error.
- Invalid submissions not tied to a form field (malformed parameters, bad reference in the cancel field) show a clear message, never a 500.
- Validation covers at least: blank/overlong name, missing/invalid role, invalid room or date, start/end outside 08:00–20:00 or the 90-day horizon, more than 8 slots, non-consecutive end choice, staff-only rejection, and slot conflict.
- A successful submit redirects (POST then redirect GET) to `/bookings/{reference}`. This one reference-addressed booking page serves as both the post-booking confirmation and the management page later; there is no separate confirmation template.
- The booking page shows the booking details, the cancellation reference, and a Cancel button when allowed (active booking, future start slot).
- There is no page with a separate booking ID; the reference is the address and the proof of ownership.
- The UI is server-rendered Thymeleaf with no JavaScript framework and no client-side validation; validation stays server-side.

## Responsive layout

- Desktop: the availability grid shows every room as a row with its 24 slots for the selected date.
- Phone: rooms stack as sections, each with its slots still tappable; horizontal scrolling of a slot row is acceptable.
- The booking form and booking page follow the same responsive rules.
- Plain CSS in a static stylesheet is enough. No JavaScript framework (no Bootstrap, Alpine, React, etc.).
- Design polish is out of scope; the UI only needs to be readable and usable on both desktop and phone.

## Booking fields and validation

- A booking stores only: booker name, role, room, date, start slot, end slot, and the cancellation reference.
- Name is required, non-blank, trimmed, and has a reasonable maximum length (for example, 100 characters).
- Role is required and is one of Student or Staff; it drives the staff-only rule.
- The cancellation reference is generated server-side and is never user-supplied.
- There is no purpose, notes, contact details, or expected-attendance field. No free-text fields are added.
- There is no name-based rule, quota, or cross-room overlap check. The same typed name may hold overlapping bookings in different rooms at the same time. With no verified identity, such rules would be unreliable and conflict with ADR-0001 and ADR-0007.

## Out of scope (noted for later)

- A per-name limit such as “a Student cannot have more than 2 upcoming bookings” is a possible week-4 change request, not part of this scope. It would require reliable identity to be meaningful.

## Cancellation flow

- The home page also has a “Cancel a booking” field where a reference can be entered or pasted to open the same `/bookings/{reference}` page.
- The booking page shows the booking details (room, date, slots, booker name, role) and a Cancel button when the booking is active and its start slot is still in the future.
- Cancellation is a POST (form submit), not a GET link. On success it redirects to the home page with a success message, not back to the booking page; the slots are freed immediately.
- Unknown, already-cancelled, and invalid references all show the same generic “Booking not found” page, with no distinction and no leak of whether a reference existed.
- A past booking's page shows details but no Cancel button. A direct POST to cancel a past booking is rejected with the same generic result.
- A cancelled reference can no longer be used to view or cancel the booking.
- Putting the reference in the URL is accepted (ADR-0004); it may appear in browser history or logs.

## Acceptance checks

- An invalid, past, or beyond-horizon date shows the validation message.
- Today's already-started slots appear as unavailable.
- A free slot opens the booking form; an occupied slot does not.
- A slot that is both past and occupied displays as unavailable, and its booking remains viewable by reference.
- Two overlapping booking attempts for the same room and slot: exactly one succeeds and the other receives the “already booked” validation message.
- Adjacent slots in the same room from two separate bookings both succeed.
- Validation failures (blank/overlong name, missing/invalid role, invalid room or date, start/end outside 08:00–20:00 or the horizon, more than 8 slots, non-consecutive end, staff-only rejection, slot conflict) re-render the form with HTTP 200, clear messages, preserved valid inputs, and regenerated end choices.
- A successful booking redirects to `/bookings/{reference}`, which shows details, the reference, and a Cancel button when allowed.
- Student is rejected from a staff-only room with a message naming the room; Staff can book it.
- Capacity is shown but never blocks a booking.
- Cancelling frees the slots immediately; the cancelled reference can no longer view or cancel; unknown, invalid, and cancelled references give the same “Booking not found” result.
- A past booking shows details but no Cancel button, and a direct cancel POST gives the generic result.
- After an application restart, rooms are not duplicated or overwritten and an existing booking remains cancellable with the same reference.
