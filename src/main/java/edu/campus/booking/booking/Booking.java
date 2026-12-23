package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookings")
public class Booking {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false)
	private Room room;

	@Column(nullable = false)
	private String bookerName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private BookerRole bookerRole;

	@Column(nullable = false)
	private LocalDate date;

	@Column(nullable = false)
	private LocalTime startTime;

	@Column(nullable = false)
	private LocalTime endTime;

	protected Booking() {
	}

	public Booking(Room room, String bookerName, BookerRole bookerRole, LocalDate date, LocalTime startTime,
			LocalTime endTime) {
		this.room = room;
		this.bookerName = bookerName;
		this.bookerRole = bookerRole;
		this.date = date;
		this.startTime = startTime;
		this.endTime = endTime;
	}

	public Long getId() {
		return id;
	}

	public Room getRoom() {
		return room;
	}

	public String getBookerName() {
		return bookerName;
	}

	public BookerRole getBookerRole() {
		return bookerRole;
	}

	public LocalDate getDate() {
		return date;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

}
