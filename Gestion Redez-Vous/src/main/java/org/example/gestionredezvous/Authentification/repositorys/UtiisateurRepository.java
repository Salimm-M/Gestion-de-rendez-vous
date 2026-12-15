package org.example.gestionredezvous.Authentification.repositorys;

import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UtiisateurRepository extends JpaRepository<Utilisateur, UUID> {
    boolean existsByEmailIgnoreCase(String email);

    java.util.Optional<Utilisateur> findByEmailIgnoreCase(String email);
}
