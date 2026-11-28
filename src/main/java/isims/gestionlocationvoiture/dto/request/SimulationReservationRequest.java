package isims.gestionlocationvoiture.dto.request;

import isims.gestionlocationvoiture.validation.PeriodeRequest;
import isims.gestionlocationvoiture.validation.PeriodeValide;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@PeriodeValide
public class SimulationReservationRequest implements PeriodeRequest {
    @NotNull
    private Long vehiculeId;
    @NotNull
    @Future
    private LocalDateTime dateDebut;
    @NotNull
    @Future
    private LocalDateTime dateFin;
    private List<Long> optionIds = List.of();
}
