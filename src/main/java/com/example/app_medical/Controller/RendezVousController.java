package com.example.app_medical.Controller;

import com.example.app_medical.dto.*;
import com.example.app_medical.entity.RendezVous;
import com.example.app_medical.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rendezvous")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class RendezVousController {

    private final RendezVousService rendezVousService;

    @PostMapping
    public ResponseEntity<RendezVousResponseDTO> create(
            @RequestBody RendezVousRequestDTO dto) {
        return ResponseEntity.ok(rendezVousService.create(dto));
    }

    @GetMapping
    public ResponseEntity<List<RendezVousResponseDTO>> getAll() {
        return ResponseEntity.ok(rendezVousService.getAll());
    }

    @GetMapping("/patient")
    public ResponseEntity<List<RendezVousResponseDTO>> getMesRendezVous(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(401).build();
        }
        String email = authentication.getName();
        return ResponseEntity.ok(rendezVousService.getRendezVousParPatientEmail(email));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RendezVous> getById(@PathVariable Long id) {
        return ResponseEntity.ok(rendezVousService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RendezVousResponseDTO> update(
            @PathVariable Long id,
            @RequestBody RendezVousRequestDTO dto) {
        return ResponseEntity.ok(rendezVousService.update(id, dto));
    }

    @PutMapping("/{id}/confirmer")
    public ResponseEntity<RendezVous> confirmer(@PathVariable Long id) {
        return ResponseEntity.ok(rendezVousService.confirmer(id));
    }

    @PutMapping("/{id}/refuser")
    public ResponseEntity<RendezVous> refuser(@PathVariable Long id) {
        return ResponseEntity.ok(rendezVousService.annuler(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(@PathVariable Long id) {
        if (rendezVousService.delete(id)) {
            return ResponseEntity.ok("deleted successfully");
        }
        return ResponseEntity.noContent().build();
    }
}