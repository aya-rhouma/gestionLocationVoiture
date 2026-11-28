package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByNomIgnoreCase(String nom);
}
