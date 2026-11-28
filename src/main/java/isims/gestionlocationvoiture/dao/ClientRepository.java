package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Client;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByNumeroPermisIgnoreCase(String numeroPermis);
    Optional<Client> findByEmail(String email);

    Optional<Client> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select (count(c) > 0) from Client c where c.id = :id and lower(c.email) = lower(:email)")
    boolean existsByIdAndEmailIgnoreCase(@Param("id") Long id, @Param("email") String email);

    @Query("select (count(c) > 0) from Client c where c.id = :clientId and exists "
            + "(select r from Reservation r where r.client = c "
            + "and (r.agenceDepart.id = :agenceId or r.agenceRetour.id = :agenceId))")
    boolean existsByIdAndAgence(@Param("clientId") Long clientId, @Param("agenceId") Long agenceId);

    @Query("select distinct c.id from Client c join c.reservations r "
            + "where r.agenceDepart.id = :agenceId or r.agenceRetour.id = :agenceId")
    List<Long> findClientIdsByAgenceId(@Param("agenceId") Long agenceId);

    @EntityGraph(attributePaths = "reservations")
    Optional<Client> findWithReservationsById(Long id);
}
