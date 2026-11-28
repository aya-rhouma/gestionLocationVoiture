package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record CategorieResponse(Long id, String nom, BigDecimal tarifJournalier, BigDecimal caution) {
}
