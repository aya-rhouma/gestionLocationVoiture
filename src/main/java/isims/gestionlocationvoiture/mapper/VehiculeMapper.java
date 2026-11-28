package isims.gestionlocationvoiture.mapper;

import isims.gestionlocationvoiture.dto.request.VehiculeRequest;
import isims.gestionlocationvoiture.dto.response.VehiculeResponse;
import isims.gestionlocationvoiture.entities.Vehicule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VehiculeMapper {

    Vehicule toEntity(VehiculeRequest request);

    @Mapping(target = "categorieId", source = "categorie.id")
    @Mapping(target = "categorieNom", source = "categorie.nom")
    @Mapping(target = "agenceId", source = "agence.id")
    VehiculeResponse toResponse(Vehicule vehicule);
}
