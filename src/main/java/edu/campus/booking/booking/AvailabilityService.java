package edu.campus.booking.booking;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@Service
public class AvailabilityService {

	private static final LocalTime BOOKABLE_START = LocalTime.of(8, 0);
	private static final int SLOT_COUNT = 24;
	private static final int HORIZON_DAYS = 90;

	private final RoomRepository roomRepository;
	private final SlotOccupancyRepository occupancyRepository;
	private final Clock clock;

	public AvailabilityService(RoomRepository roomRepository, SlotOccupancyRepository occupancyRepository, Clock clock) {
		this.roomRepository = roomRepository;
		this.occupancyRepository = occupancyRepository;
		this.clock = clock;
	}

	public AvailabilityView view(String dateParam) {
		LocalDate today = LocalDate.now(clock);
		LocalDate maxDate = today.plusDays(HORIZON_DAYS);
		List<LocalDate> selectableDates = today.datesUntil(maxDate.plusDays(1)).toList();
		String rangeMessage = "Date must be between " + today + " and " + maxDate + ".";
		LocalDate selectedDate = today;
		String validationMessage = null;
		if (dateParam != null) {
			try {
				LocalDate parsed = LocalDate.parse(dateParam.trim());
				if (parsed.isBefore(today) || parsed.isAfter(maxDate)) {
					selectedDate = null;
					validationMessage = rangeMessage;
				}
				else {
					selectedDate = parsed;
				}
			}
			catch (DateTimeParseException ex) {
				selectedDate = null;
				validationMessage = "Invalid date. " + rangeMessage;
			}
		}
		List<AvailabilityView.RoomAvailability> rooms = selectedDate == null ? List.of() : buildRooms(selectedDate);
		return new AvailabilityView(today, maxDate, selectedDate, validationMessage, selectableDates, rooms);
	}

	private List<AvailabilityView.RoomAvailability> buildRooms(LocalDate date) {
		LocalDate today = LocalDate.now(clock);
		LocalTime now = LocalTime.now(clock);
		Set<String> occupied = new HashSet<>();
		for (SlotOccupancy occupancy : occupancyRepository.findByBookingDate(date)) {
			occupied.add(occupancy.getRoom().getId() + "|" + occupancy.getSlotStart());
		}
		List<AvailabilityView.RoomAvailability> rooms = new ArrayList<>();
		for (Room room : roomRepository.findAll(Sort.by("name"))) {
			List<AvailabilityView.SlotAvailability> slots = new ArrayList<>();
			for (int index = 0; index < SLOT_COUNT; index++) {
				LocalTime start = BOOKABLE_START.plusMinutes(30L * index);
				SlotState state = SlotState.FREE;
				if (date.equals(today) && start.isBefore(now)) {
					state = SlotState.UNAVAILABLE;
				}
				else if (occupied.contains(room.getId() + "|" + start)) {
					state = SlotState.OCCUPIED;
				}
				slots.add(new AvailabilityView.SlotAvailability(start, start.plusMinutes(30), state));
			}
			rooms.add(new AvailabilityView.RoomAvailability(room.getId(), room.getName(), room.getCapacity(),
					room.isStaffOnly(), slots));
		}
		return rooms;
	}

}
