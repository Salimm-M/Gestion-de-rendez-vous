package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MedicalChatTurnRequest(
        @NotBlank
        String role,

        @NotBlank
        @Size(max = 2000)
        String content) {
}
