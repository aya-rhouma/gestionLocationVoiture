package isims.gestionlocationvoiture.security;

import isims.gestionlocationvoiture.dao.*;
import isims.gestionlocationvoiture.entities.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceRoleApprovalTest {
    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private AgenceRepository agenceRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock private org.springframework.security.authentication.AuthenticationManager authenticationManager;
    @Mock private CustomUserDetailsService userDetailsService;
    @Mock private JwtService jwtService;
    @InjectMocks private AuthService authService;

    @Test
    void approvingAgentRequestRemovesAnyPreexistingAdminRole() {
        Utilisateur user = new Utilisateur();
        user.setId(12L);
        user.setEmail("agent@example.com");
        user.setRoleDemande("AGENT");
        Role admin = role("ADMIN");
        Role clientRole = role("CLIENT");
        Role agentRole = role("AGENT");
        user.setRoles(new HashSet<>(Set.of(admin, clientRole)));

        Agence agency = new Agence();
        agency.setId(4L);
        Client client = new Client();
        client.setNom("Doe");
        client.setPrenom("Jane");
        Agent agent = new Agent();

        when(utilisateurRepository.findById(12L)).thenReturn(Optional.of(user));
        when(roleRepository.findByNomIgnoreCase("AGENT")).thenReturn(Optional.of(agentRole));
        when(agenceRepository.findById(4L)).thenReturn(Optional.of(agency));
        when(clientRepository.findByEmailIgnoreCase("agent@example.com")).thenReturn(Optional.of(client));
        when(agentRepository.findByUtilisateurEmailIgnoreCase("agent@example.com")).thenReturn(Optional.empty());
        when(agentRepository.save(any(Agent.class))).thenReturn(agent);
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(invocation -> invocation.getArgument(0));

        authService.approveRoleRequest(12L, 4L);

        assertEquals(Set.of(agentRole), user.getRoles());
        assertEquals(null, user.getRoleDemande());
    }

    private Role role(String name) {
        Role role = new Role();
        role.setNom(name);
        return role;
    }
}
