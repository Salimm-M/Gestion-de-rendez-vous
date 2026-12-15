package org.example.gestionredezvous.Administration.dto;

import java.time.LocalDateTime;

public record RendezVousChatResponse(
        LocalDateTime dateHeure,
        String nomPatient,
        String nomMedecin,
        String specialite,
        String statut) {
}
