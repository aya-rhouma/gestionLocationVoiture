package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.TarifSaisonnier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TarifSaisonnierRepository extends JpaRepository<TarifSaisonnier, Long> {
    List<TarifSaisonnier> findByCategorieIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long categorieId, LocalDate dateDebut, LocalDate dateFin);
}
