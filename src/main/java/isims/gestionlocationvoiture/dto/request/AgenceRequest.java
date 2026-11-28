package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class AgenceRequest {
    @NotBlank private String nom;
    @NotBlank private String ville;
    @NotBlank private String adresse;
    private String telephone;
    @NotBlank @Email private String email;
    @DecimalMin("0.00") private BigDecimal fraisTransfert = BigDecimal.ZERO;
}
