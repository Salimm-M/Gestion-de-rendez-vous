import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';

import { Keyloack } from '../../services/keyloack';

interface LienNav {
  label: string;
  id: string; // id de la section vers laquelle on défile
}

@Component({
  selector: 'app-navbar-public',
  standalone: true,
  imports: [RouterLink, MatButtonModule, MatIconModule, MatMenuModule, MatDividerModule],
  templateUrl: './navbar-public.html',
  styleUrl: './navbar-public.css'
})
export class NavbarPublicComponent {

  private router = inject(Router);
  private kc = inject(Keyloack);

  menuOuvert = signal(false);

  // L'init Keycloak (check-sso) est fait au démarrage de l'application
  connecte = this.kc.isLoggedIn;

  nomComplet = computed(() => {
    const p = this.kc.profile;
    return p ? `${p.prenom ?? ''} ${p.nom ?? ''}`.trim() || (p.username ?? '') : '';
  });

  initiales = computed(() => {
    const p = this.kc.profile;
    const lettres = `${p?.prenom?.charAt(0) ?? ''}${p?.nom?.charAt(0) ?? ''}`;
    return (lettres || p?.username?.charAt(0) || '?').toUpperCase();
  });

  // Lien vers l'espace de l'utilisateur selon son rôle (adapte les noms de rôles)
  espaceLien = computed<string | null>(() => {
    if (!this.connecte) return null;
    if (this.kc.hasRole('MEDECIN')) return '/medecin/dashboard';
    if (this.kc.hasRole('ADMIN')) return '/admin/medecins';
    return null;
  });

  liens: LienNav[] = [
    { label: 'Accueil',            id: 'accueil' },
    { label: 'Comment ça marche',  id: 'comment' },
    { label: 'Spécialités',        id: 'specialites' },
    { label: 'Contact',            id: 'contact' }
  ];

  ouvrirEspaceMedecin(): void {
    this.fermerMenu();
    void this.kc.login(window.location.origin + '/medecin/dashboard');
  }

  basculerMenu(): void {
    this.menuOuvert.update(v => !v);
  }

  fermerMenu(): void {
    this.menuOuvert.set(false);
  }

  // Défile vers une section ; si on est sur une autre page, revient d'abord à l'accueil
  async allerA(id: string): Promise<void> {
    this.fermerMenu();

    if (this.router.url.split('#')[0] !== '/') {
      await this.router.navigateByUrl('/');
    }

    setTimeout(() => {
      document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 60);
  }

  // Ouvre la page de login Keycloak (avec le thème "medical" + navbar)
  seConnecter(): void {
    console.log('login');
    this.fermerMenu();
    void this.kc.login(window.location.origin + '/');
  }

  deconnexion(): void {
    void this.kc.logout();
  }
}
