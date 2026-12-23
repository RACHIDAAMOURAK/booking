package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

	@Query("""
			select count(b) from Booking b
			where b.room.id = :roomId
			  and b.date = :date
			  and b.startTime < :endTime
			  and b.endTime > :startTime
			""")
	long countOverlapping(@Param("roomId") Long roomId, @Param("date") LocalDate date,
			@Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);

}
