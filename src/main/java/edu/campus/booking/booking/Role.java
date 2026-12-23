package edu.campus.booking.booking;

public enum Role {

	STUDENT("Student"),
	STAFF("Staff");

	private final String displayName;

	Role(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public static Role fromInput(String input) {
		if (input == null) {
			throw new IllegalArgumentException("Role is missing");
		}
		String value = input.trim();
		for (Role role : values()) {
			if (role.name().equalsIgnoreCase(value) || role.displayName.equalsIgnoreCase(value)) {
				return role;
			}
		}
		throw new IllegalArgumentException("Invalid role");
	}

}
