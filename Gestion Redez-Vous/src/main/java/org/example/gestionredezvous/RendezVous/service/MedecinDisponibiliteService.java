package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMedecinRequest;
import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMedecinResponse;
import org.example.gestionredezvous.RendezVous.entite.DisponibiliteMedecin;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.example.gestionredezvous.RendezVous.repositorys.DisponibiliteMedecinRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

@Service
public class MedecinDisponibiliteService {

    private final MedecinRepository medecinRepository;
    private final DisponibiliteMedecinRepository disponibiliteRepository;

    public MedecinDisponibiliteService(
            MedecinRepository medecinRepository,
            DisponibiliteMedecinRepository disponibiliteRepository) {
        this.medecinRepository = medecinRepository;
        this.disponibiliteRepository = disponibiliteRepository;
    }

    private Medecin getMedecin(String keycloakId) {
        return medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte médecin introuvable."));
    }

    @Transactional(readOnly = true)
    public List<DisponibiliteMedecinResponse> getDisponibilites(String keycloakId) {
        Medecin medecin = getMedecin(keycloakId);
        return disponibiliteRepository
                .findByMedecin_IdOrderByJourAscHeureDebutAsc(medecin.getId())
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional
    public List<DisponibiliteMedecinResponse> enregistrer(
            String keycloakId,
            List<DisponibiliteMedecinRequest> demandes) {
        Medecin medecin = getMedecin(keycloakId);
        if (demandes == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Le planning envoyé est invalide.");
        }

        for (DisponibiliteMedecinRequest demande : demandes) {
            if (demande.heureFin().isBefore(demande.heureDebut())
                    || demande.heureFin().equals(demande.heureDebut())) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "L'heure de fin doit être après l'heure de début.");
            }
            if (demande.actif()
                    && Duration.between(demande.heureDebut(), demande.heureFin()).toMinutes() != 30) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Chaque créneau actif doit durer 30 minutes.");
            }
        }

        for (int i = 0; i < demandes.size(); i++) {
            DisponibiliteMedecinRequest demande = demandes.get(i);
            if (!demande.actif()) {
                continue;
            }
            for (int j = i + 1; j < demandes.size(); j++) {
                DisponibiliteMedecinRequest autre = demandes.get(j);
                if (autre.actif()
                        && demande.jour() == autre.jour()
                        && demande.heureDebut().isBefore(autre.heureFin())
                        && autre.heureDebut().isBefore(demande.heureFin())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST,
                            "Deux créneaux actifs ne peuvent pas se chevaucher.");
                }
            }
        }

        disponibiliteRepository.deleteByMedecin_Id(medecin.getId());
        for (DisponibiliteMedecinRequest demande : demandes) {
            DisponibiliteMedecin disponibilite = new DisponibiliteMedecin();
            disponibilite.setMedecin(medecin);
            disponibilite.setJour(demande.jour());
            disponibilite.setHeureDebut(demande.heureDebut());
            disponibilite.setHeureFin(demande.heureFin());
            disponibilite.setActif(demande.actif());
            disponibiliteRepository.save(disponibilite);
        }

        return getDisponibilites(keycloakId);
    }

    private DisponibiliteMedecinResponse convertir(
            DisponibiliteMedecin disponibilite) {
        return new DisponibiliteMedecinResponse(
                disponibilite.getJour(),
                disponibilite.getHeureDebut(),
                disponibilite.getHeureFin(),
                disponibilite.isActif());
    }
}
