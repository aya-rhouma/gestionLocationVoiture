package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RetourContratRequest {
    @NotNull
    @PositiveOrZero
    private Integer kilometrage;
    private Long agenceRetourId;
    @Min(0)
    @Max(100)
    private Integer niveauCarburantRetour;
}
