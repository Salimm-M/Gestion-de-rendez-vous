package org.example.gestionredezvous.Authentification.repositorys;



import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MedecinRepository extends JpaRepository<Medecin, UUID> {
    boolean existsByNumeroOrdre(String numeroOrdre);
}
