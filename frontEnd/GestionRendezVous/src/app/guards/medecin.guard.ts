import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Keyloack } from '../services/keyloack';

export const medecinGuard: CanActivateFn = async () => {
  const keycloak = inject(Keyloack);
  const router = inject(Router);

  if (!keycloak.isLoggedIn) {
    await keycloak.login(window.location.origin + '/medecin/dashboard');
    return false;
  }
  if (keycloak.keycloack.isTokenExpired()) {
    await keycloak.login(window.location.origin + '/medecin/dashboard');
    return false;
  }
  if (!keycloak.hasRole('MEDECIN')) {
    router.navigate(['/']);
    return false;
  }
  return true;
};
