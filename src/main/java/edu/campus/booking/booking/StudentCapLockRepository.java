package edu.campus.booking.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentCapLockRepository extends JpaRepository<StudentCapLock, String> {

	@Modifying
	@Query(value = "merge into student_cap_lock (booker_name) key (booker_name) values (:bookerName)", nativeQuery = true)
	int acquireForBookerName(@Param("bookerName") String bookerName);

}
