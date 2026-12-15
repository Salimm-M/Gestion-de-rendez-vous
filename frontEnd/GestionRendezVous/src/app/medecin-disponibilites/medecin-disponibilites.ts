import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  DisponibiliteMedecin,
  MedecinRendezVousService
} from '../services/medecin-rendez-vous-service';

interface JourPlanning {
  code: string;
  nom: string;
}

@Component({
  selector: 'app-medecin-disponibilites',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './medecin-disponibilites.html',
  styleUrl: './medecin-disponibilites.css'
})
export class MedecinDisponibilitesComponent implements OnInit {
  readonly jours: JourPlanning[] = [
    { code: 'MONDAY', nom: 'Lundi' },
    { code: 'TUESDAY', nom: 'Mardi' },
    { code: 'WEDNESDAY', nom: 'Mercredi' },
    { code: 'THURSDAY', nom: 'Jeudi' },
    { code: 'FRIDAY', nom: 'Vendredi' },
    { code: 'SATURDAY', nom: 'Samedi' },
    { code: 'SUNDAY', nom: 'Dimanche' }
  ];

  creneaux: Record<string, string[]> = {};
  nouvelleHeure: Record<string, string> = {};
  chargement = false;
  enregistrement = false;
  erreur = '';
  succes = '';

  constructor(
    private service: MedecinRendezVousService,
    private cdr: ChangeDetectorRef
  ) {
    for (const jour of this.jours) {
      this.creneaux[jour.code] = [];
      this.nouvelleHeure[jour.code] = '09:00';
    }
  }

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = '';
    this.service.getDisponibilites().subscribe({
      next: disponibilites => {
        for (const jour of this.jours) {
          this.creneaux[jour.code] = [];
        }
        for (const disponibilite of disponibilites) {
          if (!disponibilite.actif || !this.creneaux[disponibilite.jour]) continue;
          const debut = this.minutes(disponibilite.heureDebut);
          const fin = this.minutes(disponibilite.heureFin);
          for (let heure = debut; heure + 30 <= fin; heure += 30) {
            this.creneaux[disponibilite.jour].push(this.formatHeure(heure));
          }

        }
        for (const jour of this.jours) {
          this.creneaux[jour.code] = [...new Set(this.creneaux[jour.code])].sort();
        }
        this.chargement = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.erreur = this.messageErreur(error, 'Impossible de charger vos créneaux.');
        this.chargement = false;
        this.cdr.detectChanges();
      }
    });
  }

  ajouterCreneau(jour: string): void {
    const heure = this.nouvelleHeure[jour];
    if (!heure) {
      this.erreur = 'Choisissez une heure pour ajouter un créneau.';
      return;
    }

    const debut = this.minutes(heure);
    const chevauche = this.creneaux[jour].some(heureExistante => {
      const existant = this.minutes(heureExistante);
      return debut < existant + 30 && debut + 30 > existant;
    });
    if (debut + 30 >= 24 * 60 || chevauche) {
      this.erreur = 'Ce créneau chevauche un autre créneau ou dépasse minuit.';
      return;
    }

    this.creneaux[jour] = [...this.creneaux[jour], heure].sort();
    this.erreur = '';
    this.succes = '';
  }

  retirerCreneau(jour: string, heure: string): void {
    this.creneaux[jour] = this.creneaux[jour].filter(item => item !== heure);
    this.succes = '';
  }

  heureFin(heure: string): string {
    return this.formatHeure(this.minutes(heure) + 30);
  }

  enregistrer(): void {
    const disponibilites: DisponibiliteMedecin[] = [];
    for (const jour of this.jours) {
      for (const heure of this.creneaux[jour.code]) {
        disponibilites.push({
          jour: jour.code,
          heureDebut: `${heure}:00`,
          heureFin: `${this.heureFin(heure)}:00`,
          actif: true
        });
      }
    }

    const confirmation = disponibilites.length
      ? 'Enregistrer ces créneaux pour votre planning hebdomadaire ?'
      : 'Supprimer tous vos créneaux hebdomadaires ?';
    if (!window.confirm(confirmation)) {
      return;
    }

    this.enregistrement = true;
    this.erreur = '';
    this.succes = '';
    this.service.enregistrerDisponibilites(disponibilites).subscribe({
      next: () => {
        this.enregistrement = false;
        this.succes = 'Vos créneaux ont été enregistrés.';
        this.cdr.detectChanges();
      },
      error: error => {
        this.erreur = this.messageErreur(error, 'Impossible d’enregistrer vos créneaux.');
        this.enregistrement = false;
        this.cdr.detectChanges();
      }
    });
  }

  private minutes(heure: string): number {
    const [heures, minutes] = heure.split(':').map(Number);
    return heures * 60 + minutes;
  }

  private formatHeure(minutes: number): string {
    const heures = Math.floor(minutes / 60).toString().padStart(2, '0');
    const reste = (minutes % 60).toString().padStart(2, '0');
    return `${heures}:${reste}`;
  }

  private messageErreur(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse) {
      const message = error.error?.message;
      if (typeof message === 'string' && message.trim()) return message;
    }
    return fallback;
  }
}
