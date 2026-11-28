package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agences")
@Getter
@Setter
@NoArgsConstructor
public class Agence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String nom;
    @Column(length = 100)
    private String ville;
    @Column(length = 255)
    private String adresse;
    @Column(length = 30)
    private String telephone;
    @Column(nullable = false, length = 180)
    private String email;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fraisTransfert = BigDecimal.ZERO;
    @OneToMany(mappedBy = "agence", fetch = FetchType.LAZY)
    private List<Vehicule> vehicules = new ArrayList<>();
}
