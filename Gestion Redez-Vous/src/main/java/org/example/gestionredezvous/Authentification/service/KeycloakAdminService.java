package org.example.gestionredezvous.Authentification.service;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Service
public class KeycloakAdminService {

    private static final String ROLE_MEDECIN = "MEDECIN";
    private static final String ACTION_VERIFY_EMAIL = "VERIFY_EMAIL";
    private static final int VERIFY_LIFESPAN_SECONDS = 86400;
    private static final Pattern SENSITIVE_ERROR_VALUE = Pattern.compile(
            "(?i)(\"?(?:token|password|client_secret|secret|api[_-]?key)\"?\\s*[:=]\\s*\"?)[^\"&,\\s}]+");
    private static final Pattern TOKEN_QUERY_VALUE =
            Pattern.compile("(?i)([?&]token=)[^&\\s\"']+");
    private static final String ACTION_UPDATE_PASSWORD = "UPDATE_PASSWORD";
    private final Keycloak keycloak;
    private final String realm;
    private final String frontendClientId;
    private final String frontendRedirectUri;
    @Value("${keycloak.patient-mobile-client-id:medicare-mobile-client}")
    private String patientMobileClientId;
    @Value("${keycloak.patient-verification-redirect-uri:com.example.medicaremobile://email-verified}")
    private String patientVerificationRedirectUri;

    public KeycloakAdminService(
            Keycloak keycloak,
            @Value("${keycloak.realm}") String realm,
            @Value("${keycloak.frontend-client-id}") String frontendClientId,
            @Value("${keycloak.frontend-redirect-uri}") String frontendRedirectUri) {

        this.keycloak = keycloak;
        this.realm = realm;
        this.frontendClientId = frontendClientId;
        this.frontendRedirectUri = frontendRedirectUri;
    }

    // 1. Création du compte médecin désactivé
    public String creerMedecin(
            String email,
            String nom,
            String prenom,
            String telephone,
            String motDePasse) {

        UserRepresentation user = new UserRepresentation();

        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(prenom);
        user.setLastName(nom);
        user.setEnabled(false);
        user.setEmailVerified(false);
        user.singleAttribute("telephone", telephone);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(motDePasse);
        credential.setTemporary(false);
        user.setCredentials(List.of(credential));

        try (Response response = keycloak.realm(realm).users().create(user)) {

            int status = response.getStatus();

            if (status == 409) {
                throw new IllegalArgumentException("Un compte existe déjà avec cet email");
            }
            if (status == 400) {
                throw new IllegalArgumentException(
                        "Données refusées par Keycloak. Vérifiez les informations et la politique du mot de passe.");
            }
            if (status != 201) {
                throw new IllegalStateException("Keycloak : création impossible (HTTP " + status + ")");
            }

            return CreatedResponseUtil.getCreatedId(response);
        }
    }

    public String creerPatient(
            String email,
            String nom,
            String prenom,
            String telephone,
            String motDePasse) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(prenom);
        user.setLastName(nom);
        user.setEnabled(true);
        user.setEmailVerified(false);
        user.setRequiredActions(List.of(ACTION_VERIFY_EMAIL));
        user.singleAttribute("telephone", telephone);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(motDePasse);
        credential.setTemporary(false);
        user.setCredentials(List.of(credential));

        String keycloakId;
        try (Response response = keycloak.realm(realm).users().create(user)) {
            int status = response.getStatus();
            if (status == 409) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Un compte existe déjà avec cet email ou ce nom d’utilisateur.");
            }
            if (status == 400) {
                throw new IllegalArgumentException(
                        "Données refusées par Keycloak. Vérifiez les informations et la politique du mot de passe.");
            }
            if (status != 201) {
                throw new IllegalStateException("Keycloak : création impossible (HTTP " + status + ")");
            }
            keycloakId = CreatedResponseUtil.getCreatedId(response);
        }

        return keycloakId;
    }

    public void envoyerVerificationPatient(String keycloakId, String verificationToken) {
        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);
        UserRepresentation user = userResource.toRepresentation();
        if (Boolean.TRUE.equals(user.isEmailVerified())) {
            throw new IllegalStateException("L’adresse e-mail est déjà vérifiée.");
        }
        if (!Boolean.TRUE.equals(user.isEnabled())) {
            throw new IllegalStateException(
                    "Le compte Keycloak doit être activé pour envoyer l’email de vérification.");
        }

        String redirectUri = patientVerificationRedirectUri.endsWith("/")
                ? patientVerificationRedirectUri + verificationToken
                : patientVerificationRedirectUri + "/" + verificationToken;
        try {
            userResource.executeActionsEmail(
                    patientMobileClientId,
                    redirectUri,
                    VERIFY_LIFESPAN_SECONDS,
                    List.of(ACTION_VERIFY_EMAIL));
        } catch (WebApplicationException exception) {
            log.error("Keycloak a refusé l’envoi de l’email de vérification : {}",
                    detailsReponseKeycloak(exception), exception);
            throw exception;
        }
    }

    private String detailsReponseKeycloak(WebApplicationException exception) {
        Response response = exception.getResponse();
        if (response == null) {
            return "réponse HTTP indisponible";
        }

        String corps = "aucun détail fourni";
        if (response.hasEntity()) {
            try {
                response.bufferEntity();
                corps = response.readEntity(String.class);
            } catch (ProcessingException | IllegalStateException lectureImpossible) {
                log.warn("Impossible de lire le corps de la réponse d’erreur Keycloak.",
                        lectureImpossible);
            }
        }

        corps = SENSITIVE_ERROR_VALUE.matcher(corps).replaceAll("$1[masqué]");
        corps = TOKEN_QUERY_VALUE.matcher(corps).replaceAll("$1[masqué]");
        if (corps.length() > 500) {
            corps = corps.substring(0, 500);
        }
        return "HTTP " + response.getStatus() + " : " + corps;
    }

    public void verifierEtActiverPatient(String keycloakId) {
        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);
        UserRepresentation user = userResource.toRepresentation();
        if (!Boolean.TRUE.equals(user.isEmailVerified())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "L’adresse e-mail n’a pas encore été vérifiée dans Keycloak.");
        }

        RoleRepresentation role = keycloak.realm(realm)
                .roles()
                .get("PATIENT")
                .toRepresentation();

        List<String> requiredActions = new ArrayList<>(
                user.getRequiredActions() == null ? List.of() : user.getRequiredActions());
        requiredActions.remove(ACTION_VERIFY_EMAIL);
        user.setRequiredActions(requiredActions);
        userResource.update(user);
        userResource.roles().realmLevel().add(List.of(role));
    }

    public void desactiverPatient(String keycloakId) {
        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);
        UserRepresentation user = userResource.toRepresentation();
        user.setEnabled(false);
        userResource.update(user);
    }

    public String preparerCompteDemo(
            String email,
            String nom,
            String prenom,
            String telephone,
            String motDePasse,
            String role,
            boolean actif) {
        var realmResource = keycloak.realm(realm);
            RoleRepresentation roleRepresentation = obtenirOuCreerRoleDemo(role);
        List<UserRepresentation> correspondances = realmResource.users().searchByEmail(email, true)
                .stream()
                .filter(user -> user.getEmail() != null
                        && user.getEmail().equalsIgnoreCase(email))
                .toList();

        if (correspondances.size() > 1) {
            throw new IllegalStateException(
                    "Plusieurs comptes Keycloak correspondent à un compte de démonstration.");
        }

        UserRepresentation user = correspondances.isEmpty()
                ? new UserRepresentation()
                : correspondances.get(0);
        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(prenom);
        user.setLastName(nom);
        user.setEnabled(actif);
        user.setEmailVerified(true);
        user.singleAttribute("telephone", telephone);
        user.setRequiredActions(List.of());

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(motDePasse);
        credential.setTemporary(false);

        String keycloakId;
        if (correspondances.isEmpty()) {
            user.setCredentials(List.of(credential));
            try (Response response = realmResource.users().create(user)) {
                if (response.getStatus() != 201) {
                    throw new IllegalStateException(
                            "Keycloak : création du compte de démonstration impossible (HTTP "
                                    + response.getStatus() + ")");
                }
                keycloakId = CreatedResponseUtil.getCreatedId(response);
            }
        } else {
            keycloakId = user.getId();
            var userResource = realmResource.users().get(keycloakId);
            userResource.update(user);
            userResource.resetPassword(credential);
        }

        if (actif) {
            realmResource.users().get(keycloakId).roles().realmLevel().add(List.of(roleRepresentation));
        }
        return keycloakId;
    }

    private RoleRepresentation obtenirOuCreerRoleDemo(String nomRole) {
        var roles = keycloak.realm(realm).roles();
        try {
            return roles.get(nomRole).toRepresentation();
        } catch (NotFoundException e) {
            RoleRepresentation role = new RoleRepresentation();
            role.setName(nomRole);
            roles.create(role);
            return roles.get(nomRole).toRepresentation();
        }
    }

    // 2. Activation après validation par l'administrateur (idempotente : peut être rejouée)
    public void activer(String keycloakId) {

        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);

        // Lire le rôle EN PREMIER : si ça échoue (403, 404), on n'a encore rien modifié
        RoleRepresentation role = keycloak.realm(realm)
                .roles()
                .get(ROLE_MEDECIN)
                .toRepresentation();

        UserRepresentation user = userResource.toRepresentation();
        boolean emailDejaVerifie = Boolean.TRUE.equals(user.isEmailVerified());

        user.setEnabled(true);

        if (!emailDejaVerifie) {
            List<String> actions = new ArrayList<>(
                    user.getRequiredActions() != null ? user.getRequiredActions() : List.of());

            if (!actions.contains(ACTION_VERIFY_EMAIL)) {
                actions.add(ACTION_VERIFY_EMAIL);
            }
            user.setRequiredActions(actions);
        }

        userResource.update(user);

        // Ajouter un rôle déjà attribué ne provoque pas d'erreur
        userResource.roles().realmLevel().add(List.of(role));

        // Mail de vérification : un échec SMTP ne doit pas annuler l'approbation
        if (!emailDejaVerifie) {
            try {
                envoyerEmailVerification(keycloakId);
            } catch (Exception e) {
                log.warn("Compte {} activé mais mail de vérification non envoyé : {}",
                        keycloakId, e.getMessage());
            }
        }
    }

    public void modifierEtatCompte(String email, boolean actif, String utilisateurConnecteId) {
        List<UserRepresentation> utilisateurs =
                keycloak.realm(realm).users().searchByEmail(email, true);
        List<UserRepresentation> correspondancesExactes = utilisateurs.stream()
                .filter(user -> user.getEmail() != null && user.getEmail().equalsIgnoreCase(email))
                .toList();

        if (correspondancesExactes.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Aucun compte Keycloak trouvé pour cette adresse e-mail."
            );
        }
        if (correspondancesExactes.size() > 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Plusieurs comptes Keycloak correspondent à cette adresse e-mail."
            );
        }

        UserRepresentation user = correspondancesExactes.get(0);
        if (user.getId().equals(utilisateurConnecteId)) {
            throw new AccessDeniedException("Vous ne pouvez pas modifier l'état de votre propre compte.");
        }

        user.setEnabled(actif);
        keycloak.realm(realm).users().get(user.getId()).update(user);
    }

    // 3. Envoyer ou renvoyer l'email de vérification
    public void envoyerEmailVerification(String keycloakId) {

        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);
        UserRepresentation user = userResource.toRepresentation();

        if (Boolean.TRUE.equals(user.isEmailVerified())) {
            throw new IllegalStateException("L'adresse email est déjà vérifiée");
        }
        if (!Boolean.TRUE.equals(user.isEnabled())) {
            throw new IllegalStateException("Impossible d'envoyer un email : compte non activé");
        }

        userResource.executeActionsEmail(
                frontendClientId,
                frontendRedirectUri,
                VERIFY_LIFESPAN_SECONDS,
                List.of(ACTION_VERIFY_EMAIL,ACTION_UPDATE_PASSWORD));
    }

    // 4. Refuser la demande et supprimer le compte Keycloak
    public void supprimer(String keycloakId) {

        try (Response response = keycloak.realm(realm).users().delete(keycloakId)) {

            int status = response.getStatus();

            if (status != 204 && status != 404) {
                throw new IllegalStateException("Keycloak : suppression impossible (HTTP " + status + ")");
            }
        }
    }
}