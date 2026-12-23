package edu.campus.booking.booking;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlotOccupancyRepository extends JpaRepository<SlotOccupancy, Long> {

	@EntityGraph(attributePaths = "room")
	List<SlotOccupancy> findByBookingDate(LocalDate bookingDate);

}
