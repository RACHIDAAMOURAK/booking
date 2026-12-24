package edu.campus.booking.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
@Import(StudentBookingCapTest.ClockTestConfig.class)
class StudentBookingCapTest {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");
	private static final String CAP_MESSAGE = "A Student cannot have more than 2 upcoming bookings";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private BookingRepository bookingRepository;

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
		bookingRepository.deleteAll();
		roomA101 = roomNamed("Room A101");
		roomB202 = roomNamed("Room B202");
		roomC300 = roomNamed("Room C300");
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));
	}

	@Test
	void bookingFormShowsStaticStudentBookingCapNote() throws Exception {
		String html = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(
				html.contains("Students may hold at most 2 upcoming bookings."), html);
	}

	@Test
	void thirdUpcomingStudentBookingIsRejectedWithCapMessagePreservingInputsAndRegeneratingEndChoices()
			throws Exception {
		createBooking(roomA101, "2026-12-25", "09:00", "09:30", "  Ada Lovelace  ", "Student");
		createBooking(roomA101, "2026-12-25", "10:00", "10:30", "Ada Lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());

		String html = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "  Ada Lovelace  ")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains(CAP_MESSAGE), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room B202"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-26\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"10:00\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertEquals(
				java.util.List.of("09:30", "10:00", "10:30", "11:00", "11:30", "12:00", "12:30", "13:00"),
				endOptions(html));
		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
	}

	@Test
	void studentBookingCapCountsSameTrimmedNameCaseSensitivelyAndOnlyStudentRole() throws Exception {
		createBooking(roomA101, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomA101, "2026-12-25", "10:00", "10:30", "  Ada Lovelace  ", "Student");

		String rejectedHtml = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", " Ada Lovelace ")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(rejectedHtml.contains(CAP_MESSAGE), rejectedHtml);
		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());

		createBooking(roomB202, "2026-12-26", "10:00", "10:30", "Grace Hopper", "Student");
		createBooking(roomB202, "2026-12-26", "11:00", "11:30", "ada lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(4, bookingRepository.count());
	}

	@Test
	void staffRoleIsExemptFromStudentBookingCapAndStaffBookingsDoNotCount() throws Exception {
		createBooking(roomC300, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Staff");
		createBooking(roomC300, "2026-12-25", "10:00", "10:30", "Ada Lovelace", "Staff");
		createBooking(roomC300, "2026-12-25", "11:00", "11:30", "Ada Lovelace", "Staff");

		createBooking(roomB202, "2026-12-26", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomB202, "2026-12-26", "10:00", "10:30", "Ada Lovelace", "Student");

		String rejectedHtml = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "11:00")
						.param("end", "11:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(rejectedHtml.contains(CAP_MESSAGE), rejectedHtml);
		org.junit.jupiter.api.Assertions.assertEquals(5, bookingRepository.count());
	}

	@Test
	void cancellingUpcomingBookingFreesPlaceUnderCapImmediately() throws Exception {
		String firstLocation = createBooking(roomA101, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomA101, "2026-12-25", "10:00", "10:30", "Ada Lovelace", "Student");

		String rejectedHtml = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(rejectedHtml.contains(CAP_MESSAGE), rejectedHtml);

		mvc.perform(post(firstLocation + "/cancel"))
				.andExpect(status().is3xxRedirection());
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());

		createBooking(roomB202, "2026-12-26", "09:00", "09:30", "Ada Lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
	}

	@Test
	void studentBookingCapExcludesBookingsInProgressOrPastAtTheirStartSlot() throws Exception {
		createBooking(roomA101, "2026-12-24", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomB202, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomB202, "2026-12-26", "09:00", "09:30", "Ada Lovelace", "Student");

		String rejectedHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-27")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(rejectedHtml.contains(CAP_MESSAGE), rejectedHtml);
		org.junit.jupiter.api.Assertions.assertEquals(3, bookingRepository.count());

		clock.set(LocalDateTime.of(2026, 12, 25, 9, 0));
		createBooking(roomA101, "2026-12-27", "09:00", "09:30", "Ada Lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(4, bookingRepository.count());

		clock.set(LocalDateTime.of(2026, 12, 26, 9, 0));
		createBooking(roomA101, "2026-12-28", "09:00", "09:30", "Ada Lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(5, bookingRepository.count());
	}

	@Test
	void studentBookingCapValidationOrderPutsFieldAndStaffOnlyErrorsFirstAndCapBeforeConflict()
			throws Exception {
		createBooking(roomA101, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomA101, "2026-12-25", "10:00", "10:30", "Ada Lovelace", "Student");

		String fieldErrorHtml = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "09:00")
						.param("end", "")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(fieldErrorHtml.contains("End Slot is required."), fieldErrorHtml);
		org.junit.jupiter.api.Assertions.assertFalse(fieldErrorHtml.contains(CAP_MESSAGE), fieldErrorHtml);

		String staffOnlyHtml = mvc.perform(post("/bookings")
						.param("room", roomC300.getId().toString())
						.param("date", "2026-12-26")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(staffOnlyHtml.contains("Room C300 is staff only."), staffOnlyHtml);
		org.junit.jupiter.api.Assertions.assertFalse(staffOnlyHtml.contains(CAP_MESSAGE), staffOnlyHtml);

		String capOverConflictHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(capOverConflictHtml.contains(CAP_MESSAGE), capOverConflictHtml);
		org.junit.jupiter.api.Assertions.assertFalse(
				capOverConflictHtml.contains("This room is already booked during that time."),
				capOverConflictHtml);

		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
	}

	@Test
	void availabilityRemainsAnonymousAndRoleFreeWithNoCapCountOrPreCheck() throws Exception {
		createBooking(roomA101, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		createBooking(roomA101, "2026-12-25", "10:00", "10:30", "Ada Lovelace", "Student");

		String html = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertFalse(
				html.contains("Students may hold at most 2 upcoming bookings."), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("upcoming booking"), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("Student"), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("Ada Lovelace"), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("disabled"), html);
		org.junit.jupiter.api.Assertions.assertTrue(
				html.contains("href=\"/bookings/new?room=" + roomB202.getId()
						+ "&amp;date=2026-12-25&amp;start=09:00\""),
				html);
	}

	private String createBooking(Room room, String date, String start, String end, String name, String role)
			throws Exception {
		return mvc.perform(post("/bookings")
						.param("room", room.getId().toString())
						.param("date", date)
						.param("start", start)
						.param("end", end)
						.param("name", name)
						.param("role", role))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location");
	}

	private static java.util.List<String> endOptions(String html) {
		java.util.regex.Matcher select = java.util.regex.Pattern
				.compile("<select[^>]*name=\"end\"[^>]*>(.*?)</select>", java.util.regex.Pattern.DOTALL)
				.matcher(html);
		org.junit.jupiter.api.Assertions.assertTrue(select.find(), "end select missing");
		java.util.regex.Matcher option = java.util.regex.Pattern.compile("<option[^>]*value=\"([^\"]+)\"[^>]*>")
				.matcher(select.group(1));
		java.util.List<String> options = new java.util.ArrayList<>();
		while (option.find()) {
			options.add(option.group(1));
		}
		return options;
	}

	private Room roomNamed(String name) {
		return roomRepository.findAll().stream()
				.filter(room -> room.getName().equals(name))
				.findFirst()
				.orElseThrow();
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

		@Override
		public ZoneId getZone() {
			return zone;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return new MutableClock(instant, zone);
		}

		@Override
		public Instant instant() {
			return instant;
		}

	}

}
