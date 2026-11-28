package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dto.request.VehiculeRequest;
import isims.gestionlocationvoiture.dto.response.VehiculeResponse;
import isims.gestionlocationvoiture.dto.request.RechercheVehiculeRequest;
import isims.gestionlocationvoiture.dto.response.VehiculeDisponibleResponse;
import isims.gestionlocationvoiture.security.AuthorizationService;
import isims.gestionlocationvoiture.service.interfaces.IReservationService;
import isims.gestionlocationvoiture.service.interfaces.IVehiculeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/v1/vehicules")
@RequiredArgsConstructor
@Tag(name = "Véhicules")
public class VehiculeController {

    private final IVehiculeService vehiculeService;
    private final IReservationService reservationService;
    private final AuthorizationService authorizationService;

    @PostMapping
    @PreAuthorize("!hasRole('ADMIN') and hasAnyRole('GESTIONNAIRE_FLOTTE', 'AGENT')")
    public ResponseEntity<VehiculeResponse> ajouter(
            @Valid @RequestBody VehiculeRequest request) {

        if (authorizationService.isCurrentUserInRole("AGENT")) {
            request.setAgenceId(authorizationService.currentAgentAgencyId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(vehiculeService.ajouterVehicule(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForVehicule(#p0))")
    public ResponseEntity<VehiculeResponse> obtenir(@P("id") @PathVariable Long id) {

        return ResponseEntity.ok(
                vehiculeService.obtenirVehicule(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE', 'AGENT')")
    public ResponseEntity<List<VehiculeResponse>> obtenirTous() {
        List<VehiculeResponse> vehicules = vehiculeService.obtenirTousLesVehicules();
        if (authorizationService.isCurrentUserInRole("AGENT")) {
            Long agenceId = authorizationService.currentAgentAgencyId();
            vehicules = vehicules.stream()
                    .filter(vehicule -> agenceId.equals(vehicule.getAgenceId()))
                    .toList();
        }
        return ResponseEntity.ok(
                vehicules);
    }

    @GetMapping("/catalogue")
    public ResponseEntity<List<VehiculeResponse>> catalogueClient() {
        return ResponseEntity.ok(vehiculeService.obtenirTousLesVehicules());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForVehicule(#p0))")
    public ResponseEntity<VehiculeResponse> modifier(@P("id") @PathVariable Long id,
                                                       @Valid @RequestBody VehiculeRequest request) {
        if (authorizationService.isCurrentUserInRole("AGENT")) {
            request.setAgenceId(authorizationService.currentAgentAgencyId());
        }
        return ResponseEntity.ok(vehiculeService.modifierVehicule(id, request));
    }

    @GetMapping("/disponibles")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE', 'AGENT', 'CLIENT')")
    @Operation(summary = "Lister les véhicules disponibles pour une période")
    public List<VehiculeDisponibleResponse> vehiculesDisponibles(
            @P("agenceId") @RequestParam Long agenceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            @RequestParam(required = false) String categorie) {
        if (authorizationService.isCurrentUserInRole("AGENT")
                && !authorizationService.isAgentForAgency(agenceId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Un agent ne peut consulter que les véhicules de son agence");
        }
        RechercheVehiculeRequest criteria = new RechercheVehiculeRequest();
        criteria.setAgenceId(agenceId);
        criteria.setDateDebut(debut.atStartOfDay());
        criteria.setDateFin(fin.atStartOfDay());
        criteria.setCategorie(categorie);
        return reservationService.rechercherVehiculesDisponibles(criteria);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForVehicule(#p0))")
    public ResponseEntity<Void> supprimer(@P("id") @PathVariable Long id) {
        vehiculeService.supprimerVehicule(id);
        return ResponseEntity.noContent().build();
    }
}
