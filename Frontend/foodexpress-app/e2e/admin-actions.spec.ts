import { expect, test, type Page } from '@playwright/test';

/**
 * Admin : liste « Propriétaire » du formulaire restaurant, et opérations sur un portefeuille
 * (ajustement +1 DT puis retrait 1 DT : solde inchangé à la fin).
 */
async function connexionAdmin(page: Page, chemin: string): Promise<void> {
  await page.goto(chemin);
  await page.locator('#username').fill('admin1');
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.waitForURL((url) => url.port === '4200');
  await page.locator('.page-titre').first().waitFor();
  await page.waitForLoadState('networkidle');
}

test('la liste Propriétaire affiche resto1', async ({ page }) => {
  await connexionAdmin(page, '/admin/restaurants');
  await page.getByRole('button', { name: 'Nouveau restaurant' }).click();
  const dialogue = page.locator('mat-dialog-container');
  await expect(dialogue.getByText('Aucun restaurateur')).toHaveCount(0);
  await dialogue.locator('mat-select[formcontrolname="partenaireId"]').click();
  const options = page.locator('mat-option');
  await expect(options.filter({ hasText: 'resto1@foodexpress.tn' })).toHaveCount(1);
  await page.screenshot({ path: 'e2e/captures/proprietaire-resto1.png' });
  // Seulement des restaurateurs : ni client1 ni admin1
  await expect(options.filter({ hasText: 'client1@' })).toHaveCount(0);
  await expect(options.filter({ hasText: 'admin1@' })).toHaveCount(0);
});

test('ajustement puis retrait sur un portefeuille, liste rechargée', async ({ page }) => {
  await connexionAdmin(page, '/admin/portefeuilles');
  const ligne = page.locator('tr.mat-mdc-row').first();
  const soldeCellule = ligne.locator('td').nth(3);
  const lireSolde = async () => Number((await soldeCellule.innerText()).replace(/[^\d,]/g, '').replace(',', '.'));
  // Attendre que le tableau soit affiché avant de lire le solde initial
  await expect(soldeCellule).toContainText('DT');
  const avant = await lireSolde();

  // Ajustement : crédit de 1 DT avec motif
  await ligne.locator('button:has(mat-icon:text-is("tune"))').click();
  let dialogue = page.locator('mat-dialog-container');
  await dialogue.locator('input[formcontrolname="montant"]').fill('1');
  await dialogue.locator('textarea[formcontrolname="texte"]').fill('Test e2e : crédit');
  await page.screenshot({ path: 'e2e/captures/dialogue-portefeuille-ajustement-desktop.png' });
  await dialogue.getByRole('button', { name: 'Valider' }).click();
  await expect(page.locator('mat-dialog-container')).toHaveCount(0);
  await expect.poll(lireSolde).toBeCloseTo(avant + 1, 3);

  // Retrait : 1 DT
  await ligne.locator('button:has(mat-icon:text-is("payments"))').click();
  dialogue = page.locator('mat-dialog-container');
  await dialogue.locator('input[formcontrolname="montant"]').fill('1');
  await dialogue.locator('textarea[formcontrolname="texte"]').fill('Test e2e : retrait');
  await page.screenshot({ path: 'e2e/captures/dialogue-portefeuille-retrait-desktop.png' });
  await dialogue.getByRole('button', { name: 'Valider' }).click();
  await expect(page.locator('mat-dialog-container')).toHaveCount(0);
  await expect.poll(lireSolde).toBeCloseTo(avant, 3);
});
