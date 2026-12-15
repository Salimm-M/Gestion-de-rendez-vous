import { CommonModule } from '@angular/common';
import { ChangeDetectorRef } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute } from '@angular/router';
import {
  MedicamentOrdonnance,
  MedecinRendezVous,
  Ordonnance
} from '../models/medecin-rendez-vous';
import { MedecinRendezVousService } from '../services/medecin-rendez-vous-service';

@Component({
  selector: 'app-medecin-rendez-vous',
  standalone: true,
  imports: [CommonModule, FormsModule, MatIconModule],
  templateUrl: './medecin-rendez-vous.html',
  styleUrl: './medecin-rendez-vous.css'
})
export class MedecinRendezVousComponent implements OnInit {
  rendezVous: MedecinRendezVous[] = [];
  filtreStatut = '';
  filtreDate = '';
  chargement = false;
  erreur = '';
  actionEnCours: string | null = null;
  rendezVousSelectionne: MedecinRendezVous | null = null;
  ordonnance: Ordonnance | null = null;
  ordonnanceChargement = false;
  ordonnanceErreur = '';
  editionOrdonnance = false;
  enregistrementOrdonnance = false;
  medicamentsForm: MedicamentOrdonnance[] = [this.nouveauMedicament()];

  constructor(
    private service: MedecinRendezVousService,
    private route: ActivatedRoute,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe(params => {
      this.filtreStatut = params.get('statut') ?? '';
      this.cdr.detectChanges();
    });
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = '';
    this.service.getMesRendezVous().subscribe({
      next: rendezVous => {
        this.rendezVous = rendezVous;
        this.chargement = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger vos rendez-vous.';
        this.chargement = false;
        this.cdr.detectChanges();
      }
    });
  }

  get rendezVousFiltres(): MedecinRendezVous[] {
    return this.rendezVous.filter(rdv => {
      const correspondStatut = !this.filtreStatut || rdv.statut === this.filtreStatut;
      const correspondDate = !this.filtreDate
        || rdv.dateHeure.substring(0, 10) === this.filtreDate;
      return correspondStatut && correspondDate;
    });
  }

  voirDetails(rdv: MedecinRendezVous): void {
    this.rendezVousSelectionne = rdv;
    this.ordonnance = null;
    this.ordonnanceErreur = '';
    this.editionOrdonnance = false;
    if (rdv.statut === 'TERMINE') {
      this.ordonnanceChargement = true;
      this.service.getOrdonnance(rdv.id).subscribe({
        next: ordonnance => {
          this.ordonnance = ordonnance;
          this.ordonnanceChargement = false;
          this.cdr.detectChanges();
        },
        error: error => {
          this.ordonnanceErreur = this.messageErreur(
            error,
            'Impossible de charger l’ordonnance.'
          );
          this.ordonnanceChargement = false;
          this.cdr.detectChanges();
        }
      });
    }
  }

  commencerOrdonnance(): void {
    this.medicamentsForm = this.ordonnance
      ? this.ordonnance.medicaments.map(medicament => ({ ...medicament }))
      : [this.nouveauMedicament()];
    this.editionOrdonnance = true;
    this.ordonnanceErreur = '';
  }

  ajouterMedicament(): void {
    this.medicamentsForm = [...this.medicamentsForm, this.nouveauMedicament()];
  }

  supprimerMedicament(index: number): void {
    if (this.medicamentsForm.length > 1) {
      this.medicamentsForm = this.medicamentsForm.filter((_, position) => position !== index);
    }
  }

  enregistrerOrdonnance(): void {
    const medicaments = this.medicamentsForm.map(medicament => ({
      ...medicament,
      nom: medicament.nom.trim(),
      dosage: medicament.dosage.trim(),
      frequence: medicament.frequence.trim(),
      duree: medicament.duree.trim(),
      consignes: medicament.consignes?.trim() ?? ''
    }));
    if (medicaments.some(medicament =>
      !medicament.nom || !medicament.dosage || !medicament.frequence || !medicament.duree
    )) {
      this.ordonnanceErreur = 'Renseignez le nom, le dosage, la fréquence et la durée de chaque médicament.';
      return;
    }
    if (!this.rendezVousSelectionne
      || !window.confirm('Enregistrer cette ordonnance pour ce patient ?')) return;

    this.enregistrementOrdonnance = true;
    this.ordonnanceErreur = '';
    this.service.enregistrerOrdonnance(this.rendezVousSelectionne.id, { medicaments }).subscribe({
      next: ordonnance => {
        this.ordonnance = ordonnance;
        this.editionOrdonnance = false;
        this.enregistrementOrdonnance = false;
        this.cdr.detectChanges();
      },
      error: error => {
        this.ordonnanceErreur = this.messageErreur(error, 'Impossible d’enregistrer l’ordonnance.');
        this.enregistrementOrdonnance = false;
        this.cdr.detectChanges();
      }
    });
  }

  confirmer(rdv: MedecinRendezVous): void {
    if (!window.confirm('Confirmer ce rendez-vous ?')) return;
    this.executerAction(rdv, this.service.confirmer(rdv.id));
  }

  refuser(rdv: MedecinRendezVous): void {
    if (!window.confirm('Refuser ce rendez-vous ?')) return;
    this.executerAction(rdv, this.service.refuser(rdv.id));
  }

  terminer(rdv: MedecinRendezVous): void {
    if (!window.confirm('Marquer ce rendez-vous comme terminé ?')) return;
    this.executerAction(rdv, this.service.terminer(rdv.id));
  }

  private executerAction(rdv: MedecinRendezVous, action: ReturnType<MedecinRendezVousService['confirmer']>): void {
    this.actionEnCours = rdv.id;
    this.erreur = '';
    action.subscribe({
      next: () => {
        this.actionEnCours = null;
        this.rendezVousSelectionne = null;
        this.charger();
        this.cdr.detectChanges();
      },
      error: error => {
        this.actionEnCours = null;
        this.erreur = error.error?.message || 'Cette action n’a pas pu être effectuée.';
        this.cdr.detectChanges();
      }
    });
  }

  formatDate(value: string): string {
    return new Date(value).toLocaleString('fr-FR', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  statutLabel(statut: string): string {
    if (statut === 'CONFIRME') return 'Confirmé';
    if (statut === 'ANNULE') return 'Annulé';
    if (statut === 'TERMINE') return 'Terminé';
    return 'En attente';
  }

  private nouveauMedicament(): MedicamentOrdonnance {
    return { nom: '', dosage: '', frequence: '', duree: '', consignes: '' };
  }

  private messageErreur(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse) {
      const message = error.error?.message;
      if (typeof message === 'string' && message.trim()) return message;
    }
    return fallback;
  }
}
