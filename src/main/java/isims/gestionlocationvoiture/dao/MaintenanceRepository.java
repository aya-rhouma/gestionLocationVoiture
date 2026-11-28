package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Maintenance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {
    @Query("""
            select (count(m) > 0) from Maintenance m
            where m.vehicule.id = :vehiculeId
              and m.dateDebut <= :fin
              and (m.dateFin is null or m.dateFin >= :debut)
              and m.statut <> isims.gestionlocationvoiture.entities.StatutMaintenance.TERMINEE
            """)
    boolean existsMaintenanceChevauchante(@Param("vehiculeId") Long vehiculeId,
                                           @Param("debut") LocalDate debut,
                                           @Param("fin") LocalDate fin);

    @Query("""
            select distinct m.vehicule.id from Maintenance m
            where m.vehicule.id in :vehiculeIds
              and m.dateDebut <= :fin
              and (m.dateFin is null or m.dateFin >= :debut)
              and m.statut <> isims.gestionlocationvoiture.entities.StatutMaintenance.TERMINEE
            """)
    List<Long> findVehiculeIdsEnMaintenance(@Param("vehiculeIds") Collection<Long> vehiculeIds,
                                             @Param("debut") LocalDate debut,
                                             @Param("fin") LocalDate fin);

    @EntityGraph(attributePaths = {"vehicule"})
    List<Maintenance> findByVehiculeIdOrderByDateDebutDesc(Long vehiculeId);
}
