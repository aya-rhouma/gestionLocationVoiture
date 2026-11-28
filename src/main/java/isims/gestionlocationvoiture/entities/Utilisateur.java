package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "utilisateurs")
@Getter
@Setter
@NoArgsConstructor
public class Utilisateur {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 180)
    private String email;
    @Column(length = 100)
    private String nom;
    @Column(length = 100)
    private String prenom;
    @Column(length = 30)
    private String telephone;
    @Column(nullable = false)
    private String motDePasse;
    @Column(nullable = false)
    private boolean actif = true;
    @Column(length = 50)
    private String roleDemande;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agence_demandee_id")
    private Agence agenceDemandee;
    @Column(name = "agence_demandee_nom", length = 120)
    private String agenceDemandeeNom;
    @Column(name = "agence_demandee_ville", length = 100)
    private String agenceDemandeeVille;
    @Column(name = "agence_demandee_adresse", length = 255)
    private String agenceDemandeeAdresse;
    @Column(name = "agence_demandee_telephone", length = 30)
    private String agenceDemandeeTelephone;
    @Column(name = "agence_demandee_email", length = 180)
    private String agenceDemandeeEmail;
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "utilisateur_roles",
            joinColumns = @JoinColumn(name = "utilisateur_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();
}
