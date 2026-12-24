package edu.campus.booking.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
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

	private final BookingRepository bookingRepository;
	private final RoomRepository roomRepository;
	private final SlotOccupancyRepository occupancyRepository;
	private final CancellationReferenceGenerator referenceGenerator;
	private final Clock clock;

	public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository,
			SlotOccupancyRepository occupancyRepository, CancellationReferenceGenerator referenceGenerator, Clock clock) {
		this.bookingRepository = bookingRepository;
		this.roomRepository = roomRepository;
		this.occupancyRepository = occupancyRepository;
		this.referenceGenerator = referenceGenerator;
		this.clock = clock;
	}

	public List<LocalTime> endChoices(Long roomId, LocalDate date, LocalTime start) {
		LocalDate today = LocalDate.now(clock);
		if (date == null || date.isBefore(today) || date.isAfter(today.plusDays(SlotSchedule.HORIZON_DAYS))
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
		validateSlotRange(date, start, end);
		Room room = roomRepository.findById(roomId).orElseThrow(() -> new IllegalArgumentException("Unknown room"));
		if (room.isStaffOnly() && role == Role.STUDENT) {
			throw new BookingValidationException("Room " + room.getName() + " is staff only.");
		}
		Booking booking = new Booking(room, date, start, end, bookerName.trim(), role, referenceGenerator.generate());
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

	private void validateSlotRange(LocalDate date, LocalTime start, LocalTime end) {
		LocalDate today = LocalDate.now(clock);
		LocalDate maxDate = today.plusDays(SlotSchedule.HORIZON_DAYS);
		if (date.isBefore(today) || date.isAfter(maxDate)) {
			throw new BookingValidationException("Date must be between " + today + " and " + maxDate + ".");
		}
		if (date.equals(today) && start.isBefore(LocalTime.now(clock))) {
			throw new BookingValidationException("Past Slots cannot be booked.");
		}
		if (!SlotSchedule.isBookableStart(start) || end.isAfter(SlotSchedule.BOOKABLE_END)) {
			throw new BookingValidationException("Booking must be within the Bookable window 08:00 to 20:00.");
		}
		if (end.isBefore(start)) {
			throw new BookingValidationException("End Slot must be after start Slot; a Booking cannot span midnight.");
		}
		Duration duration = Duration.between(start, end);
		if (duration.compareTo(Duration.ofMinutes(SlotSchedule.SLOT_MINUTES)) < 0) {
			throw new BookingValidationException("Booking must last at least 1 Slot (30 minutes).");
		}
		if (duration.toMinutes() > SlotSchedule.MAX_SLOTS_PER_BOOKING * SlotSchedule.SLOT_MINUTES) {
			throw new BookingValidationException("Booking can last at most 8 Slots (4 hours).");
		}
		if (!SlotSchedule.isAligned(end)) {
			throw new BookingValidationException("Slots must be aligned to 30-minute boundaries.");
		}
	}

}
