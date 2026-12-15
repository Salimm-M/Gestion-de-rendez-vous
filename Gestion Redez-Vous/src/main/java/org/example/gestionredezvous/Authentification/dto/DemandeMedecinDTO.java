
package org.example.gestionredezvous.Authentification.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class DemandeMedecinDTO {

    private UUID id;
    private String numeroOrdre;
    private String specialite;
    private String statut;
    private LocalDateTime dateSoumission;
    private MedecinDTO utilisateur;

    public DemandeMedecinDTO() {
    }

    public DemandeMedecinDTO(UUID id, String numeroOrdre,
                             String specialite, String statut,
                             LocalDateTime dateSoumission,
                             MedecinDTO utilisateur) {
        this.id = id;
        this.numeroOrdre = numeroOrdre;
        this.specialite = specialite;
        this.statut = statut;
        this.dateSoumission = dateSoumission;
        this.utilisateur = utilisateur;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getNumeroOrdre() {
        return numeroOrdre;
    }

    public void setNumeroOrdre(String numeroOrdre) {
        this.numeroOrdre = numeroOrdre;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateSoumission() {
        return dateSoumission;
    }

    public void setDateSoumission(LocalDateTime dateSoumission) {
        this.dateSoumission = dateSoumission;
    }

    public MedecinDTO getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(MedecinDTO utilisateur) {
        this.utilisateur = utilisateur;
    }

    public static class MedecinDTO {

        private String nom;
        private String prenom;
        private String email;
        private String telephone;
        private String gouvernorat;
        private String delegation;

        public MedecinDTO() {
        }

        public MedecinDTO(String nom, String prenom, String email,
                          String telephone, String gouvernorat,
                          String delegation) {
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.telephone = telephone;
            this.gouvernorat = gouvernorat;
            this.delegation = delegation;
        }

        public String getNom() {
            return nom;
        }

        public void setNom(String nom) {
            this.nom = nom;
        }

        public String getPrenom() {
            return prenom;
        }

        public void setPrenom(String prenom) {
            this.prenom = prenom;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getTelephone() {
            return telephone;
        }

        public void setTelephone(String telephone) {
            this.telephone = telephone;
        }

        public String getGouvernorat() {
            return gouvernorat;
        }

        public void setGouvernorat(String gouvernorat) {
            this.gouvernorat = gouvernorat;
        }

        public String getDelegation() {
            return delegation;
        }

        public void setDelegation(String delegation) {
            this.delegation = delegation;
        }
    }
}
