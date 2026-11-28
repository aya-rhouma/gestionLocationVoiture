package isims.gestionlocationvoiture.mapper;

import isims.gestionlocationvoiture.dto.request.CreateReservationRequest;
import isims.gestionlocationvoiture.dto.response.ReservationResponse;
import isims.gestionlocationvoiture.entities.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {
    @Mapping(target = "client", ignore = true)
    @Mapping(target = "vehicule", ignore = true)
    @Mapping(target = "agenceDepart", ignore = true)
    @Mapping(target = "agenceRetour", ignore = true)
    @Mapping(target = "options", ignore = true)
    @Mapping(target = "paiements", ignore = true)
    @Mapping(target = "contrat", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "statut", ignore = true)
    @Mapping(target = "prixTotal", ignore = true)
    @Mapping(target = "acompteRequis", ignore = true)
    @Mapping(target = "acomptePaye", ignore = true)
    @Mapping(target = "kilometrageDepart", ignore = true)
    @Mapping(target = "kilometrageRetour", ignore = true)
    @Mapping(target = "niveauCarburantDepart", ignore = true)
    @Mapping(target = "niveauCarburantRetour", ignore = true)
    @Mapping(target = "dateRetourEffective", ignore = true)
    @Mapping(target = "fraisSupplementaires", ignore = true)
    Reservation toEntity(CreateReservationRequest request);

    @Mapping(source = "client.id", target = "clientId")
    @Mapping(source = "vehicule.id", target = "vehiculeId")
    @Mapping(source = "agenceDepart.id", target = "agenceDepartId")
    @Mapping(source = "agenceRetour.id", target = "agenceRetourId")
    @Mapping(source = "contrat.id", target = "contratId")
    @Mapping(source = "contrat.reference", target = "referenceContrat")
    @Mapping(source = "contrat.dateRemise", target = "dateRemise")
    ReservationResponse toResponse(Reservation reservation);
}
