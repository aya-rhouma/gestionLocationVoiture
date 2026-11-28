package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reservations", indexes = {
        @Index(name = "idx_reservation_vehicle_period", columnList = "vehicule_id,date_debut,date_fin"),
        @Index(name = "idx_reservation_status", columnList = "statut")
})
@Getter
@Setter
@NoArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicule_id", nullable = false)
    private Vehicule vehicule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agence_depart_id", nullable = false)
    private Agence agenceDepart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agence_retour_id", nullable = false)
    private Agence agenceRetour;

    @Column(name = "date_debut", nullable = false)
    private LocalDateTime dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDateTime dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReservation statut = StatutReservation.EN_ATTENTE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal acompteRequis = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal acomptePaye = BigDecimal.ZERO;

    private Integer kilometrageDepart;
    private Integer kilometrageRetour;
    private Integer niveauCarburantDepart;
    private Integer niveauCarburantRetour;
    private LocalDateTime dateRetourEffective;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fraisSupplementaires = BigDecimal.ZERO;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneOption> options = new ArrayList<>();

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Paiement> paiements = new ArrayList<>();

    @OneToOne(mappedBy = "reservation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Contrat contrat;

    public void ajouterPaiement(Paiement paiement) {
        paiements.add(paiement);
        paiement.setReservation(this);
    }

    public void ajouterOption(LigneOption option) {
        options.add(option);
        option.setReservation(this);
    }
}
