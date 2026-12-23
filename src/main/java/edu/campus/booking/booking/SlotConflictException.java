package edu.campus.booking.booking;

public class SlotConflictException extends RuntimeException {

	public SlotConflictException() {
		super("This room is already booked during that time.");
	}

}
