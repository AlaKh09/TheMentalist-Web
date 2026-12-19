# Paiement simulé et Commande

## Deux modes de lancement sur ce poste

Dans le projet IntelliJ **Backend**, sélectionner **FoodExpress - Docker** ou **FoodExpress - IntelliJ**, puis Run. Attendre la fin du démarrage avant de changer de mode. Pour lancer Docker sans ouvrir IntelliJ, double-cliquer sur [Docker.cmd](docker-local/Docker.cmd). Le bouton Start de Docker Desktop seul ne libère pas les ports occupés par IntelliJ.

Le groupe Docker **foodexpress** contient les huit applications, Keycloak et son propre RabbitMQ. Le mode IntelliJ utilise le service RabbitMQ Windows. Docker Desktop doit rester ouvert pour les deux modes car ils partagent les conteneurs existants **Paiementdb** et **foodexpress-keycloak-8090** sur le réseau **paiement-network**. Les configurations de lancement IntelliJ sont locales à ce poste.

Les deux modes utilisent les ports 8081 à 8086, 8096 et 8761. Le passage à Docker arrête les processus de test IntelliJ de ce projet. Le retour à IntelliJ arrête les huit applications Docker et leur broker RabbitMQ. Les bases H2 sont temporaires et les paiements restent dans MongoDB. Après un redémarrage, un numéro de commande réutilisé peut donc avoir un paiement existant.

Les images correspondent au dernier build. Après modification du code, depuis le dossier **Backend/paiement-service/docker-local** avec Java 17 et Maven, exécuter dans PowerShell

```powershell
.\Build.ps1
docker compose build
.\Docker.cmd
```

Le script utilise le wrapper Maven par défaut. Pour utiliser une autre installation, passer le chemin de mvn.cmd au paramètre -Maven. Le build local utilise le pilote H2 2.4.240 du cache Maven du poste. Le fichier Compose de ce dossier est indépendant du fichier à la racine du projet.

Le conteneur Keycloak vierge ne contient pas le realm FoodExpress. Utiliser le realm `foodexpress` sur le port 8090, avec un utilisateur ayant le rôle de realm `CLIENT` ou `ADMIN`. Pour Swagger, le client public `foodexpress-client` doit accepter le flux Authorization Code avec PKCE et la redirection `http://localhost:8096/swagger-ui/oauth2-redirect.html`.

## Vérification via la passerelle

Ouvrir [Swagger](http://localhost:8096/swagger-ui.html) et utiliser Authorize. Pour les appels HTTP directs via le port 8096, envoyer le jeton Keycloak dans `Authorization: Bearer <jeton>`.

1. Créer une commande avec `POST /api/commandes` et conserver son identifiant numérique.

   ```json
   {"clientId":7,"restaurantId":1,"adresseLivraison":"Tunis","modePaiement":"EN_LIGNE_SIMULE","lignes":[{"produitId":1,"quantite":2}]}
   ```

2. Appeler `POST /api/paiements` avec `{"commandeId":42}` en remplaçant 42 par cet identifiant. Vérifier le montant fourni par Commande et garder le champ `id` du paiement.
3. Appeler `POST /api/paiements/{id}/confirmation` sans corps. Vérifier le statut `ACCEPTE`, puis `GET /api/commandes/42` après traitement du message `paiement.accepte`. La commande doit passer de `CREEE` à `CONFIRMEE`.
4. Pour tester le refus sur un autre paiement en attente, utiliser un compte ADMIN et `PUT /api/paiements/{id}` avec `{"statut":"REFUSE"}`. Commande reçoit `paiement.refuse`.
5. Pour rembourser un paiement accepté, utiliser un compte ADMIN et `POST /api/paiements/{id}/compensations` avec `{"motif":"Test"}`. Le message `paiement.rembourse` est destiné à la file `portefeuille.rembourse.queue`. Le service Portefeuille actuel gère les livreurs et ne crédite pas les clients.

Les événements utilisent l’échange RabbitMQ `foodexpress.events`. Aucun débit bancaire réel n’est effectué.
