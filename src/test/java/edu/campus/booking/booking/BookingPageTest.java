package edu.campus.booking.booking;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingPageTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private RoomRepository roomRepository;

	private Room standardRoom;
	private Room staffOnlyRoom;

	@BeforeEach
	void setUp() {
		bookingRepository.deleteAll();
		standardRoom = roomRepository.findAll().stream()
				.filter(room -> !room.isStaffOnly())
				.findFirst()
				.orElseThrow();
		staffOnlyRoom = roomRepository.findAll().stream()
				.filter(Room::isStaffOnly)
				.findFirst()
				.orElseThrow();
	}

	@Test
	void bookingPageShowsFormWithRooms() throws Exception {
		mvc.perform(get("/bookings/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(model().attributeExists("form", "rooms"))
				.andExpect(content().string(containsString("Book a room")))
				.andExpect(content().string(containsString(standardRoom.getName())))
				.andExpect(content().string(containsString(staffOnlyRoom.getName())));
	}

	@Test
	void homeRedirectsToBookingPage() throws Exception {
		mvc.perform(get("/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/bookings/new"));
	}

	@Test
	void validBookingIsSavedAndConfirmationIsShown() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);

		MvcResult result = mvc.perform(post("/bookings")
				.param("bookerName", "Ada Lovelace")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "09:00")
				.param("endTime", "10:30"))
				.andExpect(status().is3xxRedirection())
				.andReturn();

		String redirect = result.getResponse().getRedirectedUrl();
		assertNotNull(redirect);
		assertTrue(redirect.startsWith("/bookings/"));

		List<Booking> bookings = bookingRepository.findAll();
		assertEquals(1, bookings.size());
		Booking booking = bookings.get(0);
		assertEquals("Ada Lovelace", booking.getBookerName());
		assertEquals(BookerRole.STUDENT, booking.getBookerRole());
		assertEquals(standardRoom.getId(), booking.getRoom().getId());
		assertEquals(date, booking.getDate());
		assertEquals(LocalTime.of(9, 0), booking.getStartTime());
		assertEquals(LocalTime.of(10, 30), booking.getEndTime());

		mvc.perform(get(redirect))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/confirmation"))
				.andExpect(content().string(containsString("Booking confirmed")))
				.andExpect(content().string(containsString("Ada Lovelace")))
				.andExpect(content().string(containsString(standardRoom.getName())));
	}

	@Test
	void overlappingBookingIsRejected() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);
		book(standardRoom, "Ada Lovelace", "STUDENT", date, "09:00", "10:30");

		mvc.perform(post("/bookings")
				.param("bookerName", "Grace Hopper")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "10:00")
				.param("endTime", "11:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(content().string(containsString("already booked")));

		assertEquals(1, bookingRepository.count());
	}

	@Test
	void adjacentBookingInSameRoomIsAllowed() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);
		book(standardRoom, "Ada Lovelace", "STUDENT", date, "09:00", "10:30");

		mvc.perform(post("/bookings")
				.param("bookerName", "Grace Hopper")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "10:30")
				.param("endTime", "11:30"))
				.andExpect(status().is3xxRedirection());

		assertEquals(2, bookingRepository.count());
	}

	@Test
	void studentCannotBookStaffOnlyRoom() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);

		mvc.perform(post("/bookings")
				.param("bookerName", "Ada Lovelace")
				.param("bookerRole", "STUDENT")
				.param("roomId", staffOnlyRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "09:00")
				.param("endTime", "10:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(content().string(containsString("staff only")));

		assertEquals(0, bookingRepository.count());
	}

	@Test
	void staffCanBookStaffOnlyRoom() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);

		mvc.perform(post("/bookings")
				.param("bookerName", "Alan Turing")
				.param("bookerRole", "STAFF")
				.param("roomId", staffOnlyRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "09:00")
				.param("endTime", "10:00"))
				.andExpect(status().is3xxRedirection());

		assertEquals(1, bookingRepository.count());
	}

	@Test
	void bookingEndingBeforeStartIsRejected() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);

		mvc.perform(post("/bookings")
				.param("bookerName", "Ada Lovelace")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "10:00")
				.param("endTime", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(content().string(containsString("after the start time")));

		assertEquals(0, bookingRepository.count());
	}

	@Test
	void blankBookerNameIsRejected() throws Exception {
		LocalDate date = LocalDate.now().plusDays(1);

		mvc.perform(post("/bookings")
				.param("bookerName", " ")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "09:00")
				.param("endTime", "10:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(content().string(containsString("enter your name")));

		assertEquals(0, bookingRepository.count());
	}

	@Test
	void pastDateIsRejected() throws Exception {
		LocalDate date = LocalDate.now().minusDays(1);

		mvc.perform(post("/bookings")
				.param("bookerName", "Ada Lovelace")
				.param("bookerRole", "STUDENT")
				.param("roomId", standardRoom.getId().toString())
				.param("date", date.toString())
				.param("startTime", "09:00")
				.param("endTime", "10:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("bookings/new"))
				.andExpect(content().string(containsString("today or a future date")));

		assertEquals(0, bookingRepository.count());
	}

	private void book(Room room, String bookerName, String role, LocalDate date, String startTime, String endTime)
			throws Exception {
		mvc.perform(post("/bookings")
				.param("bookerName", bookerName)
				.param("bookerRole", role)
				.param("roomId", room.getId().toString())
				.param("date", date.toString())
				.param("startTime", startTime)
				.param("endTime", endTime))
				.andExpect(status().is3xxRedirection());
	}

}
