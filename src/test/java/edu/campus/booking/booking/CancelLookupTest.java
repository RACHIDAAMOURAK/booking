package edu.campus.booking.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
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
@Import(CancelLookupTest.ClockTestConfig.class)
class CancelLookupTest {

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
	private MutableClock clock;

	private Room roomA101;

	@BeforeEach
	void setUp() {
		occupancyRepository.deleteAll();
		bookingRepository.deleteAll();
		roomA101 = roomNamed("Room A101");
		clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));
	}

	@Test
	void homeAvailabilityPageHasCancelLookupFieldThatSubmitsToBookings() throws Exception {
		String html = mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Cancel a booking"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("action=\"/bookings\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("name=\"reference\""), html);
	}

	@Test
	void blankOrMissingReferenceShowsAClearMessageOnTheHomePage() throws Exception {
		String missingHtml = mvc.perform(get("/bookings"))
				.andExpect(status().isOk())
				.andExpect(view().name("availability/index"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Cancellation reference is required."),
				missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Room A101"), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Cancel a booking"), missingHtml);

		for (String blank : java.util.List.of("", "   ")) {
			String html = mvc.perform(get("/bookings").param("reference", blank))
					.andExpect(status().isOk())
					.andExpect(view().name("availability/index"))
					.andReturn()
					.getResponse()
					.getContentAsString();
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("Cancellation reference is required."),
					"'" + blank + "' -> " + html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("role=\"alert\""), html);
		}
	}

	@Test
	void validActiveReferenceFromHomeLookupOpensItsBookingPage() throws Exception {
		String location = createBooking("2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		String reference = location.substring("/bookings/".length());

		mvc.perform(get("/bookings").param("reference", reference))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(location));

		String html = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/show"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("2026-12-25"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("09:00–10:00"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Ada Lovelace"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains(reference), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Cancel booking"), html);
	}

	@Test
	void pastedReferenceWithSurroundingWhitespaceStillOpensItsBookingPage() throws Exception {
		String location = createBooking("2026-12-25", "09:00", "10:00", "Ada Lovelace", "Student");
		String reference = location.substring("/bookings/".length());

		mvc.perform(get("/bookings").param("reference", "  " + reference + "  "))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(location));

		String html = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/show"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains(reference), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Ada Lovelace"), html);
	}

	@Test
	void unknownMalformedAndCancelledLookupsGiveTheSameGenericNotFoundResult() throws Exception {
		String location = createBooking("2026-12-25", "09:00", "09:30", "Ada Lovelace", "Student");
		String reference = location.substring("/bookings/".length());

		String unknownHtml = mvc.perform(get("/bookings").param("reference", "does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("booking/not-found"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String malformedHtml = mvc.perform(get("/bookings").param("reference", "!!! not / a ! valid ? reference !!!"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("booking/not-found"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(unknownHtml.contains("Booking not found"), unknownHtml);
		org.junit.jupiter.api.Assertions.assertEquals(unknownHtml, malformedHtml);

		mvc.perform(post(location + "/cancel")).andExpect(status().is3xxRedirection());

		String cancelledHtml = mvc.perform(get("/bookings").param("reference", reference))
				.andExpect(status().isNotFound())
				.andExpect(view().name("booking/not-found"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertEquals(unknownHtml, cancelledHtml);
		org.junit.jupiter.api.Assertions.assertFalse(cancelledHtml.contains("Ada Lovelace"), cancelledHtml);
	}

	@Test
	void pastBookingRemainsStoredAndViewableFromLookupWhilePastOccupiedSlotsShowUnavailable() throws Exception {
		String location = createBooking("2026-12-24", "09:00", "10:00", "Ada Lovelace", "Student");
		String reference = location.substring("/bookings/".length());
		clock.set(LocalDateTime.of(2026, 12, 24, 10, 0));

		mvc.perform(get("/bookings").param("reference", reference))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(location));

		String bookingHtml = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/show"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(bookingHtml.contains("Room A101"), bookingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(bookingHtml.contains("2026-12-24"), bookingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(bookingHtml.contains("09:00–10:00"), bookingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(bookingHtml.contains("Ada Lovelace"), bookingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(bookingHtml.contains(reference), bookingHtml);
		org.junit.jupiter.api.Assertions.assertFalse(bookingHtml.contains("/cancel\""), bookingHtml);
		org.junit.jupiter.api.Assertions.assertFalse(bookingHtml.contains("Cancel booking"), bookingHtml);
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());

		String homeHtml = mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(
				homeHtml.contains("data-room=\"Room A101\" data-slot=\"09:00\" data-state=\"unavailable\""),
				homeHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				homeHtml.contains("data-room=\"Room A101\" data-slot=\"09:30\" data-state=\"unavailable\""),
				homeHtml);
		org.junit.jupiter.api.Assertions.assertFalse(homeHtml.contains("Ada Lovelace"), homeHtml);
		org.junit.jupiter.api.Assertions.assertFalse(homeHtml.contains(reference), homeHtml);
		org.junit.jupiter.api.Assertions.assertFalse(homeHtml.contains("/cancel\""), homeHtml);
	}

	private String createBooking(String date, String start, String end, String name, String role) throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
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
