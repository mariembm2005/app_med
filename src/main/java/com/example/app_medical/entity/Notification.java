package com.example.app_medical.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long patientId;
    private Long rendezVousId;

    private String type;      // CONFIRMATION ou ANNULATION
    private String titre;

    @Column(length = 500)
    private String message;

    private boolean lue = false;
    private LocalDateTime dateCreation = LocalDateTime.now();
}