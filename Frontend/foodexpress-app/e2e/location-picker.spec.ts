import { expect, test, type Page } from '@playwright/test';

const product = {id:11,restaurantId:98765,nom:'Test',prix:10,disponibilite:true,quantite:3,statut:'DISPONIBLE'};
const restaurant = {id:98765,nom:'Test',adresse:'Tunis',statut:'OUVERT',produits:[product],latitude:36.8,longitude:10.17};

async function login(page: Page, user: string, path: string) {
  await page.goto(path);
  await page.locator('#username').fill(user);
  await page.locator('#password').fill('1234');
  await page.locator('#kc-login').click();
  await page.locator('fx-navbar').waitFor();
}

test('restaurant : coordonnées GPS envoyées avec la fiche', async ({page,context}) => {
  await context.grantPermissions(['geolocation']);
  await context.setGeolocation({latitude:36.8,longitude:10.17});
  await page.route('**/restaurants', route => route.request().method() === 'POST' ? route.fulfill({json: restaurant}) : route.continue());
  await login(page,'resto1','/restaurateur/restaurants');
  await page.getByText('Nouveau restaurant',{exact:true}).click();
  const form = page.locator('mat-dialog-container');
  for (const [field,value] of Object.entries({nom:'Test',adresse:'Tunis',telephone:'22123456',email:'test@example.com'}))
    await form.locator('[formControlName="'+field+'"]').fill(value);
  await form.getByText('Ma position').click();
  await expect(form.locator('.leaflet-marker-icon')).toHaveCount(1);
  const request = page.waitForRequest(r => r.method()==='POST' && r.url().endsWith('/restaurants'));
  await form.getByText('Créer',{exact:true}).click();
  expect((await request).postDataJSON()).toMatchObject({latitude:36.8,longitude:10.17});
});

test('client : point sélectionné à la commande', async ({page}) => {
  await page.route('**/restaurants/98765', r => r.fulfill({json:restaurant}));
  await page.route('**/restaurants/98765/produits', r => r.fulfill({json:[product]}));
  await page.route('**/produits/11', r => r.fulfill({json:product}));
  await page.route('**/api/commandes', r => r.fulfill({json:{id:987654,statut:'CONFIRMEE',modePaiement:'ESPECES'}}));
  await login(page,'client1','/client/panier');
  await page.goto('/restos/98765');
  await page.getByRole('button',{name:/Ajouter/}).first().click();
  await page.getByText(/Voir le panier/).waitFor();
  await page.goto('/client/commander');
  await page.getByText('Continuer',{exact:true}).first().click();
  await page.locator('textarea[formControlName="adresseLivraison"]').fill('Test Tunis');
  await page.locator('fx-location-picker .picker').click({position:{x:160,y:125}});
  await expect(page.locator('fx-location-picker .leaflet-marker-icon')).toHaveCount(1);
  await page.getByText('Continuer',{exact:true}).last().click();
  const request = page.waitForRequest(r => r.method()==='POST' && r.url().endsWith('/api/commandes'));
  await page.getByText('Confirmer la commande').click();
  expect((await request).postDataJSON()).toMatchObject({
    latitudeLivraison:expect.any(Number),longitudeLivraison:expect.any(Number),adresseLivraison:'Test Tunis',
  });
});
