package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreerRendezVousRequest(
        @NotNull(message = "Le médecin est obligatoire.")
        UUID medecinId,

        @NotNull(message = "La date et l'heure sont obligatoires.")
        LocalDateTime dateHeure,

        @Size(max = 500, message = "Le motif ne peut pas dépasser 500 caractères.")
        String motif) {
}
