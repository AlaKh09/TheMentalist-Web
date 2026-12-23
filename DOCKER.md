# FoodExpress avec Docker

Tout FoodExpress (bases, RabbitMQ, Keycloak, Eureka, Gateway et les 7 microservices) démarre
avec le `docker-compose.yml` de la racine. Aucune installation locale de MySQL, SQL Server,
PostgreSQL, MongoDB, Oracle, RabbitMQ ou Keycloak n'est nécessaire.

## Prérequis

- Docker Desktop démarré, avec au moins **8 Go de RAM** alloués (Settings > Resources).
- Les ports listés plus bas doivent être libres (arrêter un MySQL / SQL Server / PostgreSQL local s'il occupe le même port).
- Mac Apple Silicon : l'image SQL Server n'est pas native ARM ; activer « Use Rosetta for x86/amd64 emulation » dans Docker Desktop.

## Première fois

À la racine du projet :

```bash
docker compose up -d --build
```

- Le premier build compile les 8 projets Maven : comptez **10 à 20 minutes**.
- Oracle et SQL Server mettent 1 à 3 minutes à devenir « healthy » au premier démarrage ;
  les services qui en dépendent attendent automatiquement.
- `sqlserver-init` crée la base `commande_db` puis s'arrête (état `Exited (0)` : c'est normal).
- Keycloak importe automatiquement le realm `foodexpress` depuis `keycloak/foodexpress-realm.json`.

Vérifier l'état :

```bash
docker compose ps
```

Puis ouvrir Eureka (http://localhost:8761) : tous les services doivent apparaître après 1 à 2 minutes.

## Chaque jour

```bash
docker compose up -d
```

Sans `--build`, les images existantes sont réutilisées (démarrage rapide).
Après un `git pull` ou une modification de code Java, reconstruire :

```bash
docker compose up -d --build                     # tout
docker compose up -d --build commande-service    # un seul service
```

## Arrêter

```bash
docker compose stop        # arrête, garde les conteneurs
docker compose down        # supprime les conteneurs, GARDE les données (volumes)
docker compose down -v     # supprime aussi les volumes : toutes les bases sont vidées
```

Keycloak n'a pas de volume : le realm est réimporté depuis le JSON à chaque recréation
du conteneur (les modifications faites à la main dans la console Keycloak sont alors perdues).

## Logs

```bash
docker compose logs -f commande-service      # suivre un service
docker compose logs --tail=100 api-gateway   # 100 dernières lignes
docker compose logs -f                       # tout
```

Un service en erreur redémarre automatiquement (`restart: on-failure`).

## Comptes de test

Keycloak (realm `foodexpress`), mot de passe **`1234`** pour tous :

| Utilisateur | Rôle         |
|-------------|--------------|
| client1     | CLIENT       |
| resto1      | RESTAURATEUR |
| livreur1    | LIVREUR      |
| admin1      | ADMIN        |

- Console d'administration Keycloak : http://localhost:8090 (admin / admin)
- Swagger (via la Gateway) : http://localhost:8096/swagger-ui.html → bouton **Authorize**,
  client `foodexpress-client` (public, sans secret), puis connexion avec un compte ci-dessus.
- Obtenir un jeton en ligne de commande :

```bash
curl -X POST http://localhost:8090/realms/foodexpress/protocol/openid-connect/token \
  -d grant_type=password -d client_id=foodexpress-client \
  -d username=client1 -d password=1234
```

Autres accès : RabbitMQ http://localhost:15672 (guest / guest).

## Inscription et validation des comptes

- La page de connexion Keycloak (thème `foodexpress`, dossier `keycloak/themes/foodexpress/login`)
  propose **Créer un compte**, avec un **Type de compte** : Client, Restaurateur (partenaire), Livreur.
- Un nouveau compte n'a **aucun rôle** FoodExpress : user-service enregistre une demande
  (`roleDemande`, `statutDemande = EN_ATTENTE`) et le front affiche « en attente de validation ».
- L'admin valide ou refuse dans **Gestion → Utilisateurs → Demandes en attente**
  (`GET /api/User/admin/demandes`, `POST /api/User/admin/demandes/{id}/valider` ou `/refuser`).
  La validation attribue le rôle dans Keycloak (compte de service `user-service-admin`) ;
  pour un livreur, elle crée aussi sa fiche dans livraison-service.
- Après validation, l'utilisateur se reconnecte pour recevoir son rôle dans le jeton.

## Keycloak : comptes conservés, réimporter le realm

Les comptes créés par inscription sont gardés dans le volume `keycloak_data`.
Le realm `keycloak/foodexpress-realm.json` n'est importé **que si ce volume est vide** :
une modification du JSON n'est donc pas prise en compte toute seule. Pour la réimporter
(⚠ cela supprime les comptes créés par inscription) :

```bash
docker compose stop keycloak
docker compose rm -f keycloak
docker volume rm thementalist-web_keycloak_data   # nom exact : docker volume ls | grep keycloak_data
docker compose up -d keycloak
```

Le thème (`keycloak/themes`) est monté en lecture seule : une modification du CSS ou des
messages est visible après `docker compose restart keycloak`, sans réimport.

## user-service hors Docker (note pour Abdelhamid)

Dans Docker, user-service tourne avec `SPRING_JPA_HIBERNATE_DDL_AUTO=update` (docker-compose.yml) :
Hibernate ajoute lui-même les colonnes des demandes de compte. En lançant user-service **hors Docker**
avec `application.properties` (`ddl-auto=validate`), il refusera de démarrer tant que ces 3 colonnes
manquent dans `user_db.utilisateur`. Les ajouter une fois :

```sql
ALTER TABLE utilisateur
  ADD COLUMN role_demande   ENUM('ADMIN','CLIENT','LIVREUR','RESTAURATEUR') NULL,
  ADD COLUMN statut_demande ENUM('EN_ATTENTE','REFUSEE') NULL,
  ADD COLUMN date_demande   DATETIME(6) NULL;
```

Les profils existants gardent `NULL` (aucune demande).

## Ports

| Composant               | Port hôte | Accès / identifiants                          |
|-------------------------|-----------|-----------------------------------------------|
| api-gateway             | 8096      | http://localhost:8096/swagger-ui.html         |
| eureka-server           | 8761      | http://localhost:8761                         |
| user-service            | 8081      |                                               |
| restaurant-microservice | 8082      |                                               |
| commande-service        | 8083      |                                               |
| paiement-service        | 8084      |                                               |
| livraison-service       | 8085      |                                               |
| portefeuille-service    | 8086      |                                               |
| keycloak                | 8090      | admin / admin                                 |
| rabbitmq                | 5672, 15672 | guest / guest                               |
| mysql                   | 3306      | root / (vide) — restaurant_db, user_db        |
| sqlserver               | 1434      | sa / FoodExpress@2026 — commande_db           |
| postgres-livraison      | 5433      | postgres / 0000 — livraison_db                |
| mongo-paiement          | 27017     | paiement_db                                   |
| oracle-portefeuille     | 1522      | portefeuille / portefeuille — FREEPDB1        |

Entre conteneurs, les services utilisent les noms Docker et les ports internes
(`mysql:3306`, `sqlserver:1433`, `postgres-livraison:5432`, `oracle-portefeuille:1521`,
`keycloak:8080`, …) : ces valeurs sont fixées dans le `docker-compose.yml` et surchargent
les `application.properties` (qui restent en `localhost` pour le lancement hors Docker).
