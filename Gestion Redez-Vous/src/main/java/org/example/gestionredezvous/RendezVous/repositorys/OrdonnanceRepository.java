package org.example.gestionredezvous.RendezVous.repositorys;

import org.example.gestionredezvous.RendezVous.entite.Ordonnance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrdonnanceRepository extends JpaRepository<Ordonnance, UUID> {
    Optional<Ordonnance> findByRendezVous_Id(UUID rendezVousId);
}
