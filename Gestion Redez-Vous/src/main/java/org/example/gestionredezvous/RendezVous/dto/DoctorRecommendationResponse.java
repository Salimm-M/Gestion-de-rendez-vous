package org.example.gestionredezvous.RendezVous.dto;

import java.util.UUID;

public record DoctorRecommendationResponse(
        UUID id,
        String nom,
        String prenom,
        String specialite,
        String telephone,
        String adresseComplete,
        String gouvernorat,
        String delegation,
        Double latitude,
        Double longitude,
        String prochainCreneau) {
}
