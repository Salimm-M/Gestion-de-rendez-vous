package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MedicalChatRequest(
        @NotBlank(message = "Décrivez votre question ou vos symptômes.")
        @Size(max = 2000, message = "Le message ne peut pas dépasser 2000 caractères.")
        String message,

        @Size(max = 12, message = "La conversation est trop longue. Démarrez une nouvelle consultation.")
        List<@Valid MedicalChatTurnRequest> history) {
}
