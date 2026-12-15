import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { NavbarPublicComponent } from './navbar-public/navbar-public';
import { Keyloack } from '../services/keyloack';

// Squelette des pages publiques (avant connexion) : navbar + contenu + footer
@Component({
  selector: 'app-public-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, MatIconModule, NavbarPublicComponent],
  template: `
    <app-navbar-public />

    <main>
      <router-outlet />
    </main>

    <footer class="footer" id="contact">
      <div class="footer__inner">

        <div class="footer__col footer__col--brand">
          <div class="footer__logo">
            <span class="footer__logo-icon"><mat-icon>medical_services</mat-icon></span>
            <strong>Gestion RDV</strong>
          </div>
          <p>
            La plateforme tunisienne de prise de rendez-vous médicaux :
            simple pour les patients, efficace pour les médecins.
          </p>
        </div>

        <div class="footer__col">
          <h4>Patients</h4>
          <a routerLink="/inscription-patient">Créer un compte</a>
          <button type="button" class="footer__link" (click)="seConnecter()">Se connecter</button>
        </div>

        <div class="footer__col">
          <h4>Médecins</h4>
          <a routerLink="/inscription-medecin">Rejoindre la plateforme</a>
          <button type="button" class="footer__link" (click)="seConnecter()">Espace médecin</button>
        </div>

        <div class="footer__col">
          <h4>Contact</h4>
          <!-- TODO: remplacer par vos vraies coordonnées -->
          <span><mat-icon>mail</mat-icon> contact&#64;exemple.tn</span>
          <span><mat-icon>phone</mat-icon> +216 00 000 000</span>
          <span><mat-icon>place</mat-icon> Tunis, Tunisie</span>
        </div>

      </div>

      <div class="footer__bottom">
        © {{ annee }} Gestion RDV. Tous droits réservés.
      </div>
    </footer>
  `,
  styles: [`
    :host { display: block; min-height: 100vh; background: #f3f6fc; }

    .footer { background: #0f2147; color: #c9d6f2; margin-top: 0; }

    .footer__inner {
      max-width: 1200px;
      margin: 0 auto;
      padding: 48px 20px 32px;
      display: grid;
      grid-template-columns: 1.6fr 1fr 1fr 1.2fr;
      gap: 32px;
    }

    .footer__col { display: flex; flex-direction: column; gap: 10px; }
    .footer__col h4 { margin: 0 0 4px; color: #fff; font-size: 1rem; }
    .footer__col p  { margin: 0; line-height: 1.55; font-size: .92rem; }

    .footer__link {
      background: none; border: 0; padding: 0; cursor: pointer;
      font-family: inherit; text-align: left; color: #c9d6f2; font-size: .92rem;
    }
    .footer__link:hover { color: #fff; text-decoration: underline; }

    .footer__col a, .footer__col span {
      color: #c9d6f2; text-decoration: none; font-size: .92rem;
      display: flex; align-items: center; gap: 8px;
    }
    .footer__col a:hover { color: #fff; text-decoration: underline; }
    .footer__col mat-icon { width: 18px; height: 18px; font-size: 18px; color: #7fa4f5; }

    .footer__logo { display: flex; align-items: center; gap: 10px; color: #fff; font-size: 1.1rem; margin-bottom: 4px; }
    .footer__logo-icon {
      width: 38px; height: 38px; border-radius: 11px; display: grid; place-items: center;
      background: linear-gradient(135deg, #1e3a8a, #3b82f6); color: #fff;
    }

    .footer__bottom {
      max-width: 1200px; margin: 0 auto; padding: 18px 20px 26px;
      border-top: 1px solid rgba(255,255,255,.12);
      font-size: .85rem; color: #93a8d6;
    }

    @media (max-width: 900px) {
      .footer__inner { grid-template-columns: 1fr 1fr; }
    }
    @media (max-width: 560px) {
      .footer__inner { grid-template-columns: 1fr; }
    }
  `]
})
export class PublicLayoutComponent {
  private kc = inject(Keyloack);
  annee = new Date().getFullYear();

  seConnecter(): void {
    void this.kc.login(window.location.origin + '/');
  }
}
