package edu.campus.booking.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@Service
public class BookingService {

	private static final int STUDENT_BOOKING_CAP = 2;
	private static final String STUDENT_BOOKING_CAP_MESSAGE = "A Student cannot have more than 2 upcoming bookings";

	private final BookingRepository bookingRepository;
	private final RoomRepository roomRepository;
	private final SlotOccupancyRepository occupancyRepository;
	private final StudentCapLockRepository studentCapLockRepository;
	private final CancellationReferenceGenerator referenceGenerator;
	private final Clock clock;

	public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository,
			SlotOccupancyRepository occupancyRepository, StudentCapLockRepository studentCapLockRepository,
			CancellationReferenceGenerator referenceGenerator, Clock clock) {
		this.bookingRepository = bookingRepository;
		this.roomRepository = roomRepository;
		this.occupancyRepository = occupancyRepository;
		this.studentCapLockRepository = studentCapLockRepository;
		this.referenceGenerator = referenceGenerator;
		this.clock = clock;
	}

	public List<LocalTime> endChoices(Long roomId, LocalDate date, LocalTime start) {
		LocalDate today = LocalDate.now(clock);
		if (roomId == null || date == null || start == null || date.isBefore(today)
				|| date.isAfter(today.plusDays(SlotSchedule.HORIZON_DAYS))
				|| !SlotSchedule.isBookableStart(start)
				|| (date.equals(today) && start.isBefore(LocalTime.now(clock)))) {
			return List.of();
		}
		Room room = roomRepository.findById(roomId).orElseThrow(() -> new IllegalArgumentException("Unknown room"));
		Set<LocalTime> occupied = new HashSet<>();
		for (SlotOccupancy occupancy : occupancyRepository.findByBookingDate(date)) {
			if (occupancy.getRoom().getId().equals(room.getId())) {
				occupied.add(occupancy.getSlotStart());
			}
		}
		List<LocalTime> choices = new ArrayList<>();
		LocalTime slot = start;
		for (int count = 1; count <= SlotSchedule.MAX_SLOTS_PER_BOOKING; count++) {
			if (occupied.contains(slot)) {
				break;
			}
			LocalTime end = slot.plusMinutes(SlotSchedule.SLOT_MINUTES);
			if (end.isAfter(SlotSchedule.BOOKABLE_END)) {
				break;
			}
			choices.add(end);
			slot = end;
		}
		return choices;
	}

	@Transactional
	public Booking book(Long roomId, LocalDate date, LocalTime start, LocalTime end, String bookerName, Role role) {
		String trimmedName = validBookerName(bookerName);
		if (role == null) {
			throw new BookingValidationException("role", "Role is required.");
		}
		if (roomId == null) {
			throw new BookingValidationException("room", "Room is required.");
		}
		Room room = roomRepository.findById(roomId)
				.orElseThrow(() -> new BookingValidationException("room", "Invalid Room."));
		validateSlotRange(date, start, end);
		if (room.isStaffOnly() && role == Role.STUDENT) {
			throw new BookingValidationException("role", "Room " + room.getName() + " is staff only.");
		}
		if (role == Role.STUDENT) {
			studentCapLockRepository.acquireForBookerName(trimmedName);
			long upcomingBookings = bookingRepository.countUpcomingByBookerNameAndRole(trimmedName, Role.STUDENT,
					LocalDate.now(clock), LocalTime.now(clock));
			if (upcomingBookings >= STUDENT_BOOKING_CAP) {
				throw new BookingValidationException("cap", STUDENT_BOOKING_CAP_MESSAGE);
			}
		}
		Booking booking = new Booking(room, date, start, end, trimmedName, role, referenceGenerator.generate());
		bookingRepository.save(booking);
		try {
			for (LocalTime slot = start; slot.isBefore(end); slot = slot.plusMinutes(SlotSchedule.SLOT_MINUTES)) {
				occupancyRepository.saveAndFlush(new SlotOccupancy(room, date, slot));
			}
		}
		catch (DataIntegrityViolationException ex) {
			throw new SlotConflictException();
		}
		return booking;
	}

	@Transactional
	public void cancel(String cancellationReference) {
		if (cancellationReference == null || cancellationReference.isBlank()) {
			throw new BookingNotFoundException();
		}
		Booking booking = bookingRepository.findByCancellationReference(cancellationReference)
				.orElseThrow(BookingNotFoundException::new);
		if (!booking.getBookingDate().atTime(booking.getStartTime()).isAfter(LocalDateTime.now(clock))) {
			throw new BookingNotFoundException();
		}
		occupancyRepository.deleteForBooking(booking.getRoom().getId(), booking.getBookingDate(),
				booking.getStartTime(), booking.getEndTime());
		bookingRepository.delete(booking);
	}

	static String validBookerName(String bookerName) {
		if (bookerName == null || bookerName.trim().isEmpty()) {
			throw new BookingValidationException("name", "Booker name is required.");
		}
		String trimmed = bookerName.trim();
		if (trimmed.length() > 100) {
			throw new BookingValidationException("name", "Booker name must be at most 100 characters.");
		}
		return trimmed;
	}

	private void validateSlotRange(LocalDate date, LocalTime start, LocalTime end) {
		if (date == null) {
			throw new BookingValidationException("date", "Date is required.");
		}
		if (start == null) {
			throw new BookingValidationException("start", "Start Slot is required.");
		}
		if (end == null) {
			throw new BookingValidationException("end", "End Slot is required.");
		}
		LocalDate today = LocalDate.now(clock);
		LocalDate maxDate = today.plusDays(SlotSchedule.HORIZON_DAYS);
		if (date.isBefore(today) || date.isAfter(maxDate)) {
			throw new BookingValidationException("date",
					"Date must be between " + today + " and " + maxDate + ".");
		}
		if (date.equals(today) && start.isBefore(LocalTime.now(clock))) {
			throw new BookingValidationException("start", "Past Slots cannot be booked.");
		}
		if (!SlotSchedule.isAligned(start)) {
			throw new BookingValidationException("start", "Slots must be aligned to 30-minute boundaries.");
		}
		if (start.isBefore(SlotSchedule.BOOKABLE_START) || !start.isBefore(SlotSchedule.BOOKABLE_END)) {
			throw new BookingValidationException("start",
					"Booking must be within the Bookable window 08:00 to 20:00.");
		}
		if (end.isAfter(SlotSchedule.BOOKABLE_END)) {
			throw new BookingValidationException("end", "Booking must be within the Bookable window 08:00 to 20:00.");
		}
		if (end.isBefore(start)) {
			throw new BookingValidationException("end",
					"End Slot must be after start Slot; a Booking cannot span midnight.");
		}
		Duration duration = Duration.between(start, end);
		if (duration.compareTo(Duration.ofMinutes(SlotSchedule.SLOT_MINUTES)) < 0) {
			throw new BookingValidationException("end", "Booking must last at least 1 Slot (30 minutes).");
		}
		if (duration.toMinutes() > SlotSchedule.MAX_SLOTS_PER_BOOKING * SlotSchedule.SLOT_MINUTES) {
			throw new BookingValidationException("end", "Booking can last at most 8 Slots (4 hours).");
		}
		if (!SlotSchedule.isAligned(end)) {
			throw new BookingValidationException("end", "Slots must be aligned to 30-minute boundaries.");
		}
	}

}
