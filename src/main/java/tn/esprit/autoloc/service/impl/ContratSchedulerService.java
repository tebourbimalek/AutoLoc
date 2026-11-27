package tn.esprit.autoloc.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.repository.IContratRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Tâche planifiée : contrats arrivant à échéance dans les prochaines 48 heures.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ContratSchedulerService {

    private final IContratRepository contratRepository;

    // Tous les jours ouvrés à 07:00.
    @Scheduled(cron = "0 0 7 * * MON-FRI")
    public void logContratsExpirantBientot() {
        // Les dates du modèle sont des LocalDate : 48 h sont approximées par 2 jours calendaires.
        LocalDate debut = LocalDate.now();
        LocalDate fin = debut.plusDays(2);
        List<Contrat> contrats = contratRepository.findByReservationDateFinBetween(debut, fin);

        log.info("Contrats expirant sous 48h : nombre={}", contrats.size());
        for (Contrat contrat : contrats) {
            // Le contrat n'a pas de date de fin propre : on logge celle de sa réservation.
            log.info("Contrat id={} idReservation={} dateFin={}",
                    contrat.getIdContrat(),
                    contrat.getReservation() == null ? null : contrat.getReservation().getIdReservation(),
                    contrat.getReservation() == null ? null : contrat.getReservation().getDateFin());
        }
    }
}
