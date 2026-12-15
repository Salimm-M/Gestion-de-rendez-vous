import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Keyloack } from '../services/keyloack';


const API_URL = 'http://localhost:8091';

export const authInterceptor: HttpInterceptorFn = (req, next) => {

  if (!req.url.startsWith(API_URL)) {
    return next(req);
  }

  const token = inject(Keyloack).keycloack.token;

  if (token) {
    const authReq = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` },
    });
    console.log('Token ajouté à la requête :', token);
    return next(authReq);
  }
  console.warn('Aucun token disponible pour la requête :', req.url);

  return next(req);
};
