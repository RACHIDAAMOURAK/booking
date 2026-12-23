# ADR-0003: Bookable window, no past bookings, 90-day horizon, and a single campus timezone

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

Fixed 30-minute slots need a defined bookable window and a consistent way to judge whether a slot is in the past or too far ahead. Users may access the application from different timezones.

## Decision

- Rooms can be booked every day from 08:00 to 20:00.
- Each room has 24 bookable 30-minute slots per day; no booking may fall outside 08:00–20:00.
- There is no weekday/weekend distinction.
- Past dates and past slots cannot be booked: a booking must start at or after the current time, evaluated in the campus timezone using the server clock.
- Bookable dates span a rolling horizon from today through today + 90 days inclusive, evaluated in `Europe/Casablanca`.
- Today is bookable, but only slots starting at or after the current time are bookable.
- Today + 90 days is the last bookable date. Any later date is rejected with a clear validation message, not a server error.
- All slot computation uses one campus timezone: `Europe/Casablanca`.
- Timezones are not stored per user or exposed as a user choice.
- Bookings store `LocalDate` and `LocalTime` via JPA/H2; no `Instant` or UTC conversion is used.

## Consequences

- Availability for a date is the 24 slots between 08:00 and 20:00, minus occupied and past slots.
- A booking on today's date can only start at a slot whose start time is at or after the current time in `Europe/Casablanca`.
- A date after today + 90 days is a validation error, including the boundary case at exactly 91 days ahead.
- The horizon slides forward as the date changes: new far-future dates become bookable and old dates drop out.
- The application depends on the server clock being correct.
- There is no support for booking in another timezone or displaying bookings in a user-specific timezone.
- Changing the campus timezone would require a code/configuration change and a review of past-booking behavior.
