package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Categorie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String nom;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal tarifJournalier = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal caution = BigDecimal.ZERO;
    @OneToMany(mappedBy = "categorie", fetch = FetchType.LAZY)
    private List<Vehicule> vehicules = new ArrayList<>();
    @OneToMany(mappedBy = "categorie", fetch = FetchType.LAZY)
    private List<TarifSaisonnier> tarifsSaisonniers = new ArrayList<>();
}
