package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MedicamentOrdonnanceRequest(
        @NotBlank(message = "Le nom du médicament est obligatoire.")
        @Size(max = 150)
        String nom,

        @NotBlank(message = "Le dosage est obligatoire.")
        @Size(max = 100)
        String dosage,

        @NotBlank(message = "La fréquence est obligatoire.")
        @Size(max = 100)
        String frequence,

        @NotBlank(message = "La durée est obligatoire.")
        @Size(max = 100)
        String duree,

        @Size(max = 500)
        String consignes) {
}
