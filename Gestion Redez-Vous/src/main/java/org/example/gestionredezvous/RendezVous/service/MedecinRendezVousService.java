package org.example.gestionredezvous.RendezVous.service;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.RendezVous.dto.MedecinDashboardStatsResponse;
import org.example.gestionredezvous.RendezVous.dto.RendezVousMedecinResponse;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class MedecinRendezVousService {

    private final RendezVousRepository rendezVousRepository;
    private final MedecinRepository medecinRepository;
    private final NotificationService notificationService;

    public MedecinRendezVousService(
            RendezVousRepository rendezVousRepository,
            MedecinRepository medecinRepository,
            NotificationService notificationService) {
        this.rendezVousRepository = rendezVousRepository;
        this.medecinRepository = medecinRepository;
        this.notificationService = notificationService;
    }

    private Medecin getMedecin(String keycloakId) {
        return medecinRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Compte médecin introuvable."));
    }

    @Transactional(readOnly = true)
    public List<RendezVousMedecinResponse> getMesRendezVous(String keycloakId) {
        Medecin medecin = getMedecin(keycloakId);
        return rendezVousRepository.findByMedecin_IdOrderByDateHeureDesc(medecin.getId())
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RendezVousMedecinResponse> getDemandesEnAttente(String keycloakId) {
        Medecin medecin = getMedecin(keycloakId);
        return rendezVousRepository
                .findByMedecin_IdAndStatutOrderByDateHeureAsc(
                        medecin.getId(), StatutRendezVous.EN_ATTENTE)
                .stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public MedecinDashboardStatsResponse getStatistiques(String keycloakId) {
        Medecin medecin = getMedecin(keycloakId);
        List<RendezVous> rendezVous = rendezVousRepository
                .findByMedecin_IdOrderByDateHeureDesc(medecin.getId());
        LocalDate aujourdHui = LocalDate.now();
        LocalDate debut = aujourdHui.minusDays(29);

        long enAttente = compter(rendezVous, StatutRendezVous.EN_ATTENTE);
        long confirmes = compter(rendezVous, StatutRendezVous.CONFIRME);
        long termines = compter(rendezVous, StatutRendezVous.TERMINE);
        long annules = compter(rendezVous, StatutRendezVous.ANNULE);
        long duJour = rendezVous.stream()
                .filter(rdv -> rdv.getDateHeure().toLocalDate().equals(aujourdHui))
                .count();
        long patientsSuivis = rendezVous.stream()
                .map(rdv -> rdv.getPatient().getId())
                .distinct()
                .count();

        Map<LocalDate, Long> comptes = new LinkedHashMap<>();
        for (LocalDate date = debut; !date.isAfter(aujourdHui); date = date.plusDays(1)) {
            comptes.put(date, 0L);
        }
        rendezVous.stream()
                .filter(rdv -> !rdv.getDateHeure().toLocalDate().isBefore(debut))
                .collect(Collectors.groupingBy(
                        rdv -> rdv.getDateHeure().toLocalDate(),
                        Collectors.counting()))
                .forEach(comptes::put);

        Map<String, Long> statuts = new LinkedHashMap<>();
        statuts.put("En attente", enAttente);
        statuts.put("Confirmés", confirmes);
        statuts.put("Terminés", termines);
        statuts.put("Annulés", annules);

        Map<String, Long> consultations = new LinkedHashMap<>();
        consultations.put("Consultations terminées", termines);
        consultations.put("Consultations à venir", enAttente + confirmes);
        consultations.put("Consultations annulées", annules);

        List<RendezVousMedecinResponse> prochains = rendezVous.stream()
                .filter(rdv -> rdv.getDateHeure().isAfter(LocalDateTime.now()))
                .filter(rdv -> rdv.getStatut() == StatutRendezVous.CONFIRME
                        || rdv.getStatut() == StatutRendezVous.EN_ATTENTE)
                .sorted((a, b) -> a.getDateHeure().compareTo(b.getDateHeure()))
                .limit(5)
                .map(this::convertir)
                .toList();

        List<RendezVousMedecinResponse> derniers = rendezVous.stream()
                .limit(5)
                .map(this::convertir)
                .toList();

        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM");
        return new MedecinDashboardStatsResponse(
                rendezVous.size(),
                enAttente,
                confirmes,
                termines,
                annules,
                duJour,
                patientsSuivis,
                comptes.keySet().stream().map(date -> date.format(format)).toList(),
                comptes.values().stream().toList(),
                statuts,
                consultations,
                prochains,
                derniers);
    }

    @Transactional
    public RendezVousMedecinResponse confirmer(String keycloakId, UUID rendezVousId) {
        return changerStatut(keycloakId, rendezVousId,
                StatutRendezVous.EN_ATTENTE, StatutRendezVous.CONFIRME);
    }

    @Transactional
    public RendezVousMedecinResponse refuser(String keycloakId, UUID rendezVousId) {
        return changerStatut(keycloakId, rendezVousId,
                StatutRendezVous.EN_ATTENTE, StatutRendezVous.ANNULE);
    }

    @Transactional
    public RendezVousMedecinResponse terminer(String keycloakId, UUID rendezVousId) {
        return changerStatut(keycloakId, rendezVousId,
                StatutRendezVous.CONFIRME, StatutRendezVous.TERMINE);
    }

    private RendezVousMedecinResponse changerStatut(
            String keycloakId,
            UUID rendezVousId,
            StatutRendezVous statutAttendu,
            StatutRendezVous nouveauStatut) {
        Medecin medecin = getMedecin(keycloakId);
        RendezVous rendezVous = rendezVousRepository.findById(rendezVousId)
                .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable."));

        if (!rendezVous.getMedecin().getId().equals(medecin.getId())) {
            throw new IllegalArgumentException(
                    "Ce rendez-vous ne vous appartient pas.");
        }
        if (rendezVous.getStatut() != statutAttendu) {
            throw new IllegalStateException(
                    "Cette transition de statut n’est pas autorisée.");
        }

        rendezVous.setStatut(nouveauStatut);
        rendezVous = rendezVousRepository.save(rendezVous);
        if (nouveauStatut == StatutRendezVous.CONFIRME) {
            notificationService.notifierConfirmation(rendezVous);
        }
        return convertir(rendezVous);
    }

    private long compter(List<RendezVous> rendezVous, StatutRendezVous statut) {
        return rendezVous.stream()
                .filter(rdv -> rdv.getStatut() == statut)
                .count();
    }

    private RendezVousMedecinResponse convertir(RendezVous rendezVous) {
        return new RendezVousMedecinResponse(
                rendezVous.getId(),
                rendezVous.getDateHeure(),
                rendezVous.getPatient().getNom(),
                rendezVous.getPatient().getPrenom(),
                rendezVous.getMotif(),
                rendezVous.getStatut());
    }
}
