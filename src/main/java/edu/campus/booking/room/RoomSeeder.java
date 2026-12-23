package edu.campus.booking.room;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class RoomSeeder implements ApplicationRunner {

	private final RoomRepository roomRepository;

	public RoomSeeder(RoomRepository roomRepository) {
		this.roomRepository = roomRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (roomRepository.count() > 0) {
			return;
		}
		roomRepository.saveAll(List.of(
				new Room("Room A101", 12, false),
				new Room("Room B202", 24, false),
				new Room("Room C300", 60, true)));
	}

}
