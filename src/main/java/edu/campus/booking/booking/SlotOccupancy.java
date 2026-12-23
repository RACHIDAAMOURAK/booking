package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.campus.booking.room.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "slot_occupancy", uniqueConstraints = @UniqueConstraint(
		name = "uk_slot_occupancy_room_date_slot",
		columnNames = { "room_id", "booking_date", "slot_start" }))
public class SlotOccupancy {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "room_id", nullable = false)
	private Room room;

	@Column(name = "booking_date", nullable = false)
	private LocalDate bookingDate;

	@Column(name = "slot_start", nullable = false)
	private LocalTime slotStart;

	protected SlotOccupancy() {
	}

	public SlotOccupancy(Room room, LocalDate bookingDate, LocalTime slotStart) {
		this.room = room;
		this.bookingDate = bookingDate;
		this.slotStart = slotStart;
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

	public LocalTime getSlotStart() {
		return slotStart;
	}

}
