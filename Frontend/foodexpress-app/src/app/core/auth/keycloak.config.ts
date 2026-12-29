import { AutoRefreshTokenService, UserActivityService, provideKeycloak, withAutoRefreshToken } from 'keycloak-angular';

// En mode mobile, nginx publie le realm Keycloak sur la même origine HTTPS.
export const KEYCLOAK_URL = window.location.protocol === 'https:' && window.location.port === '4443'
  ? window.location.origin
  : 'http://localhost:8090';
export const KEYCLOAK_REALM = 'foodexpress';
export const KEYCLOAK_CLIENT = 'foodexpress-client';

/** Keycloak : client public, PKCE S256, session vérifiée sans redirection (check-sso) */
export const provideKeycloakFoodExpress = () =>
  provideKeycloak({
    config: { url: KEYCLOAK_URL, realm: KEYCLOAK_REALM, clientId: KEYCLOAK_CLIENT },
    initOptions: {
      onLoad: 'check-sso',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      pkceMethod: 'S256',
      checkLoginIframe: false,
    },
    // Rafraîchit le jeton à son expiration, sans déconnexion pour inactivité
    features: [withAutoRefreshToken({ onInactivityTimeout: 'none' })],
    providers: [AutoRefreshTokenService, UserActivityService],
  });
