package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "tarifs_saisonniers", indexes = {
        @Index(name = "idx_tarif_season_dates", columnList = "date_debut,date_fin")
})
@Getter
@Setter
@NoArgsConstructor
public class TarifSaisonnier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;
    @Column(nullable = false, length = 100)
    private String nom;
    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;
    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;
    @Column(nullable = false, precision = 6, scale = 3)
    private BigDecimal coefficient = BigDecimal.ONE;
}
