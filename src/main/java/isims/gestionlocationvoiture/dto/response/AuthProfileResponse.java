package isims.gestionlocationvoiture.dto.response;

import java.util.Set;

public record AuthProfileResponse(
        String email,
        Set<String> roles,
        Long clientId,
        Long agentAgencyId,
        String roleDemande,
        String nom,
        String prenom,
        String telephone
) {
}
