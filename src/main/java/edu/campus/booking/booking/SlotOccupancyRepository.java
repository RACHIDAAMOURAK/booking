package edu.campus.booking.booking;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SlotOccupancyRepository extends JpaRepository<SlotOccupancy, Long> {

	@EntityGraph(attributePaths = "room")
	List<SlotOccupancy> findByBookingDate(LocalDate bookingDate);

	@Modifying
	@Query("delete from SlotOccupancy occupancy where occupancy.room.id = :roomId "
			+ "and occupancy.bookingDate = :bookingDate "
			+ "and occupancy.slotStart >= :start and occupancy.slotStart < :end")
	int deleteForBooking(@Param("roomId") Long roomId, @Param("bookingDate") LocalDate bookingDate,
			@Param("start") java.time.LocalTime start, @Param("end") java.time.LocalTime end);

}
