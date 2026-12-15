package org.example.gestionredezvous.Authentification.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdresseDto {
    private String adresseComplete;


    private String gouvernorat;


    private String delegation;

    private Double latitude;

    private Double longitude;
}
