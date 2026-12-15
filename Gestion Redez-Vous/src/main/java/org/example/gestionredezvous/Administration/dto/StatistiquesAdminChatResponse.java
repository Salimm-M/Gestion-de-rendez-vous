package org.example.gestionredezvous.Administration.dto;

import java.util.List;
import java.util.Map;

public record StatistiquesAdminChatResponse(
        long totalRendezVous,
        double evolutionPourcentage,
        long medecinsActifs,
        long demandesMedecinsEnAttente,
        long patientsInscrits,
        double tauxAnnulation,
        double tauxRendezVousTermines,
        Map<String, Long> rendezVousParStatut,
        List<String> evolutionLabels,
        List<Long> evolutionRendezVous,
        Map<String, Long> topMedecins) {
}
