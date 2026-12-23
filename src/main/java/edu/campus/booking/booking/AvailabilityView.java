package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AvailabilityView(
		LocalDate today,
		LocalDate maxDate,
		LocalDate selectedDate,
		String validationMessage,
		List<LocalDate> selectableDates,
		List<RoomAvailability> rooms) {

	public record RoomAvailability(Long id, String name, int capacity, boolean staffOnly, List<SlotAvailability> slots) {
	}

	public record SlotAvailability(LocalTime start, LocalTime end, SlotState state) {
	}

}
