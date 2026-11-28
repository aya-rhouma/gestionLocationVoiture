package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dao.MaintenanceRepository;
import isims.gestionlocationvoiture.dto.response.MaintenanceResponse;
import isims.gestionlocationvoiture.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/maintenances")
@RequiredArgsConstructor
public class MaintenanceController {
    private final MaintenanceRepository maintenanceRepository;
    private final AuthorizationService authorizationService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE', 'AGENT')")
    public List<MaintenanceResponse> lister() {
        return maintenanceRepository.findAll().stream()
                .filter(maintenance -> !authorizationService.isCurrentUserInRole("AGENT")
                        || authorizationService.isAgentForVehicule(maintenance.getVehicule().getId()))
                .map(maintenance -> new MaintenanceResponse(
                        maintenance.getId(), maintenance.getVehicule().getId(), maintenance.getDescription(),
                        maintenance.getDateDebut(), maintenance.getDateFin(), maintenance.getKilometrage(),
                        maintenance.getStatut()))
                .toList();
    }
}
