package org.example.gestionredezvous.Administration.dto;

import java.util.List;

public record ChatResponse(String reponse, List<?> actionsEnAttente) {
}
