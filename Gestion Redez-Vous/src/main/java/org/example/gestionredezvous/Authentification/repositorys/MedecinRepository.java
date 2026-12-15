package org.example.gestionredezvous.Authentification.repositorys;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedecinRepository extends JpaRepository<Medecin, UUID> {
    boolean existsByNumeroOrdre(String numeroOrdre);
    Optional<Medecin> findByKeycloakId(String keycloakId);
    List<Medecin> findByActifTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medecin m where m.id = :id")
    Optional<Medecin> findByIdForUpdate(@Param("id") UUID id);
}
