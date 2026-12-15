package org.example.gestionredezvous.Authentification.controller;




import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Authentification.dto.DemandeMedecinDTO;
import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.service.KeycloakAdminService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/demandes-medecins")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://192.168.1.151:4200")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInscriptionMedecinController {

    private final DemandeInscriptionMedecinRepository demandeRepository;
    private final MedecinRepository medecinRepository;
    private final KeycloakAdminService keycloakAdminService;

    // 1. Afficher toutes les demandes
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DemandeInscriptionMedecin>> getDemandes() {
if(demandeRepository.count()==0){
    System.out.println("àààààààààààààààààààààààààààààààààààààààààààààà");
}
        return ResponseEntity.ok(demandeRepository.findAll());
    }

    // 2. Afficher les demandes en attente
    @GetMapping("/en-attente")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DemandeMedecinDTO>> getDemandesEnAttente() {

        List<DemandeMedecinDTO> demandes = demandeRepository.findAll()
                .stream()
                .filter(d -> d.getStatut() == StatutInscription.EN_ATTENTE)
                .map(d -> {

                    Medecin m = d.getMedcien();

                    DemandeMedecinDTO.MedecinDTO medecinDTO =
                            new DemandeMedecinDTO.MedecinDTO(
                                    m.getNom(),
                                    m.getPrenom(),
                                    m.getEmail(),
                                    m.getTelephone(),
                                    m.getAdresse().getGouvernorat(),
                                    m.getAdresse().getDelegation()
                            );

                    return new DemandeMedecinDTO(
                            d.getId(),
                            d.getNumeroOrdre(),
                            d.getSpecialite(),
                            d.getStatut().name(),
                            d.getDateSoumission(),
                            medecinDTO
                    );
                })
                .toList();

        return ResponseEntity.ok(demandes);
    }

    // 3. Accepter une demande
    @PutMapping("/{id}/activer")
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> activer(@PathVariable UUID id) {

        DemandeInscriptionMedecin demande =
                demandeRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Demande introuvable"));

        if (demande.getStatut() != StatutInscription.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée");
        }

        Medecin medecin = demande.getMedcien();

        // Activation Keycloak + rôle MEDECIN + email
        keycloakAdminService.activer(medecin.getKeycloakId());

        // Activation dans PostgreSQL
        medecin.setActif(true);
        medecinRepository.save(medecin);

        // Changement du statut de la demande
        demande.setStatut(StatutInscription.ACCEPTEE);
        demandeRepository.save(demande);

        return ResponseEntity.ok(
                "Demande acceptée. Le médecin recevra un email de vérification.");
    }

    // 4. Refuser une demande
    @PutMapping("/{id}/refuser")
    @Transactional
    public ResponseEntity<String> refuser(@PathVariable UUID id) {

        DemandeInscriptionMedecin demande =
                demandeRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Demande introuvable"));

        if (demande.getStatut() != StatutInscription.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée");
        }

        Medecin medecin = demande.getMedcien();

        // Supprimer le compte Keycloak
        keycloakAdminService.supprimer(medecin.getKeycloakId());

        // Désactiver le médecin dans PostgreSQL
        medecin.setActif(false);
        medecinRepository.save(medecin);

        // Enregistrer le refus
        demande.setStatut(StatutInscription.REFUSEE);
        demandeRepository.save(demande);

        return ResponseEntity.ok("Demande refusée.");
    }
}
