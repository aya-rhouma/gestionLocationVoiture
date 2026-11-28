package isims.gestionlocationvoiture;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import isims.gestionlocationvoiture.service.impl.ReservationServiceImpl;

@SpringBootApplication
@Import(ReservationServiceImpl.class)
@EnableScheduling
public class GestionLocationVoitureApplication {

	public static void main(String[] args) {
		SpringApplication.run(GestionLocationVoitureApplication.class, args);
	}

}
