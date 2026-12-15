package org.example.gestionredezvous.Authentification.controller;




import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Authentification.dto.DemandeMedecinDTO;
import org.example.gestionredezvous.Authentification.entite.Adresse;
import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.service.AdminDemandeMedecinService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/demandes-medecins")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:4200", "http://192.168.1.151:4200"})
@PreAuthorize("hasRole('ADMIN')")
public class AdminInscriptionMedecinController {

    private final DemandeInscriptionMedecinRepository demandeRepository;
    private final AdminDemandeMedecinService demandeMedecinService;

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
                    Adresse adresse = m.getAdresse();

                    DemandeMedecinDTO.MedecinDTO medecinDTO =
                            new DemandeMedecinDTO.MedecinDTO(
                                    m.getNom(),
                                    m.getPrenom(),
                                    m.getEmail(),
                                    m.getTelephone(),
                                    adresse == null ? null : adresse.getGouvernorat(),
                                    adresse == null ? null : adresse.getDelegation()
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
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> activer(@PathVariable UUID id) {
        return ResponseEntity.ok(demandeMedecinService.accepter(id));
    }

    // 4. Refuser une demande
    @PutMapping("/{id}/refuser")
    public ResponseEntity<String> refuser(@PathVariable UUID id) {
        return ResponseEntity.ok(demandeMedecinService.refuser(id));
    }
}
