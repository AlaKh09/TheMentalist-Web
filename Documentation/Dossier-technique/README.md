# FoodExpress, dossier technique de validation

**TheMentalist, 4DAS14-G4**
Un client choisit un plat et suit sa commande. Le livreur consulte son trajet, échange avec le client et reçoit son gain à la fin de la course.

[Architecture et séquence](../Diagrams/architecture.md) · [Installation et comptes de démonstration](../../DOCKER.md) · [Soutenance](../Presentation/index.html)

## 1. Découpage et données

| Service | Données | Responsabilité |
|---|---|---|
| User | MySQL, user_db | Profils et rapprochement avec le compte Keycloak |
| Restaurant | MySQL, restaurant_db | Établissements, menu et disponibilité des produits |
| Commande | SQL Server | Lignes, montant et transitions de la commande |
| Paiement | MongoDB | Paiement simulé, décision et compensation |
| Livraison | PostgreSQL | Livreurs, affectations, messages et suivi |
| Portefeuille | Oracle | Caisse du livreur, historique des gains et retraits |

Angular envoie les requêtes métier à la Gateway sur le port 8096. Les routes `lb://` utilisent les instances que les services déclarent dans Eureka. Chaque service conserve les identifiants externes utiles. Par exemple, Livraison connaît le numéro de commande et demande le montant à Commande via OpenFeign.

Les clients internes de Commande ciblent désormais `user-service` et `livraison-service`. Leurs `contextId` distincts évitent les collisions de configuration avec les autres clients. Les appels internes concernés transmettent la clé de service. Les appels faits au nom d’un utilisateur transmettent son JWT quand l’API le demande.

## 2. Parcours en ligne

1. Le client valide le panier avec une adresse et un point GPS. Commande vérifie le profil et les produits.
2. Paiement crée une fiche EN_ATTENTE. Le bouton Payer appelle `POST /api/paiements/{id}/simulation`. Le service rapproche le client connecté, la commande CREEE, le mode EN_LIGNE_SIMULE et le montant. MongoDB conditionne la mise à jour au statut EN_ATTENTE pour éviter deux validations simultanées par ce bouton.
3. Le premier paiement attend la décision de l’administrateur dans la page Paiements. Un refus de la carte fictive laisse la commande ouverte pour un nouvel essai. Après une première approbation, les nouveaux paiements simulés du même client sont automatiques. En cas d’acceptation, Paiement publie `paiement.accepte` sur `foodexpress.events`. Commande confirme la commande et publie `commande.confirmee`. La confirmation administrative reste réservée au rôle ADMIN. Le parcours simule un paiement sans débit bancaire.
4. Livraison conserve la demande et réessaie toutes les cinq secondes si aucun livreur ne convient. Le service écarte les livreurs indisponibles, sans compte ou bloqués. Il privilégie la caisse la moins chargée en espèces puis le plus petit identifiant.
5. Le livreur affecté démarre la course, puis la termine. Les événements `livraison.demarree` et `livraison.terminee` font évoluer la commande. La fin de course libère le livreur.
6. Portefeuille consomme le même événement final dans une file distincte. Il vérifie si un gain existe pour la livraison avant de créditer la caisse. Le gain normal correspond à 5 % du montant de commande, arrondi au millime. Le montant encaissé en espèces reste une donnée distincte.

## 3. Sécurité et résilience

Dans [Swagger](http://localhost:8096/swagger-ui/index.html?urls.primaryName=Livraison), choisir Livraison puis Authorize. Keycloak utilise le flux de code d’autorisation avec PKCE. Les services interprètent les rôles du JWT et contrôlent aussi le propriétaire de la ressource. Le script local utilise les comptes de test du realm exporté. Il ne journalise aucun jeton.

| Vérification | Résultat attendu |
|---|---|
| Liste des livraisons ou portefeuilles sans jeton | 401 |
| Même lecture avec le rôle CLIENT | 403 |
| Même lecture avec le rôle ADMIN | 200 |
| Création manuelle pour une commande absente avec ADMIN | 404 |
| Même demande pendant l’arrêt de Commande | 503 |
| Après réinscription et mise à jour des caches | 404 |

`ApiExceptionHandler` convertit les erreurs métier en Problem Details. Un conflit de transition vaut 409. Les refus de sécurité peuvent intervenir avant le contrôleur. Après un redémarrage, Docker peut déclarer le service sain avant que la Gateway ait renouvelé sa liste d’instances.

Les notifications de Livraison partent après validation de la transaction PostgreSQL. Une erreur de publication est journalisée. Un arrêt du broker à cet instant peut faire perdre un événement. Une table d’événements à republier permettrait de couvrir cette fenêtre.

## 4. Démonstration reproductible

Depuis la racine, démarrer le projet selon [DOCKER.md](../../DOCKER.md). Attendre les services sains et vérifier [Eureka](http://localhost:8761). Utiliser deux profils de navigateur pour conserver des sessions séparées.

1. Dans [FoodExpress](http://localhost:4200), choisir un restaurant ouvert et un plat disponible. Valider une commande en ligne avec un client de test. Remplir la carte de test puis cliquer sur Payer. Pour un client non vérifié, accepter la demande dans la page Paiements avec le compte administrateur. Relever le numéro de commande.
2. Identifier le livreur affecté dans la vue administrateur. Se connecter avec son compte. Vérifier le trajet et le chat avant de démarrer puis de terminer la livraison.
3. Vérifier le statut Livrée côté client puis consulter les transactions du livreur. Dans [RabbitMQ](http://localhost:15672/#/queues), une file vide avec consommateur actif est normale après traitement.
4. Lancer les contrôles ci-dessous. Remplacer 10009 par le numéro de la nouvelle commande en ligne. L’option Panne interrompt brièvement Commande et la relance dans un bloc finally. La réserver à une session locale sans commandes concurrentes.

```powershell
.\Documentation\Dossier-technique\validation.ps1
.\Documentation\Dossier-technique\validation.ps1 -CommandeId 10009
.\Documentation\Dossier-technique\validation.ps1 -Panne
docker compose logs --since 15m livraison-service commande-service portefeuille-service
```

## 5. Résultats locaux et supervision

Le 29 décembre 2026, la commande simulée 10009 de 15 DT a produit la livraison 11 pour le livreur 1. Les journaux montrent l’affectation puis la fin de course. Commande a atteint LIVREE et Portefeuille a enregistré une seule transaction GAIN_LIVRAISON de 0,750 DT. Ces identifiants sont propres au jeu local. Les suites Maven ont réussi pour Livraison (16 tests), Paiement (13) et Commande (2).

[Prometheus](http://localhost:9090/targets) interroge Livraison et Paiement toutes les dix secondes. [Grafana](http://localhost:3000) affiche les erreurs HTTP, les latences, la mémoire et les indicateurs métier. La vue Payés inclut les acceptations. Additionner Acceptés et Payés compterait deux fois les mêmes opérations.

## 6. Préparation individuelle de Yassine

**Pourquoi utiliser Feign et RabbitMQ ensemble ?**
Le montant doit être connu avant de calculer le gain. Feign donne cette réponse immédiatement. Après la clôture, Commande et Portefeuille peuvent traiter le même événement chacun à son rythme.

**Comment distinguer les identifiants ?**
La commande 10009 identifie l’achat. La livraison 11 identifie la course. Le livreur 1 identifie la fiche du coursier. Son compte User possède encore un autre identifiant. Le JWT désigne l’utilisateur connecté.

**Où modifier l’affectation ?**
Ouvrir `LivraisonService.assignerAutomatiquement`. Montrer le filtre des livreurs éligibles et le comparateur de caisse. Pour changer le départage, modifier le comparateur et ajouter un test avec deux livreurs à égalité.

**Comment diagnostiquer un 503 ?**
Vérifier successivement la santé Docker, l’inscription Eureka, les journaux du service appelé et le résultat via la Gateway. Rejouer la même requête après récupération.

**Quelles preuves montrer ?**
Ouvrir le contrôleur, le service, le repository, les DTO, `LivraisonWorkflowTests` et `LivraisonRabbitConfig`. Montrer l’historique personnel avec `git log --oneline -- Backend/livraison-service` et les éventuelles revues GitHub. Expliquer en direct une modification et relancer le test concerné.
