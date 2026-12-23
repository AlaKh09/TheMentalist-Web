import { expect, test, type Browser, type Page } from '@playwright/test';

/**
 * Parcours d'inscription (projet Playwright "inscription" : npm run e2e:inscription).
 * Inscription par la page Keycloak (thème foodexpress) → compte en attente → l'admin valide ou refuse
 * → reconnexion avec le rôle. Les comptes de test sont supprimés à la fin (Keycloak + user-service).
 * Valider testlivreur crée une fiche dans livraison-service : son n° est lu dans la réponse de
 * POST /api/User/admin/demandes/{id}/valider (livreurId), puis la fiche est supprimée au nettoyage.
 * (Elle ne peut pas être retrouvée par clientid : livraison-service ne l'enregistre pas.)
 */
const KC = 'http://localhost:8090';
const GW = 'http://localhost:8096';
const CAP = 'e2e/captures/';
const COMPTES = ['testclient', 'testresto', 'testlivreur', 'testrefus'];
/** Fiches livreur créées par les validations de ce lancement (livreurId de la réponse de l'API) */
const fichesLivreur = new Set<number>();

test.describe.configure({ mode: 'serial' });

// ---------- API (préparation / nettoyage) ----------
async function jetonAdminKeycloak(): Promise<string> {
  const r = await fetch(`${KC}/realms/master/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({ grant_type: 'password', client_id: 'admin-cli', username: 'admin', password: 'admin' }),
  });
  return (await r.json()).access_token;
}
async function jetonAdmin1(): Promise<string> {
  const r = await fetch(`${KC}/realms/foodexpress/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({ grant_type: 'password', client_id: 'foodexpress-client', username: 'admin1', password: '1234' }),
  });
  return (await r.json()).access_token;
}
/** Supprime les comptes de test : profil user-service (par email) puis utilisateur Keycloak */
async function supprimerComptesDeTest(): Promise<string[]> {
  const kc = await jetonAdminKeycloak();
  const admin = await jetonAdmin1();
  const profils: { iduser: number; email: string }[] = await (
    await fetch(`${GW}/api/User/afficherusertout`, { headers: { Authorization: `Bearer ${admin}` } })
  ).json();
  const fait: string[] = [];
  for (const id of fichesLivreur) {
    const r = await fetch(`${GW}/api/livreurs/${id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${admin}` } });
    fait.push(`fiche livreur ${id} → ${r.status}`);
    if (r.ok) fichesLivreur.delete(id);
  }
  for (const u of COMPTES) {
    for (const p of profils.filter((x) => x.email === `${u}@test.tn`)) {
      const r = await fetch(`${GW}/api/User/supprimer/${p.iduser}`, { method: 'DELETE', headers: { Authorization: `Bearer ${admin}` } });
      fait.push(`profil ${p.iduser} (${u}) → ${r.status}`);
    }
    const kcUsers: { id: string }[] = await (
      await fetch(`${KC}/admin/realms/foodexpress/users?username=${u}&exact=true`, { headers: { Authorization: `Bearer ${kc}` } })
    ).json();
    for (const k of kcUsers) {
      const r = await fetch(`${KC}/admin/realms/foodexpress/users/${k.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${kc}` } });
      fait.push(`Keycloak ${u} → ${r.status}`);
    }
  }
  return fait;
}

// ---------- Navigateur ----------
async function nouvellePage(browser: Browser): Promise<Page> {
  return (await browser.newContext({ viewport: { width: 1366, height: 768 } })).newPage();
}

async function inscrire(page: Page, utilisateur: string, type: 'CLIENT' | 'RESTAURATEUR' | 'LIVREUR', capture = false): Promise<void> {
  await page.goto('/');
  await page.locator('fx-navbar').getByRole('button', { name: 'Créer un compte' }).click();
  await page.locator('#kc-register-form').waitFor();
  await page.locator('#username').fill(utilisateur);
  await page.locator('#password').fill('1234');
  await page.locator('#password-confirm').fill('1234');
  await page.locator('#email').fill(`${utilisateur}@test.tn`);
  await page.locator('#firstName').fill('Test');
  await page.locator('#lastName').fill(utilisateur.replace('test', '').replace(/^./, (c) => c.toUpperCase()));
  await page.locator('select[name="typeCompte"]').selectOption(type);
  if (capture) {
    await page.waitForLoadState('networkidle');
    await page.screenshot({ path: `${CAP}keycloak-inscription.png`, fullPage: true });
  }
  await page.locator('#kc-register-form [type="submit"]').click();
  await page.waitForURL((url) => url.port === '4200');
  await page.locator('fx-navbar').waitFor();
}

async function connexion(page: Page, utilisateur: string, chemin = '/client/profil'): Promise<void> {
  await page.goto(chemin);
  await page.locator('#username').fill(utilisateur);
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.waitForURL((url) => url.port === '4200');
  await page.locator('fx-navbar').waitFor();
}

/** admin1 : onglet « Demandes en attente », Valider ou Refuser la demande de l'email, avec confirmation */
async function decider(admin: Page, utilisateur: string, action: 'Valider' | 'Refuser'): Promise<string> {
  await admin.goto('/admin/utilisateurs');
  await admin.getByRole('tab', { name: /Demandes en attente/ }).click();
  const ligne = admin.locator('tr.mat-mdc-row', { hasText: `${utilisateur}@test.tn` });
  await expect(ligne).toHaveCount(1);
  await ligne.getByRole('button', { name: action }).click();
  const reponse = admin.waitForResponse((r) => r.request().method() === 'POST' && /\/api\/User\/admin\/demandes\/\d+\/(valider|refuser)$/.test(r.url()));
  await admin.locator('mat-dialog-container').getByRole('button', { name: action }).click();
  const corps = await (await reponse).json();
  // Validation d'un livreur : fiche créée dans livraison-service, à supprimer au nettoyage
  if (typeof corps?.livreurId === 'number') fichesLivreur.add(corps.livreurId);
  const message = admin.locator('mat-snack-bar-container');
  await expect(message).toBeVisible();
  const texte = (await message.innerText()).replace(/\s*OK$/, '').trim();
  await expect(ligne).toHaveCount(0);
  return texte;
}

async function verifierEnAttente(page: Page, type: string): Promise<void> {
  await expect(page.locator('fx-bandeau-compte')).toContainText(`Votre compte ${type} est en attente de validation par l'administrateur`);
  await expect(page.locator('a[aria-label="Panier"]')).toHaveCount(0);
  await expect(page.locator('fx-navbar nav.liens a')).toHaveText(['Restaurants']);
  // Une page protégée mène à « Compte en attente » (et non « Accès interdit »)
  await page.goto('/client/panier');
  await expect(page).toHaveURL(/\/compte-en-attente$/);
  await expect(page.locator('main')).toContainText('Compte en attente');
}

/**
 * Page restée ouverte pendant la validation : le profil est relu toutes les 15 s, le bandeau « validé »
 * apparaît, puis « Se reconnecter » donne un jeton avec le rôle.
 * (Un simple rechargement suffit aussi : keycloak-js rouvre la session SSO avec un jeton neuf.)
 */
async function reconnecterApresValidation(page: Page): Promise<void> {
  await expect(page.locator('fx-bandeau-compte')).toContainText('Votre compte est validé : reconnectez-vous pour activer votre rôle', { timeout: 30_000 });
  await page.locator('fx-bandeau-compte').getByRole('button', { name: 'Se reconnecter' }).click();
  await page.waitForURL((url) => url.port === '4200');
  await expect(page.locator('fx-bandeau-compte')).toBeEmpty();
}

// ---------- Tests ----------
let admin: Page;

test.beforeAll(async ({ browser }) => {
  const anciens = await supprimerComptesDeTest();
  if (anciens.length) console.log('Restes d\'un lancement précédent supprimés :', anciens.join(', '));
  admin = await nouvellePage(browser);
  await connexion(admin, 'admin1', '/admin/utilisateurs');
});

test.afterAll(async () => {
  console.log('Nettoyage :', (await supprimerComptesDeTest()).join(', '));
});

test('e) pages Keycloak avec le thème : connexion, erreur, inscription', async ({ browser }) => {
  const page = await nouvellePage(browser);
  await page.goto('/client/profil');
  await page.locator('#kc-form-login').waitFor();
  await page.waitForLoadState('networkidle');
  await expect(page.locator('.fx-food')).toHaveText('Food');
  await expect(page.locator('.fx-express')).toHaveText('Express');
  await expect(page.locator('#kc-registration')).toContainText('Créer un compte');
  await page.screenshot({ path: `${CAP}keycloak-connexion.png` });
  // Erreur : mauvais mot de passe
  await page.locator('#username').fill('client1');
  await page.locator('#password').fill('mauvais');
  await page.locator('#kc-login').click();
  await expect(page.locator('#input-error, .pf-c-alert, .alert-error').first()).toBeVisible();
  await page.screenshot({ path: `${CAP}keycloak-erreur-connexion.png` });
  // Page d'erreur Keycloak (client inconnu)
  await page.goto(`${KC}/realms/foodexpress/protocol/openid-connect/auth?client_id=inconnu&response_type=code&redirect_uri=http://localhost:4200/`);
  await page.waitForLoadState('networkidle');
  await expect(page.locator('#kc-error-message')).toBeVisible();
  await page.screenshot({ path: `${CAP}keycloak-page-erreur.png` });
  // Mobile
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/client/profil');
  await page.locator('#kc-form-login').waitFor();
  await page.waitForLoadState('networkidle');
  await page.screenshot({ path: `${CAP}keycloak-connexion-mobile.png`, fullPage: true });
});

test('a) testclient (Client) : en attente → validé → menu Client, peut commander', async ({ browser }) => {
  const page = await nouvellePage(browser);
  await inscrire(page, 'testclient', 'CLIENT', true);
  await page.screenshot({ path: `${CAP}compte-en-attente-bandeau.png` });
  await verifierEnAttente(page, 'client');
  await page.screenshot({ path: `${CAP}compte-en-attente-page.png` });

  const message = await decider(admin, 'testclient', 'Valider');
  expect(message).toContain('Compte Client validé');
  await reconnecterApresValidation(page);
  await expect(page.locator('fx-navbar nav.liens')).toContainText('Mes commandes');
  await expect(page.locator('a[aria-label="Panier"]')).toHaveCount(1);
  // Il peut commander : ajout au panier puis page « Passer commande » (la commande n'est pas envoyée)
  await page.goto('/restos/1');
  await page.getByRole('button', { name: 'Ajouter' }).first().click();
  await page.goto('/client/commander');
  await expect(page).toHaveURL(/\/client\/commander$/);
  await expect(page.locator('mat-stepper')).toBeVisible();
  await page.screenshot({ path: `${CAP}compte-valide-client-commander.png` });
  await page.evaluate(() => localStorage.removeItem('foodexpress-panier'));
});

test('b) testresto (Restaurateur) : validé → menu Restaurateur', async ({ browser }) => {
  const page = await nouvellePage(browser);
  await inscrire(page, 'testresto', 'RESTAURATEUR');
  await verifierEnAttente(page, 'restaurateur');
  expect(await decider(admin, 'testresto', 'Valider')).toContain('Compte Restaurateur validé');
  await reconnecterApresValidation(page);
  await expect(page.locator('fx-navbar nav.liens')).toContainText('Mes restaurants');
  await page.goto('/restaurateur/restaurants');
  await expect(page).toHaveURL(/\/restaurateur\/restaurants$/);
});

test('c) testlivreur (Livreur) : validé → menu Livreur, fiche livreur créée', async ({ browser }) => {
  const page = await nouvellePage(browser);
  await inscrire(page, 'testlivreur', 'LIVREUR');
  await verifierEnAttente(page, 'livreur');
  const message = await decider(admin, 'testlivreur', 'Valider');
  console.log('Validation testlivreur :', message);
  expect(message).toMatch(/Compte Livreur validé \(fiche livreur n° \d+ créée\)/);
  expect(fichesLivreur.size).toBe(1);
  await reconnecterApresValidation(page);
  await expect(page.locator('fx-navbar nav.liens')).toContainText('Mes livraisons');
  await page.goto('/livreur/livraisons');
  await expect(page).toHaveURL(/\/livreur\/livraisons$/);
});

test('d) testrefus : refusé → « Votre demande a été refusée »', async ({ browser }) => {
  const page = await nouvellePage(browser);
  await inscrire(page, 'testrefus', 'CLIENT');
  await verifierEnAttente(page, 'client');
  expect(await decider(admin, 'testrefus', 'Refuser')).toContain('Demande refusée');
  await page.goto('/');
  await expect(page.locator('fx-bandeau-compte')).toContainText('Votre demande a été refusée');
  await expect(page.locator('a[aria-label="Panier"]')).toHaveCount(0);
  await page.screenshot({ path: `${CAP}compte-refuse.png` });
});

test('e) page « mise à jour du mot de passe » avec le thème (testrefus)', async ({ browser }) => {
  const kc = await jetonAdminKeycloak();
  const [u] = await (await fetch(`${KC}/admin/realms/foodexpress/users?username=testrefus&exact=true`, { headers: { Authorization: `Bearer ${kc}` } })).json();
  const r = await fetch(`${KC}/admin/realms/foodexpress/users/${u.id}`, {
    method: 'PUT',
    headers: { Authorization: `Bearer ${kc}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ requiredActions: ['UPDATE_PASSWORD'] }),
  });
  expect(r.status).toBe(204);
  const page = await nouvellePage(browser);
  await page.goto('/client/profil');
  await page.locator('#username').fill('testrefus');
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.locator('#kc-passwd-update-form').waitFor();
  await page.waitForLoadState('networkidle');
  await page.screenshot({ path: `${CAP}keycloak-mise-a-jour-mot-de-passe.png` });
  await page.locator('#password-new').fill('12345');
  await page.locator('#password-confirm').fill('12345');
  await page.locator('#kc-passwd-update-form [type="submit"]').click();
  await page.waitForURL((url) => url.port === '4200');
});

test('f) les 4 comptes de test se connectent toujours avec leurs rôles', async ({ browser }) => {
  const attendus: [string, string, string][] = [
    ['client1', '/client/commandes', 'Mes commandes'],
    ['resto1', '/restaurateur/restaurants', 'Mes restaurants'],
    ['livreur1', '/livreur/livraisons', 'Mes livraisons'],
    ['admin1', '/admin', 'Gestion'],
  ];
  for (const [u, chemin, menu] of attendus) {
    const page = await nouvellePage(browser);
    await connexion(page, u, chemin);
    await expect(page).toHaveURL((url) => url.pathname === chemin);
    await expect(page.locator('fx-navbar nav.liens')).toContainText(menu);
    await expect(page.locator('fx-bandeau-compte')).toBeEmpty();
    await page.context().close();
  }
});
