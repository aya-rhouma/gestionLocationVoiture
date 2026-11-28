package isims.gestionlocationvoiture.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "API de gestion de location de voitures",
        version = "v1",
        description = "API REST pour les véhicules, réservations et contrats de location"))
public class OpenApiConfig {
}
