package org.example.gestionredezvous.Authentification.repositorys;

import org.example.gestionredezvous.Authentification.entite.Patient;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByKeycloakId(String keycloakId);

    Optional<Patient> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Patient p where p.verificationTokenHash = :tokenHash")
    Optional<Patient> findByVerificationTokenHashForUpdate(
            @Param("tokenHash") String tokenHash);
}
