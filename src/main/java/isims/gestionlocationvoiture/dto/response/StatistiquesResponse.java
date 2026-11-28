package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record StatistiquesResponse(
        long nombreReservations,
        long reservationsActives,
        BigDecimal chiffreAffaires,
        long nombreVehicules,
        long vehiculesDisponibles,
        long maintenancesEnCours,
        Map<String, Long> reservationsParStatut,
        List<StatistiquesMensuellesResponse> evolutionMensuelle) {
}
