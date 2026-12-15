import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Keyloack } from '../services/keyloack';

const API_URL = 'http://192.168.1.151:8091';

export const authInterceptor: HttpInterceptorFn = (req, next) => {

  if (!req.url.startsWith(API_URL)) {
    return next(req);
  }

  const token = inject(Keyloack).keycloack.token;

  if (token) {
    const authReq = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` },
    });
    return next(authReq);
  }
  console.warn('Aucun token disponible pour la requête :', req.url);
  return next(req);
};
