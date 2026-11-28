package isims.gestionlocationvoiture.dto.request;

import isims.gestionlocationvoiture.entities.StatutReservation;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class RechercheReservationRequest {
    private Long clientId;
    private Long vehiculeId;
    private StatutReservation statut;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private Long agenceId;
}
