import { Component, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';

interface Utilisateur {
  id: number;
  nom?: string;
  prenom?: string;
  email?: string;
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
  champRecherche: 'tous' | 'nom' | 'prenom' | 'email' = 'tous';
  pageIndex = 0;
  pageSize = 5;

  get utilisateursFiltres(): Utilisateur[] {
    const terme = this.recherche.trim().toLowerCase();

    return this.users.filter(user => {
      if (!terme) {
        return true;
      }

      let champs: (string | undefined)[];
      switch (this.champRecherche) {
        case 'nom':
          champs = [user.nom];
          break;
        case 'prenom':
          champs = [user.prenom];
          break;
        case 'email':
          champs = [user.email];
          break;
        default:
          champs = [user.nom, user.prenom, user.email];
      }

      return champs.some(champ => champ?.toLowerCase().includes(terme));
    });
  }

  get utilisateursPage(): Utilisateur[] {
    const debut = this.pageIndex * this.pageSize;
    return this.utilisateursFiltres.slice(debut, debut + this.pageSize);
  }

  constructor(private http: HttpClient) {}

  ngOnInit(): void {
    this.http.get<Utilisateur[]>('http://localhost:8091/test/users').subscribe({
      next: (data) => {
        this.users = data;
        this.loading = false;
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
