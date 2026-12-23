package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "booking", uniqueConstraints = @UniqueConstraint(
		name = "uk_booking_cancellation_reference",
		columnNames = "cancellation_reference"))
public class Booking {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "room_id", nullable = false)
	private Room room;

	@Column(name = "booking_date", nullable = false)
	private LocalDate bookingDate;

	@Column(name = "start_time", nullable = false)
	private LocalTime startTime;

	@Column(name = "end_time", nullable = false)
	private LocalTime endTime;

	@Column(name = "booker_name", nullable = false, length = 100)
	private String bookerName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Role role;

	@Column(name = "cancellation_reference", nullable = false)
	private String cancellationReference;

	protected Booking() {
	}

	public Booking(Room room, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, String bookerName,
			Role role, String cancellationReference) {
		this.room = room;
		this.bookingDate = bookingDate;
		this.startTime = startTime;
		this.endTime = endTime;
		this.bookerName = bookerName;
		this.role = role;
		this.cancellationReference = cancellationReference;
	}

	public Long getId() {
		return id;
	}

	public Room getRoom() {
		return room;
	}

	public LocalDate getBookingDate() {
		return bookingDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public String getBookerName() {
		return bookerName;
	}

	public Role getRole() {
		return role;
	}

	public String getCancellationReference() {
		return cancellationReference;
	}

}
