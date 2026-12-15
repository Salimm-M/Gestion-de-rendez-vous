package org.example.gestionredezvous.Authentification.service;

import org.example.gestionredezvous.Authentification.dto.PatientRequest;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.keycloak.admin.client.Keycloak;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UtilisateurServiceTest {

    @Mock
    private UtiisateurRepository repository;

    @Mock
    private PatientRepository patientRepository;

    private FakeKeycloakAdminService keycloakAdminService;
    private UtilisateurService service;

    @BeforeEach
    void setUp() {
        keycloakAdminService = new FakeKeycloakAdminService();
        service = new UtilisateurService(repository, patientRepository, keycloakAdminService);
    }

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void inscriptionAssocieLePatientAuCompteKeycloak() {
        UUID keycloakId = UUID.randomUUID();
        keycloakAdminService.keycloakIdCree = keycloakId.toString();
        when(repository.existsByEmailIgnoreCase("patient@example.com")).thenReturn(false);
        beginTransactionSynchronization();

        service.ajouterPatient(request());

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(repository).save(captor.capture());
        Patient patient = captor.getValue();
        assertEquals("patient@example.com", patient.getEmail());
        assertEquals(keycloakId.toString(), patient.getKeycloakId());
        assertFalse(patient.getActif());
        assertTrue(patient.getVerificationTokenHash() != null);
        assertTrue(patient.getVerificationTokenExpiresAt().isAfter(Instant.now()));
        assertEquals("patient@example.com", keycloakAdminService.emailCree);
        assertTrue(keycloakAdminService.accountEnabled);
        assertFalse(keycloakAdminService.emailVerified);
        assertFalse(keycloakAdminService.rolePatientAttribue);
        assertTrue(keycloakAdminService.verificationEmailDemandee);
        assertEquals(43, keycloakAdminService.verificationToken.length());
        finishTransaction(TransactionSynchronization.STATUS_COMMITTED);
        assertFalse(keycloakAdminService.compensationDemandee);
    }

    @Test
    void emailDejaEnBaseNeCreePasUnSecondCompteKeycloak() {
        when(repository.existsByEmailIgnoreCase("patient@example.com")).thenReturn(true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.ajouterPatient(request()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertFalse(keycloakAdminService.creationDemandee);
        verify(repository, never()).save(any());
    }

    @Test
    void echecDeSauvegardeDeclencheLaSuppressionDuCompteKeycloak() {
        keycloakAdminService.keycloakIdCree = UUID.randomUUID().toString();
        when(repository.existsByEmailIgnoreCase("patient@example.com")).thenReturn(false);
        when(repository.save(any())).thenThrow(
                new DataIntegrityViolationException("database constraint"));
        beginTransactionSynchronization();

        assertThrows(DataIntegrityViolationException.class,
                () -> service.ajouterPatient(request()));

        finishTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertTrue(keycloakAdminService.compensationDemandee);
        assertEquals(keycloakAdminService.keycloakIdCree,
                keycloakAdminService.keycloakIdSupprime);
    }

    @Test
    void indisponibiliteKeycloakNeCreePasDePatientEnBase() {
        keycloakAdminService.echecCreation =
                new IllegalStateException("Keycloak unavailable");
        when(repository.existsByEmailIgnoreCase("patient@example.com")).thenReturn(false);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.ajouterPatient(request()));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        verify(repository, never()).save(any());
    }

    @Test
    void echecEnvoiEmailConserveLaCauseEtSupprimeLeCompteKeycloak() {
        RuntimeException cause = new IllegalStateException("email action rejected");
        keycloakAdminService.keycloakIdCree = UUID.randomUUID().toString();
        keycloakAdminService.echecEnvoi = cause;
        when(repository.existsByEmailIgnoreCase("patient@example.com")).thenReturn(false);
        beginTransactionSynchronization();

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.ajouterPatient(request()));

        assertSame(cause, exception.getCause());
        finishTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertTrue(keycloakAdminService.compensationDemandee);
        verify(repository).save(any(Patient.class));
    }

    @Test
    void verificationValideActiveLeCompteEtConsommeLeJeton() {
        String token = "A".repeat(43);
        Patient patient = patientEnAttente(token);
        keycloakAdminService.emailVerified = true;
        when(patientRepository.findByVerificationTokenHashForUpdate(hash(token)))
                .thenReturn(java.util.Optional.of(patient));
        beginTransactionSynchronization();

        service.verifierEmailPatient(token);

        assertTrue(keycloakAdminService.activationDemandee);
        assertTrue(keycloakAdminService.accountEnabled);
        assertTrue(keycloakAdminService.rolePatientAttribue);
        assertTrue(patient.getActif());
        assertEquals(null, patient.getVerificationTokenHash());
        verify(patientRepository).save(patient);
        finishTransaction(TransactionSynchronization.STATUS_COMMITTED);
        assertFalse(keycloakAdminService.desactivationDemandee);
    }

    @Test
    void jetonExpireNeActivePasLeCompte() {
        String token = "B".repeat(43);
        Patient patient = patientEnAttente(token);
        patient.setVerificationTokenExpiresAt(Instant.now().minusSeconds(1));
        when(patientRepository.findByVerificationTokenHashForUpdate(hash(token)))
                .thenReturn(java.util.Optional.of(patient));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.verifierEmailPatient(token));

        assertEquals(HttpStatus.GONE, exception.getStatus());
        assertFalse(keycloakAdminService.activationDemandee);
        verify(patientRepository, never()).save(any());
    }

    @Test
    void emailNonVerifieNePeutPasActiverLeCompte() {
        String token = "G".repeat(43);
        Patient patient = patientEnAttente(token);
        when(patientRepository.findByVerificationTokenHashForUpdate(hash(token)))
                .thenReturn(java.util.Optional.of(patient));

        assertThrows(ApiException.class, () -> service.verifierEmailPatient(token));

        assertFalse(keycloakAdminService.accountEnabled);
        assertFalse(keycloakAdminService.rolePatientAttribue);
        assertFalse(patient.getActif());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void jetonInvalideOuDejaUtiliseNeActivePasLeCompte() {
        when(patientRepository.findByVerificationTokenHashForUpdate(hash("C".repeat(43))))
                .thenReturn(java.util.Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.verifierEmailPatient("C".repeat(43)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertFalse(keycloakAdminService.activationDemandee);
    }

    @Test
    void renvoiApresDelaiGenereUnNouveauJetonSansExposerLancien() {
        Patient patient = patientEnAttente("D".repeat(43));
        patient.setVerificationLastSentAt(Instant.now().minusSeconds(120));
        when(patientRepository.findByEmailIgnoreCase("patient@example.com"))
                .thenReturn(java.util.Optional.of(patient));

        service.renvoyerVerificationPatient("patient@example.com");

        assertTrue(keycloakAdminService.verificationEmailDemandee);
        assertEquals(43, keycloakAdminService.verificationToken.length());
        assertEquals(hash(keycloakAdminService.verificationToken),
                patient.getVerificationTokenHash());
        assertNotEquals(hash("D".repeat(43)), patient.getVerificationTokenHash());
        verify(patientRepository).saveAndFlush(patient);
    }

    @Test
    void renvoiEstLimitePendantLaFenetreDeCooldown() {
        Patient patient = patientEnAttente("E".repeat(43));
        patient.setVerificationLastSentAt(Instant.now().minusSeconds(10));
        when(patientRepository.findByEmailIgnoreCase("patient@example.com"))
                .thenReturn(java.util.Optional.of(patient));

        service.renvoyerVerificationPatient("patient@example.com");

        assertFalse(keycloakAdminService.verificationEmailDemandee);
        verify(patientRepository, never()).saveAndFlush(any());
    }

    @Test
    void echecDeSauvegardeApresVerificationDesactiveDeNouveauKeycloak() {
        String token = "F".repeat(43);
        Patient patient = patientEnAttente(token);
        keycloakAdminService.emailVerified = true;
        when(patientRepository.findByVerificationTokenHashForUpdate(hash(token)))
                .thenReturn(java.util.Optional.of(patient));
        when(patientRepository.save(any())).thenThrow(
                new DataIntegrityViolationException("database constraint"));
        beginTransactionSynchronization();

        assertThrows(DataIntegrityViolationException.class,
                () -> service.verifierEmailPatient(token));

        finishTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertTrue(keycloakAdminService.desactivationDemandee);
    }

    private PatientRequest request() {
        PatientRequest request = new PatientRequest();
        request.setNom("Ben Ali");
        request.setPrenom("Amira");
        request.setEmail(" Patient@Example.com ");
        request.setTelephone("+216 20 123 456");
        request.setMotDePasse("secret123");
        return request;
    }

    private void beginTransactionSynchronization() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    private void finishTransaction(int status) {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private Patient patientEnAttente(String token) {
        Patient patient = new Patient();
        patient.setEmail("patient@example.com");
        patient.setKeycloakId(UUID.randomUUID().toString());
        patient.setActif(false);
        patient.setVerificationTokenHash(hash(token));
        patient.setVerificationTokenExpiresAt(Instant.now().plusSeconds(3600));
        return patient;
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static class FakeKeycloakAdminService extends KeycloakAdminService {
        private String keycloakIdCree = UUID.randomUUID().toString();
        private String keycloakIdSupprime;
        private String emailCree;
        private RuntimeException echecCreation;
        private RuntimeException echecEnvoi;
        private boolean creationDemandee;
        private boolean compensationDemandee;
        private boolean verificationEmailDemandee;
        private String verificationToken;
        private boolean accountEnabled;
        private boolean emailVerified;
        private boolean activationDemandee;
        private boolean desactivationDemandee;
        private boolean rolePatientAttribue;

        FakeKeycloakAdminService() {
            super((Keycloak) null, "medical-system", "mobile-client", "http://localhost");
        }

        @Override
        public String creerPatient(
                String email,
                String nom,
                String prenom,
                String telephone,
                String motDePasse) {
            creationDemandee = true;
            emailCree = email;
            accountEnabled = true;
            emailVerified = false;
            rolePatientAttribue = false;
            if (echecCreation != null) {
                throw echecCreation;
            }
            return keycloakIdCree;
        }

        @Override
        public void envoyerVerificationPatient(String keycloakId, String token) {
            verificationEmailDemandee = true;
            verificationToken = token;
            if (echecEnvoi != null) {
                throw echecEnvoi;
            }
        }

        @Override
        public void verifierEtActiverPatient(String keycloakId) {
            activationDemandee = true;
            if (!emailVerified) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "L’adresse e-mail n’a pas encore été vérifiée dans Keycloak.");
            }
            accountEnabled = true;
            rolePatientAttribue = true;
        }

        @Override
        public void desactiverPatient(String keycloakId) {
            desactivationDemandee = true;
        }

        @Override
        public void supprimer(String keycloakId) {
            compensationDemandee = true;
            keycloakIdSupprime = keycloakId;
        }
    }
}