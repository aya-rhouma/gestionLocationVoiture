package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Vehicule;
import isims.gestionlocationvoiture.entities.Carburant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehiculeRepository extends JpaRepository<Vehicule, Long> {

    @Query(value = "select count(*) from vehicules where agence_id = :agenceId", nativeQuery = true)
    long countAllRowsByAgenceId(@Param("agenceId") Long agenceId);

    @Query("select (count(v) > 0) from Vehicule v where v.id = :id and v.agence.id = :agenceId")
    boolean existsByIdAndAgence(@Param("id") Long id, @Param("agenceId") Long agenceId);

    @Override
    @EntityGraph(attributePaths = {"categorie", "agence"})
    List<Vehicule> findAll();

    Optional<Vehicule> findByImmatriculation(String immatriculation);

    @EntityGraph(attributePaths = {"categorie", "categorie.tarifsSaisonniers", "agence"})
    @Query("""
            select distinct v from Vehicule v
            where v.agence.id = :agenceId
              and (:categorie is null or upper(v.categorie.nom) = upper(:categorie))
              and (:carburant is null or v.carburant = :carburant)
              and (:places is null or v.nombrePlaces >= :places)
            """)
    List<Vehicule> rechercherCandidatsDisponibles(@Param("agenceId") Long agenceId,
                                                  @Param("categorie") String categorie,
                                                  @Param("carburant") Carburant carburant,
                                                  @Param("places") Integer places);

    @EntityGraph(attributePaths = {"categorie", "categorie.tarifsSaisonniers", "agence"})
    @Query("select v from Vehicule v where v.id = :id")
    Optional<Vehicule> findDetailedById(@Param("id") Long id);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicule v where v.id = :id")
    Optional<Vehicule> findByIdForUpdate(@Param("id") Long id);
}
