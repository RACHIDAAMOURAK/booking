package edu.campus.booking.booking;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;

import edu.campus.booking.room.RoomRepository;
import jakarta.validation.Valid;

@Controller
public class BookingController {

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
			.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH);
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

	private final BookingService bookingService;
	private final RoomRepository roomRepository;

	public BookingController(BookingService bookingService, RoomRepository roomRepository) {
		this.bookingService = bookingService;
		this.roomRepository = roomRepository;
	}

	@GetMapping("/")
	public String home() {
		return "redirect:/bookings/new";
	}

	@GetMapping("/bookings/new")
	public String newBooking(Model model) {
		if (!model.containsAttribute("form")) {
			model.addAttribute("form", BookingForm.defaults());
		}
		addFormModel(model);
		return "bookings/new";
	}

	@PostMapping("/bookings")
	public String createBooking(@Valid @ModelAttribute("form") BookingForm form, BindingResult bindingResult,
			Model model) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("form", form);
			addFormModel(model);
			return "bookings/new";
		}
		try {
			Booking booking = bookingService.book(form);
			return "redirect:/bookings/" + booking.getId();
		}
		catch (InvalidBookingException ex) {
			bindingResult.rejectValue(ex.getField(), "invalid", ex.getMessage());
			model.addAttribute("form", form);
			addFormModel(model);
			return "bookings/new";
		}
	}

	@GetMapping("/bookings/{id}")
	public String confirmation(@PathVariable long id, Model model) {
		Booking booking = bookingService.findBooking(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		model.addAttribute("booking", booking);
		model.addAttribute("dateLabel", DATE_FORMAT.format(booking.getDate()));
		model.addAttribute("timeLabel",
				TIME_FORMAT.format(booking.getStartTime()) + " – " + TIME_FORMAT.format(booking.getEndTime()));
		return "bookings/confirmation";
	}

	private void addFormModel(Model model) {
		model.addAttribute("rooms", roomRepository.findAll(Sort.by("name")));
		model.addAttribute("roles", BookerRole.values());
	}

}
