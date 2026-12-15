package org.example.gestionredezvous.RendezVous.dto;

import org.example.gestionredezvous.RendezVous.enumeration.TypeNotification;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String message,
        LocalDateTime dateCreation,
        UUID destinataireId,
        TypeNotification type,
        boolean lue,
        UUID rendezVousId) {
}
