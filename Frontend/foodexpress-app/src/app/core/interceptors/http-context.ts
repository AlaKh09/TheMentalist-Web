import { HttpContext, HttpContextToken } from '@angular/common/http';

/** Si vrai, l'intercepteur d'erreurs n'affiche pas de snackbar (la page gère l'erreur elle-même). */
export const ERREUR_SILENCIEUSE = new HttpContextToken<boolean>(() => false);

export function silencieux(): { context: HttpContext } {
  return { context: new HttpContext().set(ERREUR_SILENCIEUSE, true) };
}
