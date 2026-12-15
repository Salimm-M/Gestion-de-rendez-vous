package org.example.gestionredezvous.Authentification.repositorys;


import org.example.gestionredezvous.Authentification.entite.DocumentMedecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentMedecinRepository extends JpaRepository<DocumentMedecin, UUID> {
    List<DocumentMedecin> findByDemandeId(UUID demandeId);

    Optional<DocumentMedecin> findByIdAndDemandeId(UUID id, UUID demandeId);
}