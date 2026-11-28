package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record VehiculeDisponibleResponse(
        Long vehiculeId,
        String marque,
        String modele,
        String categorie,
        String carburant,
        Integer nombrePlaces,
        BigDecimal prixEstime) {
}
