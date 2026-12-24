package id.go.kemenag.spn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SpnApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpnApplication.class, args);
	}

}
