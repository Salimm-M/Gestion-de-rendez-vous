package org.example.gestionredezvous.Authentification.repositorys;

import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DemandeInscriptionMedecinRepository extends JpaRepository<DemandeInscriptionMedecin, UUID> {
    List<DemandeInscriptionMedecin> findAllByOrderByDateSoumissionDesc();

    List<DemandeInscriptionMedecin> findByStatutOrderByDateSoumissionDesc(StatutInscription statut);

    boolean existsByMedcien_EmailIgnoreCaseAndStatut(String email, StatutInscription statut);
}