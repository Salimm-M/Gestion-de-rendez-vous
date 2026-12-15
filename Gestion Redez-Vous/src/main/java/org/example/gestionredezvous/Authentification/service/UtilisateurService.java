package org.example.gestionredezvous.Authentification.service;


import lombok.AllArgsConstructor;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class UtilisateurService {
    private final UtiisateurRepository repo;
    public void addUser(Utilisateur user){
        repo.save(user);
    }
    public List<Utilisateur> getusers(){
        return repo.findAll();
    }

}
