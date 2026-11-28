package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Contrat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ContratRepository extends JpaRepository<Contrat, Long> {
    @Query("select (count(c) > 0) from Contrat c where c.id = :id "
            + "and (c.reservation.agenceDepart.id = :agenceId or c.reservation.agenceRetour.id = :agenceId)")
    boolean existsByIdAndAgence(@Param("id") Long id, @Param("agenceId") Long agenceId);
}
