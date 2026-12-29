# FoodExpress en exécution

## Accès aux six services métier

```mermaid
flowchart LR
  A[Angular 4200] -->|Connexion| K[Keycloak 8090]
  A -->|HTTP avec JWT| G[Gateway 8096]
  G -->|Découverte| E[Eureka 8761]
  G --> U[User 8081]
  G --> R[Restaurant 8082]
  G --> C[Commande 8083]
  G --> P[Paiement 8084]
  G --> L[Livraison 8085]
  G --> W[Portefeuille 8086]
  U --> DBU[(MySQL user_db)]
  R --> DBR[(MySQL restaurant_db)]
  C --> DBC[(SQL Server)]
  P --> DBP[(MongoDB)]
  L --> DBL[(PostgreSQL)]
  W --> DBW[(Oracle)]
  F[Grafana 3000] --> M[Prometheus 9090]
  M -->|Collecte| P
  M -->|Collecte| L
```

La Gateway choisit une instance avec les routes `lb://`. Les appels internes OpenFeign utilisent les noms de service. Les échanges asynchrones figurent ci-dessous.

## Paiement simulé et livraison

```mermaid
sequenceDiagram
  actor Client
  participant G as Gateway
  participant C as Commande
  participant P as Paiement
  participant B as RabbitMQ
  participant L as Livraison
  actor D as Livreur
  participant W as Portefeuille
  Client->>G: Valider le panier
  G->>C: Créer la commande
  C-->>G: Identifiant et montant
  Client->>G: Payer en ligne
  G->>P: Créer puis simuler le paiement
  P->>C: Vérifier la commande avec le JWT
  opt Première validation du client
    P-->>G: En attente
    G->>P: Décision de l’administrateur
    break Carte refusée
      P->>B: paiement.refuse avec motif de nouvel essai
      B->>C: Conserver la commande ouverte
    end
  end
  P->>B: paiement.accepte
  B->>C: Confirmer la commande
  C->>B: commande.confirmee
  B->>L: Enregistrer la demande
  L->>W: Lire les caisses
  alt Livreur éligible
    L->>B: livraison.assignee
  else Aucun livreur disponible
    L->>L: Conserver la demande et réessayer
  end
  opt Après affectation
    D->>G: Démarrer
    G->>L: Vérifier la course
    L->>B: livraison.demarree
    B->>C: Passer en livraison
    D->>G: Terminer
    G->>L: Clôturer la livraison
    L->>C: Lire le total et vérifier le statut
    L->>B: livraison.terminee
    B->>C: Marquer la commande livrée
    B->>W: Créditer le gain du livreur
  end
```

## Cycle de vie normal

```mermaid
stateDiagram-v2
  [*] --> ASSIGNEE : Affectation
  ASSIGNEE --> EN_COURS : Démarrer
  EN_COURS --> LIVREE : Terminer
  LIVREE --> [*]
```

Une annulation suit une branche distincte. Un livreur ne peut pas terminer directement une course au statut ASSIGNEE.
