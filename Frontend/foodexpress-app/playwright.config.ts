import { defineConfig } from '@playwright/test';

/**
 * Tests de bout en bout (frontend Docker sur http://localhost:4200, Keycloak sur 8090).
 * Navigateur : Google Chrome installé sur le poste (pas de téléchargement).
 * Lancement : npm run e2e
 */
export default defineConfig({
  testDir: './e2e',
  testMatch: '**/*.spec.ts',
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
