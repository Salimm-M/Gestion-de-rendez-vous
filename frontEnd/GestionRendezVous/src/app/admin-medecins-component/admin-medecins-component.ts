
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { AdminMedecinService } from '../services/admin-medecin-service';
import { DemandeMedecin } from '../models/demande-medecin';

@Component({
  selector: 'app-admin-medecins',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule
  ],
  templateUrl: './admin-medecins-component.html',
  styleUrls: ['./admin-medecins-component.css']
})
export class AdminMedecinsComponent implements OnInit {

  demandes: DemandeMedecin[] = [];
  loading = false;
  message = '';
  erreur = '';
  traitementId: number | null = null;
  recherche = '';
  specialiteSelectionnee = '';
  pageIndex = 0;
  pageSize = 5;

  get specialites(): string[] {
    return [...new Set(this.demandes.map(demande => demande.specialite))].sort();
  }

  get demandesFiltrees(): DemandeMedecin[] {
    const terme = this.recherche.trim().toLowerCase();

    return this.demandes.filter(demande => {
      const correspondSpecialite =
        !this.specialiteSelectionnee ||
        demande.specialite === this.specialiteSelectionnee;

      const informations = [
        demande.utilisateur.prenom,
        demande.utilisateur.nom,
        demande.utilisateur.email,
        demande.utilisateur.telephone,
        demande.specialite,
        demande.numeroOrdre,
        demande.utilisateur.adresse?.gouvernorat,
        demande.utilisateur.adresse?.delegation
      ].join(' ').toLowerCase();

      return correspondSpecialite && informations.includes(terme);
    });
  }

  get demandesPagees(): DemandeMedecin[] {
    const debut = this.pageIndex * this.pageSize;
    return this.demandesFiltrees.slice(debut, debut + this.pageSize);
  }

  constructor(private service: AdminMedecinService,private cdr: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.chargerDemandes();
  }

  chargerDemandes(): void {
    this.loading = true;
    this.erreur = '';
    this.pageIndex = 0;

    this.service.getDemandes().subscribe({
      next: (data) => {
        this.demandes = data;
        this.loading = false;
        this.cdr.detectChanges(); 
      },
      error: (err) => {
        this.erreur = 'Impossible de charger les demandes.';
        this.loading = false;
        console.error(err);
      }
    });
  }

  accepter(id: number): void {
    if (!confirm('Voulez-vous vraiment accepter cette demande ?')) {
      return;
    }

    this.traitementId = id;
    this.message = '';
    this.erreur = '';

    this.service.activer(id).subscribe({
      next: (response) => {
        this.message = response;
        this.demandes = this.demandes.filter(d => d.id !== id);
        this.pageIndex = 0;
        this.traitementId = null;
      },
      error: (err) => {
        this.erreur = err.error || 'Erreur lors de l’activation.';
        this.traitementId = null;
      }
    });
  }

  refuser(id: number): void {
    if (!confirm('Voulez-vous vraiment refuser cette demande ?')) {
      return;
    }

    this.traitementId = id;
    this.message = '';
    this.erreur = '';

    this.service.refuser(id).subscribe({
      next: (response) => {
        this.message = response;
        this.demandes = this.demandes.filter(d => d.id !== id);
        this.pageIndex = 0;
        this.traitementId = null;
      },
      error: (err) => {
        this.erreur = err.error || 'Erreur lors du refus.';
        this.traitementId = null;
      }
    });
  }

  changerPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
  }

  reinitialiserPage(): void {
    this.pageIndex = 0;
  }
}
