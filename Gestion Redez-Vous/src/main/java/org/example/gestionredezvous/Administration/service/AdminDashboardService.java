package org.example.gestionredezvous.Administration.service;

import lombok.RequiredArgsConstructor;
import org.example.gestionredezvous.Administration.dto.AdminDashboardStatsResponse;
import org.example.gestionredezvous.Administration.dto.DashboardFiltersResponse;
import org.example.gestionredezvous.Administration.dto.MedecinDashboardOption;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM");

    private final RendezVousRepository rendezVousRepository;
    private final MedecinRepository medecinRepository;
    private final UtiisateurRepository utilisateurRepository;
    private final DemandeInscriptionMedecinRepository demandeRepository;

    @Transactional(readOnly = true)
    public DashboardFiltersResponse getFiltres() {
        List<Medecin> medecins = medecinRepository.findAll();
        List<String> specialites = medecins.stream()
                .map(Medecin::getSpecialite)
                .filter(specialite -> specialite != null && !specialite.isBlank())
                .distinct()
                .sorted()
                .toList();

        List<MedecinDashboardOption> optionsMedecins = medecins.stream()
                .sorted(Comparator.comparing(
                        medecin -> medecin.getNom() == null ? "" : medecin.getNom(),
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(medecin -> new MedecinDashboardOption(
                        medecin.getId(),
                        medecin.getPrenom() + " " + medecin.getNom(),
                        medecin.getSpecialite()
                ))
                .toList();

        return new DashboardFiltersResponse(specialites, optionsMedecins);
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getStatistiques(
            LocalDate startDate,
            LocalDate endDate,
            String specialite,
            UUID medecinId) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("La période sélectionnée est invalide.");
        }

        String specialiteFiltre = specialite == null || specialite.isBlank()
                ? null
                : specialite.trim();
        List<RendezVous> tousLesRendezVous = rendezVousRepository.findAll();
        List<RendezVous> rendezVous = tousLesRendezVous.stream()
                .filter(rdv -> dansPeriode(rdv, startDate, endDate))
                .filter(rdv -> correspondSpecialite(rdv, specialiteFiltre))
                .filter(rdv -> medecinId == null || rdv.getMedecin().getId().equals(medecinId))
                .toList();

        long total = rendezVous.size();
        Map<String, Long> statuts = new LinkedHashMap<>();
        statuts.put("Confirmés", compterStatut(rendezVous, StatutRendezVous.CONFIRME));
        statuts.put("En attente", compterStatut(rendezVous, StatutRendezVous.EN_ATTENTE));
        statuts.put("Annulés", compterStatut(rendezVous, StatutRendezVous.ANNULE));
        statuts.put("Terminés", compterStatut(rendezVous, StatutRendezVous.TERMINE));

        long nombreJours = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        LocalDate periodePrecedenteFin = startDate.minusDays(1);
        LocalDate periodePrecedenteDebut = periodePrecedenteFin.minusDays(nombreJours - 1);
        long totalPrecedent = tousLesRendezVous.stream()
                .filter(rdv -> dansPeriode(rdv, periodePrecedenteDebut, periodePrecedenteFin))
                .filter(rdv -> correspondSpecialite(rdv, specialiteFiltre))
                .filter(rdv -> medecinId == null || rdv.getMedecin().getId().equals(medecinId))
                .count();

        double evolution = totalPrecedent == 0
                ? (total == 0 ? 0 : 100)
                : ((double) (total - totalPrecedent) / totalPrecedent) * 100;

        List<Medecin> medecinsFiltres = medecinRepository.findAll().stream()
                .filter(medecin -> correspondSpecialite(medecin.getSpecialite(), specialiteFiltre))
                .filter(medecin -> medecinId == null || medecin.getId().equals(medecinId))
                .toList();
        long medecinsActifs = medecinsFiltres.stream()
                .filter(medecin -> !Boolean.FALSE.equals(medecin.getActif()))
                .count();
        long medecinsEnAttente = demandeRepository.findAll().stream()
                .filter(demande -> demande.getStatut() == StatutInscription.EN_ATTENTE)
                .filter(demande -> demande.getDateSoumission() != null
                        && !demande.getDateSoumission().toLocalDate().isBefore(startDate)
                        && !demande.getDateSoumission().toLocalDate().isAfter(endDate))
                .filter(demande -> correspondSpecialite(demande.getSpecialite(), specialiteFiltre))
                .filter(demande -> medecinId == null
                        || demande.getMedcien().getId().equals(medecinId))
                .count();
        long patientsInscrits = utilisateurRepository.findAll().stream()
                .filter(Patient.class::isInstance)
                .count();

        double tauxAnnulation = taux(compterStatut(rendezVous, StatutRendezVous.ANNULE), total);
        double tauxTermines = taux(compterStatut(rendezVous, StatutRendezVous.TERMINE), total);

        return new AdminDashboardStatsResponse(
                total,
                evolution,
                medecinsActifs,
                medecinsEnAttente,
                patientsInscrits,
                tauxAnnulation,
                tauxTermines,
                getEvolution(rendezVous, startDate, endDate),
                getNombreParJour(rendezVous, startDate, endDate),
                statuts,
                getTopMedecins(rendezVous)
        );
    }

    private boolean dansPeriode(RendezVous rendezVous, LocalDate debut, LocalDate fin) {
        LocalDate date = rendezVous.getDateHeure().toLocalDate();
        return !date.isBefore(debut) && !date.isAfter(fin);
    }

    private boolean correspondSpecialite(RendezVous rendezVous, String specialite) {
        return correspondSpecialite(rendezVous.getMedecin().getSpecialite(), specialite);
    }

    private boolean correspondSpecialite(String valeur, String specialite) {
        return specialite == null || specialite.equalsIgnoreCase(valeur);
    }

    private long compterStatut(List<RendezVous> rendezVous, StatutRendezVous statut) {
        return rendezVous.stream().filter(rdv -> rdv.getStatut() == statut).count();
    }

    private double taux(long nombre, long total) {
        return total == 0 ? 0 : ((double) nombre / total) * 100;
    }

    private List<String> getEvolution(List<RendezVous> rendezVous, LocalDate debut, LocalDate fin) {
        Map<LocalDate, Long> comptes = getComptesParPeriode(rendezVous, debut, fin);
        boolean parSemaine = ChronoUnit.DAYS.between(debut, fin) + 1 > 31;
        return new ArrayList<>(comptes.keySet()).stream()
                .map(date -> parSemaine
                        ? "Sem. " + date.format(DATE_FORMAT)
                        : date.format(DATE_FORMAT))
                .toList();
    }

    private List<Long> getNombreParJour(List<RendezVous> rendezVous, LocalDate debut, LocalDate fin) {
        return new ArrayList<>(getComptesParPeriode(rendezVous, debut, fin).values());
    }

    private Map<LocalDate, Long> getComptesParPeriode(
            List<RendezVous> rendezVous,
            LocalDate debut,
            LocalDate fin) {
        long nombreJours = ChronoUnit.DAYS.between(debut, fin) + 1;
        boolean parSemaine = nombreJours > 31;
        Map<LocalDate, Long> comptes = new LinkedHashMap<>();

        for (LocalDate date = debut; !date.isAfter(fin); date = date.plusDays(1)) {
            LocalDate cle = parSemaine
                    ? date.with(DayOfWeek.MONDAY)
                    : date;
            comptes.putIfAbsent(cle, 0L);
        }

        rendezVous.stream()
                .collect(Collectors.groupingBy(
                        rdv -> parSemaine
                                ? rdv.getDateHeure().toLocalDate().with(DayOfWeek.MONDAY)
                                : rdv.getDateHeure().toLocalDate(),
                        Collectors.counting()
                ))
                .forEach(comptes::put);

        return comptes;
    }

    private Map<String, Long> getTopMedecins(List<RendezVous> rendezVous) {
        return rendezVous.stream()
                .collect(Collectors.groupingBy(
                        rdv -> rdv.getMedecin().getPrenom() + " " + rdv.getMedecin().getNom(),
                        Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (premier, second) -> premier,
                        LinkedHashMap::new
                ));
    }

}
