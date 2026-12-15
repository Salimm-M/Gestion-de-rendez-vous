import {CanActivateFn, Router} from '@angular/router';
import {Keyloack} from '../services/keyloack';
import {inject} from '@angular/core';


export const authGuard:
  CanActivateFn =async (route, state) => {
  const keyclockService:Keyloack=inject(Keyloack)
  const router:Router =inject(Router)
  if (!keyclockService.isLoggedIn) {
    await keyclockService.login(window.location.origin + state.url);
    return false;
  }
  if(keyclockService.keycloack?.isTokenExpired()){
    router.navigate((['login']))
    return false
  }
  return true
};
