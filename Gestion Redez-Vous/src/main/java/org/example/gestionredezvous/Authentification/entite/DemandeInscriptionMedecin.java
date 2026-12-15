package org.example.gestionredezvous.Authentification.entite;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "demande_inscription_medecin")
@Getter
@Setter
@NoArgsConstructor
public class DemandeInscriptionMedecin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Medecin medcien;

    private String numeroOrdre;

    private String specialite;

    @Enumerated(EnumType.STRING)
    private StatutInscription statut;

    private String motifRefus;

    private LocalDateTime dateSoumission;

    private LocalDateTime dateTraitement;


}
