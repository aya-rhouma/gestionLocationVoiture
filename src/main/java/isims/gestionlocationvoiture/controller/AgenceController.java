package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dao.AgenceRepository;
import isims.gestionlocationvoiture.dao.AgentRepository;
import isims.gestionlocationvoiture.dao.ReservationRepository;
import isims.gestionlocationvoiture.dao.VehiculeRepository;
import isims.gestionlocationvoiture.dto.response.AgenceResponse;
import isims.gestionlocationvoiture.dto.request.AgenceRequest;
import isims.gestionlocationvoiture.entities.Agence;
import isims.gestionlocationvoiture.entities.Agent;
import isims.gestionlocationvoiture.security.AuthorizationService;
import isims.gestionlocationvoiture.exception.ResourceNotFoundException;
import isims.gestionlocationvoiture.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/agences")
@RequiredArgsConstructor
public class AgenceController {
    private final AgenceRepository agenceRepository;
    private final AgentRepository agentRepository;
    private final ReservationRepository reservationRepository;
    private final VehiculeRepository vehiculeRepository;
    private final AuthorizationService authorizationService;

    @GetMapping
    public List<AgenceResponse> lister() {
        return agenceRepository.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/ma")
    @PreAuthorize("hasRole('AGENT')")
    public AgenceResponse monAgence() {
        Long agenceId = authorizationService.currentAgentAgencyId();
        return agenceRepository.findById(agenceId).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable"));
    }

    @PutMapping("/ma")
    @PreAuthorize("hasRole('AGENT')")
    public AgenceResponse modifierMonAgence(@Valid @RequestBody AgenceRequest request) {
        Long agenceId = authorizationService.currentAgentAgencyId();
        Agence agence = agenceRepository.findById(agenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable"));
        agence.setNom(request.getNom());
        agence.setVille(request.getVille());
        agence.setAdresse(request.getAdresse());
        agence.setTelephone(request.getTelephone());
        agence.setEmail(request.getEmail());
        return toResponse(agenceRepository.save(agence));
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public AgenceResponse creer(@Valid @RequestBody AgenceRequest request) {
        return toResponse(agenceRepository.save(apply(new Agence(), request)));
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public AgenceResponse modifier(@PathVariable Long id, @Valid @RequestBody AgenceRequest request) {
        Agence agence = agenceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Agence introuvable"));
        return toResponse(agenceRepository.save(apply(agence, request)));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void supprimer(@PathVariable Long id) {
        if (!agenceRepository.existsById(id)) throw new ResourceNotFoundException("Agence introuvable");
        if (agentRepository.existsByAgence_Id(id)) {
            throw new BusinessException("Cette agence ne peut pas être supprimée : un agent y est encore affecté.");
        }
        if (vehiculeRepository.countAllRowsByAgenceId(id) > 0) {
            throw new BusinessException("Cette agence ne peut pas être supprimée : supprimez ou réaffectez d’abord ses véhicules.");
        }
        if (reservationRepository.countUsingAgency(id) > 0) {
            throw new BusinessException("Cette agence ne peut pas être supprimée : elle est référencée par des réservations.");
        }
        agenceRepository.deleteById(id);
    }

    private Agence apply(Agence agence, AgenceRequest request) {
        agence.setNom(request.getNom()); agence.setVille(request.getVille()); agence.setAdresse(request.getAdresse());
        agence.setTelephone(request.getTelephone()); agence.setEmail(request.getEmail());
        agence.setFraisTransfert(request.getFraisTransfert() == null ? BigDecimal.ZERO : request.getFraisTransfert());
        return agence;
    }

    private AgenceResponse toResponse(Agence agence) {
        String proprietaireNom = agentRepository.findByAgence_Id(agence.getId()).stream()
                .findFirst().map(Agent::getNom).orElse(null);
        return new AgenceResponse(agence.getId(), agence.getNom(), agence.getVille(), agence.getAdresse(),
                agence.getTelephone(), agence.getEmail(), agence.getFraisTransfert(), proprietaireNom);
    }
}
