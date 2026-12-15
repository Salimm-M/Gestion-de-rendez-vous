package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Adresse;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.PatientRepository;
import org.example.gestionredezvous.RendezVous.dto.*;
import org.example.gestionredezvous.RendezVous.entite.DisponibiliteMedecin;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.example.gestionredezvous.RendezVous.exception.ApiException;
import org.example.gestionredezvous.RendezVous.repositorys.DisponibiliteMedecinRepository;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MobileRendezVousService {

    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;
    private final RendezVousRepository rendezVousRepository;
    private final DisponibiliteMedecinRepository disponibiliteRepository;
    private final NotificationService notificationService;

    public MobileRendezVousService(
            PatientRepository patientRepository,
            MedecinRepository medecinRepository,
            RendezVousRepository rendezVousRepository,
            DisponibiliteMedecinRepository disponibiliteRepository,
            NotificationService notificationService) {
        this.patientRepository = patientRepository;
        this.medecinRepository = medecinRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.disponibiliteRepository = disponibiliteRepository;
        this.notificationService = notificationService;
    }

    private Patient getPatient(String keycloakId) {
        return patientRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Compte patient introuvable."));
    }

    @Transactional(readOnly = true)
    public List<MedecinMobileResponse> getMedecins() {
        return getMedecins(null, null);
    }

    @Transactional(readOnly = true)
    public List<MedecinMobileResponse> getMedecins(
            String recherche,
            String specialite) {
        String terme = recherche == null ? "" : recherche.trim().toLowerCase();
        String spec = specialite == null ? "" : specialite.trim();
        return medecinRepository.findByActifTrue().stream()
                .filter(medecin -> Boolean.TRUE.equals(medecin.getActif()))
                .filter(medecin -> spec.isEmpty()
                        || spec.equalsIgnoreCase(medecin.getSpecialite()))
                .filter(medecin -> terme.isEmpty()
                        || nomComplet(medecin).toLowerCase().contains(terme)
                        || valeur(medecin.getSpecialite()).toLowerCase().contains(terme))
                .map(this::convertirMedecin)
                .toList();
    }

    private String nomComplet(Medecin medecin) {
        return (valeur(medecin.getNom()) + " "
                + valeur(medecin.getPrenom())).trim();
    }

    private String valeur(String valeur) {
        return valeur == null ? "" : valeur;
    }

    @Transactional(readOnly = true)
    public MedecinMobileResponse getMedecin(UUID medecinId) {
        Medecin medecin = medecinRepository.findById(medecinId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Médecin introuvable."));
        if (!Boolean.TRUE.equals(medecin.getActif())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Ce médecin n’est pas actif.");
        }
        return convertirMedecin(medecin);
    }

    @Transactional(readOnly = true)
    public List<DisponibiliteMobileResponse> getDisponibilites(
            UUID medecinId,
            LocalDate debut,
            LocalDate fin) {
        Medecin medecin = medecinRepository.findById(medecinId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Médecin introuvable."));
        if (!Boolean.TRUE.equals(medecin.getActif())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ce médecin n’est pas actif.");
        }
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Période invalide.");
        }
        if (fin.isAfter(debut.plusDays(31))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La période ne peut pas dépasser 31 jours.");
        }

        List<DisponibiliteMobileResponse> disponibilites = new ArrayList<>();
        for (LocalDate date = debut; !date.isAfter(fin); date = date.plusDays(1)) {
            disponibilites.add(new DisponibiliteMobileResponse(
                    date, getCreneauxDisponibles(medecin, date)));
        }
        return disponibilites;
    }

    private List<LocalDateTime> getCreneauxDisponibles(Medecin medecin, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            return List.of();
        }

        List<DisponibiliteMedecin> plages = disponibiliteRepository
                .findByMedecin_IdAndJourAndActifTrueOrderByHeureDebutAsc(
                        medecin.getId(), date.getDayOfWeek());

        List<LocalDateTime> creneaux = new ArrayList<>();
        List<StatutRendezVous> occupes = List.of(
                StatutRendezVous.EN_ATTENTE,
                StatutRendezVous.CONFIRME);

        for (DisponibiliteMedecin plage : plages) {
            LocalDateTime heure = date.atTime(plage.getHeureDebut());
            LocalDateTime finPlage = date.atTime(plage.getHeureFin());
            while (!heure.isAfter(finPlage.minusMinutes(30))) {
                if (heure.isAfter(LocalDateTime.now())
                        && !rendezVousRepository.existsByMedecin_IdAndDateHeureAndStatutIn(
                        medecin.getId(), heure, occupes)) {
                    creneaux.add(heure);
                }
                heure = heure.plusMinutes(30);
            }
        }
        return creneaux;
    }

    @Transactional
    public RendezVousMobileResponse creerRendezVous(
            String keycloakId,
            CreerRendezVousRequest request) {
        Patient patient = getPatient(keycloakId);
        Medecin medecin = medecinRepository.findByIdForUpdate(request.medecinId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Médecin introuvable."));
        if (!Boolean.TRUE.equals(medecin.getActif())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Le médecin sélectionné n’est pas actif.");
        }
        if (request.dateHeure() == null
                || request.dateHeure().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas réserver dans le passé.");
        }

        LocalDate date = request.dateHeure().toLocalDate();
        if (!getCreneauxDisponibles(medecin, date)
                .contains(request.dateHeure())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ce créneau n’est pas disponible.");
        }

        RendezVous rendezVous = new RendezVous();
        rendezVous.setPatient(patient);
        rendezVous.setMedecin(medecin);
        rendezVous.setDateHeure(request.dateHeure());
        rendezVous.setMotif(request.motif());
        rendezVous.setStatut(StatutRendezVous.EN_ATTENTE);

        rendezVous = rendezVousRepository.save(rendezVous);
        notificationService.notifierNouvelleDemande(rendezVous);
        return convertirRendezVous(rendezVous);
    }

    @Transactional(readOnly = true)
    public List<RendezVousMobileResponse> getMesRendezVous(String keycloakId) {
        Patient patient = getPatient(keycloakId);
        return rendezVousRepository.findByPatient_IdOrderByDateHeureDesc(patient.getId())
                .stream()
                .map(this::convertirRendezVous)
                .toList();
    }

    @Transactional(readOnly = true)
    public RendezVousMobileResponse getRendezVous(String keycloakId, UUID rendezVousId) {
        Patient patient = getPatient(keycloakId);
        RendezVous rendezVous = rendezVousRepository
                .findByIdAndPatient_Id(rendezVousId, patient.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));
        return convertirRendezVous(rendezVous);
    }

    @Transactional
    public RendezVousMobileResponse annuler(String keycloakId, UUID rendezVousId) {
        Patient patient = getPatient(keycloakId);
        RendezVous rendezVous = rendezVousRepository
                .findByIdAndPatient_Id(rendezVousId, patient.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));
        if (rendezVous.getDateHeure().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Un rendez-vous passé ne peut pas être annulé.");
        }
        if (rendezVous.getStatut() != StatutRendezVous.EN_ATTENTE
                && rendezVous.getStatut() != StatutRendezVous.CONFIRME) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ce rendez-vous ne peut plus être annulé.");
        }
        rendezVous.setStatut(StatutRendezVous.ANNULE);
        return convertirRendezVous(rendezVousRepository.save(rendezVous));
    }

    @Transactional(readOnly = true)
    public PatientMobileResponse getProfil(String keycloakId) {
        Patient patient = getPatient(keycloakId);
        return convertirPatient(patient);
    }

    private PatientMobileResponse convertirPatient(Patient patient) {
        return new PatientMobileResponse(
                patient.getId(),
                patient.getNom(),
                patient.getPrenom(),
                patient.getEmail(),
                patient.getTelephone());
    }

    private RendezVousMobileResponse convertirRendezVous(RendezVous rendezVous) {
        return new RendezVousMobileResponse(
                rendezVous.getId(),
                rendezVous.getDateHeure(),
                rendezVous.getMotif(),
                rendezVous.getStatut(),
                convertirMedecin(rendezVous.getMedecin()));
    }

    private MedecinMobileResponse convertirMedecin(Medecin medecin) {
        Adresse adresse = medecin.getAdresse();
        return new MedecinMobileResponse(
                medecin.getId(),
                medecin.getNom(),
                medecin.getPrenom(),
                medecin.getEmail(),
                medecin.getTelephone(),
                medecin.getSpecialite(),
                adresse == null ? null : adresse.getAdresseComplete(),
                adresse == null ? null : adresse.getGouvernorat(),
                adresse == null ? null : adresse.getDelegation(),
                adresse == null ? null : adresse.getLatitude(),
                adresse == null ? null : adresse.getLongitude());
    }
}
