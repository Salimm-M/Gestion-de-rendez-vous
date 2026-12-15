package org.example.gestionredezvous.RendezVous.controller;

import jakarta.validation.Valid;
import org.example.gestionredezvous.RendezVous.dto.OrdonnanceRequest;
import org.example.gestionredezvous.RendezVous.dto.OrdonnanceResponse;
import org.example.gestionredezvous.RendezVous.service.OrdonnanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/medecin/rendez-vous/{id}/ordonnance")
@PreAuthorize("hasRole('MEDECIN')")
public class MedecinOrdonnanceController {

    private final OrdonnanceService ordonnanceService;

    public MedecinOrdonnanceController(OrdonnanceService ordonnanceService) {
        this.ordonnanceService = ordonnanceService;
    }

    @GetMapping
    public ResponseEntity<OrdonnanceResponse> getOrdonnance(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return ordonnanceService.getPourMedecin(jwt.getSubject(), id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public OrdonnanceResponse enregistrer(
            @PathVariable UUID id,
            @Valid @RequestBody OrdonnanceRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ordonnanceService.enregistrer(jwt.getSubject(), id, request);
    }
}
