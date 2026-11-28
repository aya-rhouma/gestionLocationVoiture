package isims.gestionlocationvoiture.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class RegisterRequest {
    @NotBlank
    @Email
    private String email;

    private String nom;
    private String prenom;
    private String telephone;

    @NotBlank
    private String numeroPermis;

    @NotNull
    private LocalDate dateNaissance;

    @NotNull
    private LocalDate dateObtentionPermis;

    @NotBlank
    @Size(min = 8, max = 72)
    @JsonAlias("password")
    private String motDePasse;

    @NotNull
    private AccountType typeCompte = AccountType.CLIENT;

    private Long agenceDemandeeId;

    private String agenceNom;
    private String agenceVille;
    private String agenceAdresse;
    private String agenceTelephone;
    private String agenceEmail;
}
