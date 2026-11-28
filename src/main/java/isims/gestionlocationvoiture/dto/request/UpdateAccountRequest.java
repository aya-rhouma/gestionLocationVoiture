package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateAccountRequest {
    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(max = 100)
    private String nom;

    @NotBlank
    @Size(max = 100)
    private String prenom;

    @Size(max = 30)
    private String telephone;

    private String motDePasseActuel;

    @Size(min = 8, max = 72)
    private String nouveauMotDePasse;
}
