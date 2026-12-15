package org.example.gestionredezvous.Administration.dto;

import java.time.LocalDateTime;

public record DemandeMedecinChatResponse(
        String nomComplet,
        String specialite,
        LocalDateTime dateSoumission) {
}
