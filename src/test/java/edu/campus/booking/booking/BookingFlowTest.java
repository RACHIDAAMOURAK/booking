package edu.campus.booking.booking;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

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
@Import(BookingFlowTest.ClockTestConfig.class)
class BookingFlowTest {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private SlotOccupancyRepository occupancyRepository;

	@Autowired
	private BookingRepository bookingRepository;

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
	void freeSlotOpensBookingFormPrefilledWithRoomDateStartCapacityAndBookerFields() throws Exception {
		String html = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Capacity 12"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("name=\"name\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("name=\"role\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Student"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Staff"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("action=\"/bookings\""));
	}

	@Test
	void validSubmissionCreatesOneSlotBookingAndOccupancyAndRedirectsToBookingPage() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "  Ada Lovelace  ")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andExpect(header().string("Location", matchesPattern("/bookings/[A-Za-z0-9_-]{20,}")))
				.andReturn()
				.getResponse()
				.getHeader("Location");

		String reference = location.substring("/bookings/".length());
		Booking booking = bookingRepository.findByCancellationReference(reference).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals("Ada Lovelace", booking.getBookerName());
		org.junit.jupiter.api.Assertions.assertEquals(Role.STUDENT, booking.getRole());
		org.junit.jupiter.api.Assertions.assertEquals(roomB202.getId(), booking.getRoom().getId());
		org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2026, 12, 25), booking.getBookingDate());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(9, 0), booking.getStartTime());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(9, 30), booking.getEndTime());
		org.junit.jupiter.api.Assertions.assertEquals(reference, booking.getCancellationReference());

		List<SlotOccupancy> occupancies = occupancyRepository.findAll();
		org.junit.jupiter.api.Assertions.assertEquals(1, occupancies.size());
		SlotOccupancy occupancy = occupancies.getFirst();
		org.junit.jupiter.api.Assertions.assertEquals(roomB202.getId(), occupancy.getRoom().getId());
		org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2026, 12, 25), occupancy.getBookingDate());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(9, 0), occupancy.getSlotStart());
	}

	@Test
	void bookingPageShowsAllDetailsReferenceAndWarningToKeepIt() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location");
		String reference = location.substring("/bookings/".length());

		String html = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/show"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room B202"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("2026-12-25"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("09:00"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("09:30"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Ada Lovelace"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Student"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains(reference));
		org.junit.jupiter.api.Assertions.assertTrue(html.toLowerCase().contains("keep"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Cancellation reference"));
	}

	@Test
	void bookingAnOccupiedSlotIsRejectedWithMessagePreservesInputsAndLeavesNoExtraRows() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("This room is already booked during that time."));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Capacity 12"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Grace Hopper\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Staff\" selected=\"selected\""));

		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(1, occupancyRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals("Ada Lovelace", bookingRepository.findAll().getFirst().getBookerName());
	}

	@Test
	void availabilityShowsTheBookedSlotAsOccupiedAndNotClickable() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertSlotState(html, "Room A101", "09:00", "occupied");
		assertSlotState(html, "Room A101", "09:30", "free");
		assertSlotState(html, "Room B202", "09:00", "free");
	}

	@Test
	void referencesAreUniqueAndOpaqueAndSameTrimmedNameCanBookDifferentRoomsAtTheSameTime() throws Exception {
		String firstReference = referenceFrom(mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "  Ada Lovelace  ")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location"));

		String secondReference = referenceFrom(mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "  Ada Lovelace  ")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location"));

		org.junit.jupiter.api.Assertions.assertNotEquals(firstReference, secondReference);
		for (String reference : List.of(firstReference, secondReference)) {
			org.junit.jupiter.api.Assertions.assertTrue(reference.matches("[A-Za-z0-9_-]{20,}"), reference);
			org.junit.jupiter.api.Assertions.assertFalse(reference.contains("Ada"));
			org.junit.jupiter.api.Assertions.assertFalse(reference.contains("A101"));
			org.junit.jupiter.api.Assertions.assertFalse(reference.contains("B202"));
			org.junit.jupiter.api.Assertions.assertFalse(reference.contains("2026"));
			org.junit.jupiter.api.Assertions.assertFalse(reference.contains("09"));
		}

		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
		for (Booking booking : bookingRepository.findAll()) {
			org.junit.jupiter.api.Assertions.assertEquals("Ada Lovelace", booking.getBookerName());
		}
	}

	private static String referenceFrom(String location) {
		return location.substring("/bookings/".length());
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
