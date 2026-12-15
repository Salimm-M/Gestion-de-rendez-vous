package org.example.gestionredezvous.Authentification.service;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeycloakAdminServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private Keycloak keycloak;

    @Captor
    private ArgumentCaptor<UserRepresentation> userCaptor;

    private KeycloakAdminService service;

    @BeforeEach
    void setUp() {
        service = new KeycloakAdminService(
                keycloak,
                "medical-system",
                "gsr",
                "http://localhost:4200/");
        ReflectionTestUtils.setField(service, "patientMobileClientId", "medicare-mobile-client");
        ReflectionTestUtils.setField(
                service,
                "patientVerificationRedirectUri",
                "com.example.medicaremobile://email-verified/");
    }

    @Test
    void creationPatientActiveLeCompteMaisExigeLaVerificationEmail() {
        mockCreationResponse("patient-keycloak-id");

        assertEquals(
                "patient-keycloak-id",
                service.creerPatient(
                        "patient@example.com",
                        "Ben Ali",
                        "Amira",
                        "20123456",
                        "password123"));

        verify(keycloak.realm("medical-system").users()).create(userCaptor.capture());
        UserRepresentation user = userCaptor.getValue();
        assertTrue(user.isEnabled());
        assertFalse(user.isEmailVerified());
        assertEquals(List.of("VERIFY_EMAIL"), user.getRequiredActions());
        verify(keycloak.realm("medical-system").users().get("patient-keycloak-id")
                .roles().realmLevel(), org.mockito.Mockito.never()).add(any());
    }

    @Test
    void inscriptionMedecinGardeLeCompteDesactiveAvantValidationAdmin() {
        mockCreationResponse("medecin-keycloak-id");

        assertEquals(
                "medecin-keycloak-id",
                service.creerMedecin(
                        "medecin@example.com",
                        "Dupont",
                        "Alex",
                        "20123456",
                        "password123"));

        verify(keycloak.realm("medical-system").users()).create(userCaptor.capture());
        UserRepresentation user = userCaptor.getValue();
        assertFalse(user.isEnabled());
        assertFalse(user.isEmailVerified());
        assertTrue(user.getRequiredActions() == null || user.getRequiredActions().isEmpty());
    }

    @Test
    void envoiVerificationTransmetLeLienEtPropageLeRefusKeycloak() {
        String keycloakId = "patient-keycloak-id";
        String verificationToken = "A".repeat(43);
        UserResource userResource = keycloak.realm("medical-system").users().get(keycloakId);
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setEmailVerified(false);
        when(userResource.toRepresentation()).thenReturn(user);

        Response response = org.mockito.Mockito.mock(Response.class);
        when(response.getStatus()).thenReturn(400);
        when(response.getStatusInfo()).thenReturn(Response.Status.BAD_REQUEST);
        when(response.hasEntity()).thenReturn(true);
        when(response.readEntity(String.class)).thenReturn("{\"error\":\"Invalid redirect uri.\"}");
        BadRequestException exception = new BadRequestException(response);
        doThrow(exception).when(userResource).executeActionsEmail(
                "medicare-mobile-client",
                "com.example.medicaremobile://email-verified/" + verificationToken,
                86400,
                List.of("VERIFY_EMAIL"));

        assertSame(
                exception,
                assertThrows(
                        BadRequestException.class,
                        () -> service.envoyerVerificationPatient(keycloakId, verificationToken)));

        verify(response).readEntity(String.class);
    }

    @Test
    void verificationKeycloakActiveLePatientSeulementApresConfirmation() {
        String keycloakId = "patient-keycloak-id";
        UserResource userResource = keycloak.realm("medical-system").users().get(keycloakId);
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setRequiredActions(List.of("VERIFY_EMAIL"));
        when(userResource.toRepresentation()).thenReturn(user);
        RoleRepresentation patientRole = new RoleRepresentation();
        patientRole.setName("PATIENT");
        when(keycloak.realm("medical-system").roles().get("PATIENT").toRepresentation())
                .thenReturn(patientRole);

        service.verifierEtActiverPatient(keycloakId);

        assertTrue(user.isEnabled());
        assertTrue(user.getRequiredActions().isEmpty());
        verify(userResource).update(user);
        verify(userResource.roles().realmLevel()).add(List.of(patientRole));
    }

    @Test
    void verificationKeycloakNeActivePasUneAdresseNonVerifiee() {
        String keycloakId = "patient-keycloak-id";
        UserResource userResource = keycloak.realm("medical-system").users().get(keycloakId);
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setEmailVerified(false);
        when(userResource.toRepresentation()).thenReturn(user);

        assertThrows(
                org.example.gestionredezvous.RendezVous.exception.ApiException.class,
                () -> service.verifierEtActiverPatient(keycloakId));

        verify(userResource, org.mockito.Mockito.never()).update(any(UserRepresentation.class));
        verify(userResource.roles().realmLevel(), org.mockito.Mockito.never()).add(any());
    }

    private void mockCreationResponse(String keycloakId) {
        Response response = org.mockito.Mockito.mock(Response.class);
        when(response.getStatus()).thenReturn(201);
        when(response.getStatusInfo()).thenReturn(Response.Status.CREATED);
        when(response.getLocation()).thenReturn(
                URI.create("http://keycloak/admin/realms/medical-system/users/" + keycloakId));
        when(keycloak.realm("medical-system").users().create(any(UserRepresentation.class)))
                .thenReturn(response);
    }
}
