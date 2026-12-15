package org.example.gestionredezvous.Authentification.entite;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.enumeration.TypeDocument;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "document_medecin")
@Getter
@Setter
@NoArgsConstructor
public class DocumentMedecin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "demande_id", nullable = false)
    private DemandeInscriptionMedecin demande;

    @Enumerated(EnumType.STRING)
    private TypeDocument typeDocument;

    private String nomFichier;

    private String cleStockage;

    private LocalDateTime dateTelechargement;
}

