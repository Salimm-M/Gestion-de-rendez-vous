package org.example.gestionredezvous.RendezVous.dto;

import java.util.UUID;

public record MedicamentOrdonnanceResponse(
        UUID id,
        String nom,
        String dosage,
        String frequence,
        String duree,
        String consignes) {
}
