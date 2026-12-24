package edu.campus.booking.booking;

public class BookingValidationException extends RuntimeException {

	private final String field;

	public BookingValidationException(String message) {
		this(null, message);
	}

	public BookingValidationException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}

}
