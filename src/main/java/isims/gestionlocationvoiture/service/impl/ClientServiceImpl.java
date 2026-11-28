package isims.gestionlocationvoiture.service.impl;

import isims.gestionlocationvoiture.dao.ClientRepository;
import isims.gestionlocationvoiture.dao.UtilisateurRepository;
import isims.gestionlocationvoiture.dto.request.ClientRequest;
import isims.gestionlocationvoiture.dto.response.ClientResponse;
import isims.gestionlocationvoiture.entities.Client;
import isims.gestionlocationvoiture.exception.BusinessException;
import isims.gestionlocationvoiture.exception.ResourceNotFoundException;
import isims.gestionlocationvoiture.mapper.ClientMapper;
import isims.gestionlocationvoiture.service.interfaces.IClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ClientServiceImpl implements IClientService {
    private final ClientRepository clientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ClientMapper clientMapper;

    @Override
    public ClientResponse ajouterClient(ClientRequest request) {
        if (clientRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new BusinessException("Cette adresse e-mail est déjà utilisée");
        }
        if (clientRepository.existsByNumeroPermisIgnoreCase(request.getNumeroPermis())) {
            throw new BusinessException("Ce numéro de permis est déjà utilisé");
        }
        Client client = clientMapper.toEntity(request);
        client.setUtilisateur(utilisateurRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new BusinessException("Aucun compte utilisateur ne correspond à cette adresse")));
        return clientMapper.toResponse(clientRepository.save(client));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse obtenirClient(Long id) {
        return clientRepository.findById(id).map(clientMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientResponse> obtenirTousLesClients() {
        return clientRepository.findAll().stream().map(clientMapper::toResponse).toList();
    }

    @Override
    public void supprimerClient(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable"));
        clientRepository.delete(client);
    }
}
