package edu.campus.booking.booking;

public class InvalidBookingException extends RuntimeException {

	private final String field;

	public InvalidBookingException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}

}
