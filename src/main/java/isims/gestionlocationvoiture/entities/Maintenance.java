package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "maintenances")
@Getter
@Setter
@NoArgsConstructor
public class Maintenance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicule_id", nullable = false)
    private Vehicule vehicule;
    @Column(nullable = false, length = 500)
    private String description;
    @Column(nullable = false)
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private Integer kilometrage;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutMaintenance statut = StatutMaintenance.PLANIFIEE;
    private LocalDateTime creeLe = LocalDateTime.now();
}
