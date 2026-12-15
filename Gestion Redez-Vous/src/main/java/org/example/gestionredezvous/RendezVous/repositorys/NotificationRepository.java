package org.example.gestionredezvous.RendezVous.repositorys;

import org.example.gestionredezvous.RendezVous.entite.Notification;
import org.example.gestionredezvous.RendezVous.enumeration.TypeNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByDestinataire_IdOrderByDateCreationDesc(UUID destinataireId);

    long countByDestinataire_IdAndLueFalse(UUID destinataireId);

    Optional<Notification> findByIdAndDestinataire_Id(UUID id, UUID destinataireId);

    boolean existsByRendezVous_IdAndType(UUID rendezVousId, TypeNotification type);
}
