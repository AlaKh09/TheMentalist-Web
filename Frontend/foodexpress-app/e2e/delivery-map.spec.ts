import { test, expect } from '@playwright/test';

// Données de course simulées : aucune écriture dans les commandes du projet.
for (const name of ['livreur1','client1']) {
  test('suivi de livraison : ' + name, async ({page, context}) => {
    const driver = name === 'livreur1';
    const depart = {lat:36.8005,lng:10.1812}, destination = {lat:36.8001,lng:10.1898};
    const trip = {restaurant:depart,destination,coursier:depart,simulation:true,route:[depart,destination],secondes:120};
    let current = driver ? null : trip;
    await page.route('**/api/commandes/987654', r => r.fulfill({json:{
      id:987654, clientId:1, restaurantId:1, adresseLivraison:'Tunis', statut:'EN_LIVRAISON',
      dateCreation:new Date().toISOString(), montantTotal:15, lignes:[], modePaiement:'ESPECES',
    }}));
    await page.route('**/api/livraisons/commande/987654/messages', r => r.fulfill({json:{ouverte:true,messages:[]}}));
    await page.route('**/api/livraisons/commande/987654/position', r => {
      if (r.request().method() === 'PUT') current = r.request().postDataJSON();
      if (r.request().method() === 'DELETE') current = null;
      return r.fulfill({json:{actif:true,restaurant:depart,destination,canal:null,releve:current && {date:new Date().toISOString(),trajet:current}}});
    });
    await page.route('https://router.project-osrm.org/**', r => r.fulfill({json:{
      routes:[{duration:120, geometry:{coordinates:[[depart.lng,depart.lat],[destination.lng,destination.lat]]}}]
    }}));
    if (driver) {
      await context.grantPermissions(['geolocation']);
      await context.setGeolocation({latitude:36.803,longitude:10.185});
    }
    await page.goto('/commandes/987654');
    await page.locator('#username').fill(name);
    await page.locator('#password').fill('1234');
    await page.locator('#kc-login').click();
    const map = page.locator('fx-delivery-map');
    await expect(map).toBeVisible({timeout:15000});
    const demo = map.getByText('Simuler ce trajet');
    await expect(map.locator('.leaflet-marker-icon')).toHaveCount(3);
    if (driver) await demo.click();
    else await expect(demo).toHaveCount(0);
    await expect(map.getByText('Simulation',{exact:true})).toBeVisible();
    await expect(map.locator('.leaflet-marker-icon')).toHaveCount(3);
    await expect(map.getByText('2 min')).toBeVisible();
    if (driver) {
      await map.getByText('Arrêter le partage').click();
      await expect(demo).toBeEnabled();
      await context.grantPermissions(['geolocation']);
      await context.setGeolocation({latitude:depart.lat,longitude:depart.lng});
      await expect(map.locator('.pins button')).toHaveCount(0);
      await map.getByText('Partager mon GPS').click();
      await expect(map.getByText('GPS',{exact:true})).toBeVisible();
      await map.getByText('Arrêter le partage').click();
      await expect.poll(() => current).toBeNull();
    }
  });
}
