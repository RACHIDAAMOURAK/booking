package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class BookingForm {

	@NotNull(message = "Please choose a room.")
	private Long roomId;

	@NotBlank(message = "Please enter your name.")
	private String bookerName;

	@NotNull(message = "Please choose who you are.")
	private BookerRole bookerRole;

	@NotNull(message = "Please choose a date.")
	@FutureOrPresent(message = "Please choose today or a future date.")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate date;

	@NotNull(message = "Please choose a start time.")
	@DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
	private LocalTime startTime;

	@NotNull(message = "Please choose an end time.")
	@DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
	private LocalTime endTime;

	public static BookingForm defaults() {
		BookingForm form = new BookingForm();
		form.setBookerRole(BookerRole.STUDENT);
		form.setDate(LocalDate.now());
		form.setStartTime(LocalTime.of(9, 0));
		form.setEndTime(LocalTime.of(10, 0));
		return form;
	}

	public Long getRoomId() {
		return roomId;
	}

	public void setRoomId(Long roomId) {
		this.roomId = roomId;
	}

	public String getBookerName() {
		return bookerName;
	}

	public void setBookerName(String bookerName) {
		this.bookerName = bookerName;
	}

	public BookerRole getBookerRole() {
		return bookerRole;
	}

	public void setBookerRole(BookerRole bookerRole) {
		this.bookerRole = bookerRole;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public void setStartTime(LocalTime startTime) {
		this.startTime = startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public void setEndTime(LocalTime endTime) {
		this.endTime = endTime;
	}

}
