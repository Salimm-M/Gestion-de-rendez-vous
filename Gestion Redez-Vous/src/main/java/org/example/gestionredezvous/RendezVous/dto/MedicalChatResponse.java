package org.example.gestionredezvous.RendezVous.dto;

import java.util.List;

public record MedicalChatResponse(
        String message,
        boolean evaluationComplete,
        List<String> pistesPossibles,
        String specialite,
        String urgence,
        String questionSuivante,
        boolean urgenceVitale,
        List<DoctorRecommendationResponse> medecins) {
}
