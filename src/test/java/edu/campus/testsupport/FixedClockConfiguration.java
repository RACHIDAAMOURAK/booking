package edu.campus.testsupport;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
public class FixedClockConfiguration {

	private static final ZoneId CAMPUS_ZONE = ZoneId.of("Europe/Casablanca");

	@Bean
	@Primary
	public Clock fixedClock() {
		LocalDateTime fixedLocalTime = LocalDateTime.of(2026, 12, 24, 9, 0);
		return Clock.fixed(fixedLocalTime.atZone(CAMPUS_ZONE).toInstant(), CAMPUS_ZONE);
	}

}
