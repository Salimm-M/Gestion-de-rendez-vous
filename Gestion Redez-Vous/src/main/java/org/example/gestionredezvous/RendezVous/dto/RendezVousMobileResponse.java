package org.example.gestionredezvous.RendezVous.dto;

import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;

import java.time.LocalDateTime;
import java.util.UUID;

public record RendezVousMobileResponse(
        UUID id,
        LocalDateTime dateHeure,
        String motif,
        StatutRendezVous statut,
        MedecinMobileResponse medecin) {
}
