package org.example.gestionredezvous.Authentification.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Authentification.dto.PatientEmailVerificationRequest;
import org.example.gestionredezvous.Authentification.dto.PatientVerificationResendRequest;
import org.example.gestionredezvous.Authentification.service.UtilisateurService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/patients/email-verification")
@RequiredArgsConstructor
public class PatientEmailVerificationController {

    private final UtilisateurService utilisateurService;

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verifier(
            @Valid @RequestBody PatientEmailVerificationRequest request) {
        utilisateurService.verifierEmailPatient(request.token());
        return ResponseEntity.ok(Map.of(
                "message", "Adresse e-mail vérifiée. Votre compte patient est maintenant activé."));
    }

    @PostMapping("/resend")
    public ResponseEntity<Map<String, String>> renvoyer(
            @Valid @RequestBody PatientVerificationResendRequest request) {
        utilisateurService.renvoyerVerificationPatient(request.email());
        return ResponseEntity.ok(Map.of(
                "message",
                "Si un compte patient non vérifié correspond à cette adresse, un nouvel email sera envoyé."));
    }
}
