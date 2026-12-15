package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.entite.Notification;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.TypeNotification;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.example.gestionredezvous.RendezVous.repositorys.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private MedecinRepository medecinRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void notifierNouvelleDemandeEnregistreUneNotificationPourLeMedecin() {
        RendezVous rendezVous = rendezVous();
        when(notificationRepository.existsByRendezVous_IdAndType(
                rendezVous.getId(), TypeNotification.NOUVEAU_RENDEZ_VOUS))
                .thenReturn(false);

        notificationService.notifierNouvelleDemande(rendezVous);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(rendezVous.getMedecin(), notification.getDestinataire());
        assertEquals(TypeNotification.NOUVEAU_RENDEZ_VOUS, notification.getType());
        assertFalse(notification.isLue());
        assertTrue(notification.getMessage().contains("Amira Ben Ali"));
        assertTrue(notification.getMessage().contains("20/12/2026"));
        assertTrue(notification.getMessage().contains("14:30"));
    }

    @Test
    void notifierConfirmationEnregistreUneNotificationPourLePatient() {
        RendezVous rendezVous = rendezVous();
        when(notificationRepository.existsByRendezVous_IdAndType(
                rendezVous.getId(), TypeNotification.RENDEZ_VOUS_CONFIRME))
                .thenReturn(false);

        notificationService.notifierConfirmation(rendezVous);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(rendezVous.getPatient(), notification.getDestinataire());
        assertEquals(TypeNotification.RENDEZ_VOUS_CONFIRME, notification.getType());
        assertTrue(notification.getMessage().contains("Dr. Sami Mansour"));
        assertTrue(notification.getMessage().contains("20/12/2026"));
        assertTrue(notification.getMessage().contains("14:30"));
    }

    @Test
    void uneNotificationDejaCreeeNEstPasEnregistreeDeuxFois() {
        RendezVous rendezVous = rendezVous();
        when(notificationRepository.existsByRendezVous_IdAndType(
                rendezVous.getId(), TypeNotification.NOUVEAU_RENDEZ_VOUS))
                .thenReturn(true);

        notificationService.notifierNouvelleDemande(rendezVous);

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void unPatientNePeutPasMarquerLaNotificationDUnAutrePatientCommeLue() {
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setKeycloakId("patient-connecte");
        UUID notificationId = UUID.randomUUID();

        when(patientRepository.findByKeycloakId("patient-connecte"))
                .thenReturn(Optional.of(patient));
        when(notificationRepository.findByIdAndDestinataire_Id(
                notificationId, patient.getId()))
                .thenReturn(Optional.empty());

        assertThrows(
                ApiException.class,
                () -> notificationService.marquerLuePourPatient("patient-connecte", notificationId));
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void marquerNotificationCommeLueMetAJourSonEtat() {
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setKeycloakId("patient-connecte");
        Notification notification = new Notification();
        notification.setId(UUID.randomUUID());
        notification.setDestinataire(patient);
        notification.setDateCreation(LocalDateTime.now());
        notification.setType(TypeNotification.RENDEZ_VOUS_CONFIRME);
        notification.setMessage("Rendez-vous confirmé");
        notification.setRendezVous(rendezVous());

        when(patientRepository.findByKeycloakId("patient-connecte"))
                .thenReturn(Optional.of(patient));
        when(notificationRepository.findByIdAndDestinataire_Id(
                notification.getId(), patient.getId()))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        notificationService.marquerLuePourPatient("patient-connecte", notification.getId());

        assertTrue(notification.isLue());
        verify(notificationRepository).save(notification);
    }

    private RendezVous rendezVous() {
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setNom("Ben Ali");
        patient.setPrenom("Amira");

        Medecin medecin = new Medecin();
        medecin.setId(UUID.randomUUID());
        medecin.setNom("Mansour");
        medecin.setPrenom("Sami");

        RendezVous rendezVous = new RendezVous();
        rendezVous.setId(UUID.randomUUID());
        rendezVous.setPatient(patient);
        rendezVous.setMedecin(medecin);
        rendezVous.setDateHeure(LocalDateTime.of(2026, 12, 20, 14, 30));
        return rendezVous;
    }
}
