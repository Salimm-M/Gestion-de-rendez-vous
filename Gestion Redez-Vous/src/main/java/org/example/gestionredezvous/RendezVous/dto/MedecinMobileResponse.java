package org.example.gestionredezvous.RendezVous.dto;

import java.util.UUID;

public record MedecinMobileResponse(
        UUID id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String specialite,
        String adresseComplete,
        String gouvernorat,
        String delegation,
        Double latitude,
        Double longitude) {
}
