package com.example.app_medical.Controller;

import com.example.app_medical.entity.Notification;
import com.example.app_medical.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    @GetMapping
    public ResponseEntity<List<Notification>> mesNotifications(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(service.mesNotifications(auth.getName()));
    }

    @GetMapping("/non-lues")
    public ResponseEntity<Map<String, Long>> nonLues(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(Map.of("count", service.nombreNonLues(auth.getName())));
    }

    @PatchMapping("/{id}/lue")
    public ResponseEntity<Void> marquerLue(@PathVariable Long id, Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        service.marquerLue(id, auth.getName());
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/lues")
    public ResponseEntity<Void> toutMarquerLu(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        service.marquerToutesLues(auth.getName());
        return ResponseEntity.ok().build();
    }
}