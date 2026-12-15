package org.example.gestionredezvous.RendezVous.dto;

import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;

import java.time.LocalDateTime;
import java.util.UUID;

public record RendezVousMedecinResponse(
        UUID id,
        LocalDateTime dateHeure,
        String patientNom,
        String patientPrenom,
        String motif,
        StatutRendezVous statut) {
}
