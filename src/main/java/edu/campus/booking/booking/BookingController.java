package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;

@Controller
public class BookingController {

	private final RoomRepository roomRepository;
	private final BookingService bookingService;
	private final BookingRepository bookingRepository;

	public BookingController(RoomRepository roomRepository, BookingService bookingService,
			BookingRepository bookingRepository) {
		this.roomRepository = roomRepository;
		this.bookingService = bookingService;
		this.bookingRepository = bookingRepository;
	}

	@GetMapping("/bookings/new")
	public String newBooking(@RequestParam("room") Long roomId, @RequestParam("date") String date,
			@RequestParam("start") String start, Model model) {
		Room room = roomRepository.findById(roomId).orElseThrow();
		model.addAttribute("room", room);
		model.addAttribute("date", date);
		model.addAttribute("start", start);
		model.addAttribute("name", "");
		model.addAttribute("role", Role.STUDENT.getDisplayName());
		return "booking/form";
	}

	@PostMapping("/bookings")
	public String create(@RequestParam("room") Long roomId, @RequestParam("date") String date,
			@RequestParam("start") String start, @RequestParam("name") String name,
			@RequestParam("role") String role, Model model) {
		Role parsedRole = Role.fromInput(role);
		try {
			Booking booking = bookingService.book(roomId, LocalDate.parse(date), LocalTime.parse(start), name,
					parsedRole);
			return "redirect:/bookings/" + booking.getCancellationReference();
		}
		catch (SlotConflictException ex) {
			Room room = roomRepository.findById(roomId).orElseThrow();
			model.addAttribute("room", room);
			model.addAttribute("date", date);
			model.addAttribute("start", start);
			model.addAttribute("name", name);
			model.addAttribute("role", parsedRole.getDisplayName());
			model.addAttribute("errorMessage", ex.getMessage());
			return "booking/form";
		}
	}

	@GetMapping("/bookings/{reference}")
	public String show(@PathVariable("reference") String reference, Model model) {
		Booking booking = bookingRepository.findByCancellationReference(reference)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		model.addAttribute("booking", booking);
		return "booking/show";
	}

}
