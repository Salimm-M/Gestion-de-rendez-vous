import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { UserProfile } from '../interface/user-profile';

// IP du PC sur le Wi-Fi (ipconfig). Si elle change, modifier ICI seulement
// (+ Frontend URL et Redirect URIs dans Keycloak).
const APP_HOST = '192.168.1.151';
const APP_PORT = 4200;
const KC_PORT = 8011;

@Injectable({
  providedIn: 'root',
})
export class Keyloack {
  private _keycloack: Keycloak | undefined;
  private _profile: UserProfile | undefined;
  private _initPromise: Promise<boolean> | undefined;

  get keycloack(): Keycloak {
    if (!this._keycloack) {
      this._keycloack = new Keycloak({
        url: `http://${APP_HOST}:${KC_PORT}`,
        realm: 'medical-system',
        clientId: 'gsr',
      });
    }
    return this._keycloack;
  }

  get profile(): UserProfile | undefined {
    return this._profile;
  }

  get isLoggedIn(): boolean {
    return !!this.keycloack.authenticated;
  }

  init(): Promise<boolean> {
    if (!this._initPromise) {
      this._initPromise = this.doInit();
    }
    return this._initPromise;
  }

  private async doInit(): Promise<boolean> {
    console.log('auth en cours');

    // Toujours utiliser le même host (sinon cookies Keycloak perdus)
    if (window.location.hostname !== APP_HOST) {
      window.location.replace(
        `http://${APP_HOST}:${APP_PORT}${window.location.pathname}${window.location.search}`
      );
      return false;
    }

    // keycloak-js a besoin de Web Crypto => secure context (flag Chrome ou https)
    if (!window.isSecureContext) {
      console.error(
        "Contexte non sécurisé. Active le flag chrome://flags/#unsafely-treat-insecure-origin-as-secure " +
        `avec http://${APP_HOST}:${APP_PORT},http://${APP_HOST}:${KC_PORT} puis Relaunch.`
      );
      return false;
    }

    try {
      const authenticated = await this.keycloack.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        silentCheckSsoRedirectUri: window.location.origin + '/silent-check-sso.html',
      });

      if (authenticated) {
        const p = await this.keycloack.loadUserProfile();
        this._profile = {
          username: p.username,
          email: p.email,
          prenom: p.firstName,
          nom: p.lastName,
          token: this.keycloack.token,
        } as UserProfile;

        this.keycloack.onTokenExpired = () => {
          this.keycloack
            .updateToken(30)
            .then(() => {
              if (this._profile) this._profile.token = this.keycloack.token;
            })
            .catch(() => this.keycloack.login());
        };
      }

      console.log('auth terminée, connecté =', authenticated);
      return authenticated;
    } catch (e) {
      console.error("Échec de l'initialisation Keycloak", e);
      return false;
    }
  }

  hasRole(role: string): boolean {
    return this.keycloack.hasRealmRole(role);
  }

  async login(redirectUri?: string): Promise<void> {
    if (!window.isSecureContext) {
      alert(
        `Connexion impossible: active le flag Chrome pour http://${APP_HOST}:${APP_PORT} ` +
        `et http://${APP_HOST}:${KC_PORT}, puis relance Chrome.`
      );
      return;
    }

    await this.init();

    return this.keycloack.login({
      redirectUri: redirectUri ?? window.location.href,
    });
  }

logout(): Promise<void> {
  return this.keycloack.logout({
    redirectUri: `http://${APP_HOST}:${APP_PORT}/`,
  });
}
}