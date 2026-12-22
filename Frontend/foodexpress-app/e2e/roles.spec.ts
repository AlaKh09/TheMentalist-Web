import { expect, test, type Page } from '@playwright/test';
import { appendFileSync, mkdirSync, writeFileSync } from 'node:fs';

/**
 * Un test par rôle : connexion par la page Keycloak, puis ouverture de chaque page du menu.
 * Échec si une réponse HTTP 4xx/5xx ou une erreur console survient sur une page.
 */
const MENUS: Record<string, string[]> = {
  client1: ['/', '/restos', '/client/commandes', '/client/panier', '/client/profil'],
  resto1: ['/', '/restos', '/restaurateur/restaurants', '/restaurateur/produits', '/restaurateur/commandes', '/client/profil'],
  livreur1: ['/', '/restos', '/livreur/livraisons', '/livreur/portefeuille', '/client/profil'],
  admin1: [
    '/',
    '/restos',
    '/admin',
    '/admin/utilisateurs',
    '/admin/restaurants',
    '/admin/produits',
    '/admin/commandes',
    '/admin/commandes/nouvelle',
    '/admin/annulations',
    '/admin/paiements',
    '/admin/livraisons',
    '/admin/livreurs',
    '/admin/portefeuilles',
    '/client/profil',
  ],
};

const RESULTATS = 'e2e/resultats-roles.md';
mkdirSync('e2e', { recursive: true });
writeFileSync(RESULTATS, '| Rôle | Page | Résultat | Cause |\n|---|---|---|---|\n');

async function connexion(page: Page, utilisateur: string, premierePage: string): Promise<void> {
  await page.goto(premierePage);
  await page.locator('#username').fill(utilisateur);
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.waitForURL((url) => url.port === '4200');
  await page.locator('fx-navbar').waitFor();
}

for (const [utilisateur, pages] of Object.entries(MENUS)) {
  test(`menu de ${utilisateur}`, async ({ page }) => {
    let erreurs: string[] = [];
    page.on('response', (r) => {
      if (r.status() >= 400) erreurs.push(`HTTP ${r.status()} ${r.request().method()} ${new URL(r.url()).pathname}`);
    });
    page.on('console', (m) => {
      if (m.type() === 'error') erreurs.push(`console : ${m.text().slice(0, 160)}`);
    });
    page.on('pageerror', (e) => erreurs.push(`exception : ${e.message.slice(0, 160)}`));

    // La 1re page protégée déclenche la redirection vers Keycloak
    await connexion(page, utilisateur, pages.find((p) => p !== '/' && p !== '/restos') ?? '/');

    for (const chemin of pages) {
      erreurs = [];
      await page.goto(chemin);
      await page.locator('fx-navbar').waitFor();
      await page.waitForLoadState('networkidle');
      await page.waitForTimeout(300);
      const url = new URL(page.url()).pathname;
      if (url !== chemin) erreurs.push(`redirigé vers ${url}`);
      const ok = erreurs.length === 0;
      appendFileSync(RESULTATS, `| ${utilisateur} | ${chemin} | ${ok ? 'OK' : 'KO'} | ${[...new Set(erreurs)].join(' ; ')} |\n`);
      expect.soft(erreurs, `${utilisateur} ${chemin}`).toEqual([]);
    }
  });
}
