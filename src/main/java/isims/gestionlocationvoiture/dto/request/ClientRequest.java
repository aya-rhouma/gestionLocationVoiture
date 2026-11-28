package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ClientRequest {
    @NotBlank
    private String nom;
    @NotBlank
    private String prenom;
    @NotBlank
    @Email
    private String email;
    private String telephone;
    @NotBlank
    private String numeroPermis;
    @NotNull
    private LocalDate dateNaissance;
    @NotNull
    private LocalDate dateObtentionPermis;
}
