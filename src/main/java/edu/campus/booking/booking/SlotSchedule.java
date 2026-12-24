package edu.campus.booking.booking;

import java.time.LocalTime;

public final class SlotSchedule {

	public static final LocalTime BOOKABLE_START = LocalTime.of(8, 0);
	public static final LocalTime BOOKABLE_END = LocalTime.of(20, 0);
	public static final int SLOT_MINUTES = 30;
	public static final int SLOTS_PER_DAY = 24;
	public static final int MAX_SLOTS_PER_BOOKING = 8;
	public static final int HORIZON_DAYS = 90;

	private SlotSchedule() {
	}

	public static boolean isAligned(LocalTime time) {
		return time.getMinute() % SLOT_MINUTES == 0 && time.getSecond() == 0 && time.getNano() == 0;
	}

}
