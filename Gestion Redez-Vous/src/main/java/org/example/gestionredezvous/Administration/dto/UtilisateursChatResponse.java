package org.example.gestionredezvous.Administration.dto;

import java.util.List;

public record UtilisateursChatResponse(long total, List<UtilisateurChatResponse> utilisateurs) {
}
