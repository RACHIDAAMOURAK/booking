package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@SpringBootTest
@Import(BookingConcurrencyTest.ClockTestConfig.class)
class BookingConcurrencyTest {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");
	private static final String CONFLICT_MESSAGE = "This room is already booked during that time.";

	@Autowired
	private BookingService bookingService;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private SlotOccupancyRepository occupancyRepository;

	@Autowired
	private RoomRepository roomRepository;

	private static final String CAP_MESSAGE = "A Student cannot have more than 2 upcoming bookings";

	private Room roomA101;
	private Room roomB202;

	@BeforeEach
	void setUp() {
		occupancyRepository.deleteAll();
		bookingRepository.deleteAll();
		roomA101 = roomNamed("Room A101");
		roomB202 = roomNamed("Room B202");
	}

	@Test
	void concurrentBookingAttemptsForSameRoomAndSlotCommitExactlyOneAndRejectTheOtherWithConflictMessage()
			throws Exception {
		LocalDate date = LocalDate.of(2026, 12, 25);
		LocalTime start = LocalTime.of(9, 0);
		LocalTime end = LocalTime.of(9, 30);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch go = new CountDownLatch(1);
		try {
			Future<BookingAttempt> first = executor.submit(
					() -> attempt(ready, go, roomA101, date, start, end, "Ada Lovelace"));
			Future<BookingAttempt> second = executor.submit(
					() -> attempt(ready, go, roomA101, date, start, end, "Grace Hopper"));
			org.junit.jupiter.api.Assertions.assertTrue(ready.await(5, TimeUnit.SECONDS));
			go.countDown();

			List<BookingAttempt> results = List.of(first.get(10, TimeUnit.SECONDS),
					second.get(10, TimeUnit.SECONDS));
			List<BookingAttempt> successes = results.stream().filter(attempt -> attempt.error() == null).toList();
			List<BookingAttempt> failures = results.stream().filter(attempt -> attempt.error() != null).toList();

			assertEquals(1, successes.size(), results.toString());
			assertEquals(1, failures.size(), results.toString());
			assertNotNull(successes.getFirst().booking().getCancellationReference());
			SlotConflictException conflict = assertInstanceOf(SlotConflictException.class,
					failures.getFirst().error());
			assertEquals(CONFLICT_MESSAGE, conflict.getMessage());
		}
		finally {
			executor.shutdownNow();
		}

		assertEquals(1, bookingRepository.count());
		assertEquals(1, occupancyRepository.count());
		SlotOccupancy occupancy = occupancyRepository.findAll().getFirst();
		assertEquals(roomA101.getId(), occupancy.getRoom().getId());
		assertEquals(date, occupancy.getBookingDate());
		assertEquals(start, occupancy.getSlotStart());
	}

	@Test
	void concurrentStudentBookingsBySameNameWithOneUpcomingBookingAllowExactlyOneAndRejectOtherWithCapMessage()
			throws Exception {
		LocalDate date = LocalDate.of(2026, 12, 25);
		bookingService.book(roomA101.getId(), date, LocalTime.of(8, 0), LocalTime.of(8, 30), "Ada Lovelace",
				Role.STUDENT);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch go = new CountDownLatch(1);
		try {
			Future<BookingAttempt> first = executor.submit(
					() -> attempt(ready, go, roomA101, date, LocalTime.of(10, 0), LocalTime.of(10, 30),
							"Ada Lovelace"));
			Future<BookingAttempt> second = executor.submit(
					() -> attempt(ready, go, roomB202, date, LocalTime.of(10, 0), LocalTime.of(10, 30),
							"Ada Lovelace"));
			org.junit.jupiter.api.Assertions.assertTrue(ready.await(5, TimeUnit.SECONDS));
			go.countDown();

			List<BookingAttempt> results = List.of(first.get(10, TimeUnit.SECONDS),
					second.get(10, TimeUnit.SECONDS));
			List<BookingAttempt> successes = results.stream().filter(attempt -> attempt.error() == null).toList();
			List<BookingAttempt> failures = results.stream().filter(attempt -> attempt.error() != null).toList();

			assertEquals(1, successes.size(), results.toString());
			assertEquals(1, failures.size(), results.toString());
			BookingValidationException capRejection = assertInstanceOf(BookingValidationException.class,
					failures.getFirst().error());
			assertEquals(CAP_MESSAGE, capRejection.getMessage());
		}
		finally {
			executor.shutdownNow();
		}

		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());
	}

	@Test
	void capRejectionLeavesNoBookingOrOccupancyAndWinsBeforeSlotConflictWhileDoubleBookingStillHolds() {
		LocalDate date = LocalDate.of(2026, 12, 25);
		bookingService.book(roomA101.getId(), date, LocalTime.of(8, 0), LocalTime.of(8, 30), "Ada Lovelace",
				Role.STUDENT);
		bookingService.book(roomA101.getId(), date, LocalTime.of(9, 0), LocalTime.of(9, 30), "Ada Lovelace",
				Role.STUDENT);
		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());

		BookingValidationException freeSlotCap = assertThrows(BookingValidationException.class,
				() -> bookingService.book(roomB202.getId(), date, LocalTime.of(10, 0), LocalTime.of(10, 30),
						"Ada Lovelace", Role.STUDENT));
		assertEquals(CAP_MESSAGE, freeSlotCap.getMessage());
		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());

		BookingValidationException occupiedSlotCap = assertThrows(BookingValidationException.class,
				() -> bookingService.book(roomA101.getId(), date, LocalTime.of(8, 0), LocalTime.of(8, 30),
						"Ada Lovelace", Role.STUDENT));
		assertEquals(CAP_MESSAGE, occupiedSlotCap.getMessage());
		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());

		SlotConflictException conflict = assertThrows(SlotConflictException.class,
				() -> bookingService.book(roomA101.getId(), date, LocalTime.of(8, 0), LocalTime.of(8, 30),
						"Grace Hopper", Role.STAFF));
		assertEquals(CONFLICT_MESSAGE, conflict.getMessage());
		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());
	}

	@Test
	void conflictingBookingRollsBackBookingAndAlreadyWrittenOccupancyRowsAtomically() {
		LocalDate date = LocalDate.of(2026, 12, 25);
		bookingService.book(roomA101.getId(), date, LocalTime.of(10, 0), LocalTime.of(10, 30), "Ada Lovelace",
				Role.STUDENT);
		assertEquals(1, bookingRepository.count());
		assertEquals(1, occupancyRepository.count());

		SlotConflictException conflict = assertThrows(SlotConflictException.class,
				() -> bookingService.book(roomA101.getId(), date, LocalTime.of(9, 0), LocalTime.of(10, 30),
						"Grace Hopper", Role.STAFF));

		assertEquals(CONFLICT_MESSAGE, conflict.getMessage());
		assertEquals(1, bookingRepository.count());
		assertEquals("Ada Lovelace", bookingRepository.findAll().getFirst().getBookerName());
		List<SlotOccupancy> occupancies = occupancyRepository.findAll();
		assertEquals(1, occupancies.size());
		assertEquals(LocalTime.of(10, 0), occupancies.getFirst().getSlotStart());
	}

	@Test
	void adjacentSlotsInSameRoomFromSeparateBookingsBothSucceed() {
		LocalDate date = LocalDate.of(2026, 12, 25);

		Booking first = bookingService.book(roomA101.getId(), date, LocalTime.of(9, 0), LocalTime.of(9, 30),
				"Ada Lovelace", Role.STUDENT);
		Booking second = bookingService.book(roomA101.getId(), date, LocalTime.of(9, 30), LocalTime.of(10, 0),
				"Grace Hopper", Role.STAFF);

		assertNotNull(first.getCancellationReference());
		assertNotNull(second.getCancellationReference());
		assertEquals(2, bookingRepository.count());
		assertEquals(2, occupancyRepository.count());
	}

	@Test
	void duplicateOccupancyForSameRoomDateAndSlotIsRejectedByDatabaseConstraint() {
		LocalDate date = LocalDate.of(2026, 12, 26);
		LocalTime slot = LocalTime.of(11, 0);
		occupancyRepository.saveAndFlush(new SlotOccupancy(roomA101, date, slot));

		assertThrows(DataIntegrityViolationException.class,
				() -> occupancyRepository.saveAndFlush(new SlotOccupancy(roomA101, date, slot)));

		assertEquals(1, occupancyRepository.count());
	}

	private BookingAttempt attempt(CountDownLatch ready, CountDownLatch go, Room room, LocalDate date,
			LocalTime start, LocalTime end, String name) throws InterruptedException {
		ready.countDown();
		go.await(5, TimeUnit.SECONDS);
		try {
			Booking booking = bookingService.book(room.getId(), date, start, end, name, Role.STUDENT);
			return new BookingAttempt(booking, null);
		}
		catch (Exception error) {
			return new BookingAttempt(null, error);
		}
	}

	private Room roomNamed(String name) {
		return roomRepository.findAll().stream()
				.filter(room -> room.getName().equals(name))
				.findFirst()
				.orElseThrow();
	}

	record BookingAttempt(Booking booking, Exception error) {
	}

	@TestConfiguration
	static class ClockTestConfig {

		@Bean
		@Primary
		Clock testClock() {
			LocalDateTime fixedLocalTime = LocalDateTime.of(2026, 12, 24, 9, 0);
			return Clock.fixed(fixedLocalTime.atZone(CAMPUS_ZONE).toInstant(), CAMPUS_ZONE);
		}

	}

}
