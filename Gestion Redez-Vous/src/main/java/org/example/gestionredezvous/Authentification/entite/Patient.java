package org.example.gestionredezvous.Authentification.entite;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import lombok.Getter;
import lombok.Setter;

@Entity
@DiscriminatorValue("PATIENT")
@Getter
@Setter
public class Patient extends Utilisateur {

    @Column(unique = true)
    private String verificationTokenHash;

    private java.time.Instant verificationTokenExpiresAt;

    private java.time.Instant verificationLastSentAt;
}