import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatDialog } from '@angular/material/dialog';
import { AdminAjouterMedecinComponent } from '../admin-ajouter-medecin/admin-ajouter-medecin';
import { AdminAjouterPatientComponent } from '../admin-ajouter-patient/admin-ajouter-patient';

interface Utilisateur {
  id: string;
  nom?: string;
  prenom?: string;
  email?: string;
  typeUtilisateur: 'MEDECIN' | 'PATIENT' | 'ADMIN' | 'UTILISATEUR';
  actif: boolean;
}

@Component({
  selector: 'app-list-utlisateurs',
  imports: [
    FormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule
  ],
  templateUrl: './list-utlisateurs.html',
  styleUrl: './list-utlisateurs.css',
  standalone: true
})
export class ListUtlisateurs implements OnInit {
  users: Utilisateur[] = [];
  loading = true;
  erreur = '';
  recherche = '';
  typeSelectionne = 'TOUS';
  pageIndex = 0;
  pageSize = 5;
  traitementId: string | null = null;
  actionErreur = '';

  get utilisateursFiltres(): Utilisateur[] {
    const terme = this.recherche.trim().toLowerCase();

    return this.users.filter(user => {
      const correspondRecherche = [
        user.nom,
        user.prenom,
        user.email,
        user.typeUtilisateur
      ].some(champ => champ?.toLowerCase().includes(terme));
      const correspondType =
        this.typeSelectionne === 'TOUS' ||
        user.typeUtilisateur === this.typeSelectionne;

      return correspondRecherche && correspondType;
    });
  }

  get utilisateursPage(): Utilisateur[] {
    const debut = this.pageIndex * this.pageSize;
    return this.utilisateursFiltres.slice(debut, debut + this.pageSize);
  }

  constructor(
    private http: HttpClient,
    private cd: ChangeDetectorRef,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.chargerUtilisateurs();
  }

  ajouterMedecin(): void {
    const dialogRef = this.dialog.open(AdminAjouterMedecinComponent, {
      width: '820px',
      maxWidth: '96vw',
      maxHeight: '92vh',
      panelClass: 'doctor-dialog-panel',
      ariaLabel: 'Ajouter un médecin'
    });

    dialogRef.afterClosed().subscribe(inscriptionTerminee => {
      if (inscriptionTerminee) {
        this.chargerUtilisateurs();
      }
    });
  }

  ajouterPatient(): void {
    const dialogRef = this.dialog.open(AdminAjouterPatientComponent, {
      width: '560px',
      maxWidth: '96vw',
      maxHeight: '92vh',
      panelClass: 'doctor-dialog-panel',
      ariaLabel: 'Ajouter un patient'
    });

    dialogRef.afterClosed().subscribe(compteCree => {
      if (compteCree) {
        this.chargerUtilisateurs();
      }
    });
  }

  modifierEtatCompte(user: Utilisateur): void {
    const nouveauStatut = !user.actif;
    const action = nouveauStatut ? 'réactiver' : 'désactiver';

    if (!confirm(`Voulez-vous vraiment ${action} le compte de ${user.prenom ?? ''} ${user.nom ?? ''} ?`)) {
      return;
    }

    this.traitementId = user.id;
    this.actionErreur = '';
    const url = `http://192.168.1.151:8091/api/utilisateurs/${user.id}/${nouveauStatut ? 'reactiver' : 'desactiver'}`;

    this.http.put(url, {}, { responseType: 'text' }).subscribe({
      next: () => {
        user.actif = nouveauStatut;
        this.traitementId = null;
        this.cd.detectChanges();
      },
      error: err => {
        const message = typeof err.error === 'string'
          ? err.error
          : err.error?.message;
        this.actionErreur = message ||
          `Impossible de ${action} ce compte (HTTP ${err.status}).`;
        this.traitementId = null;
        console.error('Erreur lors de la modification du compte :', err);
      }
    });
  }

  private chargerUtilisateurs(): void {
    this.loading = true;
    this.http.get<Utilisateur[]>('http://192.168.1.151:8091/api/utilisateurs').subscribe({
      next: (data) => {
        this.users = data;
        this.loading = false;
        console.log('Utilisateurs récupérés avec succès :', data);
        this.cd.detectChanges();
      },
      error: (err) => {
        this.erreur = 'Impossible de charger la liste des utilisateurs.';
        this.loading = false;
        console.error('Erreur lors de la récupération des utilisateurs :', err);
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
