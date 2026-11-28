package isims.gestionlocationvoiture.service.impl;

import isims.gestionlocationvoiture.dao.*;
import isims.gestionlocationvoiture.dto.request.CreateReservationRequest;
import isims.gestionlocationvoiture.dto.request.RechercheReservationRequest;
import isims.gestionlocationvoiture.dto.request.RechercheVehiculeRequest;
import isims.gestionlocationvoiture.dto.request.SimulationReservationRequest;
import isims.gestionlocationvoiture.dto.response.ReservationResponse;
import isims.gestionlocationvoiture.dto.response.MaintenanceResponse;
import isims.gestionlocationvoiture.dto.response.SimulationReservationResponse;
import isims.gestionlocationvoiture.dto.response.VehiculeDisponibleResponse;
import isims.gestionlocationvoiture.entities.*;
import isims.gestionlocationvoiture.exception.BusinessException;
import isims.gestionlocationvoiture.exception.ResourceNotFoundException;
import isims.gestionlocationvoiture.mapper.ReservationMapper;
import isims.gestionlocationvoiture.service.NotificationLocationService;
import isims.gestionlocationvoiture.service.interfaces.IReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Transactional
public class ReservationServiceImpl implements IReservationService {
    private static final BigDecimal ACOMPTE_RATE = new BigDecimal("0.30");
    private static final BigDecimal REMISE_7_JOURS = new BigDecimal("0.10");
    private static final BigDecimal REMISE_15_JOURS = new BigDecimal("0.15");
    private static final BigDecimal COUT_KILOMETRE = new BigDecimal("0.20");
    private static final BigDecimal COEFFICIENT_RETARD = new BigDecimal("1.5");
    private static final int KILOMETRES_PAR_JOUR = 200;
    private static final int SEUIL_REVISION = 15000;
    private static final EnumSet<StatutReservation> RESERVATIONS_ACTIVES =
            EnumSet.of(StatutReservation.CONFIRMEE, StatutReservation.EN_COURS);

    private final ReservationRepository reservationRepository;
    private final VehiculeRepository vehiculeRepository;
    private final ClientRepository clientRepository;
    private final AgenceRepository agenceRepository;
    private final OptionRepository optionRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final NotificationLocationService notificationService;
    private final ContratRepository contratRepository;
    private final ReservationMapper reservationMapper;

    @Override
    public ReservationResponse creerReservation(CreateReservationRequest request) {
        verifierPeriode(request.getDateDebut(), request.getDateFin());

        Client client = clientRepository.findById(request.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException("Client introuvable"));
        Vehicule vehicule = vehiculeRepository.findByIdForUpdate(request.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        vehicule = vehiculeRepository.findDetailedById(vehicule.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        Agence depart = agenceRepository.findById(request.getAgenceDepartId())
                .orElseThrow(() -> new ResourceNotFoundException("Agence de départ introuvable"));
        Agence retour = agenceRepository.findById(request.getAgenceRetourId())
                .orElseThrow(() -> new ResourceNotFoundException("Agence de retour introuvable"));

        verifierEligibilite(client, vehicule, request.getDateDebut());
        verifierDisponibilite(vehicule, request.getDateDebut(), request.getDateFin());

        Reservation reservation = reservationMapper.toEntity(request);
        reservation.setClient(client);
        reservation.setVehicule(vehicule);
        reservation.setAgenceDepart(depart);
        reservation.setAgenceRetour(retour);

        int jours = nombreJours(request.getDateDebut(), request.getDateFin());
        List<Option> options = request.getOptionIds() == null || request.getOptionIds().isEmpty()
                ? List.of() : optionRepository.findAllById(request.getOptionIds()).stream().toList();
        if (request.getOptionIds() != null && options.size() != request.getOptionIds().stream().distinct().count()) {
            throw new ResourceNotFoundException("Une ou plusieurs options sont introuvables");
        }
        for (Option option : options) {
            LigneOption ligne = new LigneOption();
            ligne.setOption(option);
            ligne.setQuantite(1);
            ligne.setPrixUnitaire(option.getPrix());
            reservation.ajouterOption(ligne);
        }
        BigDecimal prix = calculerPrix(vehicule, request.getDateDebut(), jours, options);
        reservation.setPrixTotal(prix);
        reservation.setAcompteRequis(prix.multiply(ACOMPTE_RATE).setScale(2, RoundingMode.HALF_UP));
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SimulationReservationResponse simulerReservation(SimulationReservationRequest request) {
        verifierPeriode(request.getDateDebut(), request.getDateFin());
        Vehicule vehicule = vehiculeRepository.findDetailedById(request.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        verifierDisponibilite(vehicule, request.getDateDebut(), request.getDateFin());

        List<Option> options = chargerOptions(request.getOptionIds());
        int jours = nombreJours(request.getDateDebut(), request.getDateFin());
        BigDecimal prix = calculerPrix(vehicule, request.getDateDebut(), jours, options);
        BigDecimal acompte = prix.multiply(ACOMPTE_RATE).setScale(2, RoundingMode.HALF_UP);
        return new SimulationReservationResponse(jours, prix, acompte);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse obtenirReservation(Long id) {
        return toResponse(obtenirReservationEntite(id));
    }

    @Override
    public ReservationResponse confirmerReservation(Long id, BigDecimal montantPaye) {
        return confirmerReservation(id, montantPaye, ModePaiement.VIREMENT);
    }

    @Override
    public ReservationResponse confirmerReservation(Long id, BigDecimal montantPaye, ModePaiement modePaiement) {
        Reservation reservation = obtenirReservationEntitePourModification(id);
        verifierTransition(reservation, StatutReservation.EN_ATTENTE);
        verrouillerVehiculeEtVerifierDisponibilite(reservation);
        if (montantPaye == null || montantPaye.compareTo(reservation.getAcompteRequis()) != 0) {
            throw new BusinessException("Le paiement doit correspondre à l'acompte requis de 30 %");
        }
        Paiement paiement = new Paiement();
        paiement.setMontant(montantPaye);
        paiement.setType(TypePaiement.ACOMPTE);
        paiement.setMode(modePaiement == null ? ModePaiement.VIREMENT : modePaiement);
        reservation.ajouterPaiement(paiement);
        reservation.setAcomptePaye(montantPaye);
        reservation.setStatut(StatutReservation.CONFIRMEE);
        reservation.getVehicule().setStatut(StatutVehicule.RESERVE);
        Reservation saved = reservationRepository.save(reservation);
        notificationService.envoyerConfirmation(saved);
        return toResponse(saved);
    }

    @Override
    public ReservationResponse demarrerLocation(Long id) {
        return demarrerLocation(id, null);
    }

    @Override
    public ReservationResponse demarrerLocation(Long id, Integer niveauCarburantDepart) {
        verifierNiveauCarburant(niveauCarburantDepart);
        Reservation reservation = obtenirReservationEntitePourModification(id);
        verifierTransition(reservation, StatutReservation.CONFIRMEE);
        reservation.setStatut(StatutReservation.EN_COURS);
        Vehicule vehicule = reservation.getVehicule();
        vehicule.setStatut(StatutVehicule.EN_LOCATION);
        reservation.setKilometrageDepart(vehicule.getKilometrage());
        reservation.setNiveauCarburantDepart(niveauCarburantDepart);

        Contrat contrat = new Contrat();
        contrat.setReservation(reservation);
        contrat.setReference("LOC-" + UUID.randomUUID());
        contrat.setDateCreation(LocalDateTime.now());
        contrat.setDateRemise(contrat.getDateCreation());
        contrat.setKilometrageDepart(vehicule.getKilometrage());
        contrat.setNiveauCarburantDepart(niveauCarburantDepart);
        reservation.setContrat(contrat);
        return toResponse(reservationRepository.save(reservation));
    }

    @Override
    public BigDecimal annulerReservation(Long id) {
        Reservation reservation = obtenirReservationEntitePourModification(id);
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.CONFIRMEE) {
            throw new BusinessException("Seules les réservations en attente ou confirmées peuvent être annulées");
        }
        BigDecimal remboursable = BigDecimal.ZERO;
        if (reservation.getStatut() == StatutReservation.CONFIRMEE) {
            remboursable = calculerRemboursement(reservation);
            if (remboursable.signum() > 0) {
                Paiement remboursement = new Paiement();
                remboursement.setMontant(remboursable);
                remboursement.setType(TypePaiement.REMBOURSEMENT);
                remboursement.setStatut(StatutPaiement.REMBOURSE);
                reservation.ajouterPaiement(remboursement);
            }
            BigDecimal retenu = reservation.getAcomptePaye().subtract(remboursable);
            if (retenu.signum() > 0) {
                Paiement retenue = new Paiement();
                retenue.setMontant(retenu);
                retenue.setType(TypePaiement.PENALITE);
                reservation.ajouterPaiement(retenue);
                reservation.setFraisSupplementaires(retenu);
            }
        }
        reservation.setStatut(StatutReservation.ANNULEE);
        Vehicule vehicule = vehiculeRepository.findByIdForUpdate(reservation.getVehicule().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        boolean autreReservationActive = reservationRepository.existsReservationChevauchante(
                vehicule.getId(), reservation.getDateDebut(), reservation.getDateFin(), RESERVATIONS_ACTIVES);
        if (!autreReservationActive && vehicule.getStatut() == StatutVehicule.RESERVE) {
            vehicule.setStatut(StatutVehicule.DISPONIBLE);
        }
        reservationRepository.save(reservation);
        return remboursable;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculerRemboursementAnnulation(Long id) {
        Reservation reservation = obtenirReservationEntite(id);
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.CONFIRMEE) {
            throw new BusinessException("Seules les réservations en attente ou confirmées peuvent être annulées");
        }
        return calculerRemboursement(reservation);
    }

    @Override
    public BigDecimal retournerVehicule(Long id, int kilometrageRetour, Long agenceRetourId) {
        return retournerVehicule(id, kilometrageRetour, agenceRetourId, null);
    }

    @Override
    public BigDecimal retournerVehicule(Long id, int kilometrageRetour, Long agenceRetourId,
                                        Integer niveauCarburantRetour) {
        verifierNiveauCarburant(niveauCarburantRetour);
        Reservation reservation = obtenirReservationEntitePourModification(id);
        verifierTransition(reservation, StatutReservation.EN_COURS);
        if (reservation.getKilometrageDepart() == null || kilometrageRetour < reservation.getKilometrageDepart()) {
            throw new BusinessException("Le kilométrage de retour doit être supérieur ou égal à celui du départ");
        }

        Vehicule vehicule = reservation.getVehicule();
        LocalDateTime retourEffectif = LocalDateTime.now();
        int jours = nombreJours(reservation.getDateDebut(), reservation.getDateFin());
        BigDecimal tarifJournalier = tarifJournalier(vehicule, reservation.getDateDebut().toLocalDate());
        BigDecimal frais = calculerFraisRetour(reservation, kilometrageRetour, retourEffectif,
                jours, tarifJournalier);

        if (agenceRetourId != null && !agenceRetourId.equals(reservation.getAgenceDepart().getId())) {
            Agence agenceRetour = agenceRepository.findById(agenceRetourId)
                    .orElseThrow(() -> new ResourceNotFoundException("Agence de retour introuvable"));
            if (!agenceRetour.getId().equals(reservation.getAgenceDepart().getId())) {
                frais = frais.add(agenceRetour.getFraisTransfert());
                reservation.setAgenceRetour(agenceRetour);
                vehicule.setAgence(agenceRetour);
            }
        }

        int kilometrageDepart = reservation.getKilometrageDepart();
        reservation.setKilometrageRetour(kilometrageRetour);
        reservation.setNiveauCarburantRetour(niveauCarburantRetour);
        reservation.setDateRetourEffective(retourEffectif);
        if (reservation.getContrat() != null) {
            reservation.getContrat().setDateRetourEffective(retourEffectif);
            reservation.getContrat().setKilometrageRetour(kilometrageRetour);
            reservation.getContrat().setNiveauCarburantRetour(niveauCarburantRetour);
        }
        reservation.setFraisSupplementaires(frais);
        reservation.setStatut(StatutReservation.TERMINEE);
        vehicule.setKilometrage(kilometrageRetour);
        vehicule.setStatut(StatutVehicule.DISPONIBLE);

        if (kilometrageDepart / SEUIL_REVISION < kilometrageRetour / SEUIL_REVISION) {
            vehicule.setStatut(StatutVehicule.MAINTENANCE);
            Maintenance maintenance = new Maintenance();
            maintenance.setVehicule(vehicule);
            maintenance.setDescription("Révision périodique tous les " + SEUIL_REVISION + " km");
            maintenance.setDateDebut(retourEffectif.toLocalDate());
            maintenance.setKilometrage(kilometrageRetour);
            maintenance.setStatut(StatutMaintenance.EN_COURS);
            maintenanceRepository.save(maintenance);
        }
        if (frais.signum() > 0) {
            Paiement paiement = new Paiement();
            paiement.setMontant(frais);
            paiement.setType(TypePaiement.PENALITE);
            reservation.ajouterPaiement(paiement);
        }
        reservationRepository.save(reservation);
        return frais;
    }

    @Override
    public BigDecimal retournerContrat(Long contratId, int kilometrageRetour, Long agenceRetourId) {
        return retournerContrat(contratId, kilometrageRetour, agenceRetourId, null);
    }

    @Override
    public BigDecimal retournerContrat(Long contratId, int kilometrageRetour, Long agenceRetourId,
                                       Integer niveauCarburantRetour) {
        Contrat contrat = contratRepository.findById(contratId)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat introuvable"));
        return retournerVehicule(contrat.getReservation().getId(), kilometrageRetour, agenceRetourId,
                niveauCarburantRetour);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservationResponse> rechercherReservations(RechercheReservationRequest criteria, Pageable pageable) {
        if (criteria.getDateDebut() != null && criteria.getDateFin() != null
                && criteria.getDateFin().isBefore(criteria.getDateDebut())) {
            throw new BusinessException("L'intervalle de recherche est invalide");
        }
        Specification<Reservation> specification = Specification.where(null);
        if (criteria.getClientId() != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("client").get("id"), criteria.getClientId()));
        }
        if (criteria.getVehiculeId() != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("vehicule").get("id"), criteria.getVehiculeId()));
        }
        if (criteria.getStatut() != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("statut"), criteria.getStatut()));
        }
        if (criteria.getDateDebut() != null) {
            specification = specification.and((root, query, cb) -> cb.greaterThanOrEqualTo(
                    root.get("dateFin"), criteria.getDateDebut()));
        }
        if (criteria.getDateFin() != null) {
            specification = specification.and((root, query, cb) -> cb.lessThanOrEqualTo(
                    root.get("dateDebut"), criteria.getDateFin()));
        }
        if (criteria.getAgenceId() != null) {
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.equal(root.get("agenceDepart").get("id"), criteria.getAgenceId()),
                    cb.equal(root.get("agenceRetour").get("id"), criteria.getAgenceId())));
        }
        return reservationRepository.findAll(specification, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> historiqueClient(Long clientId) {
        if (!clientRepository.existsById(clientId)) {
            throw new ResourceNotFoundException("Client introuvable");
        }
        return reservationRepository.findHistoriqueClient(clientId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceResponse> historiqueMaintenance(Long vehiculeId) {
        if (!vehiculeRepository.existsById(vehiculeId)) {
            throw new ResourceNotFoundException("Véhicule introuvable");
        }
        return maintenanceRepository.findByVehiculeIdOrderByDateDebutDesc(vehiculeId).stream()
                .map(maintenance -> new MaintenanceResponse(
                        maintenance.getId(), maintenance.getVehicule().getId(), maintenance.getDescription(),
                        maintenance.getDateDebut(), maintenance.getDateFin(), maintenance.getKilometrage(),
                        maintenance.getStatut()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehiculeDisponibleResponse> rechercherVehiculesDisponibles(RechercheVehiculeRequest criteria) {
        verifierPeriode(criteria.getDateDebut(), criteria.getDateFin());
        List<Vehicule> candidats = vehiculeRepository.rechercherCandidatsDisponibles(
                criteria.getAgenceId(), criteria.getCategorie(),
                criteria.getCarburant(), criteria.getNombrePlaces());
        if (candidats.isEmpty()) {
            return List.of();
        }
        List<Long> ids = candidats.stream().map(Vehicule::getId).toList();
        List<Long> occupes = new ArrayList<>(reservationRepository.findVehiculeIdsReservesParmi(
                ids, criteria.getDateDebut(), criteria.getDateFin(), RESERVATIONS_ACTIVES));
        occupes.addAll(maintenanceRepository.findVehiculeIdsEnMaintenance(
                ids, criteria.getDateDebut().toLocalDate(), criteria.getDateFin().toLocalDate()));
        int jours = nombreJours(criteria.getDateDebut(), criteria.getDateFin());
        return candidats.stream()
                .filter(vehicule -> !occupes.contains(vehicule.getId()))
                .map(vehicule -> new VehiculeDisponibleResponse(
                        vehicule.getId(), vehicule.getMarque(), vehicule.getModele(),
                        vehicule.getCategorie() == null ? null : vehicule.getCategorie().getNom(),
                        vehicule.getCarburant() == null ? null : vehicule.getCarburant().name(),
                        vehicule.getNombrePlaces(),
                        calculerPrix(vehicule, criteria.getDateDebut(), jours, List.of())))
                .toList();
    }

    private void verifierDisponibilite(Vehicule vehicule, LocalDateTime debut, LocalDateTime fin) {
        if (reservationRepository.existsReservationChevauchante(
                vehicule.getId(), debut, fin, RESERVATIONS_ACTIVES)
                || maintenanceRepository.existsMaintenanceChevauchante(
                vehicule.getId(), debut.toLocalDate(), fin.toLocalDate())) {
            throw new BusinessException("Le véhicule n'est pas disponible pour cette période");
        }
    }

    private void verifierEligibilite(Client client, Vehicule vehicule, LocalDateTime debut) {
        LocalDate dateLocation = debut.toLocalDate();
        if (client.getDateNaissance() == null
                || client.getDateNaissance().plusYears(21).isAfter(dateLocation)) {
            throw new BusinessException("Le client doit avoir au moins 21 ans au début de la location");
        }
        int anciennetePermis = categorieExigePermisTroisAns(vehicule) ? 3 : 2;
        if (client.getDateObtentionPermis() == null
                || !client.getDateObtentionPermis().isBefore(dateLocation.minusYears(anciennetePermis))) {
            throw new BusinessException("L'ancienneté du permis est insuffisante pour ce véhicule");
        }
    }

    private boolean categorieExigePermisTroisAns(Vehicule vehicule) {
        return vehicule.getCategorie() != null
                && ("SUV".equalsIgnoreCase(vehicule.getCategorie().getNom())
                || "UTILITAIRE".equalsIgnoreCase(vehicule.getCategorie().getNom()));
    }

    private void verifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw new BusinessException("La date de fin doit être postérieure à la date de début");
        }
        if (debut.isBefore(LocalDateTime.now())) {
            throw new BusinessException("Une réservation ne peut pas commencer dans le passé");
        }
        long jours = nombreJours(debut, fin);
        if (jours < 1 || jours > 30) {
            throw new BusinessException("La durée de location doit être comprise entre 1 et 30 jours");
        }
    }

    private int nombreJours(LocalDateTime debut, LocalDateTime fin) {
        return Math.max(1, Math.toIntExact(ChronoUnit.DAYS.between(debut.toLocalDate(), fin.toLocalDate())));
    }

    private BigDecimal calculerPrix(Vehicule vehicule, LocalDateTime debut, int jours, List<Option> options) {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < jours; i++) {
            total = total.add(tarifJournalier(vehicule, debut.toLocalDate().plusDays(i)));
        }
        for (Option option : options) {
            int multiplicateur = option.isTarifJournalier() ? jours : 1;
            total = total.add(option.getPrix().multiply(BigDecimal.valueOf(multiplicateur)));
        }
        BigDecimal remise = jours >= 15 ? REMISE_15_JOURS : jours >= 7 ? REMISE_7_JOURS : BigDecimal.ZERO;
        return total.multiply(BigDecimal.ONE.subtract(remise)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal tarifJournalier(Vehicule vehicule, LocalDate jour) {
        BigDecimal tarif = vehicule.getCategorie() != null
                ? vehicule.getCategorie().getTarifJournalier()
                : BigDecimal.valueOf(vehicule.getPrixJournalier());
        if (vehicule.getCategorie() != null && vehicule.getCategorie().getTarifsSaisonniers() != null) {
            BigDecimal coefficient = vehicule.getCategorie().getTarifsSaisonniers().stream()
                    .filter(saison -> !jour.isBefore(saison.getDateDebut()) && !jour.isAfter(saison.getDateFin()))
                    .map(TarifSaisonnier::getCoefficient)
                    .max(BigDecimal::compareTo)
                    .orElse(BigDecimal.ONE);
            tarif = tarif.multiply(coefficient);
        }
        return tarif;
    }

    private BigDecimal calculerFraisRetour(Reservation reservation, int kilometrageRetour,
                                            LocalDateTime retourEffectif, int jours,
                                            BigDecimal tarifJournalier) {
        BigDecimal frais = BigDecimal.ZERO;
        if (retourEffectif.isAfter(reservation.getDateFin())) {
            long secondesRetard = Duration.between(reservation.getDateFin(), retourEffectif).getSeconds();
            long joursRetard = (secondesRetard + Duration.ofDays(1).getSeconds() - 1)
                    / Duration.ofDays(1).getSeconds();
            frais = frais.add(tarifJournalier.multiply(COEFFICIENT_RETARD)
                    .multiply(BigDecimal.valueOf(joursRetard)));
        }
        int kmInclus = Math.multiplyExact(KILOMETRES_PAR_JOUR, jours);
        int kmParcourus = kilometrageRetour - reservation.getKilometrageDepart();
        int kmSupplementaires = Math.max(0, kmParcourus - kmInclus);
        return frais.add(COUT_KILOMETRE.multiply(BigDecimal.valueOf(kmSupplementaires)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculerRemboursement(Reservation reservation) {
        if (reservation.getStatut() != StatutReservation.CONFIRMEE) {
            return BigDecimal.ZERO;
        }
        LocalDateTime maintenant = LocalDateTime.now();
        if (reservation.getDateDebut().isAfter(maintenant.plusHours(72))) {
            return reservation.getAcomptePaye();
        }
        if (!reservation.getDateDebut().isBefore(maintenant.plusHours(24))) {
            return reservation.getAcomptePaye().divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    private void verifierNiveauCarburant(Integer niveauCarburant) {
        if (niveauCarburant != null && (niveauCarburant < 0 || niveauCarburant > 100)) {
            throw new BusinessException("Le niveau de carburant doit être compris entre 0 et 100 %");
        }
    }

    private void verifierTransition(Reservation reservation, StatutReservation attendu) {
        if (reservation.getStatut() != attendu) {
            throw new BusinessException("Transition invalide : statut attendu " + attendu
                    + ", statut actuel " + reservation.getStatut());
        }
    }

    private Reservation obtenirReservationEntite(Long id) {
        return reservationRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable"));
    }

    private Reservation obtenirReservationEntitePourModification(Long id) {
        return reservationRepository.findDetailedByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable"));
    }

    private void verrouillerVehiculeEtVerifierDisponibilite(Reservation reservation) {
        Vehicule vehicule = vehiculeRepository.findByIdForUpdate(reservation.getVehicule().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable"));
        verifierDisponibilite(vehicule, reservation.getDateDebut(), reservation.getDateFin());
    }

    private List<Option> chargerOptions(List<Long> optionIds) {
        if (optionIds == null || optionIds.isEmpty()) {
            return List.of();
        }
        List<Option> options = optionRepository.findAllById(optionIds).stream().toList();
        if (options.size() != optionIds.stream().distinct().count()) {
            throw new ResourceNotFoundException("Une ou plusieurs options sont introuvables");
        }
        return options;
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return reservationMapper.toResponse(reservation);
    }
}
