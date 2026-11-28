package isims.gestionlocationvoiture.dto.response;

import isims.gestionlocationvoiture.entities.Carburant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VehiculeResponse {

    private Long id;
    private String marque;
    private String modele;
    private Integer annee;
    private String boiteVitesse;
    private String immatriculation;
    private double prixJournalier;
    private Long categorieId;
    private String categorieNom;
    private Long agenceId;
    private Carburant carburant;
    private Integer nombrePlaces;
    private Integer kilometrage;
}
