package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.dto.CreerRendezVousRequest;
import org.example.gestionredezvous.RendezVous.entite.DisponibiliteMedecin;
import org.example.gestionredezvous.RendezVous.repositorys.DisponibiliteMedecinRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class NotificationPersistenceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private MedecinRepository medecinRepository;

    @Autowired
    private DisponibiliteMedecinRepository disponibiliteRepository;

    @Autowired
    private MobileRendezVousService mobileRendezVousService;

    @Autowired
    private MedecinRendezVousService medecinRendezVousService;

    @Test
    void lesNotificationsSontEnregistreesFiltreesEtMarqueesCommeLues() {
        String suffixe = UUID.randomUUID().toString();
        Patient patient = new Patient();
        patient.setNom("Ben Ali");
        patient.setPrenom("Amira");
        patient.setKeycloakId("test-patient-" + suffixe);
        patient = patientRepository.saveAndFlush(patient);

        Medecin medecin = new Medecin();
        medecin.setNom("Mansour");
        medecin.setPrenom("Sami");
        medecin.setKeycloakId("test-medecin-" + suffixe);
        medecin = medecinRepository.saveAndFlush(medecin);

        LocalDate demain = LocalDate.now().plusDays(1);
        DisponibiliteMedecin disponibilite = new DisponibiliteMedecin();
        disponibilite.setMedecin(medecin);
        disponibilite.setJour(demain.getDayOfWeek());
        disponibilite.setHeureDebut(LocalTime.of(15, 0));
        disponibilite.setHeureFin(LocalTime.of(15, 30));
        disponibilite.setActif(true);
        disponibiliteRepository.saveAndFlush(disponibilite);

        var rendezVous = mobileRendezVousService.creerRendezVous(
                patient.getKeycloakId(),
                new CreerRendezVousRequest(
                        medecin.getId(), demain.atTime(15, 0), "Consultation"));
        assertEquals(1, notificationService.getPourMedecin(medecin.getKeycloakId()).size());
        assertEquals(1, notificationService.compterNonLuesPourMedecin(medecin.getKeycloakId()));
        assertTrue(notificationService.getPourPatient(patient.getKeycloakId()).isEmpty());

        medecinRendezVousService.confirmer(medecin.getKeycloakId(), rendezVous.id());

        var notificationsPatient = notificationService.getPourPatient(patient.getKeycloakId());
        assertEquals(1, notificationsPatient.size());
        assertFalse(notificationsPatient.get(0).lue());
        assertTrue(notificationsPatient.get(0).message().contains("Dr. Sami Mansour"));
        assertEquals(1, notificationService.compterNonLuesPourPatient(patient.getKeycloakId()));

        notificationService.marquerLuePourPatient(
                patient.getKeycloakId(), notificationsPatient.get(0).id());
        assertEquals(0, notificationService.compterNonLuesPourPatient(patient.getKeycloakId()));
        assertTrue(notificationService.getPourPatient(patient.getKeycloakId()).get(0).lue());
    }
}
