import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import Keycloak from 'keycloak-js';
import { catchError, from, of, switchMap } from 'rxjs';

const PREFIXES_API = ['/api', '/restaurants', '/produits'];

/** Ajoute "Authorization: Bearer <token>" aux appels API (jeton rafraîchi s'il expire dans < 30 s) */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const keycloak = inject(Keycloak);
  const estApi = PREFIXES_API.some((p) => req.url.startsWith(p));
  if (!estApi || !keycloak.authenticated) {
    return next(req);
  }
  return from(keycloak.updateToken(30)).pipe(
    catchError(() => of(false)),
    switchMap(() =>
      next(keycloak.token ? req.clone({ setHeaders: { Authorization: `Bearer ${keycloak.token}` } }) : req),
    ),
  );
};
