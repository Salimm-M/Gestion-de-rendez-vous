package org.example.gestionredezvous.Authentification.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class DemandeDto {
    private UUID id;
    private UUID medecinId;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String numeroOrdre;
    private String specialite;
    private StatutInscription statut;
    private String motifRefus;
    private LocalDateTime dateSoumission;
    private LocalDateTime dateTraitement;
    private AdresseDto adresse;
}