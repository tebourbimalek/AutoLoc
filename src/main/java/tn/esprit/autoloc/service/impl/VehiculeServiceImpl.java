package tn.esprit.autoloc.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.autoloc.domain.Equipement;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.VehiculeRequestDTO;
import tn.esprit.autoloc.dto.VehiculeResponseDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.VehiculeMapper;
import tn.esprit.autoloc.repository.IEquipementRepository;
import tn.esprit.autoloc.repository.IMaintenanceRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;
import tn.esprit.autoloc.service.IVehiculeService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehiculeServiceImpl implements IVehiculeService {

    private final IVehiculeRepository vehiculeRepository;
    private final VehiculeMapper vehiculeMapper;
    private final IEquipementRepository equipementRepository;
    private final IMaintenanceRepository maintenanceRepository;

    @Override
    public VehiculeResponseDTO create(VehiculeRequestDTO vehicule) {
        Vehicule vehiculeToSave = vehiculeMapper.toEntity(vehicule);
        if (vehiculeToSave.getIdVehicule() != null) {
            throw new IllegalArgumentException("L'identifiant du véhicule doit être null lors de la création");
        }
        valider(vehicule);
        return vehiculeMapper.toResponseDTO(vehiculeRepository.save(vehiculeToSave));
    }

    @Override
    public VehiculeResponseDTO findById(Long id) {
        return vehiculeMapper.toResponseDTO(findEntity(id));
    }

    @Override
    public List<VehiculeResponseDTO> findAll() {
        return vehiculeMapper.toResponseDTOList(vehiculeRepository.findAll());
    }

    @Override
    public VehiculeResponseDTO update(Long id, VehiculeRequestDTO vehicule) {
        Vehicule existing = findEntity(id);
        valider(vehicule);
        vehiculeMapper.updateEntityFromDTO(existing, vehicule);
        return vehiculeMapper.toResponseDTO(vehiculeRepository.save(existing));
    }

    @Override
    public void deleteById(Long id) {
        if (!vehiculeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Vehicule", id);
        }
        vehiculeRepository.deleteById(id);
    }

    @Override
    @Transactional
    public VehiculeResponseDTO affecterVehiculeAEquipement(Long idVehicule, Long idEquipement) {
        Vehicule vehicule = findEntity(idVehicule);
        Equipement equipement = equipementRepository.findById(idEquipement)
                .orElseThrow(() -> new ResourceNotFoundException("Equipement", idEquipement));
        if (vehicule.getEquipements() == null) {
            vehicule.setEquipements(new ArrayList<>());
        }
        if (!vehicule.getEquipements().contains(equipement)) {
            vehicule.getEquipements().add(equipement);
        }
        if (equipement.getVehicules() == null) {
            equipement.setVehicules(new ArrayList<>());
        }
        if (!equipement.getVehicules().contains(vehicule)) {
            equipement.getVehicules().add(vehicule);
        }
        return vehiculeMapper.toResponseDTO(vehiculeRepository.save(vehicule));
    }

    @Override
    @Transactional
    public VehiculeResponseDTO affecterMaintenanceAvehicule(String description, String immatriculation) {
        Vehicule vehicule = vehiculeRepository.findByImmatriculation(immatriculation)
                .orElseThrow(() -> new RuntimeException("Vehicule introuvable avec l'immatriculation " + immatriculation));
        List<Maintenance> maintenances = maintenanceRepository.findByDescription(description);
        Maintenance maintenance;
        if (maintenances.isEmpty()) {
            // Aucune maintenance existante pour cette description : on la cree
            // a la volee avec les dates du jour, puis on l'affecte au vehicule.
            maintenance = new Maintenance();
            maintenance.setDescription(description);
            maintenance.setDateDebut(LocalDate.now());
            maintenance.setDateFin(LocalDate.now());
        } else {
            maintenance = maintenances.get(0);
        }
        maintenance.setVehicule(vehicule);
        if (vehicule.getMaintenances() == null) {
            vehicule.setMaintenances(new ArrayList<>());
        }
        if (!vehicule.getMaintenances().contains(maintenance)) {
            vehicule.getMaintenances().add(maintenance);
        }
        maintenanceRepository.save(maintenance);
        return vehiculeMapper.toResponseDTO(vehicule);
    }

    private Vehicule findEntity(Long id) {
        return vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", id));
    }

    private void valider(VehiculeRequestDTO vehicule) {
        if (vehicule.prixJour() < 0) {
            throw new IllegalArgumentException("Le prix journalier du véhicule ne peut pas être négatif");
        }
    }
}