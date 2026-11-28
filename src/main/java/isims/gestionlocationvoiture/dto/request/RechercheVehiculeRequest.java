package isims.gestionlocationvoiture.dto.request;

import isims.gestionlocationvoiture.entities.Carburant;
import isims.gestionlocationvoiture.validation.PeriodeRequest;
import isims.gestionlocationvoiture.validation.PeriodeValide;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@PeriodeValide
public class RechercheVehiculeRequest implements PeriodeRequest {
    @NotNull
    private Long agenceId;
    @NotNull
    private LocalDateTime dateDebut;
    @NotNull
    private LocalDateTime dateFin;
    private String categorie;
    private Carburant carburant;
    private Integer nombrePlaces;
}
