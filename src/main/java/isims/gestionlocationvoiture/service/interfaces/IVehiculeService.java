package isims.gestionlocationvoiture.service.interfaces;

import isims.gestionlocationvoiture.dto.request.VehiculeRequest;
import isims.gestionlocationvoiture.dto.response.VehiculeResponse;

import java.util.List;

public interface IVehiculeService {

    VehiculeResponse ajouterVehicule(VehiculeRequest request);

    VehiculeResponse obtenirVehicule(Long id);

    VehiculeResponse modifierVehicule(Long id, VehiculeRequest request);

    List<VehiculeResponse> obtenirTousLesVehicules();

    void supprimerVehicule(Long id);
}
