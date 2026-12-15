package org.example.gestionredezvous.RendezVous.entite;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.RendezVous.enumeration.TypeNotification;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "notification",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_notification_rendez_vous_type",
                columnNames = {"rendez_vous_id", "type_notification"}))
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinataire_id", nullable = false)
    private Utilisateur destinataire;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_notification", nullable = false, length = 40)
    private TypeNotification type;

    @Column(nullable = false)
    private boolean lue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rendez_vous_id", nullable = false)
    private RendezVous rendezVous;
}
