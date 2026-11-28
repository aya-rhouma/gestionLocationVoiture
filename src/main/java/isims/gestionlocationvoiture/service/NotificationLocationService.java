package isims.gestionlocationvoiture.service;

import isims.gestionlocationvoiture.dao.ReservationRepository;
import isims.gestionlocationvoiture.entities.Reservation;
import isims.gestionlocationvoiture.entities.StatutReservation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationLocationService {
    private final JavaMailSender mailSender;
    private final ReservationRepository reservationRepository;

    public void envoyerConfirmation(Reservation reservation) {
        envoyer(reservation, "Confirmation de votre réservation",
                "Votre réservation n°" + reservation.getId() + " est confirmée.");
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 9 * * *}")
    public void envoyerRappelsJournaliers() {
        LocalDate demain = LocalDate.now().plusDays(1);
        LocalDateTime debut = demain.atStartOfDay();
        LocalDateTime fin = demain.plusDays(1).atStartOfDay();
        reservationRepository.findDepartementsPourRappel(StatutReservation.CONFIRMEE, debut, fin)
                .forEach(reservation -> envoyer(reservation, "Rappel : début de location demain",
                        "Votre location n°" + reservation.getId() + " débute demain à "
                                + reservation.getDateDebut() + "."));
        reservationRepository.findRetoursPourRappel(StatutReservation.EN_COURS, debut, fin)
                .forEach(reservation -> envoyer(reservation, "Rappel : retour du véhicule demain",
                        "Le véhicule de votre location n°" + reservation.getId()
                                + " doit être retourné demain avant " + reservation.getDateFin() + "."));
    }

    private void envoyer(Reservation reservation, String sujet, String contenu) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(reservation.getClient().getEmail());
        message.setSubject(sujet);
        message.setText(contenu);
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            log.warn("Echec de l'envoi du courriel pour la reservation {}", reservation.getId(), exception);
        }
    }
}
