package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Categorie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategorieRepository extends JpaRepository<Categorie, Long> {
    java.util.Optional<Categorie> findByNomIgnoreCase(String nom);
}
