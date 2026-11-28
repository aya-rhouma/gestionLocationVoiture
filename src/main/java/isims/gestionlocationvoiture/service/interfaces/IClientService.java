package isims.gestionlocationvoiture.service.interfaces;

import isims.gestionlocationvoiture.dto.request.ClientRequest;
import isims.gestionlocationvoiture.dto.response.ClientResponse;

import java.util.List;

public interface IClientService {
    ClientResponse ajouterClient(ClientRequest request);
    ClientResponse obtenirClient(Long id);
    List<ClientResponse> obtenirTousLesClients();
    void supprimerClient(Long id);
}
