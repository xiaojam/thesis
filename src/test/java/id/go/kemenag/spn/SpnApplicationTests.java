package id.go.kemenag.spn;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Integration test requires PostgreSQL, Redis, and Temporal running")
class SpnApplicationTests {

	@Test
	void contextLoads() {
	}

}
