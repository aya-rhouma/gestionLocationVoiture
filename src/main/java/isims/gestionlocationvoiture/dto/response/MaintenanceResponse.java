package isims.gestionlocationvoiture.dto.response;

import isims.gestionlocationvoiture.entities.StatutMaintenance;

import java.time.LocalDate;

public record MaintenanceResponse(
        Long id,
        Long vehiculeId,
        String description,
        LocalDate dateDebut,
        LocalDate dateFin,
        Integer kilometrage,
        StatutMaintenance statut) {
}
