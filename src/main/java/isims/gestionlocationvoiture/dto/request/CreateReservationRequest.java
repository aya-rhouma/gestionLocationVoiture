package isims.gestionlocationvoiture.dto.request;

import isims.gestionlocationvoiture.validation.PeriodeValide;
import isims.gestionlocationvoiture.validation.PeriodeRequest;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@PeriodeValide
public class CreateReservationRequest implements PeriodeRequest {
    @NotNull
    private Long clientId;
    @NotNull
    private Long vehiculeId;
    @NotNull
    private Long agenceDepartId;
    @NotNull
    private Long agenceRetourId;
    @NotNull
    @Future
    private LocalDateTime dateDebut;
    @NotNull
    @Future
    private LocalDateTime dateFin;
    private List<Long> optionIds = List.of();
}
