package isims.gestionlocationvoiture.security;

import isims.gestionlocationvoiture.dao.AgentRepository;
import isims.gestionlocationvoiture.dao.ClientRepository;
import isims.gestionlocationvoiture.dao.ContratRepository;
import isims.gestionlocationvoiture.dao.ReservationRepository;
import isims.gestionlocationvoiture.dao.VehiculeRepository;
import isims.gestionlocationvoiture.entities.Agent;
import isims.gestionlocationvoiture.entities.Client;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("authorizationService")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthorizationService {
    private final ClientRepository clientRepository;
    private final AgentRepository agentRepository;
    private final ReservationRepository reservationRepository;
    private final ContratRepository contratRepository;
    private final VehiculeRepository vehiculeRepository;

    public boolean isCurrentClientEmail(String email) {
        return email != null && email.equalsIgnoreCase(currentEmail());
    }

    public boolean isCurrentClientId(Long clientId) {
        return isClientProfileOwner(clientId);
    }

    public boolean isCurrentUserInRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    public boolean isClientProfileOwner(Long clientId) {
        return clientId != null
                && clientRepository.existsByIdAndEmailIgnoreCase(clientId, currentEmail());
    }

    public boolean isAgentForClient(Long clientId) {
        Long agencyId = currentAgentAgencyIdOrNull();
        return clientId != null && agencyId != null
                && clientRepository.existsByIdAndAgence(clientId, agencyId);
    }

    public java.util.Set<Long> currentAgentClientIds() {
        return java.util.Set.copyOf(clientRepository.findClientIdsByAgenceId(currentAgentAgencyId()));
    }

    public boolean isClientOwnerOfReservation(Long reservationId) {
        return reservationId != null
                && reservationRepository.existsByIdAndClientEmailIgnoreCase(reservationId, currentEmail());
    }

    public boolean isAgentForReservation(Long reservationId) {
        Long agencyId = currentAgentAgencyIdOrNull();
        return reservationId != null && agencyId != null
                && reservationRepository.existsByIdAndAgence(reservationId, agencyId);
    }

    public boolean isAgentForContract(Long contractId) {
        Long agencyId = currentAgentAgencyIdOrNull();
        return contractId != null && agencyId != null
                && contratRepository.existsByIdAndAgence(contractId, agencyId);
    }

    public boolean canAgentReturnReservation(Long reservationId, Long targetAgencyId) {
        return isAgentForReservation(reservationId)
                && (targetAgencyId == null || isAgentForAgency(targetAgencyId));
    }

    public boolean canAgentReturnContract(Long contractId, Long targetAgencyId) {
        return isAgentForContract(contractId)
                && (targetAgencyId == null || isAgentForAgency(targetAgencyId));
    }

    public boolean isAgentForAgency(Long agencyId) {
        Long currentAgencyId = currentAgentAgencyIdOrNull();
        return agencyId != null && agencyId.equals(currentAgencyId);
    }

    public boolean isAgentForVehicule(Long vehiculeId) {
        Long agencyId = currentAgentAgencyIdOrNull();
        return vehiculeId != null && agencyId != null
                && vehiculeRepository.existsByIdAndAgence(vehiculeId, agencyId);
    }

    public boolean canSearchClientReservations(Long clientId) {
        Client client = currentClientOrNull();
        return client != null && (clientId == null || client.getId().equals(clientId));
    }

    public boolean canSearchAgencyReservations(Long agencyId) {
        Long currentAgencyId = currentAgentAgencyIdOrNull();
        return currentAgencyId != null && (agencyId == null || currentAgencyId.equals(agencyId));
    }

    public Long currentClientId() {
        Client client = currentClientOrNull();
        if (client == null) {
            throw new AccessDeniedException("Aucun profil client n'est associé à ce compte");
        }
        return client.getId();
    }

    public Long currentAgentAgencyId() {
        Long agencyId = currentAgentAgencyIdOrNull();
        if (agencyId == null) {
            throw new AccessDeniedException("Aucune agence n'est associée à ce compte agent");
        }
        return agencyId;
    }

    private Client currentClientOrNull() {
        return clientRepository.findByEmailIgnoreCase(currentEmail()).orElse(null);
    }

    private Long currentAgentAgencyIdOrNull() {
        return agentRepository.findByUtilisateurEmailIgnoreCase(currentEmail())
                .map(Agent::getAgence)
                .map(agency -> agency.getId())
                .orElse(null);
    }

    private String currentEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null) {
            throw new AccessDeniedException("Authentification requise");
        }
        return authentication.getName();
    }
}
