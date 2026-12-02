package com.thementalist.commande.service;

import com.thementalist.commande.client.ProduitDto;
import com.thementalist.commande.client.RestaurantClient;
import com.thementalist.commande.client.UtilisateurClient;
import com.thementalist.commande.dto.CommandeRequest;
import com.thementalist.commande.dto.CommandeResponse;
import com.thementalist.commande.dto.LigneRequest;
import com.thementalist.commande.entity.AnnulationCommande;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.LigneCommande;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.CommandeInvalideException;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.ServiceIndisponibleException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.repository.AnnulationCommandeRepository;
import com.thementalist.commande.repository.CommandeRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class CommandeService {
    private final CommandeRepository commandeRepository;
    private final AnnulationCommandeRepository annulationRepository;
    private final RestaurantClient restaurantClient;
    private final UtilisateurClient utilisateurClient;
    private final boolean verifierClient;
    private final boolean verifierProduits;

    public CommandeService(
            CommandeRepository commandeRepository,
            AnnulationCommandeRepository annulationRepository,
            RestaurantClient restaurantClient,
            UtilisateurClient utilisateurClient,
            @Value("${foodexpress.verifier-client:false}") boolean verifierClient,
            @Value("${foodexpress.verifier-produits:true}") boolean verifierProduits
    ) {
        this.commandeRepository = commandeRepository;
        this.annulationRepository = annulationRepository;
        this.restaurantClient = restaurantClient;
        this.utilisateurClient = utilisateurClient;
        this.verifierClient = verifierClient;
        this.verifierProduits = verifierProduits;
    }

    public CommandeResponse creer(CommandeRequest request) {
        if (verifierClient) {
            try {
                utilisateurClient.trouverUtilisateur(request.clientId());
            } catch (FeignException.NotFound exception) {
                throw new CommandeInvalideException("Client introuvable");
            } catch (FeignException exception) {
                throw new ServiceIndisponibleException("Le service utilisateur est indisponible");
            }
        }

        Commande commande = new Commande();
        commande.setClientId(request.clientId());
        commande.setRestaurantId(request.restaurantId());
        commande.setAdresseLivraison(request.adresseLivraison());
        commande.setModePaiement(request.modePaiement());
        commande.setStatut(StatutCommande.CREEE);
        commande.setDateCreation(LocalDateTime.now());

        BigDecimal montantTotal = BigDecimal.ZERO;
        for (LigneRequest ligneRequest : request.lignes()) {
            String nomProduit = "Produit " + ligneRequest.produitId();
            Double prixUnitaire = 10.0;

            if (verifierProduits) {
                ProduitDto produit;
                try {
                    produit = restaurantClient.trouverProduit(ligneRequest.produitId());
                } catch (FeignException.NotFound exception) {
                    throw new CommandeInvalideException("Produit introuvable: " + ligneRequest.produitId());
                } catch (FeignException exception) {
                    throw new ServiceIndisponibleException("Le service restaurant est indisponible");
                }

                if (produit == null || produit.nom() == null || produit.prix() == null) {
                    throw new ServiceIndisponibleException("Le service restaurant a renvoyé un produit incomplet");
                }
                if (!Boolean.TRUE.equals(produit.disponibilite())) {
                    throw new CommandeInvalideException("Produit non disponible: " + ligneRequest.produitId());
                }
                if (!request.restaurantId().equals(produit.restaurantId())) {
                    throw new CommandeInvalideException("Le produit n'appartient pas au restaurant demandé");
                }
                nomProduit = produit.nom();
                prixUnitaire = produit.prix();
            }

            commande.ajouterLigne(new LigneCommande(
                    ligneRequest.produitId(),
                    nomProduit,
                    prixUnitaire,
                    ligneRequest.quantite()
            ));
            montantTotal = montantTotal.add(
                    BigDecimal.valueOf(prixUnitaire).multiply(BigDecimal.valueOf(ligneRequest.quantite()))
            );
        }

        commande.setMontantTotal(montantTotal.setScale(3, RoundingMode.HALF_UP).doubleValue());
        if (commande.getModePaiement() == com.thementalist.commande.entity.ModePaiement.ESPECES) {
            commande.setStatut(StatutCommande.CONFIRMEE);
        }
        return CommandeResponse.from(commandeRepository.save(commande));
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(Long id) {
        return CommandeResponse.from(trouverEntite(id));
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister(Long clientId, Long restaurantId) {
        List<Commande> commandes;
        if (clientId != null) {
            commandes = commandeRepository.findByClientIdOrderByDateCreationDesc(clientId);
        } else if (restaurantId != null) {
            commandes = commandeRepository.findByRestaurantIdOrderByDateCreationDesc(restaurantId);
        } else {
            commandes = commandeRepository.findAll();
        }

        return commandes.stream()
                .filter(commande -> restaurantId == null || restaurantId.equals(commande.getRestaurantId()))
                .map(CommandeResponse::from)
                .toList();
    }

    public CommandeResponse changerStatut(Long id, StatutCommande nouveauStatut) {
        Commande commande = trouverEntite(id);
        if (nouveauStatut == StatutCommande.ANNULEE
                || !commande.getStatut().peutPasserA(nouveauStatut)) {
            throw new TransitionInvalideException(
                    "Transition impossible de " + commande.getStatut() + " vers " + nouveauStatut
            );
        }
        commande.setStatut(nouveauStatut);
        if (nouveauStatut == StatutCommande.LIVREE) {
            commande.setDateLivraison(LocalDateTime.now());
        }
        return CommandeResponse.from(commandeRepository.save(commande));
    }

    public CommandeResponse annuler(Long id, String motif) {
        Commande commande = trouverEntite(id);
        if (commande.getStatut() != StatutCommande.CREEE
                && commande.getStatut() != StatutCommande.CONFIRMEE) {
            throw new TransitionInvalideException(
                    "Une commande ne peut être annulée que si elle est créée ou confirmée"
            );
        }
        annulationRepository.save(new AnnulationCommande(commande, motif));
        commande.setStatut(StatutCommande.ANNULEE);
        return CommandeResponse.from(commandeRepository.save(commande));
    }

    public void supprimer(Long id) {
        Commande commande = trouverEntite(id);
        annulationRepository.deleteByCommande_Id(id);
        commandeRepository.delete(commande);
    }

    private Commande trouverEntite(Long id) {
        return commandeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable: " + id));
    }
}
