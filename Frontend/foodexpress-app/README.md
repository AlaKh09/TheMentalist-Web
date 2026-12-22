# FoodExpress — Frontend Angular

Application web de FoodExpress (livraison de repas) : Angular 22 (composants standalone, signals, sans zone.js),
Angular Material, authentification Keycloak (keycloak-angular + keycloak-js, PKCE S256).

Tous les appels API passent par l'**API Gateway** (`http://localhost:8096`) :
- en développement, via le proxy Angular (`proxy.conf.json`) ;
- en Docker, via nginx (`nginx.conf`).

Le navigateur ne parle donc qu'à `http://localhost:4200` (pas de CORS), et à Keycloak (`http://localhost:8090`) pour la connexion.

## Prérequis

- Node.js **22.22+**, 24.15+ ou 26+ (exigence d'Angular 22) et npm.
- Le backend démarré (au minimum Keycloak, Eureka, la Gateway et les services utilisés) :
  voir `DOCKER.md` à la racine du projet.

## Installation et lancement (développement)

```bash
cd Frontend/foodexpress-app
npm install
npm start
```

Ouvrir http://localhost:4200. Le proxy envoie `/api`, `/restaurants` et `/produits` vers la Gateway (8096).

Autres commandes :

```bash
npm run build   # build de production dans dist/foodexpress-app/browser
```

## Comptes de test (Keycloak, realm `foodexpress`)

| Utilisateur | Mot de passe | Rôle         | Pages principales                                       |
|-------------|--------------|--------------|---------------------------------------------------------|
| client1     | 1234         | CLIENT       | Panier, commander, mes commandes, profil et adresses    |
| resto1      | 1234         | RESTAURATEUR | Mes restaurants, mes produits, commandes reçues         |
| livreur1    | 1234         | LIVREUR      | Mes livraisons, mon portefeuille                        |
| admin1      | 1234         | ADMIN        | Tableau de bord, utilisateurs, restaurants, tableaux    |

Le client Keycloak est `foodexpress-client` (public, PKCE S256). Les URL de redirection
`http://localhost:4200/*` et l'origine `http://localhost:4200` sont déclarées dans `keycloak/foodexpress-realm.json`.

> Le realm est importé au **premier** démarrage de Keycloak. Si Keycloak tournait déjà avant la mise à jour du JSON,
> recréez le conteneur (`docker compose up -d --force-recreate keycloak`) pour réimporter le realm.

## Lancement avec Docker

À la racine du projet :

```bash
docker compose up -d --build
```

Le service `frontend` (nginx) est exposé sur http://localhost:4200 et relaie `/api`, `/restaurants`, `/produits`
vers `api-gateway:8096`.

Pour reconstruire seulement le frontend :

```bash
docker compose up -d --build frontend
```

## Organisation du code

```
src/app/
├── core/            auth (Keycloak, profil, livreur courant), intercepteurs (jeton, erreurs), guard de rôle
├── models/          interfaces TypeScript identiques aux DTO du backend
├── services/        un service par microservice + panier (localStorage)
├── shared/          composants communs (navbar, footer, badge de statut, timeline, tableau, dialogues) et pipes
└── pages/
    ├── public/      accueil, restaurants, menu d'un restaurant
    ├── client/      panier, commande + paiement, mes commandes, détail d'une commande, profil
    ├── restaurateur/ mes restaurants, mes produits, commandes reçues
    ├── livreur/     mes livraisons, portefeuille
    ├── admin/       tableau de bord, utilisateurs, restaurants, commandes, annulations, paiements, livraisons
    └── errors/      accès interdit, page introuvable
```

## Routes

| Route                       | Accès                    |
|-----------------------------|--------------------------|
| `/`, `/restos`, `/restos/:id` | public                 |
| `/commandes/:id`            | tous les rôles connectés |
| `/client/panier`, `/client/commander`, `/client/commandes` | CLIENT |
| `/client/profil`            | tous les rôles connectés |
| `/restaurateur/...`         | RESTAURATEUR             |
| `/livreur/...`              | LIVREUR                  |
| `/admin/...`                | ADMIN                    |

Les pages publiques des restaurants sont sous `/restos` (et non `/restaurants`) pour ne pas entrer
en conflit avec le préfixe API `/restaurants` relayé vers la Gateway.

## Erreurs HTTP

Gérées dans `core/interceptors/error.interceptor.ts` (snackbar en français) :
401 → reconnexion Keycloak, 403 « Accès interdit », 404 « Introuvable », 409 « Action impossible dans ce statut »,
422 → message du backend, 400 → erreurs de formulaire, 0 / 503 → service indisponible.
