package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "paiements")
@Getter
@Setter
@NoArgsConstructor
public class Paiement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;
    @Column(nullable = false)
    private LocalDateTime datePaiement = LocalDateTime.now();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypePaiement type = TypePaiement.ACOMPTE;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModePaiement mode = ModePaiement.VIREMENT;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutPaiement statut = StatutPaiement.VALIDE;
}
