package org.example.gestionredezvous.Authentification.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.example.gestionredezvous.Authentification.dto.PatientRequest;
import org.example.gestionredezvous.Authentification.dto.UtilisateurResponse;
import org.example.gestionredezvous.Authentification.service.UtilisateurService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:4200", "http://192.168.1.151:4200"})
@PreAuthorize("hasRole('ADMIN')")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public List<UtilisateurResponse> getUtilisateurs() {
        return utilisateurService.getUtilisateurs();
    }

    @PostMapping("/patients")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> ajouterPatient(@Valid @RequestBody PatientRequest request) {
        utilisateurService.ajouterPatient(request);
        return ResponseEntity.status(201)
                .body("Compte patient créé. Vérifiez votre adresse e-mail pour l’activer.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleValidation(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate(
            DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message",
                        "Un compte existe déjà avec ces informations."));
    }

    @PutMapping("/{id}/desactiver")
    public ResponseEntity<String> desactiver(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        utilisateurService.modifierEtatCompte(id, false, jwt.getSubject());
        return ResponseEntity.ok("Compte désactivé.");
    }

    @PutMapping("/{id}/reactiver")
    public ResponseEntity<String> reactiver(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        utilisateurService.modifierEtatCompte(id, true, jwt.getSubject());
        return ResponseEntity.ok("Compte réactivé.");
    }
}
