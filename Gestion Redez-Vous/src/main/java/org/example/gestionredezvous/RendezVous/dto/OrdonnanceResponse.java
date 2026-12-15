package org.example.gestionredezvous.RendezVous.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrdonnanceResponse(
        UUID id,
        LocalDateTime dateCreation,
        List<MedicamentOrdonnanceResponse> medicaments) {
}
