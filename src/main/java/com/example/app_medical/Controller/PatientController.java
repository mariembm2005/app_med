package com.example.app_medical.Controller;
import com.example.app_medical.entity.RendezVous;
import com.example.app_medical.dto.*;
import com.example.app_medical.service.CreneauService;
import com.example.app_medical.service.MedecinService;
import com.example.app_medical.service.PatientService;
import com.example.app_medical.service.RendezVousService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;


@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class PatientController {


    private final PatientService patientService;
    private final RendezVousService rendezVousService;

    private final CreneauService creneauService;

    @GetMapping("/rechercher-medecin/{nom}")
    public List<MedecinResponseDTO> rechercher(@PathVariable String nom) {
        return patientService.rechercherMedecin(nom);
    }

    @GetMapping("/specialite/{id}")
    public List<MedecinResponseDTO> filtrer(@PathVariable Long id) {
        return patientService.filtrerParSpecialite(id);
    }

    @PatchMapping("/{id}/confirmer")
    public ResponseEntity<String> confirmer(@PathVariable Long id) {
        // On appelle directement la méthode confirmer du service qui existe déjà
        RendezVous r = rendezVousService.confirmer(id);
        if (r != null) {
            return ResponseEntity.ok(
                    "Le rendez-vous du "
                            + r.getCreneau().getPlageHoraire().getDate()
                            + " à "
                            + r.getCreneau().getHeureDebut()
                            + " a été confirmé."
            );        }
        return ResponseEntity.badRequest().build();
    }

    @PatchMapping("/{id}/annuler")
    public ResponseEntity<String> annuler(@PathVariable Long id) {
        // On appelle directement la méthode annuler du service qui existe déjà
        RendezVous r = rendezVousService.annuler(id);
        if (r != null) {
            return ResponseEntity.ok("Rendez vous " + id + " est annulé");
        }
        return ResponseEntity.badRequest().build();
    }



    @GetMapping("/mes-rendezvous")
    public List<RendezVousResponseDTO> getMesRendezVous() {
        return rendezVousService.getAll();
    }


    @DeleteMapping("/rendezvous/{id}")
    public ResponseEntity<Void> supprimerRendezVous(@PathVariable Long id) {
        if (rendezVousService.delete(id)) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/medecin/{id}/creneaux")
    public List<CreneauResponseDTO> getCreneauxByMedecin(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return creneauService.getByMedecinAndDate(id, date);
    }
    @GetMapping("/{id}")
    public PatientResponseDTO getById(@PathVariable  Long id) {
        return patientService.getById(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientResponseDTO> updatePatient(
            @PathVariable Long id,
            @RequestBody PatientRequestDTO dto) {
        return ResponseEntity.ok(patientService.updatePatient(id, dto));
    }
}

