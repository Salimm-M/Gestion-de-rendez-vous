package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.dto.MedicamentOrdonnanceRequest;
import org.example.gestionredezvous.RendezVous.dto.MedicamentOrdonnanceResponse;
import org.example.gestionredezvous.RendezVous.dto.OrdonnanceRequest;
import org.example.gestionredezvous.RendezVous.dto.OrdonnanceResponse;
import org.example.gestionredezvous.RendezVous.entite.MedicamentOrdonnance;
import org.example.gestionredezvous.RendezVous.entite.Ordonnance;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.example.gestionredezvous.RendezVous.repositorys.OrdonnanceRepository;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrdonnanceService {

    private final MedecinRepository medecinRepository;
    private final PatientRepository patientRepository;
    private final RendezVousRepository rendezVousRepository;
    private final OrdonnanceRepository ordonnanceRepository;

    public OrdonnanceService(
            MedecinRepository medecinRepository,
            PatientRepository patientRepository,
            RendezVousRepository rendezVousRepository,
            OrdonnanceRepository ordonnanceRepository) {
        this.medecinRepository = medecinRepository;
        this.patientRepository = patientRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.ordonnanceRepository = ordonnanceRepository;
    }

    @Transactional(readOnly = true)
    public Optional<OrdonnanceResponse> getPourMedecin(String keycloakId, UUID rendezVousId) {
        RendezVous rendezVous = getRendezVousMedecin(keycloakId, rendezVousId);
        return ordonnanceRepository.findByRendezVous_Id(rendezVous.getId())
                .map(this::convertir);
    }

    @Transactional(readOnly = true)
    public Optional<OrdonnanceResponse> getPourPatient(String keycloakId, UUID rendezVousId) {
        Patient patient = patientRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte patient introuvable."));
        RendezVous rendezVous = rendezVousRepository
                .findByIdAndPatient_Id(rendezVousId, patient.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));
        return ordonnanceRepository.findByRendezVous_Id(rendezVous.getId())
                .map(this::convertir);
    }

    @Transactional
    public OrdonnanceResponse enregistrer(
            String keycloakId,
            UUID rendezVousId,
            OrdonnanceRequest request) {
        RendezVous rendezVous = getRendezVousMedecin(keycloakId, rendezVousId);
        if (rendezVous.getStatut() != StatutRendezVous.TERMINE) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Une ordonnance peut être créée après la consultation.");
        }

        Ordonnance ordonnance = ordonnanceRepository
                .findByRendezVous_Id(rendezVous.getId())
                .orElseGet(() -> {
                    Ordonnance nouvelle = new Ordonnance();
                    nouvelle.setRendezVous(rendezVous);
                    return nouvelle;
                });
        ordonnance.setDateCreation(LocalDateTime.now());
        ordonnance.getMedicaments().clear();

        for (MedicamentOrdonnanceRequest demande : request.medicaments()) {
            MedicamentOrdonnance medicament = new MedicamentOrdonnance();
            medicament.setOrdonnance(ordonnance);
            medicament.setNom(demande.nom().trim());
            medicament.setDosage(demande.dosage().trim());
            medicament.setFrequence(demande.frequence().trim());
            medicament.setDuree(demande.duree().trim());
            medicament.setConsignes(demande.consignes() == null
                    ? null
                    : demande.consignes().trim());
            ordonnance.getMedicaments().add(medicament);
        }

        return convertir(ordonnanceRepository.save(ordonnance));
    }

    private RendezVous getRendezVousMedecin(String keycloakId, UUID rendezVousId) {
        Medecin medecin = medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte médecin introuvable."));
        RendezVous rendezVous = rendezVousRepository.findById(rendezVousId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));
        if (!rendezVous.getMedecin().getId().equals(medecin.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable.");
        }
        return rendezVous;
    }

    private OrdonnanceResponse convertir(Ordonnance ordonnance) {
        List<MedicamentOrdonnanceResponse> medicaments = ordonnance.getMedicaments()
                .stream()
                .map(medicament -> new MedicamentOrdonnanceResponse(
                        medicament.getId(),
                        medicament.getNom(),
                        medicament.getDosage(),
                        medicament.getFrequence(),
                        medicament.getDuree(),
                        medicament.getConsignes()))
                .toList();
        return new OrdonnanceResponse(
                ordonnance.getId(),
                ordonnance.getDateCreation(),
                medicaments);
    }
}
