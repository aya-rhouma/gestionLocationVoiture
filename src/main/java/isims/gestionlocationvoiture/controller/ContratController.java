package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dto.request.RetourContratRequest;
import isims.gestionlocationvoiture.service.interfaces.IReservationService;
import isims.gestionlocationvoiture.dto.response.ReservationResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/contrats")
@RequiredArgsConstructor
@Tag(name = "Contrats")
public class ContratController {
    private final IReservationService reservationService;

    @PostMapping("/{id}/retour")
    @Operation(summary = "Enregistrer le retour du véhicule associé au contrat")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') "
            + "and @authorizationService.canAgentReturnContract(#id, #request.agenceRetourId))")
    public BigDecimal enregistrerRetour(@P("id") @PathVariable Long id,
                                        @P("request") @Valid @RequestBody RetourContratRequest request) {
        return reservationService.retournerContrat(id, request.getKilometrage(), request.getAgenceRetourId(),
                request.getNiveauCarburantRetour());
    }

    @GetMapping("/reservations/{reservationId}/document")
    @Operation(summary = "Télécharger le document du contrat")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForReservation(#reservationId)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientOwnerOfReservation(#reservationId))")
    public ResponseEntity<byte[]> telechargerDocument(@P("reservationId") @PathVariable Long reservationId) {
        ReservationResponse reservation = reservationService.obtenirReservation(reservationId);
        if (reservation.getContratId() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Aucun contrat n'est associé à cette réservation");
        }
        String contenu = """
                CONTRAT DE LOCATION
                Référence : %s
                Réservation : %d
                Véhicule : %d
                Client : %d
                Départ : %s
                Retour prévu : %s
                Remise effective : %s
                Kilométrage au départ : %s km
                Carburant au départ : %s %%
                Retour effectif : %s
                Kilométrage au retour : %s km
                Carburant au retour : %s %%
                Prix total : %s
                """.formatted(reservation.getReferenceContrat(), reservation.getId(), reservation.getVehiculeId(),
                reservation.getClientId(), reservation.getDateDebut(), reservation.getDateFin(),
                valueOrDash(reservation.getDateRemise()), valueOrDash(reservation.getKilometrageDepart()),
                valueOrDash(reservation.getNiveauCarburantDepart()), reservation.getDateRetourEffective(),
                valueOrDash(reservation.getKilometrageRetour()), valueOrDash(reservation.getNiveauCarburantRetour()),
                reservation.getPrixTotal());
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"contrat-" + reservationId + ".txt\"")
                .body(contenu.getBytes(StandardCharsets.UTF_8));
    }

    private String valueOrDash(Object value) { return value == null ? "—" : value.toString(); }
}
