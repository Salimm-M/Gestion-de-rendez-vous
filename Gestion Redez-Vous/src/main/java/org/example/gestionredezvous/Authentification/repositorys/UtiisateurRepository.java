package org.example.gestionredezvous.Authentification.repositorys;

import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UtiisateurRepository extends JpaRepository<Utilisateur,Integer> {
    boolean existsByEmailIgnoreCase(String email);

}
