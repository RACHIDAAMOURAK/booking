package edu.campus.booking.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(BookingCancellationTest.ClockTestConfig.class)
class BookingCancellationTest {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private SlotOccupancyRepository occupancyRepository;

	@Autowired
	private BookingService bookingService;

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
	void cancellingActiveBookingRedirectsHomeWithSuccessFreesSlotsAndInvalidatesReference() throws Exception {
		String location = createBooking(roomA101, "2026-12-25", "09:00", "11:00", "Ada Lovelace", "Student");
		org.junit.jupiter.api.Assertions.assertEquals(4, occupancyRepository.count());

		MockHttpSession session = new MockHttpSession();
		mvc.perform(post(location + "/cancel").session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));

		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());

		String homeHtml = mvc.perform(get("/").param("date", "2026-12-25").session(session))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(homeHtml.toLowerCase().contains("cancel"), homeHtml);
		assertSlotState(homeHtml, "Room A101", "09:00", "free");
		assertSlotState(homeHtml, "Room A101", "09:30", "free");
		assertSlotState(homeHtml, "Room A101", "10:00", "free");
		assertSlotState(homeHtml, "Room A101", "10:30", "free");

		mvc.perform(get(location))
				.andExpect(status().isNotFound());
	}

	@Test
	void bookingPageShowsCancelAsPostFormOnlyWhileStartSlotIsInTheFuture() throws Exception {
		String location = createBooking(roomA101, "2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		String reference = referenceFrom(location);

		String futureHtml = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(
				futureHtml.contains("action=\"/bookings/" + reference + "/cancel\""), futureHtml);
		org.junit.jupiter.api.Assertions.assertTrue(futureHtml.contains("method=\"post\""), futureHtml);
		org.junit.jupiter.api.Assertions.assertTrue(futureHtml.contains("Cancel booking"), futureHtml);
		org.junit.jupiter.api.Assertions.assertFalse(
				futureHtml.contains("<a href=\"/bookings/" + reference + "/cancel\""), futureHtml);

		clock.set(LocalDateTime.of(2026, 12, 25, 9, 0));
		String exactStartHtml = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(exactStartHtml.contains("Room A101"), exactStartHtml);
		org.junit.jupiter.api.Assertions.assertTrue(exactStartHtml.contains(reference), exactStartHtml);
		org.junit.jupiter.api.Assertions.assertFalse(exactStartHtml.contains("/cancel\""), exactStartHtml);
		org.junit.jupiter.api.Assertions.assertFalse(exactStartHtml.contains("Cancel booking"), exactStartHtml);

		clock.set(LocalDateTime.of(2026, 12, 25, 9, 30));
		String startedHtml = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(startedHtml.contains("Room A101"), startedHtml);
		org.junit.jupiter.api.Assertions.assertTrue(startedHtml.contains("2026-12-25"), startedHtml);
		org.junit.jupiter.api.Assertions.assertTrue(startedHtml.contains(reference), startedHtml);
		org.junit.jupiter.api.Assertions.assertFalse(startedHtml.contains("/cancel\""), startedHtml);
		org.junit.jupiter.api.Assertions.assertFalse(startedHtml.contains("Cancel booking"), startedHtml);
	}

	@Test
	void pastBookingDirectCancelPostReturnsGenericNotFoundAndKeepsBookingAndOccupancy() throws Exception {
		String location = createBooking(roomA101, "2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		clock.set(LocalDateTime.of(2026, 12, 25, 9, 30));

		String unknownHtml = mvc.perform(get("/bookings/unknown-reference"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		String html = mvc.perform(post(location + "/cancel"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertEquals(unknownHtml, html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Booking not found"), html);
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
		mvc.perform(get(location)).andExpect(status().isOk());
	}

	@Test
	void unknownInvalidAndCancelledReferencesAllGiveTheSameGenericResult() throws Exception {
		String location = createBooking(roomA101, "2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		String reference = referenceFrom(location);

		String unknownGetHtml = mvc.perform(get("/bookings/does-not-exist"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String unknownPostHtml = mvc.perform(post("/bookings/does-not-exist/cancel"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String invalidGetHtml = mvc.perform(get("/bookings/!!!-invalid-reference-!!!"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String invalidPostHtml = mvc.perform(post("/bookings/!!!-invalid-reference-!!!/cancel")
						.param("role", "Staff"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(unknownGetHtml.contains("Booking not found"), unknownGetHtml);
		org.junit.jupiter.api.Assertions.assertEquals(unknownGetHtml, unknownPostHtml);
		org.junit.jupiter.api.Assertions.assertEquals(unknownGetHtml, invalidGetHtml);
		org.junit.jupiter.api.Assertions.assertEquals(unknownGetHtml, invalidPostHtml);

		mvc.perform(post(location + "/cancel"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));

		String cancelledGetHtml = mvc.perform(get(location))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String cancelledPostHtml = mvc.perform(post(location + "/cancel"))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertEquals(unknownGetHtml, cancelledGetHtml);
		org.junit.jupiter.api.Assertions.assertEquals(unknownGetHtml, cancelledPostHtml);
		org.junit.jupiter.api.Assertions.assertFalse(cancelledGetHtml.contains(reference), cancelledGetHtml);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void cancellingOneBookingLeavesAdjacentBookingAndItsOccupancyIntact() throws Exception {
		String firstLocation = createBooking(roomA101, "2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		String secondLocation = createBooking(roomA101, "2026-12-25", "10:00", "10:30", "Grace Hopper", "Staff");
		org.junit.jupiter.api.Assertions.assertEquals(3, occupancyRepository.count());

		mvc.perform(post(firstLocation + "/cancel"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));

		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		java.util.List<LocalTime> occupiedSlots = occupancyRepository.findAll().stream()
				.map(SlotOccupancy::getSlotStart)
				.toList();
		org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of(LocalTime.of(10, 0)), occupiedSlots);
		mvc.perform(get(secondLocation)).andExpect(status().isOk());

		String homeHtml = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		assertSlotState(homeHtml, "Room A101", "09:00", "free");
		assertSlotState(homeHtml, "Room A101", "09:30", "free");
		assertSlotState(homeHtml, "Room A101", "10:00", "occupied");
	}

	@Test
	void noInPlaceEditingEndpointOrControlExists() throws Exception {
		String location = createBooking(roomA101, "2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		String reference = referenceFrom(location);

		String html = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertFalse(html.toLowerCase().contains("edit"), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("/bookings/" + reference + "/edit"), html);

		mvc.perform(post("/bookings/" + reference + "/edit").param("name", "Changed Name"))
				.andExpect(status().isNotFound());

		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals("Ada Lovelace",
				bookingRepository.findByCancellationReference(reference).orElseThrow().getBookerName());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
	}

	@Test
	void serviceCancellationDeletesAllOccupancyRowsAndInvalidatesReference() {
		Booking booking = bookingService.book(roomA101.getId(), LocalDate.of(2026, 12, 25), LocalTime.of(9, 0),
				LocalTime.of(11, 0), "Ada Lovelace", Role.STUDENT);
		org.junit.jupiter.api.Assertions.assertEquals(4, occupancyRepository.count());

		bookingService.cancel(booking.getCancellationReference());

		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertThrows(BookingNotFoundException.class,
				() -> bookingService.cancel(booking.getCancellationReference()));
		org.junit.jupiter.api.Assertions.assertThrows(BookingNotFoundException.class,
				() -> bookingService.cancel("unknown-reference"));
	}

	private static String referenceFrom(String location) {
		return location.substring("/bookings/".length());
	}

	private String createBooking(Room room, String date, String start, String end, String name, String role)
			throws Exception {
		String location = mvc.perform(post("/bookings")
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
		return location;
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
