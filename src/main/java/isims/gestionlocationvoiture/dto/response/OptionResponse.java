package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record OptionResponse(Long id, String nom, BigDecimal prix, boolean tarifJournalier) {
}
