package org.example.gestionredezvous.Administration.tools;

import dev.langchain4j.agent.tool.Tool;
import lombok.AllArgsConstructor;
import org.example.gestionredezvous.Administration.dto.DemandeMedecinChatResponse;
import org.example.gestionredezvous.Administration.dto.DemandesMedecinsChatResponse;
import org.example.gestionredezvous.Administration.dto.RendezVousChatResponse;
import org.example.gestionredezvous.Administration.dto.StatistiquesAdminChatResponse;
import org.example.gestionredezvous.Administration.dto.UtilisateurChatResponse;
import org.example.gestionredezvous.Administration.dto.UtilisateursChatResponse;
import org.example.gestionredezvous.Administration.service.AdminDashboardService;
import org.example.gestionredezvous.Authentification.dto.UtilisateurResponse;
import org.example.gestionredezvous.Authentification.entite.DemandeInscriptionMedecin;
import org.example.gestionredezvous.Authentification.enumeration.StatutInscription;
import org.example.gestionredezvous.Authentification.repositorys.DemandeInscriptionMedecinRepository;
import org.example.gestionredezvous.Authentification.service.UtilisateurService;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@AllArgsConstructor
public class UserTools {
    private final UtilisateurService utilisateurService;
    private final DemandeInscriptionMedecinRepository demandeRepository;
    private final AdminDashboardService dashboardService;
    private final RendezVousRepository rendezVousRepository;

    @Tool("À utiliser uniquement si l'administrateur demande la liste des utilisateurs. Renvoie leurs noms, types de compte et statuts, sans email ni identifiant.")
    public UtilisateursChatResponse listerUtilisateurs() {
        return convertirUtilisateurs(utilisateurService.getUtilisateurs());
    }

    @Tool("Recherche des utilisateurs par nom ou prénom. N’utilise cet outil que si l’administrateur demande une recherche. Les emails et identifiants ne sont jamais renvoyés.")
    public UtilisateursChatResponse rechercherUtilisateurs(String recherche) {
        if (recherche == null || recherche.isBlank()) {
            return new UtilisateursChatResponse(0, List.of());
        }
        String terme = recherche.trim().toLowerCase();
        List<UtilisateurResponse> correspondances = utilisateurService.getUtilisateurs().stream()
                .filter(utilisateur -> (valeur(utilisateur.getNom()) + " "
                        + valeur(utilisateur.getPrenom())).toLowerCase().contains(terme)
                        || (valeur(utilisateur.getPrenom()) + " "
                        + valeur(utilisateur.getNom())).toLowerCase().contains(terme))
                .toList();
        return convertirUtilisateurs(correspondances);
    }

    @Tool("À utiliser uniquement si l’administrateur demande explicitement l’email d’un utilisateur précis. Recherche par nom complet. Ne retourne pas d’email si plusieurs personnes correspondent.")
    public String obtenirEmailUtilisateur(String nomCompletRecherche) {
        if (nomCompletRecherche == null || nomCompletRecherche.isBlank()) {
            return "Précisez le nom complet de l’utilisateur.";
        }

        String terme = nomCompletRecherche.trim().toLowerCase();
        List<UtilisateurResponse> correspondances = utilisateurService.getUtilisateurs().stream()
                .filter(utilisateur -> nomComplet(
                        utilisateur.getPrenom(), utilisateur.getNom()
                ).toLowerCase().equals(terme))
                .toList();

        if (correspondances.isEmpty()) {
            return "Aucun utilisateur ne correspond à ce nom.";
        }
        if (correspondances.size() > 1) {
            return "Plusieurs utilisateurs portent ce nom. Précisez le type de compte.";
        }

        UtilisateurResponse utilisateur = correspondances.get(0);
        return "Email de " + nomComplet(utilisateur.getPrenom(), utilisateur.getNom())
                + " : " + utilisateur.getEmail();
    }

    @Tool("Lecture seule : nom, spécialité et date de soumission.")
    @Transactional(readOnly = true)
    public DemandesMedecinsChatResponse listerDemandesMedecinsEnAttente() {
        List<DemandeInscriptionMedecin> demandesEnAttente = demandeRepository
                .findByStatutOrderByDateSoumissionDesc(StatutInscription.EN_ATTENTE);
        List<DemandeMedecinChatResponse> demandes = demandesEnAttente
                .stream()
                .limit(20)
                .map(this::convertirDemande)
                .toList();
        return new DemandesMedecinsChatResponse(demandesEnAttente.size(), demandes);
    }

    @Tool("Lecture seule. Donne les statistiques détaillées du dashboard sur les 30 derniers jours : total, évolution, répartition par statut, évolution par jour, top médecins et indicateurs des comptes. N’invente pas de chiffres.")
    @Transactional(readOnly = true)
    public StatistiquesAdminChatResponse obtenirStatistiquesAdmin() {
        LocalDate fin = LocalDate.now();
        var stats = dashboardService.getStatistiques(fin.minusDays(29), fin, null, null);
        return new StatistiquesAdminChatResponse(
                stats.getTotalRendezVous(),
                stats.getEvolutionPourcentage(),
                stats.getMedecinsActifs(),
                stats.getMedecinsEnAttente(),
                stats.getPatientsInscrits(),
                stats.getTauxAnnulation(),
                stats.getTauxRendezVousTermines(),
                stats.getRendezVousParStatut(),
                stats.getEvolutionLabels(),
                stats.getEvolutionRendezVous(),
                stats.getTopMedecins()
        );
    }

    @Tool("Lecture seule : liste les rendez-vous d’une période. Les deux dates doivent être au format AAAA-MM-JJ, la période ne doit pas dépasser 31 jours si il n'a pas une date exacte donne tous les date. Retourne au maximum 20 rendez-vous avec date, patient, médecin, spécialité et statut, sans identifiants ni coordonnées.")
    @Transactional(readOnly = true)
    public List<RendezVousChatResponse> listerRendezVous(String dateDebut, String dateFin) {
        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException("Les deux dates sont nécessaires.");
        }

        LocalDate debut;
        LocalDate fin;
        try {
            debut = LocalDate.parse(dateDebut);
            fin = LocalDate.parse(dateFin);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Les dates doivent être au format AAAA-MM-JJ.");
        }

        if (fin.isBefore(debut) || ChronoUnit.DAYS.between(debut, fin) > 30) {
            throw new IllegalArgumentException("La période doit être comprise entre 1 et 31 jours.");
        }

        List<RendezVous> rendezVous = rendezVousRepository
                .findTop21ByDateHeureBetweenOrderByDateHeureAsc(
                        debut.atStartOfDay(),
                        fin.atTime(LocalTime.MAX));

        return rendezVous.stream()
                .limit(20)
                .map(this::convertirRendezVous)
                .toList();
    }

    private RendezVousChatResponse convertirRendezVous(RendezVous rendezVous) {
        return new RendezVousChatResponse(
                rendezVous.getDateHeure(),
                nomComplet(rendezVous.getPatient().getPrenom(), rendezVous.getPatient().getNom()),
                nomComplet(rendezVous.getMedecin().getPrenom(), rendezVous.getMedecin().getNom()),
                rendezVous.getMedecin().getSpecialite(),
                switch (rendezVous.getStatut()) {
                    case CONFIRME -> "Confirmé";
                    case EN_ATTENTE -> "En attente";
                    case ANNULE -> "Annulé";
                    case TERMINE -> "Terminé";
                }
        );
    }

    private DemandeMedecinChatResponse convertirDemande(DemandeInscriptionMedecin demande) {
        return new DemandeMedecinChatResponse(
                nomComplet(demande.getMedcien().getPrenom(), demande.getMedcien().getNom()),
                demande.getSpecialite(),
                demande.getDateSoumission()
        );
    }

    private UtilisateursChatResponse convertirUtilisateurs(List<UtilisateurResponse> utilisateurs) {
        return new UtilisateursChatResponse(
                utilisateurs.size(),
                utilisateurs.stream().limit(20)
                        .map(utilisateur -> new UtilisateurChatResponse(
                                nomComplet(utilisateur.getPrenom(), utilisateur.getNom()),
                                utilisateur.getTypeUtilisateur(),
                                utilisateur.isActif() ? "Actif" : "Inactif"
                        ))
                        .toList()
        );
    }

    private String nomComplet(String prenom, String nom) {
        return (valeur(prenom) + " " + valeur(nom)).trim();
    }

    private String valeur(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
