package isims.gestionlocationvoiture.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "contrats")
@Getter
@Setter
@NoArgsConstructor
public class Contrat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false, unique = true)
    private Reservation reservation;
    @Column(nullable = false, unique = true, length = 80)
    private String reference;
    @Column(nullable = false)
    private LocalDateTime dateCreation;
    private LocalDateTime dateRemise;
    private LocalDateTime dateRetourEffective;
    private Integer kilometrageDepart;
    private Integer kilometrageRetour;
    private Integer niveauCarburantDepart;
    private Integer niveauCarburantRetour;
    @Column(length = 2000)
    private String observations;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private Agent agent;
}
