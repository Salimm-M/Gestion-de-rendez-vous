package org.example.gestionredezvous.RendezVous.dto;

import java.util.List;
import java.util.Map;

public record MedecinDashboardStatsResponse(
        long totalRendezVous,
        long rendezVousEnAttente,
        long rendezVousConfirmes,
        long rendezVousTermines,
        long rendezVousAnnules,
        long rendezVousAujourdhui,
        long patientsSuivis,
        List<String> evolutionLabels,
        List<Long> evolutionRendezVous,
        Map<String, Long> rendezVousParStatut,
        Map<String, Long> statistiquesConsultations,
        List<RendezVousMedecinResponse> prochainsRendezVous,
        List<RendezVousMedecinResponse> derniersRendezVous) {
}
