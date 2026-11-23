package tn.esprit.autoloc.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ReservationRequestDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;
import tn.esprit.autoloc.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ReservationMapper;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.service.IReservationService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements IReservationService {

    private final IReservationRepository reservationRepository;
    private final ReservationMapper reservationMapper;
    private final IClientRepository clientRepository;
    private final IContratRepository contratRepository;

    @Override
    public ReservationResponseDTO create(ReservationRequestDTO reservation) {
        Reservation reservationToSave = reservationMapper.toEntity(reservation);
        if (reservationToSave.getIdReservation() != null) {
            throw new IllegalArgumentException("L'identifiant de la réservation doit être null lors de la création");
        }
        return reservationMapper.toResponseDTO(reservationRepository.save(reservationToSave));
    }

    @Override
    public ReservationResponseDTO findById(Long id) {
        return reservationMapper.toResponseDTO(findEntity(id));
    }

    @Override
    public List<ReservationResponseDTO> findAll() {
        return reservationMapper.toResponseDTOList(reservationRepository.findAll());
    }

    @Override
    public ReservationResponseDTO update(Long id, ReservationRequestDTO reservation) {
        Reservation existing = findEntity(id);
        reservationMapper.updateEntityFromDTO(existing, reservation);
        return reservationMapper.toResponseDTO(reservationRepository.save(existing));
    }

    @Override
    public void deleteById(Long id) {
        if (!reservationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Reservation", id);
        }
        reservationRepository.deleteById(id);
    }

    @Override
    @Transactional
    public ReservationResponseDTO affecterReservationAClient(Long idReservation, String nom, String prenom) {
        Reservation reservation = findEntity(idReservation);
        List<Client> clients = clientRepository.findByNomIgnoreCaseAndPrenomIgnoreCase(nom, prenom);
        if (clients.isEmpty()) {
            throw new RuntimeException("Client introuvable : " + nom + " " + prenom);
        }
        Client client = clients.get(0);
        reservation.setClient(client);
        if (client.getReservations() == null) {
            client.setReservations(new ArrayList<>());
        }
        if (!client.getReservations().contains(reservation)) {
            client.getReservations().add(reservation);
        }
        return reservationMapper.toResponseDTO(reservationRepository.save(reservation));
    }

    @Override
    @Transactional
    public ReservationResponseDTO creerReservationEtContratAssocie(ReservationWithContratRequestDTO requestDTO) {
        ReservationRequestDTO reservationDTO = new ReservationRequestDTO(
                requestDTO.dateDebut(),
                requestDTO.dateFin(),
                requestDTO.statut(),
                requestDTO.clientId(),
                requestDTO.vehiculeId()
        );
        Reservation reservation = reservationMapper.toEntity(reservationDTO);
        if (reservation.getIdReservation() != null) {
            throw new IllegalArgumentException("L'identifiant de la réservation doit être null lors de la création");
        }
        reservation = reservationRepository.save(reservation);

        Contrat contrat = new Contrat();
        contrat.setDateSignature(requestDTO.dateSignature());
        contrat.setMontantTotal(requestDTO.montantTotal() != null ? requestDTO.montantTotal() : BigDecimal.ZERO);
        contrat.setValide(requestDTO.valide());
        contrat.setReservation(reservation);
        reservation.setContrat(contrat);
        contratRepository.save(contrat);

        return reservationMapper.toResponseDTO(reservation);
    }

    private Reservation findEntity(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
    }
}