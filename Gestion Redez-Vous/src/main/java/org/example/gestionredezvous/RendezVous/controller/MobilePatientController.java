package org.example.gestionredezvous.RendezVous.controller;

import jakarta.validation.Valid;
import org.example.gestionredezvous.RendezVous.dto.CreerRendezVousRequest;
import org.example.gestionredezvous.RendezVous.dto.PatientMobileResponse;
import org.example.gestionredezvous.RendezVous.dto.OrdonnanceResponse;
import org.example.gestionredezvous.RendezVous.dto.NotificationResponse;
import org.example.gestionredezvous.RendezVous.dto.NotificationUnreadCountResponse;
import org.example.gestionredezvous.RendezVous.dto.MedicalChatRequest;
import org.example.gestionredezvous.RendezVous.dto.MedicalChatResponse;
import org.example.gestionredezvous.RendezVous.dto.RendezVousMobileResponse;
import org.example.gestionredezvous.RendezVous.service.MobileRendezVousService;
import org.example.gestionredezvous.RendezVous.service.NotificationService;
import org.example.gestionredezvous.RendezVous.service.OrdonnanceService;
import org.example.gestionredezvous.RendezVous.service.PatientMedicalChatService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/mobile")
@PreAuthorize("hasRole('PATIENT')")
public class MobilePatientController {

    private final MobileRendezVousService mobileService;
    private final OrdonnanceService ordonnanceService;
    private final NotificationService notificationService;
    private final PatientMedicalChatService patientMedicalChatService;

    public MobilePatientController(
            MobileRendezVousService mobileService,
            OrdonnanceService ordonnanceService,
            NotificationService notificationService,
            PatientMedicalChatService patientMedicalChatService) {
        this.mobileService = mobileService;
        this.ordonnanceService = ordonnanceService;
        this.notificationService = notificationService;
        this.patientMedicalChatService = patientMedicalChatService;
    }

    @GetMapping("/patient/profil")
    public PatientMobileResponse getProfil(@AuthenticationPrincipal Jwt jwt) {
        return mobileService.getProfil(jwt.getSubject());
    }

    @PostMapping("/assistant-medical/chat")
    public MedicalChatResponse discuterAvecAssistant(
            @Valid @RequestBody MedicalChatRequest request) {
        return patientMedicalChatService.repondre(request);
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> getNotifications(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getPourPatient(jwt.getSubject());
    }

    @GetMapping("/notifications/non-lues/count")
    public NotificationUnreadCountResponse compterNotificationsNonLues(
            @AuthenticationPrincipal Jwt jwt) {
        return new NotificationUnreadCountResponse(
                notificationService.compterNonLuesPourPatient(jwt.getSubject()));
    }

    @PatchMapping("/notifications/{id}/lire")
    public NotificationResponse marquerNotificationLue(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.marquerLuePourPatient(jwt.getSubject(), id);
    }

    @PostMapping("/rendez-vous")
    public ResponseEntity<RendezVousMobileResponse> creerRendezVous(
            @Valid @RequestBody CreerRendezVousRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mobileService.creerRendezVous(jwt.getSubject(), request));
    }

    @GetMapping("/rendez-vous/mes-rendez-vous")
    public List<RendezVousMobileResponse> getMesRendezVous(
            @AuthenticationPrincipal Jwt jwt) {
        return mobileService.getMesRendezVous(jwt.getSubject());
    }

    @GetMapping("/rendez-vous/{id}")
    public RendezVousMobileResponse getRendezVous(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return mobileService.getRendezVous(jwt.getSubject(), id);
    }

    @GetMapping("/rendez-vous/{id}/ordonnance")
    public ResponseEntity<OrdonnanceResponse> getOrdonnance(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return ordonnanceService.getPourPatient(jwt.getSubject(), id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PatchMapping("/rendez-vous/{id}/annuler")
    public RendezVousMobileResponse annuler(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return mobileService.annuler(jwt.getSubject(), id);
    }
}
