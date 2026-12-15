package org.example.gestionredezvous.RendezVous.repositorys;

import org.example.gestionredezvous.RendezVous.entite.DisponibiliteMedecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public interface DisponibiliteMedecinRepository
        extends JpaRepository<DisponibiliteMedecin, UUID> {

    List<DisponibiliteMedecin> findByMedecin_IdAndJourAndActifTrueOrderByHeureDebutAsc(
            UUID medecinId,
            DayOfWeek jour);

    List<DisponibiliteMedecin> findByMedecin_IdOrderByJourAscHeureDebutAsc(UUID medecinId);

    void deleteByMedecin_Id(UUID medecinId);

    boolean existsByMedecin_IdAndJourAndHeureDebutAndHeureFin(
            UUID medecinId,
            DayOfWeek jour,
            java.time.LocalTime heureDebut,
            java.time.LocalTime heureFin);
}
