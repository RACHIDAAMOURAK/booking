package edu.campus.booking.booking;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@Service
public class BookingService {

	private final BookingRepository bookingRepository;
	private final RoomRepository roomRepository;

	public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository) {
		this.bookingRepository = bookingRepository;
		this.roomRepository = roomRepository;
	}

	@Transactional
	public Booking book(BookingForm form) {
		Room room = roomRepository.findById(form.getRoomId())
				.orElseThrow(() -> new InvalidBookingException("roomId", "Please choose a valid room."));

		if (room.isStaffOnly() && form.getBookerRole() != BookerRole.STAFF) {
			throw new InvalidBookingException("roomId",
					"Sorry, " + room.getName() + " is staff only. Choose another room or book as staff.");
		}

		if (!form.getEndTime().isAfter(form.getStartTime())) {
			throw new InvalidBookingException("endTime", "The end time must be after the start time.");
		}

		if (bookingRepository.countOverlapping(room.getId(), form.getDate(), form.getStartTime(),
				form.getEndTime()) > 0) {
			throw new InvalidBookingException("startTime",
					"This room is already booked during that time.");
		}

		Booking booking = new Booking(room, form.getBookerName().trim(), form.getBookerRole(), form.getDate(),
				form.getStartTime(), form.getEndTime());
		return bookingRepository.save(booking);
	}

	@Transactional(readOnly = true)
	public Optional<Booking> findBooking(long id) {
		return bookingRepository.findById(id);
	}

}
