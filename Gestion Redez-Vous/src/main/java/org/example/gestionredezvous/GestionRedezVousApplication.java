package org.example.gestionredezvous;

import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.entite.Utilisateur;
import org.example.gestionredezvous.Authentification.repositorys.UtiisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;

@SpringBootApplication
public class GestionRedezVousApplication {

    public static void main(String[] args) {
        SpringApplication.run(GestionRedezVousApplication.class, args);
    }

    @Bean
    CommandLineRunner initData(UtiisateurRepository utilisateurRepository) {
        return args -> {
            if (utilisateurRepository.count() == 0) {

                Medecin m1 = new Medecin();
                m1.setNom("Ben Salah");
                m1.setPrenom("Mohamed");
                m1.setEmail("mohamed.bensalah@example.com");
                m1.setTelephone("20111222");
                m1.setDateNaissance(LocalDate.of(1980, 3, 10));
                m1.setIdentifiantKeycloak("kc-medecin-001");
                m1.setNumeroOrdre("ORD-9876");
                m1.setSpecialite("Cardiologie");

                Medecin m2 = new Medecin();
                m2.setNom("Ghrab");
                m2.setPrenom("Leila");
                m2.setEmail("leila.ghrab@example.com");
                m2.setTelephone("55333444");
                m2.setDateNaissance(LocalDate.of(1985, 7, 22));
                m2.setIdentifiantKeycloak("kc-medecin-002");
                m2.setNumeroOrdre("ORD-5432");
                m2.setSpecialite("Pediatrie");

                utilisateurRepository.save(m1);
                utilisateurRepository.save(m2);

                System.out.println("✅ Fake Data pour Medecin insérée avec succès !");
            }
        };
    }
}