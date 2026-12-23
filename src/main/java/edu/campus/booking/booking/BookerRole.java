package edu.campus.booking.booking;

public enum BookerRole {

	STUDENT("Student"),
	STAFF("Staff");

	private final String label;

	BookerRole(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

}
