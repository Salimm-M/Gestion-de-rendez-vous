package org.example.gestionredezvous.RendezVous.repositorys;

import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RendezVousRepository extends JpaRepository<RendezVous, UUID> {
    boolean existsByDateHeureAndMedecin_Id(
            LocalDateTime dateHeure,
            UUID medecinId);

    List<RendezVous> findTop21ByDateHeureBetweenOrderByDateHeureAsc(
            LocalDateTime debut,
            LocalDateTime fin);

    List<RendezVous> findByMedecin_IdOrderByDateHeureDesc(UUID medecinId);

    List<RendezVous> findByMedecin_IdAndStatutOrderByDateHeureAsc(
            UUID medecinId,
            StatutRendezVous statut);

    List<RendezVous> findByPatient_IdOrderByDateHeureDesc(UUID patientId);

    Optional<RendezVous> findByIdAndPatient_Id(UUID rendezVousId, UUID patientId);

    boolean existsByMedecin_IdAndDateHeureAndStatutIn(
            UUID medecinId,
            LocalDateTime dateHeure,
            List<StatutRendezVous> statuts);

    List<RendezVous> findByMedecin_IdAndDateHeureBetweenAndStatutIn(
            UUID medecinId,
            LocalDateTime debut,
            LocalDateTime fin,
            List<StatutRendezVous> statuts);
}
