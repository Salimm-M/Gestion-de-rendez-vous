package org.example.gestionredezvous.Authentification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InscriptionMedecinResponse {
    private UUID demandeId;
    private StatutInscription statut;
    private String message;
    private LocalDateTime dateSoumission;
}