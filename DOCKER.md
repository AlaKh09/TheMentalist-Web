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
