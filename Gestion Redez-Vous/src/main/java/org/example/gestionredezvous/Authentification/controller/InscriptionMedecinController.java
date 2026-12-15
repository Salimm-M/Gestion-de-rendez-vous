package org.example.gestionredezvous.Authentification.controller;

import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Authentification.dto.InscriptionMedecinRequest;
import org.example.gestionredezvous.Authentification.dto.InscriptionMedecinResponse;
import org.example.gestionredezvous.Authentification.service.InscriptionMedecinServiceImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class InscriptionMedecinController {

    private final InscriptionMedecinServiceImpl service;

    // Inscription d'un médecin
    @PostMapping("/inscription-medecin")
    public ResponseEntity<InscriptionMedecinResponse> inscrire(
            @RequestBody InscriptionMedecinRequest request) {

        InscriptionMedecinResponse response =
                service.inscrire(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Erreurs de validation -> 400 avec { "message": "..." } (lu par Angular : error.error.message)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleValidation(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}