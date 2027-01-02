package in.crafttory.crafttory_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CrafttoryBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CrafttoryBackendApplication.class, args);
	}

}
