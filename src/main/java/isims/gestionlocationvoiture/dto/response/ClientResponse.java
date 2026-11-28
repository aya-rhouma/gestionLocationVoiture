package isims.gestionlocationvoiture.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ClientResponse {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String numeroPermis;
    private LocalDate dateNaissance;
    private LocalDate dateObtentionPermis;
}
