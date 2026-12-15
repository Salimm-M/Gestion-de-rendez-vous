package org.example.gestionredezvous.RendezVous.controller;

import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMobileResponse;
import org.example.gestionredezvous.RendezVous.dto.MedecinMobileResponse;
import org.example.gestionredezvous.RendezVous.service.MobileRendezVousService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/mobile/medecins")
@PreAuthorize("hasRole('PATIENT')")
public class MobileMedecinController {

    private final MobileRendezVousService mobileService;

    public MobileMedecinController(MobileRendezVousService mobileService) {
        this.mobileService = mobileService;
    }

    @GetMapping
    public List<MedecinMobileResponse> getMedecins(
            @RequestParam(required = false) String recherche,
            @RequestParam(required = false) String specialite) {
        return mobileService.getMedecins(recherche, specialite);
    }

    @GetMapping("/{id}")
    public MedecinMobileResponse getMedecin(@PathVariable UUID id) {
        return mobileService.getMedecin(id);
    }

    @GetMapping("/{id}/disponibilites")
    public List<DisponibiliteMobileResponse> getDisponibilites(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return mobileService.getDisponibilites(id, debut, fin);
    }
}
