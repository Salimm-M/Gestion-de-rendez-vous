package org.example.gestionredezvous.RendezVous.dto;

import java.util.UUID;

public record PatientMobileResponse(
        UUID id,
        String nom,
        String prenom,
        String email,
        String telephone) {
}
