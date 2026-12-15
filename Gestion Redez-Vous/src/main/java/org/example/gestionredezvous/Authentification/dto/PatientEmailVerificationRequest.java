package org.example.gestionredezvous.Authentification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatientEmailVerificationRequest(
        @NotBlank(message = "Le jeton de vérification est obligatoire.")
        @Size(min = 43, max = 43, message = "Le lien de vérification est invalide.")
        String token) {
}
