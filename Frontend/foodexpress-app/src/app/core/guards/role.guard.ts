import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../../models';
import { AuthService } from '../auth/auth.service';

/**
 * Route protégée : connexion obligatoire (redirection vers Keycloak),
 * puis au moins un des rôles de data.roles (sinon page « Accès interdit »).
 */
export const roleGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.connecte()) {
    void auth.connexion(state.url);
    return false;
  }
  const roles = (route.data['roles'] as Role[] | undefined) ?? [];
  if (roles.length === 0 || auth.aUnRole(...roles)) {
    return true;
  }
  return router.parseUrl('/acces-interdit');
};
