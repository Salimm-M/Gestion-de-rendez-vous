package org.example.gestionredezvous.Administration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsResponse {
    private long totalRendezVous;
    private double evolutionPourcentage;
    private long medecinsActifs;
    private long medecinsEnAttente;
    private long patientsInscrits;
    private double tauxAnnulation;
    private double tauxRendezVousTermines;
    private List<String> evolutionLabels;
    private List<Long> evolutionRendezVous;
    private Map<String, Long> rendezVousParStatut;
    private Map<String, Long> topMedecins;
}
