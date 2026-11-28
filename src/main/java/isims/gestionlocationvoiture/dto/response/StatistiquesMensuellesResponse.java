package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record StatistiquesMensuellesResponse(String mois, long reservations, BigDecimal chiffreAffaires) {
}
