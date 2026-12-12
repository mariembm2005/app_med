package com.example.app_medical.service;

import com.example.app_medical.dto.*;
import com.example.app_medical.entity.*;
import com.example.app_medical.mapper.*;
import com.example.app_medical.repository.*;
import lombok.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CreneauService  {

    private final CreneauRepository repository;
    private final PlageHoraireRepository plageRepository;
    private final RendezVousRepository rendezVousRepository;
    private final MedecinRepository medecinRepository;
    private final CreneauMapper mapper;
    private final PatientRepository patientRepository;
    private final CreneauRepository creneauRepository;

    public CreneauResponseDTO create(CreneauRequestDTO request) {

        Creneau creneau = mapper.toEntity(request);

        creneau.setPlageHoraire(
                plageRepository.findById(request.getPlageHoraireId())
                        .orElseThrow()
        );

        return mapper.toResponse(repository.save(creneau));
    }

    public List<CreneauResponseDTO> getAll() {
        return repository.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    public CreneauResponseDTO getById(Long id) {
        return mapper.toResponse(repository.findById(id).orElseThrow());
    }

    @Transactional
    public boolean delete(Long id) {

        Optional<Creneau> optionalCreneau =
                creneauRepository.findById(id);

        if (optionalCreneau.isEmpty()) {
            return false;
        }

        Creneau creneau = optionalCreneau.get();

        // Chercher le rendez-vous associé
        Optional<RendezVous> rdv =
                rendezVousRepository.findByCreneauId(id);

        // Supprimer le rendez-vous s'il existe
        if (rdv.isPresent()) {
            rendezVousRepository.delete(rdv.get());
            rendezVousRepository.flush();
        }

        // Supprimer le créneau
        creneauRepository.delete(creneau);

        return true;
    }
    public CreneauResponseDTO update(CreneauRequestDTO request,long id) {
        Optional<Creneau> creneau = repository.findById(id);
        if(creneau.isPresent()) {
            Creneau creneauUpdate = mapper.toEntity(request);
            creneauUpdate.setPlageHoraire(plageRepository.getReferenceById(request.getPlageHoraireId()));
            creneauUpdate.setId(id);
            creneauUpdate.setHeureDebut(request.getHeureDebut());
            creneauUpdate.setHeureFin(request.getHeureFin());
            creneauUpdate.setTypeSoin(request.getTypeSoin());
            repository.save(creneauUpdate);
            return  mapper.toResponse(creneauUpdate);
        }
        return null;
    }
    public List<CreneauResponseDTO> findDisponibles(){
        return repository.findByDisponibleTrue().stream().map(dispo->mapper.toResponse(dispo)).toList();
    }
    @Transactional
    public CreneauResponseDTO reserver(
            Long id,
            String email,
            String resumeChatbot,
            String specialiteRecommandee
    ) {
        Creneau creneau = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Créneau introuvable"));

        if (Boolean.FALSE.equals(creneau.getDisponible())) {
            throw new RuntimeException("Ce créneau n'est plus disponible");
        }

        Patient patient = patientRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Patient introuvable"));

        RendezVous rdv = rendezVousRepository.findByCreneauId(id)
                .orElseGet(RendezVous::new);

        rdv.setCreneau(creneau);
        rdv.setPatient(patient);
        rdv.setDateReservation(LocalDate.now());
        rdv.setConfirme(false);
        rdv.setRefuse(false);
        rdv.setResumeChatbot(resumeChatbot);
        rendezVousRepository.save(rdv);

        creneau.setDisponible(false);
        repository.save(creneau);

        return mapper.toResponse(creneau);
    }

    public CreneauResponseDTO liberer(Long id) {
        Optional<Creneau> creneau = repository.findById(id);
        if(creneau.isPresent()) {
            Creneau creneauUpdate = creneau.get();
            creneauUpdate.setDisponible(true);
            repository.save(creneauUpdate);
            return  mapper.toResponse(creneauUpdate);
        }
        return null;

    }

    public List<CreneauResponseDTO> getByMedecinAndDate(Long medecinId, LocalDate date) {
        List<Creneau> creneaux = (date != null)
                ? repository.findByPlageHoraireMedecinIdAndPlageHoraireDateAndDisponibleTrue(medecinId, date)
                : repository.findByPlageHoraireMedecinId(medecinId).stream()
                .filter(Creneau::getDisponible).toList();

        return creneaux.stream().map(mapper::toResponse).toList();}

    public void changerDisponibilite(Long id, boolean disponible) {

        Creneau creneau = repository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Créneau introuvable"));

        creneau.setDisponible(disponible);

        repository.save(creneau);

    }
}