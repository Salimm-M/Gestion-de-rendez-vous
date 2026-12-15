package org.example.gestionredezvous.Administration.dto;

import java.util.List;

public record DemandesMedecinsChatResponse(
        long total,
        List<DemandeMedecinChatResponse> demandes) {
}
