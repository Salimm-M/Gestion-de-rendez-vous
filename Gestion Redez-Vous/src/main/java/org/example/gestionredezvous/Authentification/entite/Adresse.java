package org.example.gestionredezvous.Authentification.entite;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "Adresse")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Adresse {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    private String adresseComplete;


    private String gouvernorat;


    private String delegation;

    private Double latitude;

    private Double longitude;

    @OneToOne(mappedBy = "adresse")
    private Medecin medecin;





}
