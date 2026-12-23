import { defineConfig } from '@playwright/test';

/**
 * Tests de bout en bout (frontend Docker sur http://localhost:4200, Keycloak sur 8090).
 * Navigateur : Google Chrome installé sur le poste (pas de téléchargement).
 * Lancement : npm run e2e (pages par rôle), npm run e2e:inscription (parcours d'inscription)
 */
export default defineConfig({
  testDir: './e2e',
  // "app" : npm run e2e (aucune donnée créée durablement)
  // "inscription" : npm run e2e:inscription (crée puis supprime des comptes, et une fiche livreur)
  projects: [
    { name: 'app', testMatch: '**/*.spec.ts' },
    { name: 'inscription', testMatch: '**/inscription.parcours.ts' },
  ],
  timeout: 180_000,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: process.env.FX_URL ?? 'http://localhost:4200',
    channel: 'chrome',
    viewport: { width: 1366, height: 768 },
    screenshot: 'only-on-failure',
  },
});
