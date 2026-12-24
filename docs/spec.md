# Booking spec

This spec synthesises the grilling into a buildable plan. It uses the vocabulary in `GLOSSARY.md` and respects the accepted decisions in `docs/adr/0001`–`0012`.

## Problem Statement

Students and staff have no simple way to find a free campus Room, book it, and release it when plans change. The current process allows the same Room and Slot to be booked more than once, so nobody can trust Availability, and there is no way to tell which Rooms are Staff-only before trying to book. Rules for what counts as a Slot, which dates are bookable, which Campus timezone applies, and how Cancellation works are also undefined, so different people understand the rules differently. In addition, a Student can currently accumulate unlimited Upcoming Bookings, so a single Student can reserve more than their share of future Slots.

## Solution

Provide a simple, server-rendered web application for viewing Availability, booking a Room, and cancelling a Booking:

- A public, date-specific Availability view lists every Room and its 24 Slots in the Bookable window. Each Slot is shown as free, occupied, or unavailable, and Staff-only rooms are clearly labelled “Staff only”.
- A visitor clicks a free Slot to open a booking form prefilled with the Room, date, and start Slot. The Booker enters an end Slot, their name, and their Role (Student or Staff). No login is required.
- The server is the single enforcement point for every rule, including the staff-only restriction, the Bookable window, the Booking horizon, the 1–8 Slot duration, the prohibition on Double-booking, and the Student Booking cap.
- A Student may hold at most 2 Upcoming Bookings with the same trimmed typed name; a third is rejected with a clear message, while Staff is exempt. The cap is advisory because identity is self-asserted.
- A successful Booking redirects to a reference-addressed booking page that acts as the confirmation and management page. It shows the Booking details, the Cancellation reference, and a Cancel button when the Booking is still active and has not started.
- A Booker can cancel by opening that page from the confirmation link or by entering the Cancellation reference in the home page’s “Cancel a booking” field. Cancellation releases the Slots immediately.
- Unknown, invalid, and already-cancelled references all produce the same generic “Booking not found” result, so the application never reveals whether a reference existed.

## User Stories

### Core user stories

- As a visitor, I want to choose a date and see which Rooms and Slots are free, so that I can find a Room without asking anyone.
- As a Booker, I want to book a free Slot for a chosen duration, so that I can reserve a Room in a short flow.
- As a Booker, I want attempts to Double-book an already occupied Slot to be rejected, so that the same Room and Slot cannot be booked twice.
- As a Booker, I want to cancel a Booking using its Cancellation reference before its start Slot, so that the Slots are released for someone else.
- As a Visitor or Booker, I want Staff-only rooms to be clearly labelled and blocked for Students, so that special rooms are booked only by Staff.
- As a Student Booker, I want to hold at most 2 Upcoming Bookings, so that a single Student cannot reserve more than their share of future Slots.

### Detailed user stories (acceptance criteria)

1. As a visitor, I want to choose a date and see which Rooms and Slots are free, so that I can find a Room without asking anyone.
2. As a visitor, I want the date to default to today in the Campus timezone, so that the first view is immediately useful.
3. As a visitor, I want the date selector to offer only dates from today through today + 90 days inclusive, so that I cannot accidentally request an out-of-range date.
4. As a visitor, I want each Room to show its name and capacity as information, so that I can tell rooms apart.
5. As a visitor, I want Staff-only rooms to be clearly labelled “Staff only” in Availability, so that I know which Rooms are restricted.
6. As a visitor, I want every Room, including Staff-only rooms, to appear in Availability, so that I am not misled about whether a Room exists.
7. As a visitor, I want free Slots to be distinguishable and openable, so that I can start a Booking.
8. As a visitor, I want occupied Slots to be clearly occupied and not open a booking form, so that I do not waste time trying to book them.
9. As a visitor, I want today’s already-started Slots to appear as unavailable rather than hidden, so that the view stays readable and I understand why I cannot book them.
10. As a visitor, I want a Slot that is both in the past and occupied to show as unavailable, so that every past Slot reads consistently.
11. As a visitor, I want a Slot outside the Bookable window to be unavailable, so that the displayed states cover the whole day consistently.
12. As a visitor, I want an invalid, past, or beyond-horizon date supplied by hand to show a clear validation message and no bookable Availability, so that I get an explanation rather than a server error or a silent date change.
13. As a visitor, I want the Availability view to contain no Booker names and no Cancellation controls, so that public Availability stays anonymous.
14. As a visitor, I want the Availability view to have no Role state, so that it does not pretend to know whether I am a Student or Staff.
15. As a visitor on a desktop, I want every Room as a row with its 24 Slots for the selected date, so that I can compare Rooms at a glance.
16. As a visitor on a phone, I want Rooms stacked as sections with tappable Slots and acceptable horizontal scrolling, so that I can still check and book rooms on a small screen.
17. As a visitor, I want the booking form and booking page to work on both desktop and phone, so that the whole flow is usable on any device.
18. As a Booker, I want clicking a free Slot to open the booking form with the Room, date, and start Slot prefilled, so that I can book it in a short flow.
19. As a Booker, I want clicking a free Slot in a Staff-only Room to open the form with a visible “Staff only” notice before I submit, so that I understand the restriction up front.
20. As a Booker, I want the form to show the Room’s capacity as information, so that I know how large the Room is.
21. As a Booker, I want to choose an end Slot from the consecutive free Slots after my start Slot, up to 8 Slots in total, so that I can book between 30 minutes and 4 hours.
22. As a Booker, I want to enter my name and select Student or Staff, so that I can book without a login.
23. As a Student Booker, I want to book any Room that is not Staff-only, so that I can use normal campus rooms.
24. As a Student Booker, I want an attempt to book a Staff-only Room to be rejected with a clear message naming the Room, so that I know why it failed and which Room caused it.
25. As a Staff Booker, I want to book both ordinary Rooms and Staff-only rooms, so that I can use any campus Room.
26. As a Booker, I want all validation to happen on the server, so that invalid bookings cannot be created by bypassing the page.
27. As a Booker, I want a blank or overlong name to be rejected with a clear message, so that the stored Booking is attributable.
28. As a Booker, I want a missing or invalid Role to be rejected, so that the staff-only rule can be enforced.
29. As a Booker, I want an invalid or missing Room, date, start Slot, or end Slot to be rejected with a clear message, so that malformed requests never become bookings.
30. As a Booker, I want a start or end outside 08:00–20:00 or outside the Booking horizon to be rejected, so that every Booking follows the campus rules.
31. As a Booker, I want a Booking shorter than 1 Slot, longer than 8 Slots, spanning multiple dates or midnight, or using non-consecutive Slots to be rejected, so that every Booking has a well-defined duration.
32. As a Booker, I want a Slot conflict to be rejected with “This room is already booked during that time.”, so that I know why the Booking failed without seeing a server error.
33. As a Booker, I want two people attempting the same Room and Slot at the same time to result in exactly one successful Booking and one validation message, so that Double-booking is impossible.
34. As a Booker, I want adjacent Slots in the same Room from different Bookings to both succeed, so that back-to-back use of a Room works.
35. As a Booker, I want a validation failure to re-render the booking form with HTTP 200, field-level messages, a visible summary, and my valid inputs preserved, so that I can correct only what is wrong.
36. As a Booker, I want the end-Slot choices to be regenerated from the current Room, date, and start Slot after an error, so that I can pick a valid end immediately.
37. As a Booker, I want malformed parameters or a bad Cancellation reference in the cancel field to produce a clear message rather than a 500, so that mistakes do not break the application.
38. As a Booker, I want a successful submission to redirect to `/bookings/{reference}`, so that I land on a confirmation page with a stable address for later.
39. As a Booker, I want that single `/bookings/{reference}` page to serve as both the post-booking confirmation and the management page, so that I do not have to learn two pages for the same Booking.
40. As a Booker, I want the booking page to show the Room, date, Slots, booker name, Role, and Cancellation reference, so that I can check the details and keep the reference.
41. As a Booker, I want the booking page to make clear that the Cancellation reference must be kept, so that I do not lose the only way to cancel.
42. As a Booker, I want a generated Cancellation reference that is unique, opaque, and random, so that it is not guessable or derived from my details.
43. As a Booker, I want the same typed name to be allowed to hold Bookings in different Rooms at the same time, subject to the Student Booking cap, so that the application does not impose unreliable identity checks.
44. As a Booker, I want no name-based cross-Room conflict check and no cap for Staff, so that namesakes and typos do not block legitimate bookings and Staff can hold any number of Upcoming Bookings.
45. As a Booker, I want capacity never to block a Booking and no “capacity exceeded” error, so that capacity remains purely informational.
46. As a Booker, I want the home page to have a “Cancel a booking” field where I can enter or paste my Cancellation reference, so that I can reach the booking page without keeping the original link.
47. As a Booker, I want the booking page to show a Cancel button only when the Booking is active and its start Slot is still in the future, so that I cannot try to cancel a past Booking.
48. As a Booker, I want Cancellation to be a POST form submit and not a GET link, so that prefetching or opening a URL cannot cancel by accident.
49. As a Booker, I want a successful Cancellation to free the Slots immediately and redirect to the home page with a success message, so that I know the Room is available again.
50. As a Booker, I want the cancelled reference to stop working for viewing or cancelling, so that a cancelled Booking cannot be revived or inspected through the old reference.
51. As a Booker with an unknown, invalid, or already-cancelled reference, I want the same generic “Booking not found” result with no distinction, so that the application does not reveal whether a reference ever existed.
52. As a Booker with a past Booking, I want its page to show the details without a Cancel button, and a direct cancel POST to give the generic result, so that past Bookings are retained but cannot be changed.
53. As a Booker, I want no in-place editing of a Booking, so that changing a Booking means cancelling it and creating a new one with a new Cancellation reference.
54. As a Staff member, I want no special Cancellation power over other people’s Bookings, so that Cancellation is governed only by possession of the reference.
55. As a Booker, I want the same Staff-only Room label and rule to apply consistently in Availability and the booking flow, so that Staff-only rooms are unambiguous.
56. As a returning Booker after the application restarts, I want my Booking, its Cancellation reference, and the seeded Rooms to survive, so that I can still view and cancel with the same reference.
57. As a returning Booker, I want restarting the application not to duplicate or overwrite Rooms, so that the fixed Room list stays stable.
58. As a Booker, I want the Room list to be fixed startup seed data with Room A101, Room B202, and Room C300 (Staff-only), so that the application has concrete rooms from first launch.
59. As a Booker, I want a Booking to remain stored after its Slots pass, so that its booking page still shows the details without allowing Cancellation.
60. As a visitor or Booker, I want the interface to use plain server-rendered HTML and CSS without a JavaScript framework or client-side validation, so that the flow is simple and predictable.
61. As a Student Booker, I want the booking form to show “Students may hold at most 2 upcoming bookings.”, so that I know the rule before submitting.
62. As a Student Booker, I want to be allowed to hold exactly 2 Upcoming Bookings with the same trimmed typed name, so that the cap boundary is clear.
63. As a Student Booker, I want an attempt to create a third Upcoming Booking under the same trimmed typed name to be rejected with a clear message, so that I cannot exceed the Student Booking cap.
64. As a Student Booker, I want a Booking that is in progress or past not to count toward the cap, so that only Upcoming Bookings are capped.
65. As a Student Booker, I want cancelling an Upcoming Booking to free a place under the cap immediately, so that I can book again.
66. As a Student Booker, I want the cap to count only Role Student Bookings with the same trimmed typed name, matched case-sensitively, so that counting is deterministic.
67. As a Staff Booker, I want no cap on Upcoming Bookings, so that Staff are unaffected.
68. As a Booker with existing Upcoming Student Bookings that already exceed the cap, I want them grandfathered, so that no Booking is deleted, cancelled, or migrated retroactively.
69. As a Student Booker, I want the cap to hold when I submit concurrent Booking requests, so that simultaneous submissions cannot leave me with more than 2 Upcoming Bookings.
70. As a Student Booker whose submission is rejected by the cap, I want the booking form re-rendered with my valid inputs preserved and a clear message, so that I know why it failed and no Booking or occupancy rows were created.
71. As a visitor, I want public Availability to remain anonymous and Role-free even with the cap in place, so that the cap does not expose Booker names or Role state.

## Implementation Decisions

### Architecture and stack

- Keep the existing Spring Boot project setup with Java 21, Thymeleaf, Spring Data JPA, Spring Validation, and H2.
- Keep package-by-feature organisation: a `room` feature and a `booking` feature.
- Use `jakarta.*` imports.
- Use server-rendered Thymeleaf pages with plain CSS. No JavaScript framework (no Bootstrap, Alpine, React, etc.) and no client-side validation.
- Design polish is out of scope; the layout only needs to be readable and usable on desktop and phone.

### Identity and Roles

- There is no login or verified identity.
- The booking form contains the Booker’s typed name and a Role selector with exactly Student and Staff.
- Name and Role live only in the booking form; the Availability view has no Role state and does not disable Staff-only Slots.
- The selected Role is self-asserted and controls the staff-only business rule. It is not a security boundary.
- The booker name is required, trimmed, and at most 100 characters; blank or overlong names are rejected on the server.
- A Booking stores the name and Role exactly as entered (with the name trimmed), for attribution and traceability.
- The public Availability view shows no Booker names and no Cancellation controls. The reference-holder booking page is the only place Booking details are displayed.
- Except for the Student Booking cap, no rule uses the Booker name: no name-based conflict check and no cross-Room Double-booking check. The same trimmed name may hold Bookings in different Rooms at the same time, subject to the Student Booking cap.
- The cap is the single explicit exception to the no-name-rule principle; the name remains unverified and self-asserted. The cap is advisory and can be bypassed by changing the name or selecting Staff (ADR-0012).

### Time, Slots, and dates

- Use one Campus timezone, `Europe/Casablanca`, for all date and Slot calculations. Store `LocalDate` and `LocalTime`, not instants or UTC conversions.
- The Bookable window is every day 08:00–20:00 with no weekday/weekend distinction. Each Room has 24 Slots per day, each 30 minutes long, aligned to 30-minute boundaries.
- A Booking covers 1 to 8 consecutive Slots on a single date in a single Room. Requests spanning multiple dates or midnight, or shorter than 1 Slot or longer than 8 Slots, are rejected with clear validation messages.
- The Booking horizon is today through today + 90 days inclusive, evaluated in the Campus timezone using the server clock.
- Today is bookable only for Slots starting at or after the current time. Past dates and past Slots cannot be booked.
- Provide an injectable `Clock` configured for the Campus timezone so time-dependent behaviour is deterministic in tests. The running application uses the system clock.
- Changing the Campus timezone requires a code/configuration change and a review of past-booking behaviour.

### Availability view

- The home page `/` is the public, date-specific Availability view. It defaults to today in the Campus timezone and lets the visitor choose another date in the Booking horizon.
- The Student Booking cap does not change Availability: no cap count, Role state, or disabled free Slots are shown.
- Each Slot has one of three states:
  - free: clickable and opens the booking form;
  - occupied: not clickable and has no booking form;
  - unavailable: greyed and not clickable, covering today’s already-started Slots and any Slot outside the Bookable window.
- Precedence is: unavailable (past or outside the Bookable window) > occupied > free. A past Slot always displays as unavailable, never as occupied, even if it has an occupancy record.
- Clicking an occupied Slot does not open a booking form; the view may show the short message “This slot is already booked”.
- Staff-only Rooms are labelled “Staff only”. Every Room, including Staff-only rooms, appears with its Slots.
- Every Room shows its name and display-only capacity. Capacity is never validated against anything and there is no “capacity exceeded” error.
- A past, malformed, or beyond-horizon date supplied by hand shows a clear validation message and no bookable Availability, with HTTP 200 and never a 500. The message states why, for example: “Date must be between today and <today+90>”. Never auto-correct or silently clamp invalid dates.
- A past Booking is not deleted or cancelled: it remains stored, its occupancy rows remain until cancellation (which is no longer allowed once it starts), and its booking page still shows details without a Cancel button.
- Layout: on desktop, Rooms appear as rows with their 24 Slots; on phone, Rooms stack as sections with tappable Slots, and horizontal scrolling of a Slot row is acceptable.

### Booking flow and validation

- Clicking a free Slot opens the booking form prefilled with Room, date, and start Slot. The form route is separate from the removed standalone warm-up form.
- The form shows the Room’s capacity as information. If the Room is Staff-only, the form shows a visible “Staff only” notice before submit.
- The form contains: end Slot (chosen from consecutive free Slots after the start, up to 8 Slots), booker name (required, trimmed, at most 100 characters), Role (Student/Staff), the static note “Students may hold at most 2 upcoming bookings.”, and submit.
- All validation happens on the server; no client-side validation is required and none is trusted. There is no cap pre-check, remaining-cap display, or disabled Slot on the public view.
- The server is the single enforcement point for:
  - blank/overlong name (trimmed; maximum 100 characters);
  - missing or invalid Role;
  - missing or invalid Room, date, start Slot, or end Slot;
  - start/end outside the Bookable window or Booking horizon;
  - duration below 1 Slot or above 8 Slots;
  - non-consecutive end choice or end before start;
  - Student attempting to book a Staff-only Room;
  - Student attempting to create a third Upcoming Booking under the same trimmed typed name;
  - Slot conflict / Double-booking.
- A Student booking a Staff-only Room is rejected with a clear message naming the Room, for example “Room C300 is staff only”. The rejection is a normal form response, not a 500 and not a generic error.
- A Student attempting to create a third Upcoming Booking under the same trimmed typed name is rejected with a clear message, for example “A Student cannot have more than 2 upcoming bookings”, as a normal form response with HTTP 200, preserved valid inputs, and regenerated end-Slot choices. No Booking or occupancy rows are created.
- Every validation failure re-renders the booking form with HTTP 200, shows field-level errors where possible plus a visible summary, preserves the Booker’s valid inputs (for example, a bad end Slot must not wipe Room, date, start Slot, name, or Role), and regenerates the available end-Slot choices from the current Room, date, and start Slot.
- Invalid submissions not tied to a form field (malformed parameters, bad Cancellation reference in the cancel field) show a clear message, never a 500.
- A Staff Booker may book both ordinary Rooms and Staff-only rooms.

### Student Booking cap

- An **Upcoming Booking** is an active (not cancelled) Booking whose start Slot is after the current time in the Campus timezone, using the injected `Clock`. A Booking in progress or already past is not an Upcoming Booking.
- A Student may hold at most 2 Upcoming Bookings with the same trimmed typed booker name and Role Student. The name match is exact after trimming and case-sensitive; the cap counts Bookings, not Slots, regardless of duration.
- Staff has no cap. Staff Role Bookings do not count toward the Student Booking cap.
- The cap is the single explicit exception to the no-name rule (ADR-0012); it is advisory and not a security boundary, bypassable by changing the name (including case) or selecting Staff. Identity remains self-asserted per ADR-0001; ADR-0001 and ADR-0007 are unchanged.
- Existing Bookings are grandfathered: introducing the cap deletes, cancels, or migrates nothing. A Booker already at or over 2 Upcoming Student Bookings under the same trimmed name cannot create another until Cancellation or time passing reduces the count to 1 or fewer; existing Bookings stay stored, viewable, and cancellable with their original references.
- A Booking that is in progress or past does not count; cancelling an Upcoming Booking frees its place immediately. A new Student Booking is allowed when the count of matching Upcoming Student Bookings is 0 or 1 and rejected when it is 2 or more.
- Validation and enforcement order on `POST /bookings`:
  1. Request validation (booker name trimmed/max 100, Role, Room, date, start/end Slot, Bookable window, Booking horizon, duration 1–8 Slots, non-consecutive end, Staff-only restriction).
  2. Acquire the per-name lock and check the Student Booking cap.
  3. Insert the Booking and its occupancy rows under the ADR-0009 unique constraint.
- One clear blocking message per failed submission: field errors are reported together as today; if the cap fails, the user sees the cap message; if the Slot is taken, the user sees the Double-booking message. Do not report the cap alongside field or conflict errors. A cap rejection creates no Booking and no occupancy rows.
- Enforce the cap as a transactional invariant: serialize creation per (trimmed booker name + Role = Student), not with a global lock (for example a per-name cap row locked with `SELECT ... FOR UPDATE` or a serializable transaction), with cap check, Booking creation, and occupancy rows in the same transaction. Under two concurrent submissions by the same Student with 1 existing Upcoming Booking, exactly one succeeds and the other gets the cap rejection. This coexists with ADR-0009's Double-booking unique constraint.
- The booking form shows static text “Students may hold at most 2 upcoming bookings.” The public Availability view is unchanged and stays anonymous and Role-free (ADR-0007); there is no pre-check, remaining-cap display, disabled Slot, or client-side logic. The cap is checked only on submission.
- No retroactive deletion, auto-cancellation, or data migration.

### Double-booking prevention and occupancy model

- Each Booking creates one occupancy row per 30-minute Slot it covers.
- Occupancy rows carry a database unique constraint on `(room, date, slot index or slot start time)`.
- Booking and all of its occupancy rows are written in the same transaction: they commit together or nothing commits.
- A conflicting Slot rolls back the transaction and produces the validation message “This room is already booked during that time.”, never a 500 or a generic error. Database constraint violations must be translated into this message.
- Adjacent Slots from different Bookings in the same Room do not conflict; only Slots that would create a Double-booking conflict.
- Cancellation deletes the Booking’s occupancy rows in the same transaction, freeing the Slots immediately.
- Slot occupancy is part of the stored model rather than being derived only from start and end times.

### Booking page and Cancellation

- A successful booking submission uses POST-then-redirect-GET to `/bookings/{reference}`.
- This one reference-addressed booking page `/bookings/{reference}` serves as both the post-booking confirmation and the management page; there is no separate confirmation template.
- The page shows the Booking details (Room, date, Slots, booker name, Role), the Cancellation reference, and a Cancel button only when the Booking is active and its start Slot is still in the future.
- The Cancellation reference is generated server-side at booking time as a unique, opaque, random value. It is never supplied by the Booker, never derived from the Booker’s name, Room, date, or Slot, and is never shown in public Availability.
- The page makes clear that the Cancellation reference should be kept; losing it means losing the ability to cancel through the application.
- The home page has a “Cancel a booking” field where a reference can be entered or pasted to open the same `/bookings/{reference}` page. A lookup with a missing/blank reference shows a clear message; unknown, malformed, or already-cancelled references produce the same generic “Booking not found” result.
- Cancellation is a POST form submit, never a GET link. On success it frees the Slots immediately, invalidates the reference, and redirects to the home page with a success message (not back to the booking page).
- Unknown, already-cancelled, and invalid references all show the same generic “Booking not found” page with the same status/content and no distinction. A cancelled reference can no longer be used to view or cancel the Booking.
- A past Booking’s page shows details but no Cancel button. A direct POST attempting to cancel a past Booking is rejected with the same generic result.
- Staff get no special Cancellation power; possession of the reference is the sole proof of ownership.
- There is no in-place editing: no edit endpoint, no edit button, no edit operation. The service exposes create, cancel, and read only. To change Room, date, Slots, or name, the Booker cancels and creates a new Booking, which receives a new reference.
- Putting the reference in the URL is accepted (ADR-0004); it may appear in browser history or logs.

### Persistence, seed data, and warm-up replacement

- The running app uses file-backed H2 under a local data directory (for example `./data/booking`) with Hibernate `ddl-auto=update`. The data directory is local and must be added to `.gitignore`.
- Tests use in-memory H2 so each run starts clean and never touches local persistent data (`create-drop` is acceptable only in tests).
- Bookings, Cancellation references, and seeded Rooms must survive a restart of the running app. A Booking made before a restart must remain viewable and cancellable after the restart with the same reference. There is no external database and no multi-instance deployment concern.
- The Room list is fixed startup seed data with no create, edit, delete, import, or admin UI. Each Room has a unique name, display capacity, and `staffOnly` flag defaulting to `false`.
- The initial seed is Room A101 (capacity 12, not Staff-only), Room B202 (capacity 24, not Staff-only), and Room C300 (capacity 60, Staff-only). Room C300 is the only Staff-only Room in the seed.
- Seeding is idempotent: Rooms are seeded only when the Room table is empty. Restarting against an existing database must neither duplicate nor overwrite Rooms; no upsert.
- Changing the Room list means editing the seed and redeploying. Booking rules are independent of seed contents.
- Treat the warm-up prototype code and tests as disposable, per ADR-0011. Keep the Spring Boot setup, Maven wrapper, CI workflow, `AGENTS.md`, `docs/`, the room names A101/B202/C300, any static layout shell that still fits, and the package-by-feature `room`/`booking` structure.
- Remove or replace the warm-up `/` → `/bookings/new` redirect, the standalone `/bookings/new` form, any `BookingService` without slot occupancy, and all warm-up tests that assert rejected behavior (no reference, no occupancy, old endpoints). Do not preserve a compatibility layer.
- Make the removal/replacement in one dedicated commit with a clear message and record it in `docs/log.md` during implementation. The final test suite must reflect the spec and ADRs.

### Interfaces and interactions

- `GET /` — public Availability view for the selected date; date query parameter optional; invalid dates show a validation message and no bookable Availability.
- `GET` booking form — opened from a free Slot with Room, date, and start Slot prefilled; contains end-Slot choices, name, Role, Staff-only notice when applicable, capacity information, static note that Students may hold at most 2 upcoming bookings, and submit.
- `POST /bookings` — create a Booking; validation failures (including Student Booking cap rejection) re-render the form with HTTP 200, preserved inputs, messages, and regenerated end choices; success redirects to `/bookings/{reference}`; a cap rejection creates no Booking or occupancy rows.
- `GET /bookings/{reference}` — booking page/confirmation/management and the target of the home “Cancel a booking” field; shows details and reference, with Cancel form only when allowed; unknown/invalid/cancelled references show the same generic “Booking not found”, and blank/malformed input shows a clear message without a 500.
- `POST /bookings/{reference}/cancel` — cancel an active future Booking; success frees Slots and redirects to `/` with a success message; past/unknown/invalid/cancelled references give the generic result.

## Testing Decisions

### What makes a good test

- Test external behaviour through the highest useful seam: rendered pages, HTTP status codes, redirects, visible messages, preserved form inputs, and database-observable booking/occupancy results. Do not assert private implementation details or fragile markup beyond required labels, messages, links, and forms.
- Use real Spring context and real H2 for integration behaviour; do not mock repositories or services for the main flow.
- Make time-dependent tests deterministic by controlling the injected `Clock`; never rely on the wall-clock date or time.
- Keep tests isolated from local persistent data and repeatable from a clean in-memory database.
- Every rule in the spec and every acceptance check below should have at least one test asserting the rejected case and the allowed case where relevant.

### Seams and modules to test

1. **HTTP end-to-end seam (primary)** — Spring Boot context with in-memory H2 and MockMvc, following the existing warm-up `BookingPageTest` style (which will be rewritten). Covers:
   - Availability view for a valid date: all seeded Rooms, 24 Slots each, free/occupied/unavailable states, Staff-only label, no Booker names or cancel controls, no Role state.
   - Date selector and default today in `Europe/Casablanca`; today and today + 90 accepted; today + 91, past, and malformed dates show the validation message with no bookable Availability.
   - Today’s already-started Slots are unavailable; free Slots open the prefilled form; occupied Slots do not; a Slot that is both past and occupied displays as unavailable while its Booking remains viewable by reference.
   - Booking form: prefilled Room/date/start, capacity shown, Staff-only notice, static note “Students may hold at most 2 upcoming bookings.”; end choices constrained to consecutive free Slots up to 8.
   - Successful Booking redirects to `/bookings/{reference}`, shows details, reference, and Cancel button when allowed.
   - Validation failures (blank/overlong name, missing/invalid Role, invalid Room/date, start/end outside 08:00–20:00 or the horizon, more than 8 Slots, non-consecutive end, staff-only rejection, Student Booking cap rejection, Slot conflict) re-render with HTTP 200, clear messages, preserved valid inputs, and regenerated end choices.
   - Student rejected from a Staff-only Room with a message naming the Room; Staff can book it.
   - Student Booking cap boundaries: a Student with 0 or 1 matching Upcoming Student Bookings can create another; exactly 2 Upcoming Student Bookings are allowed; a third is rejected with “A Student cannot have more than 2 upcoming bookings”, HTTP 200, preserved valid inputs, regenerated end choices, and no Booking or occupancy rows created.
   - Student Booking cap matching: same trimmed typed name and Role Student, matched case-sensitively; different name, different case, or Role Staff is not counted; Staff is uncapped; a Booking in progress or past does not count; cancelling an Upcoming Booking frees its place immediately.
   - Student Booking cap validation order: field/Staff-only errors win over the cap; a cap failure is reported before an occupancy Slot conflict; the cap is not reported alongside field or conflict errors.
   - Capacity shown but never blocks a Booking.
   - Same typed name allowed in different Rooms at the same time, subject to the Student Booking cap; no name-based cross-Room conflict check and no cap for Staff.
   - Availability remains anonymous and Role-free with no cap count, disabled Slots, or pre-check.
   - Cancellation POST frees Slots immediately and redirects to `/` with a success message; cancelled reference can no longer view or cancel; unknown, invalid, and cancelled references all produce the same “Booking not found” result.
   - Past Booking page shows details but no Cancel button, and a direct cancel POST produces the generic result.
   - Home “Cancel a booking” field submits to `/bookings/{reference}`; blank/malformed input gives a clear message, never a 500.
2. **BookingService transactional seam** — real transactional H2 via the booking service/repositories. Covers:
   - Concurrent Booking attempts for the same Room and Slot: exactly one succeeds and the other receives the validation message, with no Double-booking.
   - Concurrent Booking attempts by the same Student with the same trimmed name when 1 Upcoming Student Booking already exists: exactly one succeeds and the other receives the cap message, with no extra Booking or occupancy rows; serialization is per trimmed name + Student Role, not global.
   - A cap rejection commits neither a Booking nor any occupancy rows; the double-booking unique constraint and the Student Booking cap coexist.
   - Adjacent Slots in the same Room from separate Bookings both succeed.
   - Booking and occupancy rows commit atomically; cancellation deletes occupancy rows atomically.
3. **Injectable Clock seam** — fixed Clock in `Europe/Casablanca` for horizon boundaries, today’s past-Slot states, and past-Cancellation rejection. Verify the boundary cases at today, today + 90, today + 91, and a Slot starting exactly at the current time. For the cap, verify that an Upcoming Booking counts while its start Slot is strictly after the current time and stops counting at or after its start Slot (in progress or past are not Upcoming Bookings).
4. **Persistence/seed seam** — application context/repository-level tests. Covers idempotent seeding (running against an existing populated Room table does not duplicate or overwrite), and restart survival using a temporary file-backed H2 database: a Booking remains viewable and cancellable with the same Cancellation reference after the context restarts. Grandfathering: pre-existing Upcoming Student Bookings above the cap remain stored, viewable, and cancellable with their original references after restart, no migration runs, and new creation stays rejected until the count drops to 1 or fewer. Tests must not touch the local `./data` directory.

### Prior art

- Existing MockMvc integration tests in `BookingPageTest` are the closest prior art for HTTP-level assertions with `@SpringBootTest` and `@AutoConfigureMockMvc`, but they encode the rejected warm-up behaviour and must be replaced as part of the dedicated warm-up removal commit.
- Existing JPA/H2 test setup in `BookingApplicationTests` provides the minimal Spring context-loading pattern; new tests extend that with real H2 integration assertions.

## Out of Scope

- Login, accounts, authentication, verified identity, and trustworthy “who booked this Room” answers for third parties.
- Staff roster views or staff-only administrative powers; Staff-only access remains advisory.
- Staff-only Room enforcement as a security boundary.
- In-place editing of a Booking, reviving a cancelled Booking, or restoring a cancelled reference.
- Room management: create, edit, delete, import, admin screens, runtime seed changes, or changing `staffOnly` through the UI.
- Capacity validation, party-size fields, or any rule depending on capacity.
- Name-based conflict checks or cross-Room double-booking checks beyond the Student Booking cap; any cap for Staff; case-insensitive or fuzzy name matching; retroactive deletion, auto-cancellation, or data migration for existing Bookings.
- Multi-timezone support, Booker-selected timezones, or displaying Bookings in a Booker-specific timezone.
- Multi-instance deployment, external databases, production migration strategy, or deployment automation.
- Cancellation by anyone without the Cancellation reference; administrative overrides for disputes or mistakes.
- Booking features not requested: purpose, notes, contact details, expected attendance, recurring bookings, multi-date or multi-Room bookings, midnight-spanning bookings, waiting lists, approvals, email notifications, or removal of past Booking history.
- Public display of Booker names or Cancellation controls.
- JavaScript frameworks, client-side validation, or design polish beyond readable responsive HTML/CSS.
- Preserving compatibility with the warm-up endpoints, request shapes, or tests.

## Further Notes

- Canonical domain terms are defined in `GLOSSARY.md`; use them consistently (Room, Staff-only room, Campus timezone, Bookable window, Booking horizon, Slot, Booker, Role, Student, Staff, Booking, Upcoming Booking, Student Booking cap, Double-booking, Cancellation reference, Cancellation, Availability).
- Accepted decisions governing this spec are in `docs/adr/0001` through `docs/adr/0012`: no login (0001), fixed 30-minute Slots (0002), window/horizon/timezone (0003), Cancellation reference (0004), Staff-only rooms (0005), fixed idempotent Room seed (0006), anonymous public Availability (0007), no editing (0008), database-enforced occupancy (0009), file-backed H2 with in-memory tests (0010), disposable warm-up prototype (0011), and the Student Booking cap (0012).
- The Student Booking cap is advisory because identity is self-asserted (ADR-0001, ADR-0012); it can be bypassed by changing the name or selecting Staff. Its transactional enforcement, grandfathering, validation order, and UI-only static note are fixed by ADR-0012.
- “Nobody knows who has a room” is interpreted as the Double-booking and Availability problem, not as publishing a public roster of Booker names; this follows ADR-0007.
- The Booking horizon slides forward as the date changes: new far-future dates become bookable, and old dates drop out. The application depends on the server clock being correct.
- Changing the Room list or Campus timezone is a deliberate seed/configuration and deployment change, not a runtime feature.
- A reference holder who loses the Cancellation reference cannot cancel through the application; there is no recovery override.
