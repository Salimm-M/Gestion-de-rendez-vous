package org.example.gestionredezvous.Authentification.service;

import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class KeycloakAdminService {

    private static final String ROLE_MEDECIN = "MEDECIN";
    private static final String ACTION_VERIFY_EMAIL = "VERIFY_EMAIL";
    private static final int VERIFY_LIFESPAN_SECONDS = 86400;
    private static final String ACTION_UPDATE_PASSWORD = "UPDATE_PASSWORD";
    private final Keycloak keycloak;
    private final String realm;
    private final String frontendClientId;
    private final String frontendRedirectUri;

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