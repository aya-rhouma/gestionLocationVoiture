package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "options")
@Getter
@Setter
@NoArgsConstructor
public class Option {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String nom;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix = BigDecimal.ZERO;
    @Column(nullable = false)
    private boolean tarifJournalier = true;
    @OneToMany(mappedBy = "option", fetch = FetchType.LAZY)
    private List<LigneOption> lignes = new ArrayList<>();
}
