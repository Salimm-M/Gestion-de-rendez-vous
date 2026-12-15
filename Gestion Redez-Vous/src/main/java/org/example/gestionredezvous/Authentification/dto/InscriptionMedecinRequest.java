package org.example.gestionredezvous.Authentification.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InscriptionMedecinRequest {


    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String motDePasse;


    private String numeroOrdre;
    private String specialite;


    private String adresseComplete;
    private String gouvernorat;
    private String delegation;
    private Double latitude;
    private Double longitude;
}