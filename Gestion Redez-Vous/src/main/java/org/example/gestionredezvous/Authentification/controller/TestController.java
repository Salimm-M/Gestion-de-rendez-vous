package org.example.gestionredezvous.Authentification.controller;


import lombok.AllArgsConstructor;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.service.UtilisateurService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/test")
@CrossOrigin(origins = "http://localhost:4200")
@AllArgsConstructor
public class TestController {
    public final UtilisateurService utilisateurService;
    @GetMapping("/test")
    public String test(){
        return " test ggggggggggggggggggggggggggggggggggggggggg";
    }
    @GetMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
    public List<Utilisateur> getusers(){
        return utilisateurService.getusers() ;
    }
}
