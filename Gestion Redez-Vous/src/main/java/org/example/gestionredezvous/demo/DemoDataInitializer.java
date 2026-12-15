package org.example.gestionredezvous.demo;

import org.example.gestionredezvous.Authentification.entite.Administrateur;
import org.example.gestionredezvous.Authentification.entite.Adresse;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Patient;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.example.gestionredezvous.Authentification.service.KeycloakAdminService;
import org.example.gestionredezvous.RendezVous.entite.RendezVous;
import org.example.gestionredezvous.RendezVous.entite.DisponibiliteMedecin;
import org.example.gestionredezvous.RendezVous.enumeration.StatutRendezVous;
import org.example.gestionredezvous.RendezVous.repositorys.DisponibiliteMedecinRepository;
import org.example.gestionredezvous.RendezVous.repositorys.RendezVousRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private final UtiisateurRepository utilisateurRepository;
    private final RendezVousRepository rendezVousRepository;
    private final DisponibiliteMedecinRepository disponibiliteRepository;
    private final KeycloakAdminService keycloakAdminService;
    private final String motDePasseDemo;

    public DemoDataInitializer(
            UtiisateurRepository utilisateurRepository,
            RendezVousRepository rendezVousRepository,
            DisponibiliteMedecinRepository disponibiliteRepository,
            KeycloakAdminService keycloakAdminService,
            @Value("${app.demo-data.password}") String motDePasseDemo) {
        this.utilisateurRepository = utilisateurRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.disponibiliteRepository = disponibiliteRepository;
        this.keycloakAdminService = keycloakAdminService;
        this.motDePasseDemo = motDePasseDemo;
    }

    @Override
    public void run(String... args) {
        List<Medecin> medecins = List.of(
                obtenirMedecin("demo.medecin1@example.com", "Mohamed", "Ben Salah",
                        "Cardiologie", "DEMO-MED-001", true),
                obtenirMedecin("demo.medecin2@example.com", "Leila", "Ghrab",
                        "Pediatrie", "DEMO-MED-002", true),
                obtenirMedecin("demo.medecin3@example.com", "Sami", "Trabelsi",
                        "Dermatologie", "DEMO-MED-003", true),
                obtenirMedecin("demo.medecin4@example.com", "Youssef", "Kacem",
                        "Médecine générale", "DEMO-MED-004", true),
                obtenirMedecin("demo.medecin5@example.com", "Mariem", "Jebali",
                        "Gynécologie", "DEMO-MED-005", true),
                obtenirMedecin("demo.medecin6@example.com", "Amine", "Saidi",
                        "Ophtalmologie", "DEMO-MED-006", true)
        );
        List<Patient> patients = List.of(
                obtenirPatient("demo.patient1@example.com", "Amira", "Mansour"),
                obtenirPatient("demo.patient2@example.com", "Yassine", "Khaldi"),
                obtenirPatient("demo.patient3@example.com", "Nour", "Ben Ali"),
                obtenirPatient("demo.patient4@example.com", "Adam", "Jaziri"),
                obtenirPatient("demo.patient5@example.com", "Sarra", "Haddad"),
                obtenirPatient("demo.patient6@example.com", "Malek", "Trabelsi"),
                obtenirPatient("demo.patient7@example.com", "Rania", "Gharbi"),
                obtenirPatient("demo.patient8@example.com", "Fares", "Bouzid"),
                obtenirPatient("demo.patient9@example.com", "Ines", "Hamdi"),
                obtenirPatient("demo.patient10@example.com", "Omar", "Ayari"),
                obtenirPatient("demo.patient11@example.com", "Salma", "Ben Amor"),
                obtenirPatient("demo.patient12@example.com", "Karim", "Sassi"),
                obtenirPatient("demo.patient13@example.com", "Lina", "Mabrouk"),
                obtenirPatient("demo.patient14@example.com", "Hatem", "Brahmi"),
                obtenirPatient("demo.patient15@example.com", "Meriem", "Chaabane")
        );
        obtenirAdministrateur();

        ajouterRendezVousDemo(medecins, patients);
        ajouterDisponibilitesDemo(medecins);
    }

    private Medecin obtenirMedecin(
            String email,
            String prenom,
            String nom,
            String specialite,
            String numeroOrdre,
            boolean actif) {
        String keycloakId = keycloakAdminService.preparerCompteDemo(
                email, nom, prenom, "20000000", motDePasseDemo, "MEDECIN", actif);
        Utilisateur existant = utilisateurRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existant instanceof Medecin medecin) {
            medecin.setKeycloakId(keycloakId);
            medecin.setActif(actif);
            if (medecin.getAdresse() == null) {
                medecin.setAdresse(creerAdresseDemo());
            }
            return utilisateurRepository.save(medecin);
        }
        if (existant != null) {
            throw new IllegalStateException("Le compte de démonstration utilise un type utilisateur inattendu.");
        }

        Medecin medecin = new Medecin();
        medecin.setEmail(email);
        medecin.setPrenom(prenom);
        medecin.setNom(nom);
        medecin.setTelephone("20000000");
        medecin.setSpecialite(specialite);
        medecin.setNumeroOrdre(numeroOrdre);
        medecin.setKeycloakId(keycloakId);
        medecin.setActif(actif);
        medecin.setAdresse(creerAdresseDemo());
        return utilisateurRepository.save(medecin);
    }

    private Adresse creerAdresseDemo() {
        Adresse adresse = new Adresse();
        adresse.setAdresseComplete("Adresse de démonstration");
        adresse.setGouvernorat("Tunis");
        adresse.setDelegation("Tunis");
        return adresse;
    }

    private Patient obtenirPatient(String email, String prenom, String nom) {
        String keycloakId = keycloakAdminService.preparerCompteDemo(
                email, nom, prenom, "21000000", motDePasseDemo, "PATIENT", true);
        Utilisateur existant = utilisateurRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existant instanceof Patient patient) {
            patient.setKeycloakId(keycloakId);
            patient.setActif(true);
            return utilisateurRepository.save(patient);
        }
        if (existant != null) {
            throw new IllegalStateException("Le compte de démonstration utilise un type utilisateur inattendu.");
        }

        Patient patient = new Patient();
        patient.setEmail(email);
        patient.setPrenom(prenom);
        patient.setNom(nom);
        patient.setTelephone("21000000");
        patient.setKeycloakId(keycloakId);
        patient.setActif(true);
        return utilisateurRepository.save(patient);
    }

    private Administrateur obtenirAdministrateur() {
        String email = "demo.admin@example.com";
        String keycloakId = keycloakAdminService.preparerCompteDemo(
                email, "Administrateur", "Demo", "22000000", motDePasseDemo, "ADMIN", true);
        Utilisateur existant = utilisateurRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existant instanceof Administrateur administrateur) {
            administrateur.setKeycloakId(keycloakId);
            administrateur.setActif(true);
            return utilisateurRepository.save(administrateur);
        }
        if (existant != null) {
            throw new IllegalStateException("Le compte de démonstration utilise un type utilisateur inattendu.");
        }

        Administrateur administrateur = new Administrateur();
        administrateur.setEmail(email);
        administrateur.setPrenom("Demo");
        administrateur.setNom("Administrateur");
        administrateur.setTelephone("22000000");
        administrateur.setKeycloakId(keycloakId);
        administrateur.setActif(true);
        return utilisateurRepository.save(administrateur);
    }

    private void ajouterRendezVousDemo(List<Medecin> medecins, List<Patient> patients) {
        int[] joursPeriodePrecedente = {32, 35, 39, 43, 47, 51, 56};
        for (int i = 0; i < joursPeriodePrecedente.length; i++) {
            creerRendezVous(
                    medecins.get(i % medecins.size()),
                    patients.get(i % patients.size()),
                    joursPeriodePrecedente[i],
                    i
            );
        }

        int[] joursPeriodeActuelle = {
                1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 14,
                15, 16, 17, 18, 19, 21, 22, 23, 24, 25, 27, 29
        };
        for (int i = 0; i < joursPeriodeActuelle.length; i++) {
            creerRendezVous(
                    medecins.get(i % medecins.size()),
                    patients.get((i + 1) % patients.size()),
                    joursPeriodeActuelle[i],
                    i + joursPeriodePrecedente.length
            );
        }
    }

    private void creerRendezVous(Medecin medecin, Patient patient, int joursAvant, int index) {
        LocalDateTime dateHeure = LocalDateTime.of(
                LocalDate.now().minusDays(joursAvant),
                LocalTime.of(9 + index % 8, 0)
        );
        if (rendezVousRepository.existsByDateHeureAndMedecin_Id(dateHeure, medecin.getId())) {
            return;
        }

        StatutRendezVous[] statuts = StatutRendezVous.values();
        RendezVous rendezVous = new RendezVous();
        rendezVous.setMedecin(medecin);
        rendezVous.setPatient(patient);
        rendezVous.setDateHeure(dateHeure);
        rendezVous.setStatut(statuts[index % statuts.length]);
        rendezVousRepository.save(rendezVous);
    }

    private void ajouterDisponibilitesDemo(List<Medecin> medecins) {
        for (Medecin medecin : medecins) {
            for (DayOfWeek jour : List.of(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY)) {
                if (!disponibiliteRepository.existsByMedecin_IdAndJourAndHeureDebutAndHeureFin(
                        medecin.getId(),
                        jour,
                        LocalTime.of(9, 0),
                        LocalTime.of(17, 0))) {
                    DisponibiliteMedecin disponibilite = new DisponibiliteMedecin();
                    disponibilite.setMedecin(medecin);
                    disponibilite.setJour(jour);
                    disponibilite.setHeureDebut(LocalTime.of(9, 0));
                    disponibilite.setHeureFin(LocalTime.of(17, 0));
                    disponibilite.setActif(true);
                    disponibiliteRepository.save(disponibilite);
                }
            }
        }
    }

}
