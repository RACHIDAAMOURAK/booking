package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;

import edu.campus.booking.BookingApplication;
import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import edu.campus.testsupport.FixedClockConfiguration;

class PersistenceRestartTest {

	@Test
	void bookingOccupancyAndCancellationReferenceSurviveRestart(@TempDir Path dataDir) {
		LocalDate date = LocalDate.of(2026, 12, 25);
		String reference;
		Long roomId;
		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			Room roomA101 = roomNamed(context, "Room A101");
			roomId = roomA101.getId();
			Booking booking = context.getBean(BookingService.class).book(roomId, date, LocalTime.of(10, 0),
					LocalTime.of(11, 0), "Ada Lovelace", Role.STUDENT);
			reference = booking.getCancellationReference();
		}

		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			BookingRepository bookingRepository = context.getBean(BookingRepository.class);
			Booking reloaded = bookingRepository.findByCancellationReference(reference).orElseThrow();
			assertEquals(roomId, reloaded.getRoom().getId());
			assertEquals("Room A101", reloaded.getRoom().getName());
			assertEquals(date, reloaded.getBookingDate());
			assertEquals(LocalTime.of(10, 0), reloaded.getStartTime());
			assertEquals(LocalTime.of(11, 0), reloaded.getEndTime());
			assertEquals("Ada Lovelace", reloaded.getBookerName());
			assertEquals(Role.STUDENT, reloaded.getRole());
			assertEquals(reference, reloaded.getCancellationReference());

			List<SlotOccupancy> occupancies = context.getBean(SlotOccupancyRepository.class)
					.findByBookingDate(date);
			assertEquals(2, occupancies.size());
			assertEquals(List.of(LocalTime.of(10, 0), LocalTime.of(10, 30)),
					occupancies.stream().map(SlotOccupancy::getSlotStart).sorted().toList());

			ExtendedModelMap model = new ExtendedModelMap();
			MockHttpServletResponse response = new MockHttpServletResponse();
			String viewName = context.getBean(BookingController.class).show(reference, model, response);
			assertEquals("booking/show", viewName);
			assertEquals(200, response.getStatus());
			Booking shown = (Booking) model.getAttribute("booking");
			assertEquals(reference, shown.getCancellationReference());
			assertEquals(Boolean.TRUE, model.getAttribute("cancellable"));

			context.getBean(BookingService.class).cancel(reference);

			assertTrue(bookingRepository.findByCancellationReference(reference).isEmpty());
			assertTrue(context.getBean(SlotOccupancyRepository.class).findByBookingDate(date).isEmpty());
		}
	}

	@Test
	void preExistingUpcomingStudentBookingsAboveCapAreGrandfatheredAcrossRestart(@TempDir Path dataDir) {
		LocalDate date = LocalDate.of(2026, 12, 25);
		List<String> references = List.of("legacy-reference-1", "legacy-reference-2", "legacy-reference-3");
		Long roomId;
		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			roomId = roomNamed(context, "Room A101").getId();
			JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
			for (int index = 0; index < references.size(); index++) {
				LocalTime start = LocalTime.of(9 + index, 0);
				jdbc.update("insert into booking (room_id, booking_date, start_time, end_time, booker_name, role, "
						+ "cancellation_reference) values (?, ?, ?, ?, ?, ?, ?)",
						roomId, date, start, start.plusMinutes(30), "Ada Lovelace", "STUDENT",
						references.get(index));
				jdbc.update("insert into slot_occupancy (room_id, booking_date, slot_start) values (?, ?, ?)",
						roomId, date, start);
			}
		}

		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			BookingRepository bookingRepository = context.getBean(BookingRepository.class);
			SlotOccupancyRepository occupancyRepository = context.getBean(SlotOccupancyRepository.class);
			BookingService bookingService = context.getBean(BookingService.class);
			BookingController controller = context.getBean(BookingController.class);

			assertEquals(3, bookingRepository.count());
			assertEquals(3, occupancyRepository.count());
			for (String reference : references) {
				assertEquals(reference,
						bookingRepository.findByCancellationReference(reference).orElseThrow()
								.getCancellationReference());
				ExtendedModelMap model = new ExtendedModelMap();
				MockHttpServletResponse response = new MockHttpServletResponse();
				assertEquals("booking/show", controller.show(reference, model, response));
				assertEquals(200, response.getStatus());
			}

			BookingValidationException capRejection = assertThrows(BookingValidationException.class,
					() -> bookingService.book(roomId, date, LocalTime.of(13, 0), LocalTime.of(13, 30),
							"Ada Lovelace", Role.STUDENT));
			assertEquals("A Student cannot have more than 2 upcoming bookings", capRejection.getMessage());
			assertEquals(3, bookingRepository.count());
			assertEquals(3, occupancyRepository.count());

			bookingService.cancel(references.get(0));
			assertEquals(2, bookingRepository.count());
			assertEquals(2, occupancyRepository.count());
			assertThrows(BookingValidationException.class,
					() -> bookingService.book(roomId, date, LocalTime.of(13, 0), LocalTime.of(13, 30),
							"Ada Lovelace", Role.STUDENT));

			bookingService.cancel(references.get(1));
			assertEquals(1, bookingRepository.count());
			assertEquals(1, occupancyRepository.count());
			Booking created = bookingService.book(roomId, date, LocalTime.of(13, 0), LocalTime.of(13, 30),
					"Ada Lovelace", Role.STUDENT);
			assertNotNull(created.getCancellationReference());
			assertEquals(2, bookingRepository.count());
			assertEquals(2, occupancyRepository.count());

			Booking remaining = bookingRepository.findByCancellationReference(references.get(2)).orElseThrow();
			assertEquals(references.get(2), remaining.getCancellationReference());
			assertEquals("Ada Lovelace", remaining.getBookerName());
		}
	}

	@Test
	void restartingPreservesSeededRoomsWithoutDuplicatesOrOverwrites(@TempDir Path dataDir) {
		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			assertSeededRooms(context);
		}
		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			assertSeededRooms(context);
		}
	}

	@Test
	void seedingDoesNotOverwriteRoomsInAnAlreadyPopulatedTable(@TempDir Path dataDir) {
		Long roomB202Id;
		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			Room roomB202 = roomNamed(context, "Room B202");
			roomB202Id = roomB202.getId();
			context.getBean(JdbcTemplate.class).update(
					"update room set capacity = ?, staff_only = ? where id = ?", 99, true, roomB202Id);
		}

		try (ConfigurableApplicationContext context = startApp(dataDir)) {
			List<Room> rooms = sortedRooms(context);
			assertEquals(3, rooms.size());
			Room roomB202 = roomNamed(context, "Room B202");
			assertEquals(roomB202Id, roomB202.getId());
			assertEquals(99, roomB202.getCapacity());
			assertTrue(roomB202.isStaffOnly());
			assertRoom(rooms.get(0), "Room A101", 12, false);
			assertRoom(rooms.get(2), "Room C300", 60, true);
		}
	}

	private ConfigurableApplicationContext startApp(Path dataDir) {
		String dbPath = dataDir.resolve("booking").toAbsolutePath().toString().replace('\\', '/');
		String datasourceUrl = "jdbc:h2:file:" + dbPath + ";DB_CLOSE_ON_EXIT=FALSE";
		String productionConfig = Path.of("src/main/resources/application.properties")
				.toAbsolutePath()
				.toUri()
				.toString();
		return new SpringApplicationBuilder(BookingApplication.class, FixedClockConfiguration.class)
				.web(WebApplicationType.NONE)
				.run("--spring.config.location=" + productionConfig,
						"--spring.datasource.url=" + datasourceUrl,
						"--spring.datasource.driver-class-name=org.h2.Driver",
						"--spring.datasource.username=sa",
						"--spring.datasource.password=",
						"--spring.main.banner-mode=off",
						"--logging.level.root=WARN");
	}

	private void assertSeededRooms(ConfigurableApplicationContext context) {
		List<Room> rooms = sortedRooms(context);
		assertEquals(3, rooms.size());
		assertRoom(rooms.get(0), "Room A101", 12, false);
		assertRoom(rooms.get(1), "Room B202", 24, false);
		assertRoom(rooms.get(2), "Room C300", 60, true);
	}

	private List<Room> sortedRooms(ConfigurableApplicationContext context) {
		return context.getBean(RoomRepository.class).findAll().stream()
				.sorted(Comparator.comparing(Room::getName))
				.toList();
	}

	private Room roomNamed(ConfigurableApplicationContext context, String name) {
		return context.getBean(RoomRepository.class).findAll().stream()
				.filter(room -> room.getName().equals(name))
				.findFirst()
				.orElseThrow();
	}

	private void assertRoom(Room room, String name, int capacity, boolean staffOnly) {
		assertEquals(name, room.getName());
		assertEquals(capacity, room.getCapacity());
		assertEquals(staffOnly, room.isStaffOnly());
	}

}
