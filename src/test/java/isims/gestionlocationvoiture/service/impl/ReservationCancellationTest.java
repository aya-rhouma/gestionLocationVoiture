package isims.gestionlocationvoiture.service.impl;

import isims.gestionlocationvoiture.dao.*;
import isims.gestionlocationvoiture.entities.*;
import isims.gestionlocationvoiture.mapper.ReservationMapper;
import isims.gestionlocationvoiture.service.NotificationLocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationCancellationTest {
    @Mock ReservationRepository reservationRepository;
    @Mock VehiculeRepository vehiculeRepository;
    @Mock ClientRepository clientRepository;
    @Mock AgenceRepository agenceRepository;
    @Mock OptionRepository optionRepository;
    @Mock MaintenanceRepository maintenanceRepository;
    @Mock NotificationLocationService notificationService;
    @Mock ContratRepository contratRepository;
    @Mock ReservationMapper reservationMapper;
    @InjectMocks ReservationServiceImpl service;

    @Test
    void keepsVehicleReservedWhenAnotherActiveReservationOverlaps() {
        Reservation reservation = reservation(StatutReservation.EN_ATTENTE);
        Vehicule vehicle = reservation.getVehicule();
        when(reservationRepository.findDetailedByIdForUpdate(1L)).thenReturn(Optional.of(reservation));
        when(vehiculeRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(vehicle));
        when(reservationRepository.existsReservationChevauchante(eq(2L), any(), any(), anyCollection()))
                .thenReturn(true);

        service.annulerReservation(1L);

        assertEquals(StatutVehicule.RESERVE, vehicle.getStatut());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void makesVehicleAvailableWhenNoOtherActiveReservationOverlaps() {
        Reservation reservation = reservation(StatutReservation.EN_ATTENTE);
        Vehicule vehicle = reservation.getVehicule();
        when(reservationRepository.findDetailedByIdForUpdate(1L)).thenReturn(Optional.of(reservation));
        when(vehiculeRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(vehicle));
        when(reservationRepository.existsReservationChevauchante(eq(2L), any(), any(), anyCollection()))
                .thenReturn(false);

        service.annulerReservation(1L);

        assertEquals(StatutVehicule.DISPONIBLE, vehicle.getStatut());
    }

    private Reservation reservation(StatutReservation status) {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setStatut(status);
        reservation.setDateDebut(LocalDateTime.now().plusDays(8));
        reservation.setDateFin(LocalDateTime.now().plusDays(10));
        Vehicule vehicle = new Vehicule();
        vehicle.setId(2L);
        vehicle.setStatut(StatutVehicule.RESERVE);
        reservation.setVehicule(vehicle);
        return reservation;
    }
}
