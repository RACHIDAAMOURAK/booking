package edu.campus.booking.booking;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.campus.booking.room.Room;
import edu.campus.booking.room.RoomRepository;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class BookingController {

	private final RoomRepository roomRepository;
	private final BookingService bookingService;
	private final BookingRepository bookingRepository;
	private final AvailabilityService availabilityService;
	private final Clock clock;

	public BookingController(RoomRepository roomRepository, BookingService bookingService,
			BookingRepository bookingRepository, AvailabilityService availabilityService, Clock clock) {
		this.roomRepository = roomRepository;
		this.bookingService = bookingService;
		this.bookingRepository = bookingRepository;
		this.availabilityService = availabilityService;
		this.clock = clock;
	}

	@GetMapping("/bookings/new")
	public String newBooking(@RequestParam(value = "room", required = false) String room,
			@RequestParam(value = "date", required = false) String date,
			@RequestParam(value = "start", required = false) String start, Model model) {
		Map<String, String> errors = new LinkedHashMap<>();
		Room resolvedRoom = resolveRoom(room, errors);
		parseDate(date, errors);
		parseStart(start, errors);
		return renderForm(resolvedRoom, date, start, null, "", Role.STUDENT.getDisplayName(), errors, model);
	}

	@PostMapping("/bookings")
	public String create(@RequestParam(value = "room", required = false) String room,
			@RequestParam(value = "date", required = false) String date,
			@RequestParam(value = "start", required = false) String start,
			@RequestParam(value = "end", required = false) String end,
			@RequestParam(value = "endDate", required = false) String endDate,
			@RequestParam(value = "name", required = false) String name,
			@RequestParam(value = "role", required = false) String role, Model model) {
		Map<String, String> errors = new LinkedHashMap<>();
		Room resolvedRoom = resolveRoom(room, errors);
		LocalDate bookingDate = parseDate(date, errors);
		LocalTime startTime = parseStart(start, errors);
		LocalTime endTime = parseEnd(end, endDate, bookingDate, errors);
		String trimmedName = null;
		try {
			trimmedName = BookingService.validBookerName(name);
		}
		catch (BookingValidationException ex) {
			errors.put(ex.getField() != null ? ex.getField() : "name", ex.getMessage());
		}
		Role parsedRole = parseRole(role, errors);
		String roleDisplay = parsedRole != null ? parsedRole.getDisplayName() : role;
		if (!errors.isEmpty()) {
			return renderForm(resolvedRoom, date, start, end, name, roleDisplay, errors, model);
		}
		try {
			Booking booking = bookingService.book(resolvedRoom.getId(), bookingDate, startTime, endTime,
					trimmedName, parsedRole);
			return "redirect:/bookings/" + booking.getCancellationReference();
		}
		catch (BookingValidationException ex) {
			return renderForm(resolvedRoom, date, start, end, name, roleDisplay, errorsFor(ex), model);
		}
		catch (SlotConflictException ex) {
			return renderForm(resolvedRoom, date, start, end, name, roleDisplay,
					Map.of("end", ex.getMessage()), model);
		}
	}

	private Room resolveRoom(String roomInput, Map<String, String> errors) {
		if (roomInput == null || roomInput.isBlank()) {
			errors.put("room", "Room is required.");
			return null;
		}
		try {
			long roomId = Long.parseLong(roomInput.trim());
			var found = roomRepository.findById(roomId);
			if (found.isPresent()) {
				return found.get();
			}
		}
		catch (NumberFormatException ex) {
			// Fall through to the clear validation message.
		}
		errors.put("room", "Invalid Room.");
		return null;
	}

	private static LocalDate parseDate(String dateInput, Map<String, String> errors) {
		if (dateInput == null || dateInput.isBlank()) {
			errors.put("date", "Date is required.");
			return null;
		}
		try {
			return LocalDate.parse(dateInput.trim());
		}
		catch (DateTimeParseException ex) {
			errors.put("date", "Invalid date.");
			return null;
		}
	}

	private static LocalTime parseStart(String startInput, Map<String, String> errors) {
		if (startInput == null || startInput.isBlank()) {
			errors.put("start", "Start Slot is required.");
			return null;
		}
		try {
			return LocalTime.parse(startInput.trim());
		}
		catch (DateTimeParseException ex) {
			errors.put("start", "Invalid start Slot.");
			return null;
		}
	}

	private static LocalTime parseEnd(String end, String endDate, LocalDate bookingDate, Map<String, String> errors) {
		try {
			return parseEndTime(end, bookingDate, endDate);
		}
		catch (BookingValidationException ex) {
			errors.put(ex.getField() != null ? ex.getField() : "end", ex.getMessage());
			return null;
		}
	}

	private static Role parseRole(String roleInput, Map<String, String> errors) {
		if (roleInput == null || roleInput.isBlank()) {
			errors.put("role", "Role is required.");
			return null;
		}
		try {
			return Role.fromInput(roleInput);
		}
		catch (IllegalArgumentException ex) {
			errors.put("role", "Role must be Student or Staff.");
			return null;
		}
	}

	private static Map<String, String> errorsFor(BookingValidationException ex) {
		Map<String, String> errors = new LinkedHashMap<>();
		errors.put(ex.getField() != null ? ex.getField() : "end", ex.getMessage());
		return errors;
	}

	@GetMapping("/bookings")
	public String lookupCancellationReference(@RequestParam(value = "reference", required = false) String reference,
			Model model, HttpServletResponse response) {
		if (reference == null || reference.isBlank()) {
			model.addAttribute("view", availabilityService.view(null));
			model.addAttribute("cancellationReferenceError", "Cancellation reference is required.");
			return "availability/index";
		}
		Optional<Booking> found = bookingRepository.findByCancellationReference(reference.trim());
		if (found.isEmpty()) {
			return notFound(response);
		}
		return "redirect:/bookings/" + found.get().getCancellationReference();
	}

	@GetMapping("/bookings/{reference}")
	public String show(@PathVariable("reference") String reference, Model model, HttpServletResponse response) {
		Optional<Booking> found = bookingRepository.findByCancellationReference(reference);
		if (found.isEmpty()) {
			return notFound(response);
		}
		Booking booking = found.get();
		model.addAttribute("booking", booking);
		model.addAttribute("cancellable",
				booking.getBookingDate().atTime(booking.getStartTime()).isAfter(LocalDateTime.now(clock)));
		return "booking/show";
	}

	@PostMapping("/bookings/{reference}/cancel")
	public String cancel(@PathVariable("reference") String reference, RedirectAttributes redirectAttributes,
			HttpServletResponse response) {
		try {
			bookingService.cancel(reference);
		}
		catch (BookingNotFoundException ex) {
			return notFound(response);
		}
		redirectAttributes.addFlashAttribute("successMessage", "Booking cancelled. The Slots are free again.");
		return "redirect:/";
	}

	private static String notFound(HttpServletResponse response) {
		response.setStatus(HttpStatus.NOT_FOUND.value());
		return "booking/not-found";
	}

	private String renderForm(Room room, String date, String start, String selectedEnd, String name, String role,
			Map<String, String> errors, Model model) {
		LocalDate parsedDate = parseDateOrNull(date);
		LocalTime parsedStart = parseTimeOrNull(start);
		List<LocalTime> endChoices = (room == null || parsedDate == null || parsedStart == null) ? List.of()
				: bookingService.endChoices(room.getId(), parsedDate, parsedStart);
		String selectedEndValue = (selectedEnd != null && endChoices.stream()
				.anyMatch(choice -> choice.toString().equals(selectedEnd.trim()))) ? selectedEnd.trim()
				: (endChoices.isEmpty() ? (selectedEnd != null ? selectedEnd : "") : endChoices.getFirst().toString());
		model.addAttribute("room", room);
		model.addAttribute("date", date);
		model.addAttribute("start", start);
		model.addAttribute("endChoices", endChoices);
		model.addAttribute("end", selectedEndValue);
		model.addAttribute("name", name);
		model.addAttribute("role", role);
		model.addAttribute("roomError", errors.get("room"));
		model.addAttribute("dateError", errors.get("date"));
		model.addAttribute("startError", errors.get("start"));
		model.addAttribute("nameError", errors.get("name"));
		model.addAttribute("roleError", errors.get("role"));
		model.addAttribute("endError", errors.get("end"));
		String errorMessage = errors.values().stream().filter(Objects::nonNull).distinct()
				.collect(Collectors.joining(" "));
		if (!errorMessage.isBlank()) {
			model.addAttribute("errorMessage", errorMessage);
		}
		return "booking/form";
	}

	private static LocalTime parseEndTime(String end, LocalDate bookingDate, String endDate) {
		if (end == null || end.isBlank()) {
			throw new BookingValidationException("end", "End Slot is required.");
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
				throw new BookingValidationException("end", "Invalid end Slot.");
			}
		}
		if (bookingDate != null && endDay != null && !endDay.equals(bookingDate)) {
			throw new BookingValidationException("end", "Booking must be on a single date.");
		}
		if (endDate != null && !endDate.isBlank()) {
			LocalDate explicitEndDate;
			try {
				explicitEndDate = LocalDate.parse(endDate.trim());
			}
			catch (DateTimeParseException ex) {
				throw new BookingValidationException("end", "Invalid end date.");
			}
			if (bookingDate != null && !explicitEndDate.equals(bookingDate)) {
				throw new BookingValidationException("end", "Booking must be on a single date.");
			}
		}
		return endTime;
	}

	private static LocalDate parseDateOrNull(String value) {
		if (value == null) {
			return null;
		}
		try {
			return LocalDate.parse(value.trim());
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

	private static LocalTime parseTimeOrNull(String value) {
		if (value == null) {
			return null;
		}
		try {
			return LocalTime.parse(value.trim());
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

}
