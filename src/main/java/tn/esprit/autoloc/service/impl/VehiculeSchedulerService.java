package tn.esprit.autoloc.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Tâche planifiée : clôture des locations terminées et remise des véhicules disponibles.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VehiculeSchedulerService {

    private final IReservationRepository reservationRepository;
    private final IVehiculeRepository vehiculeRepository;

    // Tous les jours à 01:00.
    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void finaliserReservationsTerminees() {
        // 1. Réservations dont la location est terminée et qui ne sont pas déjà TERMINEE.
        List<Reservation> reservations = reservationRepository
                .findByDateFinBeforeAndStatutNot(LocalDate.now(), StatutReservation.TERMINEE);

        // 2. Remise du véhicule DISPONIBLE et clôture de la réservation.
        for (Reservation reservation : reservations) {
            Vehicule vehicule = reservation.getVehicule();
            if (vehicule != null) {
                vehicule.setStatut(StatutVehicule.DISPONIBLE);
                vehiculeRepository.save(vehicule);
            }
            reservation.setStatut(StatutReservation.TERMINEE);
            reservationRepository.save(reservation);

            log.info("Réservation id={} (dateFin={}) passée en TERMINEE, véhicule id={} passé en DISPONIBLE",
                    reservation.getIdReservation(),
                    reservation.getDateFin(),
                    vehicule == null ? null : vehicule.getIdVehicule());
        }
        log.info("Réservations finalisées : nombre={}", reservations.size());
    }
}
