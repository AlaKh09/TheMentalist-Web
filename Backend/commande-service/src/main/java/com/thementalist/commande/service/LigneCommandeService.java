package com.thementalist.commande.service;

import com.thementalist.commande.dto.LigneRequest;
import com.thementalist.commande.dto.LigneResponse;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.LigneCommande;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.CommandeInvalideException;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.repository.CommandeRepository;
import com.thementalist.commande.repository.LigneCommandeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LigneCommandeService {
    private final CommandeService commandeService;
    private final CommandeRepository commandeRepository;
    private final LigneCommandeRepository ligneRepository;
    private final ProduitVerifier produitVerifier;

    public LigneCommandeService(
            CommandeService commandeService,
            CommandeRepository commandeRepository,
            LigneCommandeRepository ligneRepository,
            ProduitVerifier produitVerifier
    ) {
        this.commandeService = commandeService;
        this.commandeRepository = commandeRepository;
        this.ligneRepository = ligneRepository;
        this.produitVerifier = produitVerifier;
    }

    @Transactional(readOnly = true)
    public List<LigneResponse> lister(Long commandeId) {
        return commandeService.trouverEntiteAutorisee(commandeId).getLignes().stream()
                .map(LigneResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LigneResponse trouver(Long commandeId, Long ligneId) {
        commandeService.trouverEntiteAutorisee(commandeId);
        return LigneResponse.from(trouverLigne(commandeId, ligneId));
    }

    public LigneResponse ajouter(Long commandeId, LigneRequest request) {
        Commande commande = commandeModifiable(commandeId);
        LigneCommande ligne = produitVerifier.construireLigne(commande.getRestaurantId(), request);
        commande.ajouterLigne(ligne);
        commande.recalculerMontantTotal();
        // persist de la ligne elle-même : l'id IDENTITY est rempli sur l'instance renvoyée
        // (le flush enregistre aussi le nouveau montant total de la commande)
        LigneCommande enregistree = ligneRepository.saveAndFlush(ligne);
        return LigneResponse.from(enregistree);
    }

    public LigneResponse modifier(Long commandeId, Long ligneId, LigneRequest request) {
        Commande commande = commandeModifiable(commandeId);
        LigneCommande ligne = trouverLigne(commandeId, ligneId);
        if (!ligne.getProduitId().equals(request.produitId())) {
            throw new CommandeInvalideException(
                    "Le produit d'une ligne ne peut pas être changé (supprimez la ligne et ajoutez-en une autre)"
            );
        }
        ligne.setQuantite(request.quantite());
        commande.recalculerMontantTotal();
        commandeRepository.save(commande);
        return LigneResponse.from(ligne);
    }

    public void supprimer(Long commandeId, Long ligneId) {
        Commande commande = commandeModifiable(commandeId);
        LigneCommande ligne = trouverLigne(commandeId, ligneId);
        if (commande.getLignes().size() <= 1) {
            throw new TransitionInvalideException(
                    "Impossible de supprimer la dernière ligne : annulez ou supprimez la commande"
            );
        }
        commande.getLignes().remove(ligne);
        commande.recalculerMontantTotal();
        commandeRepository.save(commande);
    }

    /** Ajout, modification et suppression seulement si la commande est CREEE. */
    private Commande commandeModifiable(Long commandeId) {
        Commande commande = commandeService.trouverEntiteAutorisee(commandeId);
        if (commande.getStatut() != StatutCommande.CREEE) {
            throw new TransitionInvalideException(
                    "Les lignes ne peuvent être modifiées que si la commande est au statut CREEE (statut actuel : "
                            + commande.getStatut() + ")"
            );
        }
        return commande;
    }

    private LigneCommande trouverLigne(Long commandeId, Long ligneId) {
        return ligneRepository.findByIdAndCommande_Id(ligneId, commandeId)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Ligne " + ligneId + " introuvable dans la commande " + commandeId
                ));
    }
}
