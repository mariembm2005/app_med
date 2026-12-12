package com.example.app_medical.dto;

import lombok.Data;

@Data
public class ChangePasswordRequest {
    private String ancienMotDePasse;
    private String nouveauMotDePasse;
    private String confirmMotDePasse;
}