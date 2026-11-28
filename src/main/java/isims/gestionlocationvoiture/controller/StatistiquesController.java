package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dao.MaintenanceRepository;
import isims.gestionlocationvoiture.dao.ReservationRepository;
import isims.gestionlocationvoiture.dao.VehiculeRepository;
import isims.gestionlocationvoiture.dto.response.StatistiquesMensuellesResponse;
import isims.gestionlocationvoiture.dto.response.StatistiquesResponse;
import isims.gestionlocationvoiture.entities.Reservation;
import isims.gestionlocationvoiture.entities.StatutMaintenance;
import isims.gestionlocationvoiture.entities.StatutReservation;
import isims.gestionlocationvoiture.entities.StatutVehicule;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class StatistiquesController {
    private final ReservationRepository reservationRepository;
    private final VehiculeRepository vehiculeRepository;
    private final MaintenanceRepository maintenanceRepository;

    @GetMapping("/statistiques")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE_FLOTTE')")
    public StatistiquesResponse statistiques() {
        var reservations = reservationRepository.findAll();
        var vehicules = vehiculeRepository.findAll();
        var maintenant = YearMonth.now();
        var evolution = reservations.stream()
                .filter(StatistiquesController::isRevenueEligible)
                .filter(reservation -> !YearMonth.from(reservation.getDateDebut()).isBefore(maintenant.minusMonths(11)))
                .collect(Collectors.groupingBy(
                        reservation -> YearMonth.from(reservation.getDateDebut()),
                        Collectors.toList()));
        var mensuel = java.util.stream.IntStream.rangeClosed(0, 11)
                .mapToObj(index -> {
                    YearMonth mois = maintenant.minusMonths(11 - index);
                    var lignes = evolution.getOrDefault(mois, java.util.List.of());
                    BigDecimal chiffreAffaires = lignes.stream()
                            .map(Reservation::getPrixTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new StatistiquesMensuellesResponse(mois.toString(), lignes.size(), chiffreAffaires);
                })
                .toList();

        Map<StatutReservation, Long> totaux = reservations.stream()
                .collect(Collectors.groupingBy(Reservation::getStatut,
                        () -> new EnumMap<>(StatutReservation.class), Collectors.counting()));
        Map<String, Long> parStatut = new java.util.LinkedHashMap<>();
        for (StatutReservation statut : StatutReservation.values()) {
            parStatut.put(statut.name(), totaux.getOrDefault(statut, 0L));
        }

        BigDecimal chiffreAffaires = reservations.stream()
                .filter(StatistiquesController::isRevenueEligible)
                .map(Reservation::getPrixTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long reservationsActives = reservations.stream()
                .filter(reservation -> reservation.getStatut() == StatutReservation.EN_ATTENTE
                        || reservation.getStatut() == StatutReservation.CONFIRMEE
                        || reservation.getStatut() == StatutReservation.EN_COURS)
                .count();
        long vehiculesDisponibles = vehicules.stream()
                .filter(vehicule -> vehicule.getStatut() == StatutVehicule.DISPONIBLE)
                .count();
        long maintenancesEnCours = maintenanceRepository.findAll().stream()
                .filter(maintenance -> maintenance.getStatut() != StatutMaintenance.TERMINEE)
                .count();

        return new StatistiquesResponse(reservations.size(), reservationsActives, chiffreAffaires,
                vehicules.size(), vehiculesDisponibles, maintenancesEnCours, parStatut, mensuel);
    }

    private static boolean isRevenueEligible(Reservation reservation) {
        return reservation.getStatut() == StatutReservation.CONFIRMEE
                || reservation.getStatut() == StatutReservation.EN_COURS
                || reservation.getStatut() == StatutReservation.TERMINEE;
    }
}
