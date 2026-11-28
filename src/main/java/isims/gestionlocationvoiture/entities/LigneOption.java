package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "lignes_options")
@Getter
@Setter
@NoArgsConstructor
public class LigneOption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "option_id", nullable = false)
    private Option option;
    @Column(nullable = false)
    private Integer quantite = 1;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;
}
