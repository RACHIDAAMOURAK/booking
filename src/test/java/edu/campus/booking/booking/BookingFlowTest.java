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
	void bookingFormOffersEndSlotsUpToEightConsecutiveSlots() throws Exception {
		String html = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertEquals(
				List.of("09:30", "10:00", "10:30", "11:00", "11:30", "12:00", "12:30", "13:00"),
				endOptions(html));
	}

	@Test
	void bookingFormOffersNoEndChoicesForPastOrOutOfHorizonDates() throws Exception {
		String pastTodayHtml = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-24")
						.param("start", "08:30"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertEquals(List.of(), endOptions(pastTodayHtml));

		String nowTodayHtml = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-24")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertEquals(
				List.of("09:30", "10:00", "10:30", "11:00", "11:30", "12:00", "12:30", "13:00"),
				endOptions(nowTodayHtml));

		String beyondHorizonHtml = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2027-03-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertEquals(List.of(), endOptions(beyondHorizonHtml));
	}

	@Test
	void bookingFormEndChoicesStopAtOccupiedSlotAndBookableWindow() throws Exception {
		LocalDate date = LocalDate.of(2026, 12, 25);
		occupancyRepository.save(new SlotOccupancy(roomA101, date, LocalTime.of(10, 0)));

		String occupiedHtml = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", date.toString())
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertEquals(List.of("09:30", "10:00"), endOptions(occupiedHtml));

		String windowHtml = mvc.perform(get("/bookings/new")
						.param("room", roomB202.getId().toString())
						.param("date", date.toString())
						.param("start", "19:00"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertEquals(List.of("19:30", "20:00"), endOptions(windowHtml));
	}

	@Test
	void bookingFormShowsStaffOnlyNoticeForStaffOnlyRoomBeforeSubmit() throws Exception {
		String staffOnlyHtml = mvc.perform(get("/bookings/new")
						.param("room", roomC300.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(staffOnlyHtml.contains("Room C300"), staffOnlyHtml);
		org.junit.jupiter.api.Assertions.assertTrue(staffOnlyHtml.contains("Staff only"), staffOnlyHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				staffOnlyHtml.indexOf("Staff only") < staffOnlyHtml.indexOf("<form"), staffOnlyHtml);

		String ordinaryHtml = mvc.perform(get("/bookings/new")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertFalse(ordinaryHtml.contains("Staff only"), ordinaryHtml);
	}

	@Test
	void studentBookingStaffOnlyRoomIsRejectedWithRoomNameAndLeavesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings")
						.param("room", roomC300.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room C300 is staff only"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Staff only"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"10:00\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""), html);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void staffCanBookBothOrdinaryAndStaffOnlyRooms() throws Exception {
		String staffOnlyLocation = mvc.perform(post("/bookings")
						.param("room", roomC300.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location");

		Booking staffOnlyBooking = bookingRepository
				.findByCancellationReference(referenceFrom(staffOnlyLocation))
				.orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(roomC300.getId(), staffOnlyBooking.getRoom().getId());
		org.junit.jupiter.api.Assertions.assertEquals(Role.STAFF, staffOnlyBooking.getRole());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());

		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().is3xxRedirection());

		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(3, occupancyRepository.count());
	}

	@Test
	void validSubmissionCreatesOneSlotBookingAndOccupancyAndRedirectsToBookingPage() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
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
	void multiSlotBookingWritesOneOccupancyPerSlotAndShowsFullRange() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "11:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location");

		String reference = referenceFrom(location);
		Booking booking = bookingRepository.findByCancellationReference(reference).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(9, 0), booking.getStartTime());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(11, 0), booking.getEndTime());

		List<LocalTime> occupiedSlots = occupancyRepository.findAll().stream()
				.map(SlotOccupancy::getSlotStart)
				.sorted()
				.toList();
		org.junit.jupiter.api.Assertions.assertEquals(
				List.of(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30)),
				occupiedSlots);

		String html = mvc.perform(get(location))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("09:00–11:00"), html);
	}

	@Test
	void eightSlotBookingAtHorizonBoundarySucceedsWithEightOccupancyRows() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2027-03-24")
						.param("start", "09:00")
						.param("end", "13:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection())
				.andReturn()
				.getResponse()
				.getHeader("Location");

		Booking booking = bookingRepository.findByCancellationReference(referenceFrom(location)).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2027, 3, 24), booking.getBookingDate());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(9, 0), booking.getStartTime());
		org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(13, 0), booking.getEndTime());

		List<LocalTime> occupiedSlots = occupancyRepository.findAll().stream()
				.map(SlotOccupancy::getSlotStart)
				.sorted()
				.toList();
		org.junit.jupiter.api.Assertions.assertEquals(List.of(
				LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30),
				LocalTime.of(11, 0), LocalTime.of(11, 30), LocalTime.of(12, 0), LocalTime.of(12, 30)),
				occupiedSlots);
	}

	@Test
	void availabilityMarksEveryCoveredSlotOccupiedAndNotClickable() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "11:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(get("/").param("date", "2026-12-25"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertSlotState(html, "Room A101", "09:00", "occupied");
		assertSlotState(html, "Room A101", "09:30", "occupied");
		assertSlotState(html, "Room A101", "10:00", "occupied");
		assertSlotState(html, "Room A101", "10:30", "occupied");
		assertSlotState(html, "Room A101", "11:00", "free");
		assertSlotState(html, "Room B202", "09:30", "free");
	}

	@Test
	void adjacentBookingsInTheSameRoomBothSucceed() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "10:00")
						.param("end", "10:30")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().is3xxRedirection());

		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		List<LocalTime> occupiedSlots = occupancyRepository.findAll().stream()
				.map(SlotOccupancy::getSlotStart)
				.sorted()
				.toList();
		org.junit.jupiter.api.Assertions.assertEquals(
				List.of(LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0)), occupiedSlots);
	}

	@Test
	void conflictOnLaterSlotRollsBackTheWholeBookingAndRegeneratesChoices() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:30")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:30")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("This room is already booked during that time."));
		org.junit.jupiter.api.Assertions.assertEquals(List.of("09:30"), endOptions(html));
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals("Ada Lovelace", bookingRepository.findAll().getFirst().getBookerName());
		List<LocalTime> occupiedSlots = occupancyRepository.findAll().stream()
				.map(SlotOccupancy::getSlotStart)
				.toList();
		org.junit.jupiter.api.Assertions.assertEquals(List.of(LocalTime.of(9, 30)), occupiedSlots);
	}

	@Test
	void missingEndSlotIsRejectedOnTheFormAndCreatesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("End Slot is required."), html);
		org.junit.jupiter.api.Assertions.assertTrue(endFieldError(html).contains("End Slot is required."), html);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void blankBookerNameIsRejectedOnTheFormWithFieldErrorAndCreatesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "   ")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Booker name is required."), html);
		org.junit.jupiter.api.Assertions.assertTrue(fieldHtml(html, "name").contains("Booker name is required."), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"10:00\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Staff\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void overlongBookerNameIsRejectedWhileExactlyOneHundredCharactersIsAllowed() throws Exception {
		String tooLong = "A".repeat(101);
		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "  " + tooLong + "  ")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Booker name must be at most 100 characters."), html);
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(html, "name").contains("Booker name must be at most 100 characters."), html);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());

		String exactlyHundred = "B".repeat(100);
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "  " + exactlyHundred + "  ")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());
		Booking booking = bookingRepository.findAll().getFirst();
		org.junit.jupiter.api.Assertions.assertEquals(exactlyHundred, booking.getBookerName());
		org.junit.jupiter.api.Assertions.assertEquals(1, occupancyRepository.count());
	}

	@Test
	void missingOrInvalidRoleIsRejectedOnTheFormWithFieldErrorAndPreservesInputs() throws Exception {
		for (String invalidRole : List.of("Manager", "Admin")) {
			String html = mvc.perform(post("/bookings")
							.param("room", roomA101.getId().toString())
							.param("date", "2026-12-25")
							.param("start", "09:00")
							.param("end", "10:00")
							.param("name", "Ada Lovelace")
							.param("role", invalidRole))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			org.junit.jupiter.api.Assertions.assertTrue(html.contains("Role must be Student or Staff."), html);
			org.junit.jupiter.api.Assertions.assertTrue(
					fieldHtml(html, "role").contains("Role must be Student or Staff."), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"10:00\" selected=\"selected\""), html);
			org.junit.jupiter.api.Assertions.assertEquals(List.of("09:30", "10:00", "10:30", "11:00", "11:30",
					"12:00", "12:30", "13:00"), endOptions(html));
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());

		for (String blankRole : List.of("", "   ")) {
			String blankRoleHtml = mvc.perform(post("/bookings")
							.param("room", roomA101.getId().toString())
							.param("date", "2026-12-25")
							.param("start", "09:00")
							.param("end", "10:00")
							.param("name", "Ada Lovelace")
							.param("role", blankRole))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			org.junit.jupiter.api.Assertions.assertTrue(blankRoleHtml.contains("Role is required."), blankRoleHtml);
			org.junit.jupiter.api.Assertions.assertTrue(
					fieldHtml(blankRoleHtml, "role").contains("Role is required."), blankRoleHtml);
		}

		String missingRoleHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(missingRoleHtml.contains("Role is required."), missingRoleHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(missingRoleHtml, "role").contains("Role is required."), missingRoleHtml);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void bookingLongerThanEightSlotsIsRejectedAndCreatesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "13:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("8 Slots"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""));
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void bookingShorterThanOneSlotIsRejectedAndCreatesNoRows() throws Exception {
		for (String end : List.of("09:00", "09:15")) {
			String html = mvc.perform(post("/bookings")
							.param("room", roomA101.getId().toString())
							.param("date", "2026-12-25")
							.param("start", "09:00")
							.param("end", end)
							.param("name", "Ada Lovelace")
							.param("role", "Student"))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			org.junit.jupiter.api.Assertions.assertTrue(html.contains("at least 1 Slot"), end + " -> " + html);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void nonConsecutiveEndChoiceIsRejectedAndCreatesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:15")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(html.contains("30-minute"), html);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void endBeforeStartMidnightAndMultipleDatesAreRejectedAndCreateNoRows() throws Exception {
		expectRejected(roomA101, "2026-12-25", "09:00", "08:30", null, "after start Slot");
		expectRejected(roomA101, "2026-12-25", "19:30", "01:00", null, "midnight");
		expectRejected(roomA101, "2026-12-25", "09:00", "2026-12-26T09:30", null, "single date");
		expectRejected(roomA101, "2026-12-25", "09:00", "09:30", "2026-12-26", "single date");
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void pastSlotTodayIsRejectedAndStartSlotExactlyNowIsAllowed() throws Exception {
		expectRejected(roomA101, "2026-12-24", "08:30", "09:00", null, "Past Slots cannot be booked.");
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());

		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-24")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(1, occupancyRepository.count());
	}

	@Test
	void endSlotOutsideBookableWindowOrBookingHorizonIsRejectedAndCreatesNoRows() throws Exception {
		expectRejected(roomA101, "2026-12-25", "07:30", "08:00", null, "Bookable window");
		expectRejected(roomA101, "2026-12-25", "19:30", "20:30", null, "Bookable window");
		expectRejected(roomA101, "2027-03-25", "09:00", "09:30", null,
				"Date must be between 2026-12-24 and 2027-03-24.");
		expectRejected(roomA101, "2026-12-23", "09:00", "09:30", null,
				"Date must be between 2026-12-24 and 2027-03-24.");
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void missingOrMalformedRoomIsRejectedWithClearMessageAndPreservesInputs() throws Exception {
		String missingHtml = mvc.perform(post("/bookings")
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Room is required."), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Ada Lovelace\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"2026-12-25\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"09:00\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Staff\" selected=\"selected\""),
				missingHtml);

		for (String invalidRoom : List.of("", "abc", "999999")) {
			String html = mvc.perform(post("/bookings")
							.param("room", invalidRoom)
							.param("date", "2026-12-25")
							.param("start", "09:00")
							.param("end", "10:00")
							.param("name", "Ada Lovelace")
							.param("role", "Staff"))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			String expected = invalidRoom.isEmpty() ? "Room is required." : "Invalid Room.";
			org.junit.jupiter.api.Assertions.assertTrue(html.contains(expected), invalidRoom + " -> " + html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Staff\" selected=\"selected\""), html);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void missingOrMalformedDateIsRejectedWithClearMessageAndPreservesInputs() throws Exception {
		String missingHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Date is required."), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Room A101"), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"09:00\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Ada Lovelace\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Staff\" selected=\"selected\""),
				missingHtml);

		for (String date : List.of("", "not-a-date", "2026-13-40")) {
			String html = mvc.perform(post("/bookings")
							.param("room", roomA101.getId().toString())
							.param("date", date)
							.param("start", "09:00")
							.param("end", "10:00")
							.param("name", "Ada Lovelace")
							.param("role", "Staff"))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			String expected = date.isEmpty() ? "Date is required." : "Invalid date.";
			org.junit.jupiter.api.Assertions.assertTrue(html.contains(expected), date + " -> " + html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"" + date + "\""), html);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void missingOrMalformedStartSlotIsRejectedWithClearMessageAndPreservesInputs() throws Exception {
		String missingHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Start Slot is required."), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("Room A101"), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"2026-12-25\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Ada Lovelace\""), missingHtml);
		org.junit.jupiter.api.Assertions.assertTrue(missingHtml.contains("value=\"Staff\" selected=\"selected\""),
				missingHtml);

		for (String start : List.of("", "not-a-time", "25:00")) {
			String html = mvc.perform(post("/bookings")
							.param("room", roomA101.getId().toString())
							.param("date", "2026-12-25")
							.param("start", start)
							.param("end", "10:00")
							.param("name", "Ada Lovelace")
							.param("role", "Staff"))
					.andExpect(status().isOk())
					.andExpect(view().name("booking/form"))
					.andReturn()
					.getResponse()
					.getContentAsString();

			String expected = start.isEmpty() ? "Start Slot is required." : "Invalid start Slot.";
			org.junit.jupiter.api.Assertions.assertTrue(html.contains(expected), start + " -> " + html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""), html);
			org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Ada Lovelace\""), html);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void malformedEndSlotOrEndDateIsRejectedAndRegeneratesUsableEndChoices() throws Exception {
		String invalidEndHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "not-a-time")
						.param("name", "Ada Lovelace")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(invalidEndHtml.contains("Invalid end Slot."), invalidEndHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(invalidEndHtml, "end").contains("Invalid end Slot."), invalidEndHtml);
		org.junit.jupiter.api.Assertions.assertTrue(invalidEndHtml.contains("value=\"Ada Lovelace\""),
				invalidEndHtml);
		org.junit.jupiter.api.Assertions.assertTrue(invalidEndHtml.contains("value=\"Staff\" selected=\"selected\""),
				invalidEndHtml);
		org.junit.jupiter.api.Assertions.assertEquals(
				List.of("09:30", "10:00", "10:30", "11:00", "11:30", "12:00", "12:30", "13:00"),
				endOptions(invalidEndHtml));
		org.junit.jupiter.api.Assertions.assertTrue(
				invalidEndHtml.contains("value=\"09:30\" selected=\"selected\""), invalidEndHtml);

		String invalidEndDateHtml = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("endDate", "not-a-date")
						.param("name", "Ada Lovelace")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(invalidEndDateHtml.contains("Invalid end date."),
				invalidEndDateHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(invalidEndDateHtml, "end").contains("Invalid end date."), invalidEndDateHtml);
		org.junit.jupiter.api.Assertions.assertTrue(
				invalidEndDateHtml.contains("value=\"10:00\" selected=\"selected\""), invalidEndDateHtml);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void completelyEmptySubmissionReturnsTheFormWithAllFieldErrorsAndCreatesNoRows() throws Exception {
		String html = mvc.perform(post("/bookings"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		for (String message : List.of("Room is required.", "Date is required.", "Start Slot is required.",
				"End Slot is required.", "Booker name is required.", "Role is required.")) {
			org.junit.jupiter.api.Assertions.assertTrue(html.contains(message), message + " -> " + html);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void malformedBookingFormGetParametersShowClearMessagesInsteadOfServerErrors() throws Exception {
		String html = mvc.perform(get("/bookings/new")
						.param("room", "999999")
						.param("date", "2026-12-25")
						.param("start", "09:00"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Invalid Room."), html);

		String nonNumericRoomHtml = mvc.perform(get("/bookings/new")
						.param("room", "abc")
						.param("date", "not-a-date")
						.param("start", "not-a-time"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(nonNumericRoomHtml.contains("Invalid Room."), nonNumericRoomHtml);
		org.junit.jupiter.api.Assertions.assertTrue(nonNumericRoomHtml.contains("Invalid date."), nonNumericRoomHtml);
		org.junit.jupiter.api.Assertions.assertTrue(nonNumericRoomHtml.contains("Invalid start Slot."),
				nonNumericRoomHtml);
	}

	@Test
	void serviceValidationErrorsAppearInTheSummaryAndAtTheRelevantField() throws Exception {
		String dateHtml = expectRejected(roomA101, "2027-03-25", "09:00", "09:30", null,
				"Date must be between 2026-12-24 and 2027-03-24.");
		org.junit.jupiter.api.Assertions.assertTrue(
				summaryFieldHtml(dateHtml, "Date").contains("Date must be between 2026-12-24 and 2027-03-24."),
				dateHtml);

		String pastStartHtml = expectRejected(roomA101, "2026-12-24", "08:30", "09:00", null,
				"Past Slots cannot be booked.");
		org.junit.jupiter.api.Assertions.assertTrue(
				summaryFieldHtml(pastStartHtml, "Start slot").contains("Past Slots cannot be booked."),
				pastStartHtml);

		String staffOnlyHtml = mvc.perform(post("/bookings")
						.param("room", roomC300.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:00")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(staffOnlyHtml, "role").contains("Room C300 is staff only."), staffOnlyHtml);
		org.junit.jupiter.api.Assertions.assertEquals(0, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, occupancyRepository.count());
	}

	@Test
	void conflictRegeneratesEndChoicesSelectsValidFirstChoiceAndLetsBookerRetry() throws Exception {
		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "10:00")
						.param("end", "10:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "10:30")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(
				html.contains("This room is already booked during that time."), html);
		org.junit.jupiter.api.Assertions.assertTrue(
				fieldHtml(html, "end").contains("This room is already booked during that time."), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("Room A101"), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"2026-12-25\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:00\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Grace Hopper\""), html);
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"Staff\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertEquals(List.of("09:30", "10:00"), endOptions(html));
		org.junit.jupiter.api.Assertions.assertTrue(html.contains("value=\"09:30\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertFalse(html.contains("value=\"10:30\" selected=\"selected\""), html);
		org.junit.jupiter.api.Assertions.assertEquals(1, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(1, occupancyRepository.count());

		mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
						.param("name", "Grace Hopper")
						.param("role", "Staff"))
				.andExpect(status().is3xxRedirection());

		org.junit.jupiter.api.Assertions.assertEquals(2, bookingRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(2, occupancyRepository.count());
	}

	@Test
	void bookingPageShowsAllDetailsReferenceAndWarningToKeepIt() throws Exception {
		String location = mvc.perform(post("/bookings")
						.param("room", roomB202.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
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
						.param("end", "09:30")
						.param("name", "Ada Lovelace")
						.param("role", "Student"))
				.andExpect(status().is3xxRedirection());

		String html = mvc.perform(post("/bookings")
						.param("room", roomA101.getId().toString())
						.param("date", "2026-12-25")
						.param("start", "09:00")
						.param("end", "09:30")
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
						.param("end", "09:30")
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
						.param("end", "09:30")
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
						.param("end", "09:30")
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

	private String expectRejected(Room room, String date, String start, String end, String endDate,
			String expectedMessage) throws Exception {
		org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request = post("/bookings")
				.param("room", room.getId().toString())
				.param("date", date)
				.param("start", start)
				.param("end", end)
				.param("name", "Ada Lovelace")
				.param("role", "Student");
		if (endDate != null) {
			request.param("endDate", endDate);
		}
		String html = mvc.perform(request)
				.andExpect(status().isOk())
				.andExpect(view().name("booking/form"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		org.junit.jupiter.api.Assertions.assertTrue(html.contains(expectedMessage), expectedMessage + " -> " + html);
		return html;
	}

	private static String endFieldError(String html) {
		return fieldHtml(html, "end");
	}

	private static String fieldHtml(String html, String fieldId) {
		java.util.regex.Matcher field = java.util.regex.Pattern
				.compile("<div class=\"field\">\\s*<label for=\"" + fieldId + "\">.*?</div>",
						java.util.regex.Pattern.DOTALL)
				.matcher(html);
		org.junit.jupiter.api.Assertions.assertTrue(field.find(), fieldId + " field missing");
		return field.group();
	}

	private static String summaryFieldHtml(String html, String label) {
		java.util.regex.Matcher field = java.util.regex.Pattern
				.compile("<div>\\s*<dt>" + java.util.regex.Pattern.quote(label) + "</dt>.*?</div>",
						java.util.regex.Pattern.DOTALL)
				.matcher(html);
		org.junit.jupiter.api.Assertions.assertTrue(field.find(), label + " summary field missing");
		return field.group();
	}

	private static List<String> endOptions(String html) {
		java.util.regex.Matcher select = java.util.regex.Pattern
				.compile("<select[^>]*name=\"end\"[^>]*>(.*?)</select>", java.util.regex.Pattern.DOTALL)
				.matcher(html);
		org.junit.jupiter.api.Assertions.assertTrue(select.find(), "end select missing");
		java.util.regex.Matcher option = java.util.regex.Pattern.compile("<option[^>]*value=\"([^\"]+)\"[^>]*>")
				.matcher(select.group(1));
		List<String> options = new java.util.ArrayList<>();
		while (option.find()) {
			options.add(option.group(1));
		}
		return options;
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
