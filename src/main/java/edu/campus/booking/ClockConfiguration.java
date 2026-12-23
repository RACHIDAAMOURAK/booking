package edu.campus.booking;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfiguration {

	public static final ZoneId CAMPUS_TIMEZONE = ZoneId.of("Europe/Casablanca");

	@Bean
	public Clock clock() {
		return Clock.system(CAMPUS_TIMEZONE);
	}

}
