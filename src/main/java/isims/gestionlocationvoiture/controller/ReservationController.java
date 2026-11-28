package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dto.request.CreateReservationRequest;
import isims.gestionlocationvoiture.dto.request.RechercheReservationRequest;
import isims.gestionlocationvoiture.dto.request.RechercheVehiculeRequest;
import isims.gestionlocationvoiture.dto.request.SimulationReservationRequest;
import isims.gestionlocationvoiture.dto.response.MaintenanceResponse;
import isims.gestionlocationvoiture.dto.response.ReservationResponse;
import isims.gestionlocationvoiture.dto.response.SimulationReservationResponse;
import isims.gestionlocationvoiture.dto.response.VehiculeDisponibleResponse;
import isims.gestionlocationvoiture.entities.StatutReservation;
import isims.gestionlocationvoiture.entities.ModePaiement;
import isims.gestionlocationvoiture.security.AuthorizationService;
import isims.gestionlocationvoiture.service.interfaces.IReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
@Tag(name = "Réservations", description = "Simulation et gestion des réservations")
public class ReservationController {
    private final IReservationService reservationService;
    private final AuthorizationService authorizationService;

    @PostMapping("/simulation")
    @Operation(summary = "Simuler le prix d'une réservation sans l'enregistrer")
    public SimulationReservationResponse simuler(@Valid @RequestBody SimulationReservationRequest request) {
        return reservationService.simulerReservation(request);
    }

    @PostMapping
    @Operation(summary = "Créer une réservation")
    @PreAuthorize("hasRole('ADMIN') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForAgency(#request.agenceDepartId)) "
            + "or (hasRole('CLIENT') and @authorizationService.isCurrentClientId(#request.clientId))")
    public ResponseEntity<ReservationResponse> creer(
            @P("request") @Valid @RequestBody CreateReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.creerReservation(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#id)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientOwnerOfReservation(#id))")
    public ReservationResponse obtenir(@P("id") @PathVariable Long id) {
        return reservationService.obtenirReservation(id);
    }

    @GetMapping
    @Operation(summary = "Rechercher des réservations avec pagination")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.canSearchAgencyReservations(null)) "
            + "or (hasRole('CLIENT') and @authorizationService.canSearchClientReservations(#clientId))")
    public Page<ReservationResponse> rechercher(
            @P("clientId") @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate au,
            Pageable pageable) {
        RechercheReservationRequest criteria = new RechercheReservationRequest();
        criteria.setClientId(clientId);
        criteria.setStatut(statut);
        criteria.setDateDebut(du == null ? null : du.atStartOfDay());
        criteria.setDateFin(au == null ? null : au.plusDays(1).atStartOfDay());
        if (authorizationService.isCurrentUserInRole("CLIENT")) {
            criteria.setClientId(authorizationService.currentClientId());
        } else if (authorizationService.isCurrentUserInRole("AGENT")) {
            criteria.setAgenceId(authorizationService.currentAgentAgencyId());
        }
        return reservationService.rechercherReservations(criteria, pageable);
    }

    @PostMapping("/{id}/confirmation")
    @Operation(summary = "Confirmer une réservation après paiement de l'acompte")
    @PreAuthorize("hasRole('ADMIN') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#p0)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientOwnerOfReservation(#p0))")
    public ReservationResponse confirmer(@P("id") @PathVariable Long id,
                                         @RequestParam BigDecimal montantPaye,
                                         @RequestParam(defaultValue = "VIREMENT") ModePaiement modePaiement) {
        return reservationService.confirmerReservation(id, montantPaye, modePaiement);
    }

    @PostMapping("/{id}/contrat")
    @Operation(summary = "Remettre le véhicule et créer le contrat de location")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#id))")
    public ReservationResponse remettreVehicule(@P("id") @PathVariable Long id) {
        return reservationService.demarrerLocation(id);
    }

    @PostMapping("/{id}/depart")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#id))")
    public ReservationResponse demarrer(@P("id") @PathVariable Long id,
                                        @RequestParam(required = false) Integer niveauCarburantDepart) {
        return reservationService.demarrerLocation(id, niveauCarburantDepart);
    }

    @PostMapping("/{id}/retour")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') "
            + "and @authorizationService.canAgentReturnReservation(#id, #agenceRetourId))")
    public BigDecimal retourner(@P("id") @PathVariable Long id, @RequestParam int kilometrage,
                                @P("agenceRetourId") @RequestParam(required = false) Long agenceRetourId,
                                @RequestParam(required = false) Integer niveauCarburantRetour) {
        return reservationService.retournerVehicule(id, kilometrage, agenceRetourId, niveauCarburantRetour);
    }

    @GetMapping("/{id}/remboursement")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#id)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientOwnerOfReservation(#id))")
    public BigDecimal remboursementPrevu(@P("id") @PathVariable Long id) {
        return reservationService.calculerRemboursementAnnulation(id);
    }

    @PatchMapping("/{id}/annulation")
    @Operation(summary = "Annuler une réservation")
    @PreAuthorize("hasRole('ADMIN') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#id)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientOwnerOfReservation(#id))")
    public BigDecimal annuler(@P("id") @PathVariable Long id) {
        return reservationService.annulerReservation(id);
    }

    @PostMapping("/recherche")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.canSearchAgencyReservations(#criteria.agenceId)) "
            + "or (hasRole('CLIENT') and @authorizationService.canSearchClientReservations(#criteria.clientId))")
    public Page<ReservationResponse> rechercherAncienFormat(
            @P("criteria") @RequestBody RechercheReservationRequest criteria, Pageable pageable) {
        if (authorizationService.isCurrentUserInRole("CLIENT")) {
            criteria.setClientId(authorizationService.currentClientId());
        } else if (authorizationService.isCurrentUserInRole("AGENT")) {
            criteria.setAgenceId(authorizationService.currentAgentAgencyId());
        }
        return reservationService.rechercherReservations(criteria, pageable);
    }

    @PostMapping("/vehicules-disponibles")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE', 'AGENT', 'CLIENT')")
    public List<VehiculeDisponibleResponse> vehiculesDisponiblesAncienFormat(
            @P("criteria") @Valid @RequestBody RechercheVehiculeRequest criteria) {
        if (authorizationService.isCurrentUserInRole("AGENT")
                && !authorizationService.isAgentForAgency(criteria.getAgenceId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Un agent ne peut consulter que les véhicules de son agence");
        }
        return reservationService.rechercherVehiculesDisponibles(criteria);
    }

    @GetMapping("/clients/{clientId}/historique")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('CLIENT') and @authorizationService.isClientProfileOwner(#clientId))")
    public List<ReservationResponse> historiqueClient(@P("clientId") @PathVariable Long clientId) {
        return reservationService.historiqueClient(clientId);
    }

    @GetMapping("/vehicules/{vehiculeId}/maintenances")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForVehicule(#vehiculeId))")
    public List<MaintenanceResponse> historiqueMaintenance(@P("vehiculeId") @PathVariable Long vehiculeId) {
        return reservationService.historiqueMaintenance(vehiculeId);
    }
}
