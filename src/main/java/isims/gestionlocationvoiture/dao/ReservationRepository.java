package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Reservation;
import isims.gestionlocationvoiture.entities.StatutReservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long>,
        JpaSpecificationExecutor<Reservation> {

    @Query("select count(r) from Reservation r where r.agenceDepart.id = :agenceId or r.agenceRetour.id = :agenceId")
    long countUsingAgency(@Param("agenceId") Long agenceId);

        @Override
        @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour"})
        Page<Reservation> findAll(org.springframework.data.jpa.domain.Specification<Reservation> specification,
                                  Pageable pageable);

    @Query("""
            select (count(r) > 0) from Reservation r
            where r.vehicule.id = :vehiculeId
              and r.statut in :statuts
              and r.dateDebut < :fin and r.dateFin > :debut
            """)
    boolean existsReservationChevauchante(@Param("vehiculeId") Long vehiculeId,
                                          @Param("debut") LocalDateTime debut,
                                          @Param("fin") LocalDateTime fin,
                                          @Param("statuts") Collection<StatutReservation> statuts);

    @Query("""
            select distinct r.vehicule.id from Reservation r
            where r.statut in :statuts
              and r.dateDebut < :fin and r.dateFin > :debut
            """)
    List<Long> findVehiculeIdsReserves(@Param("debut") LocalDateTime debut,
                                       @Param("fin") LocalDateTime fin,
                                       @Param("statuts") Collection<StatutReservation> statuts);

    @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour"})
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findDetailedById(@Param("id") Long id);

    @Query("select (count(r) > 0) from Reservation r "
            + "where r.id = :id and lower(r.client.email) = lower(:email)")
    boolean existsByIdAndClientEmailIgnoreCase(@Param("id") Long id, @Param("email") String email);

    @Query("select (count(r) > 0) from Reservation r where r.id = :id "
            + "and (r.agenceDepart.id = :agenceId or r.agenceRetour.id = :agenceId)")
    boolean existsByIdAndAgence(@Param("id") Long id, @Param("agenceId") Long agenceId);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour", "contrat"})
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findDetailedByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour", "contrat",
            "options", "options.option"})
    @Query("select r from Reservation r where r.client.id = :clientId order by r.dateDebut desc")
    List<Reservation> findHistoriqueClient(@Param("clientId") Long clientId);

    @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour"})
    @Query("""
            select r from Reservation r
            where r.statut = :statut and r.dateDebut >= :debut and r.dateDebut < :fin
            """)
    List<Reservation> findDepartementsPourRappel(@Param("statut") StatutReservation statut,
                                                  @Param("debut") LocalDateTime debut,
                                                  @Param("fin") LocalDateTime fin);

    @EntityGraph(attributePaths = {"client", "vehicule", "agenceDepart", "agenceRetour"})
    @Query("""
            select r from Reservation r
            where r.statut = :statut and r.dateFin >= :debut and r.dateFin < :fin
            """)
    List<Reservation> findRetoursPourRappel(@Param("statut") StatutReservation statut,
                                             @Param("debut") LocalDateTime debut,
                                             @Param("fin") LocalDateTime fin);

    @Query("""
            select distinct r.vehicule.id from Reservation r
            where r.statut in :statuts and r.vehicule.id in :vehiculeIds
              and r.dateDebut < :fin and r.dateFin > :debut
            """)
    List<Long> findVehiculeIdsReservesParmi(@Param("vehiculeIds") Collection<Long> vehiculeIds,
                                            @Param("debut") LocalDateTime debut,
                                            @Param("fin") LocalDateTime fin,
                                            @Param("statuts") Collection<StatutReservation> statuts);
}
