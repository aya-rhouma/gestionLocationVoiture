package isims.gestionlocationvoiture.dto.response;

import java.math.BigDecimal;

public record AgenceResponse(Long id, String nom, String ville, String adresse, String telephone,
                             String email, BigDecimal fraisTransfert, String proprietaireNom) {
}
