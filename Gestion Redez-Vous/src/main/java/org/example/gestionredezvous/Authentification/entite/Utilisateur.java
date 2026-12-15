package org.example.gestionredezvous.Authentification.entite;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.example.gestionredezvous.Authentification.enumeration.StatutCompte;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "utilisateur")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type_utilisateur")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public abstract class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String identifiantKeycloak;
    private String email;
    private String nom;
    private String prenom;
    private String telephone;
    private LocalDate dateNaissance;
    @Column(unique = true)
    private String keycloakId;
}