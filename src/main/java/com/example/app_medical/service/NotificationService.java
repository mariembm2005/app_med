package com.example.app_medical.service;

import com.example.app_medical.entity.Medecin;
import com.example.app_medical.entity.Notification;
import com.example.app_medical.entity.Patient;
import com.example.app_medical.entity.RendezVous;
import com.example.app_medical.repository.NotificationRepository;
import com.example.app_medical.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repo;
    private final PatientRepository patientRepository;

    // ===== Créer les notifications (appelé quand le médecin répond) =====

    public void notifierConfirmation(RendezVous rdv) {
        creer(rdv, "CONFIRMATION", "Rendez-vous confirmé",
                "Dr " + nomMedecin(rdv) + " a confirmé votre rendez-vous du "
                        + dateRdv(rdv) + " à " + heureRdv(rdv) + ".");
    }

    public void notifierAnnulation(RendezVous rdv) {
        creer(rdv, "ANNULATION", "Rendez-vous annulé",
                "Dr " + nomMedecin(rdv) + " a annulé votre rendez-vous du "
                        + dateRdv(rdv) + " à " + heureRdv(rdv) + ".");
    }

    private void creer(RendezVous rdv, String type, String titre, String message) {
        try {
            Notification n = new Notification();
            n.setPatientId(rdv.getPatient().getId());
            n.setRendezVousId(rdv.getId());
            n.setType(type);
            n.setTitre(titre);
            n.setMessage(message);
            repo.save(n);
        } catch (Exception e) {
            // Une notification qui échoue ne doit jamais bloquer l'acceptation
            System.out.println("Notification non enregistrée : " + e.getMessage());
        }
    }

    private String nomMedecin(RendezVous rdv) {
        Medecin m = rdv.getCreneau().getPlageHoraire().getMedecin();
        return (m.getPrenom() + " " + m.getNom()).trim();
    }

    private String dateRdv(RendezVous rdv) {
        return String.valueOf(rdv.getCreneau().getPlageHoraire().getDate());
    }

    private String heureRdv(RendezVous rdv) {
        return String.valueOf(rdv.getCreneau().getHeureDebut());
    }

    // ===== Lire les notifications d'un patient =====

    private Patient patientDe(String email) {
        return patientRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Patient introuvable"));
    }

    public List<Notification> mesNotifications(String email) {
        return repo.findByPatientIdOrderByDateCreationDesc(patientDe(email).getId());
    }

    public long nombreNonLues(String email) {
        return repo.countByPatientIdAndLueFalse(patientDe(email).getId());
    }

    @Transactional
    public void marquerLue(Long id, String email) {
        Long patientId = patientDe(email).getId();
        repo.findById(id).ifPresent(n -> {
            if (patientId.equals(n.getPatientId())) {
                n.setLue(true);
                repo.save(n);
            }
        });
    }

    @Transactional
    public void marquerToutesLues(String email) {
        List<Notification> liste = repo.findByPatientIdAndLueFalse(patientDe(email).getId());
        liste.forEach(n -> n.setLue(true));
        repo.saveAll(liste);
    }
}