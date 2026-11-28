package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record SimulationReservationResponse(
        int nombreJours,
        BigDecimal prixTotal,
        BigDecimal acompteRequis) {
}
