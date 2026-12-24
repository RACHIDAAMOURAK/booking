package edu.campus.booking.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_cap_lock")
public class StudentCapLock {

	@Id
	@Column(name = "booker_name", nullable = false, length = 100)
	private String bookerName;

	protected StudentCapLock() {
	}

	public StudentCapLock(String bookerName) {
		this.bookerName = bookerName;
	}

	public String getBookerName() {
		return bookerName;
	}

}
