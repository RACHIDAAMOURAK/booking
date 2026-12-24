package edu.campus.booking;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TestDatabaseIsolationTest {

	@Autowired
	private DataSource dataSource;

	@Test
	void testsUseAnIsolatedInMemoryDatabase() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			String url = connection.getMetaData().getURL();
			assertTrue(url.startsWith("jdbc:h2:mem:testdb"), url);
		}
	}

}
