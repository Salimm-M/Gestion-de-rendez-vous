package org.example.gestionredezvous.Administration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MedecinDashboardOption {
    private UUID id;
    private String nomComplet;
    private String specialite;
}
