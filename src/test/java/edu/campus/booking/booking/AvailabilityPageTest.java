package edu.campus.booking.booking;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AvailabilityPageTest.ClockTestConfig.class)
class AvailabilityPageTest {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private SlotOccupancyRepository occupancyRepository;

	@Autowired
	private MutableClock clock;

	private Room roomA101;
	private Room roomB202;
	private Room roomC300;

	@BeforeEach
	void setUp() {
		occupancyRepository.deleteAll();
		roomA101 = roomNamed("Room A101");
		roomB202 = roomNamed("Room B202");
		roomC300 = roomNamed("Room C300");
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));
	}

	@Test
	void defaultsToTodayInCampusTimezoneAndShowsEveryRoomWith24Slots() throws Exception {
		// December 2025 has the same UTC+1 offset in every JDK tzdata release; newer
		// releases moved Casablanca to UTC+0 from 2026-09-20, which would make a
		// December 2026 fixture depend on the JDK's bundled tzdata version.
		clock.setInstant(Instant.parse("2025-12-23T23:30:00Z"));
		String today = "2025-12-24";

		String html = mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("availability/index"))
				.andExpect(content().string(containsString("Room A101")))
				.andExpect(content().string(containsString("Room B202")))
				.andExpect(content().string(containsString("Room C300")))
				.andExpect(content().string(containsString("Capacity 12")))
				.andExpect(content().string(containsString("Capacity 24")))
				.andExpect(content().string(containsString("Capacity 60")))
				.andExpect(content().string(containsString("value=\"" + today + "\" selected=\"selected\"")))
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertCount(72, "data-slot=\"", html);
		assertCount(72, "data-state=\"free\"", html);
	}

	@Test
	void slotStartingExactlyNowIsFreeWhileAlreadyStartedSlotIsUnavailable() throws Exception {
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));

		String html = mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertSlotState(html, "Room A101", "08:30", "unavailable");
		assertSlotState(html, "Room A101", "09:00", "free");
	}

	@Test
	void occupiedSlotsAreNotClickableAndUnavailableTakesPrecedenceOverOccupied() throws Exception {
		LocalDate today = LocalDate.of(2026, 12, 24);
		LocalDate tomorrow = LocalDate.of(2026, 12, 25);
		clock.set(LocalDateTime.of(2026, 12, 24, 10, 0));
		occupancyRepository.save(new SlotOccupancy(roomA101, tomorrow, LocalTime.of(9, 0)));
		occupancyRepository.save(new SlotOccupancy(roomA101, today, LocalTime.of(9, 0)));

		String tomorrowHtml = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertSlotState(tomorrowHtml, "Room A101", "09:00", "occupied");
		assertSlotState(tomorrowHtml, "Room A101", "08:30", "free");
		assertSlotState(tomorrowHtml, "Room B202", "09:00", "free");

		String todayHtml = mvc.perform(get("/").param("date", "2026-12-24"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertSlotState(todayHtml, "Room A101", "09:00", "unavailable");
		assertSlotState(todayHtml, "Room A101", "10:00", "free");
	}

	@Test
	void dateSelectorOffersTodayThroughTodayPlus90AndAcceptsBothBoundaries() throws Exception {
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));

		String todayHtml = mvc.perform(get("/").param("date", "2026-12-24"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertCount(91, "<option value=\"", todayHtml);
		org.junit.jupiter.api.Assertions.assertFalse(todayHtml.contains("value=\"2026-12-23\""));
		org.junit.jupiter.api.Assertions.assertFalse(todayHtml.contains("value=\"2027-03-25\""));
		assertSlotState(todayHtml, "Room A101", "09:00", "free");

		String lastDayHtml = mvc.perform(get("/").param("date", "2027-03-24"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(lastDayHtml.contains("value=\"2027-03-24\" selected=\"selected\""));
		assertCount(72, "data-state=\"free\"", lastDayHtml);
		org.junit.jupiter.api.Assertions.assertFalse(lastDayHtml.contains("role=\"alert\""));
	}

	@Test
	void pastBeyondHorizonAndMalformedDatesShowAValidationMessageAndNoAvailability() throws Exception {
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));
		String message = "Date must be between 2026-12-24 and 2027-03-24.";

		for (String invalidDate : java.util.List.of("2026-12-23", "2027-03-25", "not-a-date", "")) {
			String html = mvc.perform(get("/").param("date", invalidDate))
					.andExpect(status().isOk())
					.andReturn()
					.getResponse()
					.getContentAsString();

			org.junit.jupiter.api.Assertions.assertTrue(html.contains(message), invalidDate + " -> " + html);
			assertCount(0, "data-slot=\"", html);
			org.junit.jupiter.api.Assertions.assertFalse(html.contains("selected=\"selected\""), invalidDate);
		}
	}

	@Test
	void availabilityLabelsStaffOnlyRoomsIsAnonymousAndServesResponsiveCss() throws Exception {
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));

		String html = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertCount(1, "Staff only", html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("Student"));
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("/cancel"));
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("action=\"/bookings/"));
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("Cancel booking"));
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("method=\"post\""));
		assertCount(2, "Cancel a booking", html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("<script"));
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("required"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("class=\"room-row\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("class=\"slot-row\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains(
				"href=\"/bookings/new?room=" + roomA101.getId() + "&amp;date=2026-12-25&amp;start=09:00\""));

		String css = mvc.perform(get("/css/app.css"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(css.contains(".room-row"));
		org.junit.jupiter.api.Assertions.assertTrue(css.contains(".slot-row"));
		org.junit.jupiter.api.Assertions.assertTrue(css.contains("overflow-x: auto"));
		org.junit.jupiter.api.Assertions.assertTrue(css.contains("@media"));
	}

	private static void assertSlotState(String html, String room, String slot, String state) {
		java.util.regex.Matcher matcher = java.util.regex.Pattern
				.compile("<[^>]*data-slot=\"" + java.util.regex.Pattern.quote(slot) + "\"[^>]*>")
				.matcher(html);
		String tag = null;
		while (matcher.find()) {
			if (matcher.group().contains("data-room=\"" + room + "\"")) {
				tag = matcher.group();
				break;
			}
		}
		org.junit.jupiter.api.Assertions.assertNotNull(tag, "slot tag for " + room + " " + slot);
		org.junit.jupiter.api.Assertions.assertTrue(tag.contains("data-state=\"" + state + "\""), tag);
		if ("free".equals(state)) {
			org.junit.jupiter.api.Assertions.assertTrue(tag.startsWith("<a "), tag);
		}
		else {
			org.junit.jupiter.api.Assertions.assertFalse(tag.startsWith("<a "), tag);
		}
	}

	private Room roomNamed(String name) {
		return roomRepository.findAll().stream()
				.filter(room -> room.getName().equals(name))
				.findFirst()
				.orElseThrow();
	}

	private static void assertCount(int expected, String needle, String haystack) {
		int count = 0;
		int index = 0;
		while ((index = haystack.indexOf(needle, index)) >= 0) {
			count++;
			index += needle.length();
		}
		org.junit.jupiter.api.Assertions.assertEquals(expected, count, "occurrences of " + needle);
	}

	@TestConfiguration
	static class ClockTestConfig {

		@Bean
		@Primary
		MutableClock testClock() {
			return new MutableClock(Instant.parse("2026-12-24T08:00:00Z"), CAMPUS_ZONE);
		}

	}

	static class MutableClock extends Clock {

		private Instant instant;
		private final ZoneId zone;

		MutableClock(Instant instant, ZoneId zone) {
			this.instant = instant;
			this.zone = zone;
		}

		void set(LocalDateTime dateTime) {
			this.instant = dateTime.atZone(zone).toInstant();
		}

		void setInstant(Instant instant) {
			this.instant = instant;
		}

		@Override
		public ZoneId getZone() {
			return zone;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			MutableClock copy = new MutableClock(instant, zone);
			return copy;
		}

		@Override
		public Instant instant() {
			return instant;
		}

	}

}
