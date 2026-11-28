package isims.gestionlocationvoiture.dao;

import isims.gestionlocationvoiture.entities.Agent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface AgentRepository extends JpaRepository<Agent, Long> {
    List<Agent> findByAgence_Id(Long agenceId);
    boolean existsByAgence_Id(Long agenceId);
    @EntityGraph(attributePaths = "agence")
    @Query("select a from Agent a where lower(a.utilisateur.email) = lower(:email)")
    Optional<Agent> findByUtilisateurEmailIgnoreCase(@Param("email") String email);
}
