package org.example.gestionredezvous.Authentification.service;

import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminDemandeMedecinService {

    private final DemandeInscriptionMedecinRepository demandeRepository;
    private final MedecinRepository medecinRepository;
    private final KeycloakAdminService keycloakAdminService;

    @Transactional
    public String accepter(UUID id) {
        DemandeInscriptionMedecin demande = obtenirDemandeEnAttente(id);
        Medecin medecin = demande.getMedcien();

        keycloakAdminService.activer(medecin.getKeycloakId());
        medecin.setActif(true);
        medecinRepository.save(medecin);

        demande.setStatut(StatutInscription.ACCEPTEE);
        demandeRepository.save(demande);
        return "Demande acceptée. Le médecin recevra un email de vérification.";
    }

    @Transactional
    public String refuser(UUID id) {
        DemandeInscriptionMedecin demande = obtenirDemandeEnAttente(id);
        Medecin medecin = demande.getMedcien();

        keycloakAdminService.supprimer(medecin.getKeycloakId());
        medecin.setActif(false);
        medecinRepository.save(medecin);

        demande.setStatut(StatutInscription.REFUSEE);
        demandeRepository.save(demande);
        return "Demande refusée.";
    }

    private DemandeInscriptionMedecin obtenirDemandeEnAttente(UUID id) {
        DemandeInscriptionMedecin demande = demandeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable."));

        if (demande.getStatut() != StatutInscription.EN_ATTENTE) {
            throw new IllegalStateException("Cette demande a déjà été traitée.");
        }
        return demande;
    }
}
