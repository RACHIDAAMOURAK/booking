package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@Service
public class BookingService {

	private final BookingRepository bookingRepository;
	private final RoomRepository roomRepository;
	private final SlotOccupancyRepository occupancyRepository;
	private final CancellationReferenceGenerator referenceGenerator;

	public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository,
			SlotOccupancyRepository occupancyRepository, CancellationReferenceGenerator referenceGenerator) {
		this.bookingRepository = bookingRepository;
		this.roomRepository = roomRepository;
		this.occupancyRepository = occupancyRepository;
		this.referenceGenerator = referenceGenerator;
	}

	@Transactional
	public Booking book(Long roomId, LocalDate date, LocalTime start, String bookerName, Role role) {
		Room room = roomRepository.findById(roomId).orElseThrow(() -> new IllegalArgumentException("Unknown room"));
		Booking booking = new Booking(room, date, start, start.plusMinutes(30), bookerName.trim(), role,
				referenceGenerator.generate());
		bookingRepository.save(booking);
		try {
			occupancyRepository.saveAndFlush(new SlotOccupancy(room, date, start));
		}
		catch (DataIntegrityViolationException ex) {
			throw new SlotConflictException();
		}
		return booking;
	}

}
