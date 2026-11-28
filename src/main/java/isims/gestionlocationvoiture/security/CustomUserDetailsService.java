package isims.gestionlocationvoiture.security;

import isims.gestionlocationvoiture.dao.UtilisateurRepository;
import isims.gestionlocationvoiture.entities.Utilisateur;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UtilisateurRepository utilisateurRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));

        String[] authorities = utilisateur.getRoles().stream()
                .map(role -> role.getNom().startsWith("ROLE_") ? role.getNom() : "ROLE_" + role.getNom())
                .toArray(String[]::new);
        return User.withUsername(utilisateur.getEmail())
                .password(utilisateur.getMotDePasse())
                .authorities(authorities)
                .disabled(!utilisateur.isActif())
                .build();
    }
}
