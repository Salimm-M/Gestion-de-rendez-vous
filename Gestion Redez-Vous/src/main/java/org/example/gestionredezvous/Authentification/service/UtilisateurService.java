package org.example.gestionredezvous.Authentification.service;


import lombok.AllArgsConstructor;
import org.example.gestionredezvous.Authentification.entite.Administrateur;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.dto.UtilisateurResponse;
import org.example.gestionredezvous.Authentification.dto.PatientRequest;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Base64;
import java.util.UUID;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

@Service
@AllArgsConstructor
public class UtilisateurService {
    private static final Logger log = LoggerFactory.getLogger(UtilisateurService.class);
    private static final Duration VERIFICATION_DURATION = Duration.ofHours(24);
    private static final Duration RESEND_INTERVAL = Duration.ofSeconds(60);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Pattern EMAIL =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEPHONE =
            Pattern.compile("^(\\+216)?\\s?[0-9]{2}\\s?[0-9]{3}\\s?[0-9]{3}$");

    private final UtiisateurRepository repo;
    private final PatientRepository patientRepository;
    private final KeycloakAdminService keycloakAdminService;
    public void addUser(Utilisateur user){
        repo.save(user);
    }

    @Transactional
    public void ajouterPatient(PatientRequest request) {
        if (request == null
                || vide(request.getNom())
                || vide(request.getPrenom())
                || vide(request.getEmail())
                || vide(request.getTelephone())
                || vide(request.getMotDePasse())) {
            throw new IllegalArgumentException("Tous les champs sont obligatoires.");
        }

        String email = request.getEmail().trim().toLowerCase();
        String telephone = request.getTelephone().replaceAll("\\s", "");
        if (!EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Email invalide.");
        }
        if (!TELEPHONE.matcher(request.getTelephone().trim()).matches()) {
            throw new IllegalArgumentException("Numéro de téléphone invalide.");
        }
        if (request.getMotDePasse().length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        if (repo.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet email.");
        }

        String verificationToken = genererVerificationToken();
        Instant maintenant = Instant.now();
        String keycloakId;
        try {
            keycloakId = keycloakAdminService.creerPatient(
                    email,
                    request.getNom().trim(),
                    request.getPrenom().trim(),
                    telephone,
                    request.getMotDePasse()
            );
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (ApiException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("Échec de création du compte patient dans Keycloak.", exception);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service d'inscription est temporairement indisponible. Réessayez plus tard.",
                    exception);
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        keycloakAdminService.supprimer(keycloakId);
                    } catch (RuntimeException exception) {
                        log.error(
                                "Échec de compensation après l’annulation de l’inscription patient. "
                                        + "Le compte Keycloak {} nécessite une vérification.",
                                keycloakId,
                                exception);
                    }
                }
            }
        });

        Patient patient = new Patient();
        patient.setNom(request.getNom().trim());
        patient.setPrenom(request.getPrenom().trim());
        patient.setEmail(email);
        patient.setTelephone(telephone);
        patient.setKeycloakId(keycloakId);
        patient.setActif(false);
        patient.setVerificationTokenHash(hashToken(verificationToken));
        patient.setVerificationTokenExpiresAt(maintenant.plus(VERIFICATION_DURATION));
        patient.setVerificationLastSentAt(maintenant);
        repo.save(patient);

        try {
            keycloakAdminService.envoyerVerificationPatient(keycloakId, verificationToken);
        } catch (RuntimeException exception) {
            log.error("Échec d’envoi de l’email de vérification au patient.", exception);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Le compte n’a pas pu être finalisé car l’email de vérification n’a pas pu être envoyé. Réessayez.",
                    exception);
        }
    }

    @Transactional
    public void renvoyerVerificationPatient(String emailSaisi) {
        if (emailSaisi == null || emailSaisi.isBlank()) {
            return;
        }

        patientRepository.findByEmailIgnoreCase(emailSaisi.trim())
                .filter(patient -> patient.getVerificationTokenHash() != null)
                .ifPresent(patient -> {
                    Instant maintenant = Instant.now();
                    Instant dernierEnvoi = patient.getVerificationLastSentAt();
                    if (dernierEnvoi != null
                            && dernierEnvoi.plus(RESEND_INTERVAL).isAfter(maintenant)) {
                        return;
                    }

                    String token = genererVerificationToken();
                    patient.setVerificationTokenHash(hashToken(token));
                    patient.setVerificationTokenExpiresAt(maintenant.plus(VERIFICATION_DURATION));
                    patient.setVerificationLastSentAt(maintenant);
                    patientRepository.saveAndFlush(patient);
                    try {
                        keycloakAdminService.envoyerVerificationPatient(
                                patient.getKeycloakId(), token);
                    } catch (RuntimeException exception) {
                        log.error("Échec de renvoi de l’email de vérification patient.", exception);
                        throw new ApiException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Le renvoi de l’email de vérification est temporairement indisponible.",
                                exception);
                    }
                });
    }

    @Transactional
    public void verifierEmailPatient(String verificationToken) {
        if (verificationToken == null || verificationToken.length() != 43) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Lien de vérification invalide.");
        }
        Patient patient = patientRepository.findByVerificationTokenHashForUpdate(
                        hashToken(verificationToken))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST, "Lien de vérification invalide ou déjà utilisé."));

        Instant expiration = patient.getVerificationTokenExpiresAt();
        if (expiration == null || !expiration.isAfter(Instant.now())) {
            throw new ApiException(
                    HttpStatus.GONE,
                    "Ce lien de vérification a expiré. Demandez un nouvel email.");
        }

        try {
            keycloakAdminService.verifierEtActiverPatient(patient.getKeycloakId());
        } catch (ApiException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("Échec de finalisation de la vérification email Keycloak.", exception);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La vérification ne peut pas être finalisée pour le moment. Réessayez.",
                    exception);
        }

        String keycloakId = patient.getKeycloakId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        keycloakAdminService.desactiverPatient(keycloakId);
                    } catch (RuntimeException exception) {
                        log.error(
                                "Échec de désactivation du compte Keycloak {} après échec "
                                        + "d’enregistrement de la vérification.",
                                keycloakId,
                                exception);
                    }
                }
            }
        });

        patient.setVerificationTokenHash(null);
        patient.setVerificationTokenExpiresAt(null);
        patient.setVerificationLastSentAt(null);
        patient.setActif(true);
        patientRepository.save(patient);
    }

    private String genererVerificationToken() {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 n’est pas disponible.", exception);
        }
    }

    public List<UtilisateurResponse> getUtilisateurs(){
        return repo.findAll()
                .stream()
                .map(utilisateur -> new UtilisateurResponse(
                        utilisateur.getId(),
                        utilisateur.getNom(),
                        utilisateur.getPrenom(),
                        utilisateur.getEmail(),
                        getTypeUtilisateur(utilisateur),
                        !Boolean.FALSE.equals(utilisateur.getActif())
                ))
                .toList();
    }

    @Transactional
    public void modifierEtatCompte(UUID id, boolean actif, String utilisateurConnecteId) {
        Utilisateur utilisateur = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        keycloakAdminService.modifierEtatCompte(
                utilisateur.getEmail(),
                actif,
                utilisateurConnecteId
        );
        utilisateur.setActif(actif);
        repo.save(utilisateur);
    }

    private String getTypeUtilisateur(Utilisateur utilisateur) {
        if (utilisateur instanceof Medecin) {
            return "MEDECIN";
        }
        if (utilisateur instanceof Patient) {
            return "PATIENT";
        }
        if (utilisateur instanceof Administrateur) {
            return "ADMIN";
        }
        return "UTILISATEUR";
    }

    private boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

}
