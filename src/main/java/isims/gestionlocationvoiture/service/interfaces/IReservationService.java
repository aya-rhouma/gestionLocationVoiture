package isims.gestionlocationvoiture.service.interfaces;

import isims.gestionlocationvoiture.dto.request.RechercheReservationRequest;
import isims.gestionlocationvoiture.dto.request.RechercheVehiculeRequest;
import isims.gestionlocationvoiture.dto.request.CreateReservationRequest;
import isims.gestionlocationvoiture.dto.request.SimulationReservationRequest;
import isims.gestionlocationvoiture.dto.response.ReservationResponse;
import isims.gestionlocationvoiture.dto.response.MaintenanceResponse;
import isims.gestionlocationvoiture.dto.response.SimulationReservationResponse;
import isims.gestionlocationvoiture.dto.response.VehiculeDisponibleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import isims.gestionlocationvoiture.entities.ModePaiement;

public interface IReservationService {
    ReservationResponse creerReservation(CreateReservationRequest request);
    SimulationReservationResponse simulerReservation(SimulationReservationRequest request);
    ReservationResponse obtenirReservation(Long id);
    ReservationResponse confirmerReservation(Long id, BigDecimal montantPaye);
    ReservationResponse confirmerReservation(Long id, BigDecimal montantPaye, ModePaiement modePaiement);
    ReservationResponse demarrerLocation(Long id);
    ReservationResponse demarrerLocation(Long id, Integer niveauCarburantDepart);
    BigDecimal annulerReservation(Long id);
    BigDecimal calculerRemboursementAnnulation(Long id);
    BigDecimal retournerVehicule(Long id, int kilometrageRetour, Long agenceRetourId);
    BigDecimal retournerVehicule(Long id, int kilometrageRetour, Long agenceRetourId,
                                 Integer niveauCarburantRetour);
    BigDecimal retournerContrat(Long contratId, int kilometrageRetour, Long agenceRetourId);
    BigDecimal retournerContrat(Long contratId, int kilometrageRetour, Long agenceRetourId,
                                Integer niveauCarburantRetour);
    Page<ReservationResponse> rechercherReservations(RechercheReservationRequest criteria, Pageable pageable);
    List<ReservationResponse> historiqueClient(Long clientId);
    List<MaintenanceResponse> historiqueMaintenance(Long vehiculeId);
    List<VehiculeDisponibleResponse> rechercherVehiculesDisponibles(RechercheVehiculeRequest criteria);
}
