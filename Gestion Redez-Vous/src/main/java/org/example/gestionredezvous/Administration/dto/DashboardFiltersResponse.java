package org.example.gestionredezvous.Administration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DashboardFiltersResponse {
    private List<String> specialites;
    private List<MedecinDashboardOption> medecins;
}
