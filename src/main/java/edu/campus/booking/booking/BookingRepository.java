package edu.campus.booking.booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

	@EntityGraph(attributePaths = "room")
	Optional<Booking> findByCancellationReference(String cancellationReference);

	@Query("select count(booking) from Booking booking where booking.role = :role "
			+ "and booking.bookerName = :bookerName "
			+ "and (booking.bookingDate > :today "
			+ "or (booking.bookingDate = :today and booking.startTime > :now))")
	long countUpcomingByBookerNameAndRole(@Param("bookerName") String bookerName, @Param("role") Role role,
			@Param("today") LocalDate today, @Param("now") LocalTime now);

}
