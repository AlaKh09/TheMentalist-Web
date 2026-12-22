// Vérification visuelle des dialogues et des pages admin (admin1 / 1234).
// Prérequis : docker compose up (frontend sur http://localhost:4200, Keycloak sur 8090).
// Lancement : node e2e/dialogues.mjs   → captures dans e2e/captures/
import { chromium } from '@playwright/test';
import { mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const BASE = process.env.FX_URL ?? 'http://localhost:4200';
const DOSSIER = fileURLToPath(new URL('./captures/', import.meta.url));
mkdirSync(DOSSIER, { recursive: true });

const FORMATS = [
  { nom: 'desktop', width: 1366, height: 768 },
  { nom: 'mobile', width: 390, height: 844 },
];

/** Dialogues : page, ouverture, nom de la capture */
const DIALOGUES = [
  { nom: 'restaurant-nouveau', page: '/admin/restaurants', ouvrir: (p) => p.getByRole('button', { name: 'Nouveau restaurant' }).click() },
  {
    nom: 'restaurant-erreurs',
    page: '/admin/restaurants',
    ouvrir: async (p) => {
      await p.getByRole('button', { name: 'Nouveau restaurant' }).click();
      await p.locator('mat-dialog-container').getByRole('button', { name: 'Créer' }).click();
    },
  },
  { nom: 'restaurant-modifier', page: '/admin/restaurants', ouvrir: (p) => p.locator('fx-table button:has(mat-icon:text-is("edit"))').first().click() },
  { nom: 'confirmation-suppression', page: '/admin/restaurants', ouvrir: (p) => p.locator('fx-table button:has(mat-icon:text-is("delete"))').first().click() },
  { nom: 'produit-nouveau', page: '/admin/produits', ouvrir: (p) => p.getByRole('button', { name: 'Nouveau produit' }).first().click() },
  { nom: 'utilisateur-modifier', page: '/admin/utilisateurs', ouvrir: (p) => p.locator('fx-table button:has(mat-icon:text-is("edit"))').first().click() },
  { nom: 'livreur-nouveau', page: '/admin/livreurs', ouvrir: (p) => p.getByRole('button', { name: 'Nouveau livreur' }).click() },
  { nom: 'motif-annulation', page: '/admin/annulations', ouvrir: (p) => p.locator('fx-table button:has(mat-icon:text-is("edit"))').first().click() },
];

const PAGES = ['/admin', '/admin/restaurants', '/admin/utilisateurs', '/admin/commandes', '/admin/livreurs', '/admin/paiements'];

/** Mesures dans le navigateur : débordements horizontaux, champs coupés, boutons visibles */
async function mesurerDialogue(page) {
  return page.evaluate(() => {
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const surface = document.querySelector('.mat-mdc-dialog-surface');
    const contenu = document.querySelector('.mat-mdc-dialog-content');
    const actions = document.querySelector('.mat-mdc-dialog-actions');
    const s = surface.getBoundingClientRect();
    const problemes = [];
    if (s.left < 0 || s.right > vw + 0.5) problemes.push(`dialogue hors écran (${Math.round(s.left)}→${Math.round(s.right)} / ${vw})`);
    if (surface.scrollWidth > surface.clientWidth + 1) problemes.push('barre horizontale sur le dialogue');
    if (contenu && contenu.scrollWidth > contenu.clientWidth + 1) problemes.push('barre horizontale dans mat-dialog-content');
    if (document.documentElement.scrollWidth > vw + 1) problemes.push('barre horizontale sur la page');
    document.querySelectorAll('.mat-mdc-dialog-surface mat-form-field').forEach((f) => {
      const r = f.getBoundingClientRect();
      if (r.left < s.left - 0.5 || r.right > s.right + 0.5) {
        problemes.push(`champ coupé : « ${f.querySelector('mat-label')?.textContent?.trim()} »`);
      }
    });
    if (actions) {
      const a = actions.getBoundingClientRect();
      if (a.bottom > vh + 0.5 || a.top < 0) problemes.push('boutons hors écran');
      actions.querySelectorAll('button').forEach((b) => {
        const r = b.getBoundingClientRect();
        if (r.right > s.right + 0.5 || r.left < s.left - 0.5) problemes.push(`bouton coupé : ${b.textContent.trim()}`);
      });
    }
    return { largeur: Math.round(s.width), hauteur: Math.round(s.height), problemes };
  });
}

async function mesurerPage(page) {
  return page.evaluate(() => {
    const vw = window.innerWidth;
    const problemes = [];
    const defilant = document.querySelector('mat-sidenav-content');
    if (document.documentElement.scrollWidth > vw + 1) problemes.push('barre horizontale sur la page');
    if (defilant && defilant.scrollWidth > defilant.clientWidth + 1) problemes.push('barre horizontale sur le contenu');
    document.querySelectorAll('.page-titre .mat-mdc-button-base').forEach((b) => {
      const r = b.getBoundingClientRect();
      if (r.right > vw + 0.5 || r.left < 0) problemes.push(`bouton coupé : ${b.textContent.trim()}`);
    });
    document.querySelectorAll('.table-conteneur').forEach((t) => {
      const r = t.getBoundingClientRect();
      if (r.right > vw + 0.5) problemes.push('tableau plus large que la page');
      const action = t.querySelector('td.actions');
      if (action) {
        const a = action.getBoundingClientRect();
        if (a.right > r.right + 0.5 || a.left < r.left - 0.5) problemes.push("colonne d'actions hors de la zone visible");
      }
    });
    return { problemes };
  });
}

async function connexion(page) {
  await page.goto(`${BASE}/admin`);
  await page.locator('#username').fill('admin1');
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.waitForURL(`${BASE}/admin**`);
  await page.locator('.page-titre').first().waitFor();
}

const navigateur = await chromium.launch({ channel: 'chrome' });
const resultats = [];
let ko = 0;

for (const format of FORMATS) {
  const contexte = await navigateur.newContext({ viewport: { width: format.width, height: format.height } });
  const page = await contexte.newPage();
  await connexion(page);

  for (const chemin of PAGES) {
    await page.goto(BASE + chemin);
    await page.locator('.page-titre').first().waitFor();
    await page.waitForLoadState('networkidle');
    const m = await mesurerPage(page);
    const nom = `page${chemin.replaceAll('/', '-')}-${format.nom}`;
    await page.screenshot({ path: DOSSIER + `${nom}.png` });
    resultats.push({ format: format.nom, element: `page ${chemin}`, ...m });
  }

  for (const d of DIALOGUES) {
    await page.goto(BASE + d.page);
    await page.locator('.page-titre').first().waitFor();
    await page.waitForLoadState('networkidle');
    try {
      await d.ouvrir(page);
      await page.locator('.mat-mdc-dialog-surface').waitFor();
      await page.waitForTimeout(400); // fin de l'animation d'ouverture
      const m = await mesurerDialogue(page);
      await page.screenshot({ path: DOSSIER + `dialogue-${d.nom}-${format.nom}.png` });
      resultats.push({ format: format.nom, element: `dialogue ${d.nom}`, ...m });
      await page.keyboard.press('Escape');
      await page.locator('.mat-mdc-dialog-surface').waitFor({ state: 'detached' });
    } catch (e) {
      resultats.push({ format: format.nom, element: `dialogue ${d.nom}`, problemes: [`non ouvert : ${e.message.split('\n')[0]}`] });
    }
  }
  await contexte.close();
}
await navigateur.close();

for (const r of resultats) {
  const ok = r.problemes.length === 0;
  if (!ok) ko++;
  const taille = r.largeur ? ` (${r.largeur}×${r.hauteur})` : '';
  console.log(`${ok ? 'OK' : 'KO'} | ${r.format} | ${r.element}${taille}${ok ? '' : ' | ' + r.problemes.join(' ; ')}`);
}
console.log(`\n${resultats.length - ko} OK / ${ko} KO — captures : e2e/captures/`);
process.exitCode = ko ? 1 : 0;
