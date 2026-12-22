import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import Keycloak from 'keycloak-js';
import { catchError, throwError } from 'rxjs';
import { ERREUR_SILENCIEUSE } from './http-context';

/** Message renvoyé par le backend (commande : message ; Spring ProblemDetail : detail) */
export function messageBackend(err: HttpErrorResponse): string | null {
  const corps = err.error;
  if (!corps) return null;
  if (typeof corps === 'string') return corps.length < 300 ? corps : null;
  return corps.message || corps.detail || corps.error_description || null;
}

/** Gestion centralisée des erreurs HTTP : messages en français dans un snackbar */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const snackBar = inject(MatSnackBar);
  const keycloak = inject(Keycloak);

  return next(req).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse) || req.context.get(ERREUR_SILENCIEUSE)) {
        return throwError(() => err);
      }
      const backend = messageBackend(err);
      let message: string;
      switch (err.status) {
        case 0:
          message = 'Serveur injoignable. Vérifiez que la Gateway est démarrée.';
          break;
        case 400:
          message = backend ? `Formulaire invalide : ${backend}` : 'Formulaire invalide : vérifiez les champs.';
          break;
        case 401:
          message = 'Session expirée : reconnexion…';
          setTimeout(() => void keycloak.login({ redirectUri: window.location.href }), 1200);
          break;
        case 403:
          message = 'Accès interdit';
          break;
        case 404:
          message = 'Introuvable';
          break;
        case 409:
          message = backend ? `Action impossible dans ce statut : ${backend}` : 'Action impossible dans ce statut';
          break;
        case 422:
          message = backend ?? 'Données refusées par le serveur';
          break;
        case 502:
        case 503:
        case 504:
          message = backend ?? 'Service temporairement indisponible, réessayez dans un instant.';
          break;
        default:
          message = backend ?? 'Une erreur inattendue est survenue.';
      }
      snackBar.open(message, 'OK', { duration: 5000, panelClass: 'snack-erreur' });
      return throwError(() => err);
    }),
  );
};
