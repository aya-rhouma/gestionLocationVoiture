package isims.gestionlocationvoiture.dto.response;

import isims.gestionlocationvoiture.entities.StatutReservation;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class ReservationResponse {
    private Long id;
    private Long clientId;
    private Long vehiculeId;
    private Long agenceDepartId;
    private Long agenceRetourId;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private StatutReservation statut;
    private BigDecimal prixTotal;
    private BigDecimal acompteRequis;
    private Long contratId;
    private String referenceContrat;
    private Integer niveauCarburantDepart;
    private Integer niveauCarburantRetour;
    private Integer kilometrageDepart;
    private Integer kilometrageRetour;
    private LocalDateTime dateRetourEffective;
    private LocalDateTime dateRemise;
}
