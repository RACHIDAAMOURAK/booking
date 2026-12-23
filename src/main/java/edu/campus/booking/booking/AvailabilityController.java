package edu.campus.booking.booking;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AvailabilityController {

	private final AvailabilityService availabilityService;

	public AvailabilityController(AvailabilityService availabilityService) {
		this.availabilityService = availabilityService;
	}

	@GetMapping("/")
	public String availability(@RequestParam(value = "date", required = false) String date, Model model) {
		model.addAttribute("view", availabilityService.view(date));
		return "availability/index";
	}

}
