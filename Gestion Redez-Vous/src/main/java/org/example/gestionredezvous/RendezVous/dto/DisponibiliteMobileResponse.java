package org.example.gestionredezvous.RendezVous.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DisponibiliteMobileResponse(
        LocalDate date,
        List<LocalDateTime> creneauxDisponibles) {
}
