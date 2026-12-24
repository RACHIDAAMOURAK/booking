# Campus Room Booking

A small campus application for finding free rooms, booking them, and cancelling bookings. It prevents two bookings from holding the same room at the same time, restricts staff-only rooms to the Staff role, and caps Students at two upcoming bookings.

## Language

**Room**:
A bookable campus space with a unique name and a display-only capacity; it is either open to all roles or is a **Staff-only room**.
_Avoid_: Space, venue, normal room

**Staff-only room**:
A **Room** that only the Staff role may book.
_Avoid_: Special room, restricted room

**Campus timezone**:
The single timezone, `Europe/Casablanca`, used for all date and slot calculations.
_Avoid_: Local timezone, user timezone

**Bookable window**:
The daily period from 08:00 to 20:00 in the **Campus timezone** during which **Slots** can be booked.
_Avoid_: Opening hours

**Booking horizon**:
The range of dates from today through today + 90 days inclusive in the **Campus timezone** for which a **Booking** can be made.
_Avoid_: Advance limit, lead time

**Slot**:
A fixed 30-minute interval within the **Bookable window**.
_Avoid_: Time slot, period, timeslot

**Booker**:
A person who makes a **Booking** by entering a name and selecting a role.
_Avoid_: User, customer, account

**Role**:
The self-asserted capacity chosen by a **Booker**, either Student or Staff.
_Avoid_: User type, permission, account role

**Student**:
A **Role** that may book any **Room** except a **Staff-only room** and is subject to the **Student Booking cap**.

**Staff**:
A self-asserted **Role** that may book any **Room**, including a **Staff-only room**; it is not a verified permission.

**Booking**:
A reservation of one or more consecutive **Slots** on one date in one **Room**, made by a **Booker**. A **Booking** lasts from 1 to 8 **Slots** (30 minutes to 4 hours).
_Avoid_: Reservation

**Upcoming Booking**:
An active (not cancelled) **Booking** whose start **Slot** is after the current time in the **Campus timezone**. A **Booking** in progress or already past is not an **Upcoming Booking**.
_Avoid_: Future Booking, pending Booking

**Student Booking cap**:
The rule that a **Booker** using the **Student** **Role** may hold at most 2 **Upcoming Bookings** with the same trimmed typed name, matched case-sensitively; **Staff** is exempt, and the rule is advisory because identity is self-asserted.
_Avoid_: Student quota, booking limit, booking allowance

**Double-booking**:
Two **Bookings** holding the same **Room** and **Slot** at the same time; prohibited.
_Avoid_: Overlap, collision

**Cancellation reference**:
A unique, opaque secret issued when a **Booking** is created; the sole proof of ownership for cancelling the **Booking**.
_Avoid_: Booking ID, cancellation code, token

**Cancellation**:
The act of releasing a **Booking** by presenting its **Cancellation reference**; its **Slots** become available immediately.
_Avoid_: Deletion

**Availability**:
The free, occupied, or unavailable state of each **Slot** in each **Room**, shown publicly without **Booker** names or cancellation controls.
_Avoid_: Public schedule, availability grid
