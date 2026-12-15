package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record DisponibiliteMedecinRequest(
        @NotNull(message = "Le jour est obligatoire.")
        DayOfWeek jour,

        @NotNull(message = "L'heure de début est obligatoire.")
        LocalTime heureDebut,

        @NotNull(message = "L'heure de fin est obligatoire.")
        LocalTime heureFin,

        boolean actif) {
}
