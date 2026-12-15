package org.example.gestionredezvous.Authentification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatientVerificationResendRequest(
        @NotBlank(message = "L’adresse e-mail est obligatoire.")
        @Email(message = "L’adresse e-mail est invalide.")
        @Size(max = 254, message = "L’adresse e-mail est trop longue.")
        String email) {
}
