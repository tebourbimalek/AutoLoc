package tn.esprit.autoloc.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ContratRequestDTO;
import tn.esprit.autoloc.dto.ContratResponseDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ContratMapper;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.service.IContratService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContratServiceImpl implements IContratService {

    private final IContratRepository contratRepository;
    private final ContratMapper contratMapper;
    private final IReservationRepository reservationRepository;

    @Override
    public ContratResponseDTO create(ContratRequestDTO contrat) {
        Contrat contratToSave = contratMapper.toEntity(contrat);
        if (contratToSave.getIdContrat() != null) {
            throw new IllegalArgumentException("L'identifiant du contrat doit être null lors de la création");
        }
        return contratMapper.toResponseDTO(contratRepository.save(contratToSave));
    }

    @Override
    public ContratResponseDTO findById(Long id) {
        return contratMapper.toResponseDTO(findEntity(id));
    }

    @Override
    public List<ContratResponseDTO> findAll() {
        return contratMapper.toResponseDTOList(contratRepository.findAll());
    }

    @Override
    public ContratResponseDTO update(Long id, ContratRequestDTO contrat) {
        Contrat existing = findEntity(id);
        contratMapper.updateEntityFromDTO(existing, contrat);
        return contratMapper.toResponseDTO(contratRepository.save(existing));
    }

    @Override
    public void deleteById(Long id) {
        if (!contratRepository.existsById(id)) {
            throw new ResourceNotFoundException("Contrat", id);
        }
        contratRepository.deleteById(id);
    }

    @Override
    @Transactional
    public ContratResponseDTO affecterContratAReservation(LocalDate dateSignature, LocalDate dateDebut, LocalDate dateFin) {
        List<Reservation> reservations = reservationRepository.findByDateDebutAndDateFin(dateDebut, dateFin);
        if (reservations.isEmpty()) {
            throw new RuntimeException("Reservation introuvable pour les dates " + dateDebut + " / " + dateFin);
        }
        Reservation reservation = reservations.get(0);

        Contrat contrat = new Contrat();
        contrat.setDateSignature(dateSignature);
        contrat.setMontantTotal(BigDecimal.ZERO);
        contrat.setValide(false);
        contrat.setReservation(reservation);
        reservation.setContrat(contrat);

        return contratMapper.toResponseDTO(contratRepository.save(contrat));
    }

    private Contrat findEntity(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));
    }
}