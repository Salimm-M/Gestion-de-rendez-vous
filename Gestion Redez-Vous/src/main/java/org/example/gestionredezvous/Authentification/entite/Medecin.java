package org.example.gestionredezvous.Authentification.entite;

import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("MEDECIN")
@AllArgsConstructor
@SuperBuilder
@NoArgsConstructor
@Data
public class Medecin extends Utilisateur {

    private String numeroOrdre;
    private String specialite;
    private Boolean actif=false;

    @OneToOne(cascade = CascadeType.ALL)
    private Adresse adresse;
}