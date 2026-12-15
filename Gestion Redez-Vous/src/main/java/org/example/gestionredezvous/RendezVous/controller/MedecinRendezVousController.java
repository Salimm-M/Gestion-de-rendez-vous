package org.example.gestionredezvous.RendezVous.controller;

import org.example.gestionredezvous.RendezVous.dto.MedecinDashboardStatsResponse;
import org.example.gestionredezvous.RendezVous.dto.RendezVousMedecinResponse;
import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMedecinRequest;
import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMedecinResponse;
import org.example.gestionredezvous.RendezVous.dto.NotificationResponse;
import org.example.gestionredezvous.RendezVous.dto.NotificationUnreadCountResponse;
import org.example.gestionredezvous.RendezVous.service.MedecinDisponibiliteService;
import org.example.gestionredezvous.RendezVous.service.MedecinRendezVousService;
import org.example.gestionredezvous.RendezVous.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/medecin")
@PreAuthorize("hasRole('MEDECIN')")
public class MedecinRendezVousController {

    private final MedecinRendezVousService rendezVousService;
    private final MedecinDisponibiliteService disponibiliteService;
    private final NotificationService notificationService;

    public MedecinRendezVousController(
            MedecinRendezVousService rendezVousService,
            MedecinDisponibiliteService disponibiliteService,
            NotificationService notificationService) {
        this.rendezVousService = rendezVousService;
        this.disponibiliteService = disponibiliteService;
        this.notificationService = notificationService;
    }

    @GetMapping("/rendez-vous/mes-rendez-vous")
    public List<RendezVousMedecinResponse> getMesRendezVous(
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.getMesRendezVous(jwt.getSubject());
    }

    @GetMapping("/rendez-vous/en-attente")
    public List<RendezVousMedecinResponse> getDemandesEnAttente(
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.getDemandesEnAttente(jwt.getSubject());
    }

    @GetMapping("/statistiques")
    public MedecinDashboardStatsResponse getStatistiques(
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.getStatistiques(jwt.getSubject());
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> getNotifications(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getPourMedecin(jwt.getSubject());
    }

    @GetMapping("/notifications/non-lues/count")
    public NotificationUnreadCountResponse compterNotificationsNonLues(
            @AuthenticationPrincipal Jwt jwt) {
        return new NotificationUnreadCountResponse(
                notificationService.compterNonLuesPourMedecin(jwt.getSubject()));
    }

    @PatchMapping("/notifications/{id}/lire")
    public NotificationResponse marquerNotificationLue(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.marquerLuePourMedecin(jwt.getSubject(), id);
    }

    @GetMapping("/disponibilites")
    public List<DisponibiliteMedecinResponse> getDisponibilites(
            @AuthenticationPrincipal Jwt jwt) {
        return disponibiliteService.getDisponibilites(jwt.getSubject());
    }

    @PutMapping("/disponibilites")
    public List<DisponibiliteMedecinResponse> enregistrerDisponibilites(
            @Valid @RequestBody List<@Valid DisponibiliteMedecinRequest> demandes,
            @AuthenticationPrincipal Jwt jwt) {
        return disponibiliteService.enregistrer(jwt.getSubject(), demandes);
    }

    @PatchMapping("/rendez-vous/{id}/confirmer")
    public RendezVousMedecinResponse confirmer(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.confirmer(jwt.getSubject(), id);
    }

    @PatchMapping("/rendez-vous/{id}/refuser")
    public RendezVousMedecinResponse refuser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.refuser(jwt.getSubject(), id);
    }

    @PatchMapping("/rendez-vous/{id}/terminer")
    public RendezVousMedecinResponse terminer(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.terminer(jwt.getSubject(), id);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> handleError(RuntimeException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", error.getMessage()));
    }
}
