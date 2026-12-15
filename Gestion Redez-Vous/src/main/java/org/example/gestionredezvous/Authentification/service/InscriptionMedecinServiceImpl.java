package org.example.gestionredezvous.Authentification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.gestionredezvous.Authentification.dto.InscriptionMedecinRequest;
import org.example.gestionredezvous.Authentification.dto.InscriptionMedecinResponse;
import org.example.gestionredezvous.Authentification.entite.Adresse;
import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class InscriptionMedecinServiceImpl {

    private static final Pattern EMAIL =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private static final Pattern TELEPHONE =
            Pattern.compile("^(\\+216)?\\s?[0-9]{2}\\s?[0-9]{3}\\s?[0-9]{3}$");

    private final UtiisateurRepository utilisateurRepository;
    private final MedecinRepository medecinRepository;
    private final DemandeInscriptionMedecinRepository demandeRepository;
    private final KeycloakAdminService keycloakAdminService;

    @Transactional
    public InscriptionMedecinResponse inscrire(InscriptionMedecinRequest r) {

        validerRequete(r);

        String email = r.getEmail().trim().toLowerCase();
        String numeroOrdre = r.getNumeroOrdre().trim();
        String telephone = r.getTelephone().replaceAll("\\s", "");

        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Un compte existe déjà avec cet email");
        }
        if (medecinRepository.existsByNumeroOrdre(numeroOrdre)) {
            throw new IllegalArgumentException("Ce numéro d'ordre est déjà enregistré");
        }

        // 1) Compte Keycloak (désactivé)
        String keycloakId = keycloakAdminService.creerMedecin(
                email, r.getNom().trim(), r.getPrenom().trim(),
                telephone, r.getMotDePasse());

        // Si la transaction échoue, on supprime le compte Keycloak
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        keycloakAdminService.supprimer(keycloakId);
                    } catch (Exception e) {
                        log.error("Compte Keycloak {} à supprimer manuellement : {}", keycloakId, e.getMessage());
                    }
                }
            }
        });

        // 2) Le médecin en base
        Medecin medecin = new Medecin();
        medecin.setKeycloakId(keycloakId);
        medecin.setNom(r.getNom().trim());
        medecin.setPrenom(r.getPrenom().trim());
        medecin.setEmail(email);
        medecin.setTelephone(telephone);
        medecin.setActif(false);
        medecin.setNumeroOrdre(numeroOrdre);
        medecin.setSpecialite(r.getSpecialite().trim());

        Adresse adresse = new Adresse();
        adresse.setAdresseComplete(r.getAdresseComplete().trim());
        adresse.setGouvernorat(r.getGouvernorat().trim());
        adresse.setDelegation(r.getDelegation().trim());
        adresse.setLatitude(r.getLatitude());
        adresse.setLongitude(r.getLongitude());
        medecin.setAdresse(adresse);

        medecinRepository.save(medecin);

        // 3) La demande d'inscription
        DemandeInscriptionMedecin demande = new DemandeInscriptionMedecin();
        demande.setMedcien(medecin);
        demande.setNumeroOrdre(medecin.getNumeroOrdre());
        demande.setSpecialite(medecin.getSpecialite());
        demande.setStatut(StatutInscription.EN_ATTENTE);
        demande.setDateSoumission(LocalDateTime.now());
        demandeRepository.save(demande);

        return new InscriptionMedecinResponse(
                demande.getId(), demande.getStatut(),
                "Demande envoyée. Un administrateur va l'examiner; "
                        + "tu recevras un email de confirmation une fois approuvée.",
                demande.getDateSoumission());
    }

    private void validerRequete(InscriptionMedecinRequest r) {
        if (r == null) erreur("Requête invalide");
        if (vide(r.getNom())) erreur("Le nom est obligatoire");
        if (vide(r.getPrenom())) erreur("Le prénom est obligatoire");
        if (vide(r.getEmail()) || !EMAIL.matcher(r.getEmail().trim()).matches())
            erreur("Email invalide");
        if (vide(r.getTelephone()) || !TELEPHONE.matcher(r.getTelephone().trim()).matches())
            erreur("Numéro de téléphone invalide");
        if (vide(r.getMotDePasse()) || r.getMotDePasse().length() < 8)
            erreur("Le mot de passe doit contenir au moins 8 caractères");
        if (vide(r.getNumeroOrdre())) erreur("Le numéro d'ordre est obligatoire");
        if (vide(r.getSpecialite())) erreur("La spécialité est obligatoire");
        if (vide(r.getAdresseComplete())) erreur("L'adresse est obligatoire");
        if (vide(r.getGouvernorat())) erreur("Le gouvernorat est obligatoire");
        if (vide(r.getDelegation())) erreur("La délégation est obligatoire");

        Double lat = r.getLatitude();
        Double lng = r.getLongitude();
        if ((lat == null) != (lng == null))
            erreur("Latitude et longitude doivent être renseignées ensemble");
        if (lat != null && (lat < -90 || lat > 90)) erreur("Latitude invalide");
        if (lng != null && (lng < -180 || lng > 180)) erreur("Longitude invalide");
    }

    private boolean vide(String s) { return s == null || s.isBlank(); }

    private void erreur(String message) { throw new IllegalArgumentException(message); }
}