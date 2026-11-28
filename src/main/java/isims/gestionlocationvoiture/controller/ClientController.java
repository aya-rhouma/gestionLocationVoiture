package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dto.request.ClientRequest;
import isims.gestionlocationvoiture.dto.response.ClientResponse;
import isims.gestionlocationvoiture.security.AuthorizationService;
import isims.gestionlocationvoiture.service.interfaces.IClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
@Tag(name = "Clients")
public class ClientController {
    private final IClientService clientService;
    private final AuthorizationService authorizationService;

    @PostMapping
    @Operation(summary = "Créer un client")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT') or (hasRole('CLIENT') and @authorizationService.isCurrentClientEmail(#request.email))")
    public ResponseEntity<ClientResponse> ajouter(@P("request") @Valid @RequestBody ClientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clientService.ajouterClient(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') "
            + "or (hasRole('AGENT') and @authorizationService.isAgentForClient(#id)) "
            + "or (hasRole('CLIENT') and @authorizationService.isClientProfileOwner(#id))")
    public ClientResponse obtenir(@P("id") @PathVariable Long id) {
        return clientService.obtenirClient(id);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<ClientResponse> obtenirTous() {
        List<ClientResponse> clients = clientService.obtenirTousLesClients();
        if (authorizationService.isCurrentUserInRole("AGENT")) {
            Set<Long> clientIds = authorizationService.currentAgentClientIds();
            return clients.stream().filter(client -> clientIds.contains(client.getId())).collect(Collectors.toList());
        }
        return clients;
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('AGENT') and @authorizationService.isAgentForClient(#id))")
    public ResponseEntity<Void> supprimer(@P("id") @PathVariable Long id) {
        clientService.supprimerClient(id);
        return ResponseEntity.noContent().build();
    }
}
