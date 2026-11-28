package isims.gestionlocationvoiture.security;

import io.jsonwebtoken.JwtException;
import isims.gestionlocationvoiture.dao.ClientRepository;
import isims.gestionlocationvoiture.dao.AgenceRepository;
import isims.gestionlocationvoiture.dao.AgentRepository;
import isims.gestionlocationvoiture.dao.RoleRepository;
import isims.gestionlocationvoiture.dao.UtilisateurRepository;
import isims.gestionlocationvoiture.dto.request.LoginRequest;
import isims.gestionlocationvoiture.dto.request.AccountType;
import isims.gestionlocationvoiture.dto.request.RegisterRequest;
import isims.gestionlocationvoiture.dto.request.UpdateAccountRequest;
import isims.gestionlocationvoiture.dto.request.ClientRequest;
import isims.gestionlocationvoiture.dto.response.LoginResponse;
import isims.gestionlocationvoiture.dto.response.AuthProfileResponse;
import isims.gestionlocationvoiture.entities.Role;
import isims.gestionlocationvoiture.entities.Agent;
import isims.gestionlocationvoiture.entities.Agence;
import isims.gestionlocationvoiture.entities.Client;
import isims.gestionlocationvoiture.entities.Utilisateur;
import isims.gestionlocationvoiture.service.interfaces.IClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UtilisateurRepository utilisateurRepository;
    private final ClientRepository clientRepository;
    private final IClientService clientService;
    private final AgentRepository agentRepository;
    private final AgenceRepository agenceRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée");
        }
        if (clientRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un profil client existe déjà pour cette adresse; contactez un administrateur");
        }

        Role clientRole = roleRepository.findByNomIgnoreCase("CLIENT")
                .orElseGet(() -> roleRepository.save(createClientRole()));
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(email);
        utilisateur.setNom(request.getNom());
        utilisateur.setPrenom(request.getPrenom());
        utilisateur.setTelephone(request.getTelephone());
        utilisateur.setMotDePasse(passwordEncoder.encode(request.getMotDePasse()));
        utilisateur.setRoles(Set.of(clientRole));
        if (request.getTypeCompte() != AccountType.CLIENT) {
            utilisateur.setRoleDemande(request.getTypeCompte().name());
        }
        if (request.getTypeCompte() == AccountType.AGENT) {
            if (request.getAgenceNom() == null || request.getAgenceNom().isBlank()
                    || request.getAgenceVille() == null || request.getAgenceVille().isBlank()
                    || request.getAgenceAdresse() == null || request.getAgenceAdresse().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Le nom, la ville et l’adresse de l’agence sont obligatoires");
            }
            utilisateur.setAgenceDemandeeNom(request.getAgenceNom().trim());
            utilisateur.setAgenceDemandeeVille(request.getAgenceVille().trim());
            utilisateur.setAgenceDemandeeAdresse(request.getAgenceAdresse().trim());
            utilisateur.setAgenceDemandeeTelephone(request.getAgenceTelephone());
            utilisateur.setAgenceDemandeeEmail(request.getAgenceEmail() == null || request.getAgenceEmail().isBlank()
                    ? email : request.getAgenceEmail().trim().toLowerCase(Locale.ROOT));
        } else if (request.getAgenceDemandeeId() != null || request.getAgenceNom() != null
                || request.getAgenceVille() != null || request.getAgenceAdresse() != null
                || request.getAgenceTelephone() != null || request.getAgenceEmail() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L’agence souhaitée ne concerne que les demandes Agent");
        }

        try {
            utilisateurRepository.saveAndFlush(utilisateur);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette adresse e-mail est déjà utilisée", exception);
        }
        ClientRequest clientRequest = new ClientRequest();
        clientRequest.setNom(request.getNom());
        clientRequest.setPrenom(request.getPrenom());
        clientRequest.setEmail(email);
        clientRequest.setTelephone(request.getTelephone());
        clientRequest.setNumeroPermis(request.getNumeroPermis());
        clientRequest.setDateNaissance(request.getDateNaissance());
        clientRequest.setDateObtentionPermis(request.getDateObtentionPermis());
        clientService.ajouterClient(clientRequest);
        return createTokenResponse(userDetailsService.loadUserByUsername(email));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getMotDePasse()));
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }
        return createTokenResponse(userDetailsService.loadUserByUsername(email));
    }

    @Transactional(readOnly = true)
    public LoginResponse refresh(String refreshToken) {
        final String username;
        try {
            username = jwtService.extractUsername(refreshToken);
            if (!jwtService.isRefreshTokenValid(refreshToken, username)) {
                throw unauthorizedRefreshToken();
            }
        } catch (JwtException | IllegalArgumentException exception) {
            throw unauthorizedRefreshToken();
        }

        try {
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            if (!userDetails.isEnabled()) {
                throw unauthorizedRefreshToken();
            }
            return createTokenResponse(userDetails);
        } catch (UsernameNotFoundException exception) {
            throw unauthorizedRefreshToken();
        }
    }

    @Transactional(readOnly = true)
    public AuthProfileResponse profil(UserDetails userDetails) {
        Set<String> roles = userDetails.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.toUnmodifiableSet());
        var client = clientRepository.findByEmailIgnoreCase(userDetails.getUsername());
        Long clientId = client.map(Client::getId).orElse(null);
        Long agentAgencyId = agentRepository.findByUtilisateurEmailIgnoreCase(userDetails.getUsername())
                .map(agent -> agent.getAgence().getId())
                .orElse(null);
        String requestedRole = utilisateurRepository.findByEmailIgnoreCase(userDetails.getUsername())
                .map(Utilisateur::getRoleDemande)
                .orElse(null);
        Utilisateur utilisateur = utilisateurRepository.findByEmailIgnoreCase(userDetails.getUsername()).orElse(null);
        return new AuthProfileResponse(userDetails.getUsername(), roles, clientId, agentAgencyId, requestedRole,
                utilisateur != null && utilisateur.getNom() != null ? utilisateur.getNom()
                        : client.map(Client::getNom).orElse(null),
                utilisateur != null && utilisateur.getPrenom() != null ? utilisateur.getPrenom()
                        : client.map(Client::getPrenom).orElse(null),
                utilisateur != null && utilisateur.getTelephone() != null ? utilisateur.getTelephone()
                        : client.map(Client::getTelephone).orElse(null));
    }

    @Transactional
    public LoginResponse modifierCompte(UserDetails currentUser, UpdateAccountRequest request) {
        String currentEmail = normalizeEmail(currentUser.getUsername());
        String updatedEmail = normalizeEmail(request.getEmail());
        Utilisateur utilisateur = utilisateurRepository.findByEmailIgnoreCase(currentEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        if (!currentEmail.equals(updatedEmail)
                && (utilisateurRepository.existsByEmailIgnoreCase(updatedEmail)
                || clientRepository.existsByEmailIgnoreCase(updatedEmail))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée");
        }
        if (request.getNouveauMotDePasse() != null && !request.getNouveauMotDePasse().isBlank()) {
            if (request.getMotDePasseActuel() == null
                    || !passwordEncoder.matches(request.getMotDePasseActuel(), utilisateur.getMotDePasse())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe actuel est incorrect");
            }
            utilisateur.setMotDePasse(passwordEncoder.encode(request.getNouveauMotDePasse()));
        }
        utilisateur.setEmail(updatedEmail);
        utilisateur.setNom(request.getNom().trim());
        utilisateur.setPrenom(request.getPrenom().trim());
        utilisateur.setTelephone(request.getTelephone());
        utilisateurRepository.save(utilisateur);
        clientRepository.findByEmailIgnoreCase(currentEmail).ifPresent(client -> {
            client.setEmail(updatedEmail);
            client.setNom(request.getNom().trim());
            client.setPrenom(request.getPrenom().trim());
            client.setTelephone(request.getTelephone());
            clientRepository.save(client);
        });
        agentRepository.findByUtilisateurEmailIgnoreCase(updatedEmail).ifPresent(agent -> {
            agent.setNom(request.getPrenom().trim() + " " + request.getNom().trim());
            agentRepository.save(agent);
        });
        return createTokenResponse(userDetailsService.loadUserByUsername(updatedEmail));
    }

    @Transactional(readOnly = true)
    public List<RoleRequestView> roleRequests() {
        return utilisateurRepository.findAllByRoleDemandeIsNotNullOrderByIdAsc().stream()
                .filter(user -> user.getRoleDemande() != null && !user.getRoleDemande().isBlank())
                .map(user -> new RoleRequestView(user.getId(), user.getEmail(),
                        normalizeRole(user.getRoleDemande()),
                        user.getAgenceDemandee() == null ? null : user.getAgenceDemandee().getId(),
                        user.getAgenceDemandeeNom(), user.getAgenceDemandeeVille(),
                        user.getAgenceDemandeeAdresse(), user.getAgenceDemandeeTelephone(),
                        user.getAgenceDemandeeEmail()))
                .toList();
    }

    @Transactional
    public void approveRoleRequest(Long userId, Long agencyId) {
        Utilisateur utilisateur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        String requestedRole = normalizeRole(utilisateur.getRoleDemande());
        if (requestedRole == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucune demande de rôle en attente");
        }
        if (!"AGENT".equals(requestedRole) && !"GESTIONNAIRE_FLOTTE".equals(requestedRole)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le rôle demandé n’est pas autorisé");
        }

        Role role = roleRepository.findByNomIgnoreCase(requestedRole)
                .orElseGet(() -> roleRepository.save(createRole(requestedRole)));

        if ("AGENT".equals(requestedRole)) {
            Agence agence;
            if (agencyId != null) {
                agence = agenceRepository.findById(agencyId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agence introuvable"));
            } else if (utilisateur.getAgenceDemandee() != null) {
                agence = utilisateur.getAgenceDemandee();
            } else if (utilisateur.getAgenceDemandeeNom() != null) {
                agence = new Agence();
                agence.setNom(utilisateur.getAgenceDemandeeNom());
                agence.setVille(utilisateur.getAgenceDemandeeVille());
                agence.setAdresse(utilisateur.getAgenceDemandeeAdresse());
                agence.setTelephone(utilisateur.getAgenceDemandeeTelephone());
                agence.setEmail(utilisateur.getAgenceDemandeeEmail() == null
                        ? utilisateur.getEmail() : utilisateur.getAgenceDemandeeEmail());
                agence = agenceRepository.save(agence);
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Une agence ou des informations d’agence sont nécessaires pour valider le compte Agent");
            }
            Client client = clientRepository.findByEmailIgnoreCase(utilisateur.getEmail())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Le profil client doit être créé avant la validation"));
            Agent agent = agentRepository.findByUtilisateurEmailIgnoreCase(utilisateur.getEmail())
                    .orElseGet(Agent::new);
            agent.setNom(client.getPrenom() + " " + client.getNom());
            agent.setAgence(agence);
            agent.setUtilisateur(utilisateur);
            agentRepository.save(agent);
        }

        // A request approval grants the requested profile only; it must never
        // preserve an unrelated elevated role such as ADMIN on the account.
        utilisateur.getRoles().clear();
        utilisateur.getRoles().add(role);
        utilisateur.setRoleDemande(null);
        utilisateurRepository.save(utilisateur);
    }

    public record RoleRequestView(Long utilisateurId, String email, String roleDemande, Long agenceDemandeeId,
                                  String agenceNom, String agenceVille, String agenceAdresse,
                                  String agenceTelephone, String agenceEmail) {
    }

    private LoginResponse createTokenResponse(UserDetails userDetails) {
        return new LoginResponse(
                jwtService.generateAccessToken(userDetails),
                jwtService.generateRefreshToken(userDetails.getUsername()),
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds());
    }

    private Role createClientRole() {
        return createRole("CLIENT");
    }

    private Role createRole(String name) {
        Role role = new Role();
        role.setNom(name);
        return role;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeRole(String role) {
        if (role == null) return null;
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        return normalized.startsWith("ROLE_") ? normalized.substring("ROLE_".length()) : normalized;
    }

    private ResponseStatusException unauthorizedRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Jeton de rafraîchissement invalide");
    }
}
