package org.example.gestionredezvous.RendezVous.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record DisponibiliteMedecinResponse(
        DayOfWeek jour,
        LocalTime heureDebut,
        LocalTime heureFin,
        boolean actif) {
}
