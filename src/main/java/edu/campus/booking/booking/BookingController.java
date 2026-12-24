package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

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
		return renderForm(roomRepository.findById(roomId).orElseThrow(), date, start, null, "",
				Role.STUDENT.getDisplayName(), null, model);
	}

	@PostMapping("/bookings")
	public String create(@RequestParam("room") Long roomId, @RequestParam("date") String date,
			@RequestParam("start") String start, @RequestParam(value = "end", required = false) String end,
			@RequestParam(value = "endDate", required = false) String endDate, @RequestParam("name") String name,
			@RequestParam("role") String role, Model model) {
		Role parsedRole = Role.fromInput(role);
		try {
			LocalDate bookingDate = LocalDate.parse(date.trim());
			LocalTime startTime = LocalTime.parse(start.trim());
			LocalTime endTime = parseEndTime(end, bookingDate, endDate);
			Booking booking = bookingService.book(roomId, bookingDate, startTime, endTime, name, parsedRole);
			return "redirect:/bookings/" + booking.getCancellationReference();
		}
		catch (BookingValidationException | SlotConflictException ex) {
			return renderForm(roomRepository.findById(roomId).orElseThrow(), date, start, end, name,
					parsedRole.getDisplayName(), ex.getMessage(), model);
		}
		catch (DateTimeParseException ex) {
			return renderForm(roomRepository.findById(roomId).orElseThrow(), date, start, end, name,
					parsedRole.getDisplayName(), "Invalid date or Slot.", model);
		}
	}

	@GetMapping("/bookings/{reference}")
	public String show(@PathVariable("reference") String reference, Model model) {
		Booking booking = bookingRepository.findByCancellationReference(reference)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
		model.addAttribute("booking", booking);
		return "booking/show";
	}

	private String renderForm(Room room, String date, String start, String selectedEnd, String name, String role,
			String errorMessage, Model model) {
		List<LocalTime> endChoices = bookingService.endChoices(room.getId(), parseDateOrNull(date),
				parseTimeOrNull(start));
		model.addAttribute("room", room);
		model.addAttribute("date", date);
		model.addAttribute("start", start);
		model.addAttribute("endChoices", endChoices);
		model.addAttribute("end", selectedEnd != null ? selectedEnd
				: (endChoices.isEmpty() ? "" : endChoices.getFirst().toString()));
		model.addAttribute("name", name);
		model.addAttribute("role", role);
		if (errorMessage != null) {
			model.addAttribute("errorMessage", errorMessage);
			model.addAttribute("endError", errorMessage);
		}
		return "booking/form";
	}

	private static LocalTime parseEndTime(String end, LocalDate bookingDate, String endDate) {
		if (end == null || end.isBlank()) {
			throw new BookingValidationException("End Slot is required.");
		}
		String value = end.trim();
		LocalDate endDay = bookingDate;
		LocalTime endTime;
		try {
			endTime = LocalTime.parse(value);
		}
		catch (DateTimeParseException ex) {
			try {
				LocalDateTime dateTime = LocalDateTime.parse(value.replace(' ', 'T'));
				endDay = dateTime.toLocalDate();
				endTime = dateTime.toLocalTime();
			}
			catch (DateTimeParseException ex2) {
				throw new BookingValidationException("Invalid end Slot.");
			}
		}
		if (!endDay.equals(bookingDate)) {
			throw new BookingValidationException("Booking must be on a single date.");
		}
		if (endDate != null && !endDate.isBlank()) {
			LocalDate explicitEndDate;
			try {
				explicitEndDate = LocalDate.parse(endDate.trim());
			}
			catch (DateTimeParseException ex) {
				throw new BookingValidationException("Invalid end date.");
			}
			if (!explicitEndDate.equals(bookingDate)) {
				throw new BookingValidationException("Booking must be on a single date.");
			}
		}
		return endTime;
	}

	private static LocalDate parseDateOrNull(String value) {
		try {
			return LocalDate.parse(value.trim());
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

	private static LocalTime parseTimeOrNull(String value) {
		try {
			return LocalTime.parse(value.trim());
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

}
