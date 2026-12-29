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

## Tester la validation du premier paiement

1. Dans [FoodExpress](http://localhost:4200), ouvrir une commande en ligne avec un compte client. Choisir **Remplir la carte de test** puis **Payer**. Utiliser uniquement les données fictives proposées. Le navigateur transmet le jeton de démonstration `test_4242`. Aucun numéro complet ni CVV ne quitte le formulaire.
2. Dans une fenêtre privée, se connecter avec le compte administrateur puis ouvrir [Paiements](http://localhost:4200/admin/paiements). Dans **Paiements en attente**, repérer la commande. **Refuser** permet de réessayer sur la même commande. **Accepter** valide le paiement et le client.
3. La page du client actualise le statut toutes les trois secondes pendant l’attente. Une acceptation déclenche `paiement.accepte`. Commande confirme alors l’achat et la livraison peut démarrer.
4. Refaire un achat avec ce même client. Après saisie de la carte fictive, le paiement passe directement à ACCEPTE. Un autre client doit obtenir sa propre validation.

La date de la première approbation reste sur le paiement dans MongoDB. Les paiements antérieurs à cette fonctionnalité ne valent pas approbation. Les espèces restent indépendantes. Pour tester la persistance sans toucher aux comptes de démonstration, définir `TEST_MONGO_PORT` avec le port local d’une instance MongoDB jetable puis lancer `mvnw.cmd test` dans `Backend/paiement-service`. Le test utilise une base aléatoire dédiée.

## Supervision de Livraison et Paiement

Avec Docker Compose, ouvrir [FoodExpress · Paiement](http://localhost:3000/d/foodexpress-paiement/foodexpress-c2b7-paiement) ou [FoodExpress · Livraison](http://localhost:3000/d/foodexpress-livraison/foodexpress-c2b7-livraison) en lecture seule. [Prometheus](http://localhost:9090/targets) doit afficher les deux cibles `livraison` et `paiement` avec l’état UP. Les deux interfaces sont publiées sur la boucle locale. Aucun compte Grafana n'est nécessaire pour consulter le tableau de bord.

Sur un autre PC, lancer `docker compose up -d --build` depuis la racine. Le conteneur `monitoring-init` initialise trois mots de passe dans des volumes locaux séparés, puis s'arrête avec le code 0. Prometheus lit les métriques toutes les 10 secondes sur le réseau Compose avec un compte réservé à cette tâche. Les données sont conservées sept jours. Sans configuration du fichier de mot de passe, le service refuse l'accès aux métriques. Les API métier restent protégées par Keycloak.

Pour la démonstration, ouvrir le tableau de bord puis utiliser Swagger via le port 8096. Avec un compte livreur, appeler plusieurs fois `GET /api/livreurs/me`. Refaire un appel sans jeton pour voir les erreurs 4xx. Attendre deux collectes pour les débits et les latences. Les graphiques HTTP excluent Actuator et Swagger UI et incluent les rejets de sécurité sans route identifiée. Les temps de réponse restent vides sans trafic.

Pour Paiement, appeler plusieurs fois `GET /api/paiements` avec un compte administrateur via la passerelle. Toutes les 15 secondes, le service compte les paiements dans MongoDB par statut actuel (en attente, acceptés, payés, refusés, remboursés). Dans Grafana, « Payés » inclut les statuts `ACCEPTE` et `PAYE`. Chaque paiement accepté figure donc aussi dans « Payés » dès la même collecte. Les deux chiffres ne s’additionnent pas. Un paiement remboursé sort des deux groupes. Ces compteurs ne contiennent ni identifiants ni montants. Ils restent à zéro sur une base vide. Si le tableau manque après une mise à jour, lancer `docker compose restart grafana`.

Pour Livraison, les compteurs métier sont recalculés depuis PostgreSQL toutes les 15 secondes. Les livraisons terminées représentent le total en base. Les livreurs occupés ont au moins une livraison ASSIGNEE ou EN_COURS. Les livreurs disponibles ont le drapeau disponible. Les valeurs métier sont masquées si la collecte échoue ou si le dernier calcul date de plus de 50 secondes.

## Vérifier RabbitMQ sur un autre PC

Utiliser une copie contenant ces modifications, y compris les nouveaux fichiers Java et `check-rabbitmq.ps1`. À la racine du dépôt dans PowerShell, lancer

```powershell
docker compose up -d --build --wait --wait-timeout 600
.\check-rabbitmq.ps1
```

Dans [Queues and Streams](http://localhost:15673/#/queues), utiliser le compte local `guest` / `guest`. Chaque PC a son propre broker. Compose fixe l'image de gestion RabbitMQ 3.13.7 par son empreinte. Les services déclarent les files durables et les liaisons au démarrage. Le script vérifie les 11 files, leurs consommateurs et les liaisons de `foodexpress.events`. Un compteur **Ready** à zéro est normal après traitement. Regarder **Message rates** pendant le test.

Les ports hôte 5673 et 15673 évitent les conflits avec RabbitMQ installé sur Windows (5672 et 15672). Les conteneurs utilisent toujours rabbitmq:5672. Pour changer les ports hôte, définir RABBITMQ_HOST_PORT et RABBITMQ_MANAGEMENT_PORT dans le fichier .env local. Ne pas copier ce fichier sur un autre PC, car il peut référencer un volume local. Pour suspendre et reprendre en gardant le même broker, utiliser `docker compose stop` et `docker compose start`.

### Notifications dans la barre de navigation

Le service User consomme les événements de livraison, de paiement, d’annulation de commande et de blocage de portefeuille via `user.notifications.queue`. Il conserve les notifications dans MySQL.

Pour tester, ouvrir la session du client dans un navigateur et celle du livreur affecté dans un autre. Démarrer une livraison de test depuis le compte du livreur. La cloche du client affiche le compteur après actualisation automatique (toutes les 10 secondes). Ouvrir une notification pour consulter la commande, ou cliquer sur **Tout marquer comme lu**. Recharger la page pour vérifier que le compteur reste à zéro si aucun nouveau message n’est arrivé.

| Action de test | Effet attendu |
|---|---|
| Valider un compte livreur | `utilisateur.valide` crée le portefeuille avec l'identifiant de la fiche livreur. En cas d'échec de création de la fiche, relancer la synchronisation du livreur. |
| Modifier un produit ou un restaurant | Commande journalise `produit.updated` ou `restaurant.updated`. |
| Passer une commande | Restaurant compte les quantités sur `commande.creee` une fois par commande, sans toucher au stock. Il s'agit des quantités commandées, annulations comprises. |
| Confirmer la commande | Livraison reçoit `commande.confirmee` et conserve la demande dans PostgreSQL tant qu'aucun livreur associé à un compte et disponible ne peut la prendre. Réessai toutes les cinq secondes. |
| Démarrer et terminer | `livraison.demarree` et `livraison.terminee` transmettent les changements de statut à Commande. Portefeuille traite la fin de livraison. |
| Annuler une commande payée en ligne | Paiement reçoit `commande.annulee`, rembourse le paiement accepté sans compensation existante et publie `paiement.rembourse`. Portefeuille journalise le remboursement sans créditer le livreur. |

Pour voir les journaux, lancer `docker compose logs -f commande-service livraison-service paiement-service portefeuille-service`.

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

Autres accès : RabbitMQ http://localhost:15673 (guest / guest).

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
| rabbitmq                | 5673, 15673 | guest / guest                               |
| mysql                   | 3306      | root / (vide) — restaurant_db, user_db        |
| sqlserver               | 1434      | sa / FoodExpress@2026 — commande_db           |
| postgres-livraison      | 5433      | postgres / 0000 — livraison_db                |
| mongo-paiement          | 27017     | paiement_db                                   |
| oracle-portefeuille     | 1522      | portefeuille / portefeuille — FREEPDB1        |

Entre conteneurs, les services utilisent les noms Docker et les ports internes
(`mysql:3306`, `sqlserver:1433`, `postgres-livraison:5432`, `oracle-portefeuille:1521`,
`keycloak:8080`, …) : ces valeurs sont fixées dans le `docker-compose.yml` et surchargent
les `application.properties` (qui restent en `localhost` pour le lancement hors Docker).

### Test sur téléphone (Windows, Wi-Fi privé)

Après le démarrage de Compose, lancer `.\mobile.ps1` depuis la racine du projet. Si nécessaire, préciser l’adresse IPv4 du PC avec `-Ip 192.168.100.170` (exemple). Utiliser l’URL HTTPS affichée sur le téléphone connecté au même réseau. Le PC conserve http://localhost:4200.

Le script utilise OpenSSL (Git pour Windows), le compte de démarrage du Keycloak local et un certificat de test auto-signé valable 30 jours. Comparer l’empreinte SHA-256 affichée par le script avec celle du certificat avant de se connecter. Utiliser uniquement des comptes de démonstration. Ne jamais partager la clé privée dans .mobile. Relancer le script après une modification de l’IP ou une recréation du frontend. Pour retirer la redirection mobile de Keycloak et rétablir le frontend standard, lancer `.\mobile.ps1 -Stop` avant de quitter le Wi-Fi.
