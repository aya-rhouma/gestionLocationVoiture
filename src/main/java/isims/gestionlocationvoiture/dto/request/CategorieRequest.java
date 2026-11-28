package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CategorieRequest {
    @NotBlank private String nom;
    @DecimalMin("0.00") private BigDecimal tarifJournalier = BigDecimal.ZERO;
    @DecimalMin("0.00") private BigDecimal caution = BigDecimal.ZERO;
}
