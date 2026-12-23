# ADR-0001: No login; typed name and role selector

- **Status:** Accepted
- **Date:** 2026-12-23

## Context

The brief requires students and staff to book rooms, some rooms to be restricted, and bookers to be identifiable. The plan needs to settle how a booker is identified and how staff eligibility is established.

## Decision

The application will have no login. Before booking, a booker types their name and selects their role (`Student` or `Staff`). The selected role controls access to restricted rooms.

## Consequences

- There is no verified identity and no authentication.
- Staff-only access is advisory: anyone can select `Staff`.
- A booking records the name and role as entered, not a verified account.
- Cancellation cannot rely on account ownership or verified identity; a separate cancellation rule is required.
