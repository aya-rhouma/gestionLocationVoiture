package isims.gestionlocationvoiture.mapper;

import isims.gestionlocationvoiture.dto.request.ClientRequest;
import isims.gestionlocationvoiture.dto.response.ClientResponse;
import isims.gestionlocationvoiture.entities.Client;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ClientMapper {
    Client toEntity(ClientRequest request);
    ClientResponse toResponse(Client client);
}
