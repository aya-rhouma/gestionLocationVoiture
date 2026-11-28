package isims.gestionlocationvoiture.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import isims.gestionlocationvoiture.entities.Carburant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VehiculeRequest {

    @NotBlank
    private String marque;

    @NotBlank
    private String modele;

    @Positive
    private Integer annee;

    @NotBlank
    private String boiteVitesse;

    @NotBlank
    private String immatriculation;

    @Positive
    private double prixJournalier;

    private Long categorieId;
    private String categorieNom;
    private Long agenceId;
    private Carburant carburant;

    @Positive
    private Integer nombrePlaces;

    @PositiveOrZero
    private Integer kilometrage;
}
