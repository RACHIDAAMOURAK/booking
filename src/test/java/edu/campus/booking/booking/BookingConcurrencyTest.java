package edu.campus.booking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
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

	@Autowired
	private BookingService bookingService;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private SlotOccupancyRepository occupancyRepository;

	@Autowired
	private RoomRepository roomRepository;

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
	void concurrentBookingAttemptsForSameRoomAndSlotCommitExactlyOneAndRejectTheOtherWithConflictMessage()
			throws Exception {
		LocalDate date = LocalDate.of(2026, 12, 25);
		LocalTime start = LocalTime.of(9, 0);
		LocalTime end = LocalTime.of(9, 30);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch go = new CountDownLatch(1);
		try {
			Future<Attempt> first = executor.submit(() -> attempt(ready, go, roomA101, date, start, end, "Ada Lovelace"));
			Future<Attempt> second = executor.submit(
					() -> attempt(ready, go, roomA101, date, start, end, "Grace Hopper"));
			org.junit.jupiter.api.Assertions.assertTrue(ready.await(5, TimeUnit.SECONDS));
			go.countDown();

			List<Attempt> results = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
			List<Attempt> successes = results.stream().filter(attempt -> attempt.error() == null).toList();
			List<Attempt> failures = results.stream().filter(attempt -> attempt.error() != null).toList();

			assertEquals(1, successes.size(), results.toString());
			assertEquals(1, failures.size(), results.toString());
			assertNotNull(successes.getFirst().booking().getCancellationReference());
			SlotConflictException conflict = assertInstanceOf(SlotConflictException.class, failures.getFirst().error());
			assertEquals("This room is already booked during that time.", conflict.getMessage());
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
	void conflictingBookingRollsBackBookingAndAlreadyWrittenOccupancyRowsAtomically() {
		LocalDate date = LocalDate.of(2026, 12, 25);
		bookingService.book(roomA101.getId(), date, LocalTime.of(10, 0), LocalTime.of(10, 30), "Ada Lovelace",
				Role.STUDENT);
		assertEquals(1, bookingRepository.count());
		assertEquals(1, occupancyRepository.count());

		SlotConflictException conflict = assertThrows(SlotConflictException.class,
				() -> bookingService.book(roomA101.getId(), date, LocalTime.of(9, 0), LocalTime.of(10, 30),
						"Grace Hopper", Role.STAFF));

		assertEquals("This room is already booked during that time.", conflict.getMessage());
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

	private Attempt attempt(CountDownLatch ready, CountDownLatch go, Room room, LocalDate date, LocalTime start,
			LocalTime end, String name) throws InterruptedException {
		ready.countDown();
		go.await(5, TimeUnit.SECONDS);
		try {
			Booking booking = bookingService.book(room.getId(), date, start, end, name, Role.STUDENT);
			return new Attempt(booking, null);
		}
		catch (Throwable error) {
			return new Attempt(null, error);
		}
	}

	private Room roomNamed(String name) {
		return roomRepository.findAll().stream()
				.filter(room -> room.getName().equals(name))
				.findFirst()
				.orElseThrow();
	}

	record Attempt(Booking booking, Throwable error) {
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
