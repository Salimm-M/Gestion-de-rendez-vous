package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.dto.NotificationResponse;
import org.example.gestionredezvous.RendezVous.entite.Notification;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.TypeNotification;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.example.gestionredezvous.RendezVous.repositorys.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            PatientRepository patientRepository,
            MedecinRepository medecinRepository) {
        this.notificationRepository = notificationRepository;
        this.patientRepository = patientRepository;
        this.medecinRepository = medecinRepository;
    }

    @Transactional
    public void notifierNouvelleDemande(RendezVous rendezVous) {
        if (existeDeja(rendezVous, TypeNotification.NOUVEAU_RENDEZ_VOUS)) {
            return;
        }

        Patient patient = rendezVous.getPatient();
        Medecin medecin = rendezVous.getMedecin();
        String nomPatient = nomComplet(patient.getPrenom(), patient.getNom());
        String message = nomPatient + " a demandé un rendez-vous le "
                + rendezVous.getDateHeure().format(DATE_FORMAT) + " à "
                + rendezVous.getDateHeure().format(HEURE_FORMAT) + ".";

        enregistrer(rendezVous, medecin, TypeNotification.NOUVEAU_RENDEZ_VOUS, message);
    }

    @Transactional
    public void notifierConfirmation(RendezVous rendezVous) {
        if (existeDeja(rendezVous, TypeNotification.RENDEZ_VOUS_CONFIRME)) {
            return;
        }

        Medecin medecin = rendezVous.getMedecin();
        String nomMedecin = "Dr. " + nomComplet(medecin.getPrenom(), medecin.getNom());
        String message = nomMedecin + " a confirmé votre rendez-vous du "
                + rendezVous.getDateHeure().format(DATE_FORMAT) + " à "
                + rendezVous.getDateHeure().format(HEURE_FORMAT) + ".";

        enregistrer(
                rendezVous,
                rendezVous.getPatient(),
                TypeNotification.RENDEZ_VOUS_CONFIRME,
                message);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getPourPatient(String keycloakId) {
        Patient patient = patientRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte patient introuvable."));
        return notificationRepository
                .findByDestinataire_IdOrderByDateCreationDesc(patient.getId())
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public long compterNonLuesPourPatient(String keycloakId) {
        Patient patient = patientRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte patient introuvable."));
        return notificationRepository.countByDestinataire_IdAndLueFalse(patient.getId());
    }

    @Transactional
    public NotificationResponse marquerLuePourPatient(String keycloakId, UUID notificationId) {
        Patient patient = patientRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte patient introuvable."));
        return marquerLue(notificationId, patient);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getPourMedecin(String keycloakId) {
        Medecin medecin = medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte médecin introuvable."));
        return notificationRepository
                .findByDestinataire_IdOrderByDateCreationDesc(medecin.getId())
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public long compterNonLuesPourMedecin(String keycloakId) {
        Medecin medecin = medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte médecin introuvable."));
        return notificationRepository.countByDestinataire_IdAndLueFalse(medecin.getId());
    }

    @Transactional
    public NotificationResponse marquerLuePourMedecin(String keycloakId, UUID notificationId) {
        Medecin medecin = medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte médecin introuvable."));
        return marquerLue(notificationId, medecin);
    }

    private NotificationResponse marquerLue(UUID notificationId, Utilisateur destinataire) {
        Notification notification = notificationRepository
                .findByIdAndDestinataire_Id(notificationId, destinataire.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Notification introuvable."));
        if (!notification.isLue()) {
            notification.setLue(true);
            notification = notificationRepository.save(notification);
        }
        return convertir(notification);
    }

    private boolean existeDeja(RendezVous rendezVous, TypeNotification type) {
        return notificationRepository.existsByRendezVous_IdAndType(rendezVous.getId(), type);
    }

    private void enregistrer(
            RendezVous rendezVous,
            Utilisateur destinataire,
            TypeNotification type,
            String message) {
        Notification notification = new Notification();
        notification.setMessage(message);
        notification.setDateCreation(LocalDateTime.now());
        notification.setDestinataire(destinataire);
        notification.setType(type);
        notification.setLue(false);
        notification.setRendezVous(rendezVous);
        notificationRepository.save(notification);
    }

    private NotificationResponse convertir(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getMessage(),
                notification.getDateCreation(),
                notification.getDestinataire().getId(),
                notification.getType(),
                notification.isLue(),
                notification.getRendezVous().getId());
    }

    private String nomComplet(String prenom, String nom) {
        return (prenom == null ? "" : prenom.trim()) + " "
                + (nom == null ? "" : nom.trim());
    }
}
