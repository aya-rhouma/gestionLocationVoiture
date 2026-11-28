package isims.gestionlocationvoiture.service.impl;

import isims.gestionlocationvoiture.dao.VehiculeRepository;
import isims.gestionlocationvoiture.dao.AgenceRepository;
import isims.gestionlocationvoiture.dao.CategorieRepository;
import isims.gestionlocationvoiture.dto.request.VehiculeRequest;
import isims.gestionlocationvoiture.dto.response.VehiculeResponse;
import isims.gestionlocationvoiture.entities.Vehicule;
import isims.gestionlocationvoiture.entities.Categorie;
import isims.gestionlocationvoiture.exception.BusinessException;
import isims.gestionlocationvoiture.exception.ResourceNotFoundException;
import isims.gestionlocationvoiture.mapper.VehiculeMapper;
import isims.gestionlocationvoiture.service.interfaces.IVehiculeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional
public class VehiculeServiceImpl implements IVehiculeService {

    private final VehiculeRepository vehiculeRepository;
    private final VehiculeMapper vehiculeMapper;
    private final AgenceRepository agenceRepository;
    private final CategorieRepository categorieRepository;

    @Override
    public VehiculeResponse ajouterVehicule(VehiculeRequest request) {

        if (vehiculeRepository
                .findByImmatriculation(request.getImmatriculation())
                .isPresent()) {
            throw new BusinessException("Immatriculation déjà utilisée");
        }

        Vehicule vehicule = vehiculeMapper.toEntity(request);
        if (request.getAgenceId() != null) {
            vehicule.setAgence(agenceRepository.findById(request.getAgenceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable")));
        }
        if (request.getCategorieId() != null) {
            vehicule.setCategorie(categorieRepository.findById(request.getCategorieId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable")));
        } else if (request.getCategorieNom() != null && !request.getCategorieNom().isBlank()) {
            String nomCategorie = request.getCategorieNom().trim();
            Categorie categorie = categorieRepository.findByNomIgnoreCase(nomCategorie)
                    .orElseGet(() -> {
                        Categorie nouvelle = new Categorie();
                        nouvelle.setNom(nomCategorie);
                        nouvelle.setTarifJournalier(BigDecimal.valueOf(request.getPrixJournalier()));
                        nouvelle.setCaution(BigDecimal.ZERO);
                        return categorieRepository.save(nouvelle);
                    });
            vehicule.setCategorie(categorie);
        }
        if (request.getCarburant() != null) {
            vehicule.setCarburant(request.getCarburant());
        }
        if (request.getNombrePlaces() != null) {
            vehicule.setNombrePlaces(request.getNombrePlaces());
        }
        if (request.getKilometrage() != null) {
            vehicule.setKilometrage(request.getKilometrage());
        }

        Vehicule saved = vehiculeRepository.save(vehicule);

        return vehiculeMapper.toResponse(saved);
    }

    @Override
    public VehiculeResponse obtenirVehicule(Long id) {

        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Véhicule introuvable"));

        return vehiculeMapper.toResponse(vehicule);
    }

    @Override
    public VehiculeResponse modifierVehicule(Long id, VehiculeRequest request) {
        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        vehiculeRepository.findByImmatriculation(request.getImmatriculation()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessException("Immatriculation déjà utilisée");
            }
        });
        vehicule.setMarque(request.getMarque());
        vehicule.setModele(request.getModele());
        vehicule.setAnnee(request.getAnnee());
        vehicule.setBoiteVitesse(request.getBoiteVitesse());
        vehicule.setImmatriculation(request.getImmatriculation());
        vehicule.setPrixJournalier(request.getPrixJournalier());
        if (request.getAgenceId() != null) {
            vehicule.setAgence(agenceRepository.findById(request.getAgenceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Agence introuvable")));
        }
        if (request.getCategorieId() != null) {
            vehicule.setCategorie(categorieRepository.findById(request.getCategorieId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable")));
        } else if (request.getCategorieNom() != null && !request.getCategorieNom().isBlank()) {
            String nomCategorie = request.getCategorieNom().trim();
            Categorie categorie = categorieRepository.findByNomIgnoreCase(nomCategorie)
                    .orElseGet(() -> {
                        Categorie nouvelle = new Categorie();
                        nouvelle.setNom(nomCategorie);
                        nouvelle.setTarifJournalier(BigDecimal.valueOf(request.getPrixJournalier()));
                        nouvelle.setCaution(BigDecimal.ZERO);
                        return categorieRepository.save(nouvelle);
                    });
            vehicule.setCategorie(categorie);
        }
        vehicule.setCarburant(request.getCarburant());
        vehicule.setNombrePlaces(request.getNombrePlaces());
        vehicule.setKilometrage(request.getKilometrage());
        return vehiculeMapper.toResponse(vehiculeRepository.save(vehicule));
    }

    @Override
    public List<VehiculeResponse> obtenirTousLesVehicules() {

        return vehiculeRepository.findAll()
                .stream()
                .map(vehiculeMapper::toResponse)
                .toList();
    }

    @Override
    public void supprimerVehicule(Long id) {
        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        vehiculeRepository.delete(vehicule);
    }
}
