package com.thementalist.portefeuille.service;

import com.thementalist.portefeuille.client.LivreurClient;
import com.thementalist.portefeuille.client.LivreurDto;
import com.thementalist.portefeuille.client.UtilisateurClient;
import com.thementalist.portefeuille.client.UtilisateurDto;
import com.thementalist.portefeuille.dto.AjustementRequest;
import com.thementalist.portefeuille.dto.GainsResponse;
import com.thementalist.portefeuille.dto.PortefeuilleRequest;
import com.thementalist.portefeuille.dto.PortefeuilleResponse;
import com.thementalist.portefeuille.dto.RetraitRequest;
import com.thementalist.portefeuille.dto.TransactionResponse;
import com.thementalist.portefeuille.entity.Portefeuille;
import com.thementalist.portefeuille.entity.Transaction;
import com.thementalist.portefeuille.entity.TypeTransaction;
import com.thementalist.portefeuille.exception.ConflitException;
import com.thementalist.portefeuille.exception.RequeteInvalideException;
import com.thementalist.portefeuille.exception.RessourceIntrouvableException;
import com.thementalist.portefeuille.exception.ServiceIndisponibleException;
import com.thementalist.portefeuille.repository.PortefeuilleRepository;
import com.thementalist.portefeuille.repository.TransactionRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Portefeuille des livreurs. Les montants sont calculés en BigDecimal,
 * arrondis à 3 décimales (comme le dinar tunisien).
 * Les transactions forment un journal : on en ajoute, on ne les modifie jamais.
 */
@Service
@Transactional
public class PortefeuilleService {
    private static final Logger log = LoggerFactory.getLogger(PortefeuilleService.class);

    /** Bornes utilisées quand la période n'est pas précisée. */
    private static final LocalDateTime DEBUT_MIN = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime FIN_MAX = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    private final PortefeuilleRepository portefeuilleRepository;
    private final TransactionRepository transactionRepository;
    private final UtilisateurClient utilisateurClient;
    private final LivreurClient livreurClient;
    private final boolean verifierLivreur;

    public PortefeuilleService(
            PortefeuilleRepository portefeuilleRepository,
            TransactionRepository transactionRepository,
            UtilisateurClient utilisateurClient,
            LivreurClient livreurClient,
            @Value("${portefeuille.verifier-livreur:false}") boolean verifierLivreur
    ) {
        this.portefeuilleRepository = portefeuilleRepository;
        this.transactionRepository = transactionRepository;
        this.utilisateurClient = utilisateurClient;
        this.livreurClient = livreurClient;
        this.verifierLivreur = verifierLivreur;
    }

    // ===================== CRUD portefeuille =====================

    public PortefeuilleResponse creer(PortefeuilleRequest request) {
        if (portefeuilleRepository.existsByLivreurId(request.livreurId())) {
            throw new ConflitException("Le livreur " + request.livreurId() + " a déjà un portefeuille");
        }
        Portefeuille portefeuille = portefeuilleRepository.save(new Portefeuille(request.livreurId()));
        return versResponse(portefeuille);
    }

    @Transactional(readOnly = true)
    public List<PortefeuilleResponse> lister() {
        return portefeuilleRepository.findAll().stream()
                .map(this::versResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PortefeuilleResponse trouverParLivreur(Long livreurId) {
        return versResponse(trouverEntite(livreurId));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> transactions(Long livreurId) {
        Portefeuille portefeuille = trouverEntite(livreurId);
        return transactionRepository.findByPortefeuille_IdOrderByDateTransactionDesc(portefeuille.getId()).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse transaction(Long livreurId, Long transactionId) {
        Portefeuille portefeuille = trouverEntite(livreurId);
        return transactionRepository.findByIdAndPortefeuille_Id(transactionId, portefeuille.getId())
                .map(TransactionResponse::from)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Transaction " + transactionId + " introuvable pour le livreur " + livreurId));
    }

    /**
     * Les transactions sont un journal comptable : elles ne sont jamais supprimées.
     * Un portefeuille ne peut donc être supprimé que s'il n'a aucune transaction (donc un solde à 0).
     */
    public void supprimer(Long livreurId) {
        Portefeuille portefeuille = trouverEntite(livreurId);
        long nombre = transactionRepository.countByPortefeuille_Id(portefeuille.getId());
        if (nombre > 0) {
            throw new ConflitException("Impossible de supprimer le portefeuille : il contient "
                    + nombre + " transaction(s) (journal comptable)");
        }
        portefeuilleRepository.delete(portefeuille);
    }

    /** Crée le portefeuille s'il n'existe pas. Renvoie false s'il existait déjà. */
    public boolean creerSiAbsent(Long livreurId) {
        if (portefeuilleRepository.existsByLivreurId(livreurId)) {
            return false;
        }
        portefeuilleRepository.save(new Portefeuille(livreurId));
        return true;
    }

    // ===================== Opérations =====================

    /**
     * Crédite le gain d'une livraison. Crée le portefeuille s'il n'existe pas.
     * Idempotent : un seul GAIN_LIVRAISON par livraisonId (un message reçu deux fois ne crédite qu'une fois).
     */
    public GainResultat crediterGain(Long livreurId, Long livraisonId, Double montant) {
        if (livreurId == null || livraisonId == null || montant == null || montant <= 0) {
            throw new RequeteInvalideException("livreurId, livraisonId et un montant positif sont obligatoires");
        }
        Portefeuille portefeuille = portefeuilleRepository.findByLivreurId(livreurId)
                .orElseGet(() -> {
                    log.info("Création automatique du portefeuille du livreur {}", livreurId);
                    return portefeuilleRepository.save(new Portefeuille(livreurId));
                });

        if (transactionRepository.existsByLivraisonIdAndType(livraisonId, TypeTransaction.GAIN_LIVRAISON)) {
            log.info("Gain de la livraison {} déjà crédité : rien à faire", livraisonId);
            Transaction existante = transactionRepository
                    .findFirstByLivraisonIdAndType(livraisonId, TypeTransaction.GAIN_LIVRAISON)
                    .orElseThrow();
            return new GainResultat(TransactionResponse.from(existante), false);
        }

        BigDecimal gain = arrondir(montant);
        TransactionResponse transaction = enregistrer(portefeuille, livraisonId, gain,
                TypeTransaction.GAIN_LIVRAISON, "Gain de la livraison " + livraisonId);
        log.info("Livreur {} crédité de {} (livraison {})", livreurId, gain, livraisonId);
        return new GainResultat(transaction, true);
    }

    /** nouveau = false si la livraison avait déjà été créditée (transaction existante renvoyée). */
    private static final double PLAFOND_ESPECES = 500.0;

    public boolean encaisser(Long livreurId, Double montant) {
        if (montant == null || montant <= 0) return false;
        Portefeuille p = trouverEntite(livreurId);
        double total = arrondir(p.getEspeces()).add(arrondir(montant)).doubleValue();
        p.setEspeces(total);
        boolean nouveauBlocage = total >= PLAFOND_ESPECES && !Boolean.TRUE.equals(p.getBloque());
        if (nouveauBlocage) p.setBloque(true);
        portefeuilleRepository.save(p);
        return nouveauBlocage;
    }

    /** ADMIN : le livreur a versé les espèces, le compte est débloqué. */
    public PortefeuilleResponse verser(Long livreurId) {
        Portefeuille p = trouverEntite(livreurId);
        p.setEspeces(0.0);
        p.setBloque(false);
        return versResponse(portefeuilleRepository.save(p));
    }

    public record GainResultat(TransactionResponse transaction, boolean nouveau) {
    }

    public TransactionResponse retirer(Long livreurId, RetraitRequest request) {
        if (verifierLivreur) {
            verifierLivreur(livreurId);
        }
        Portefeuille portefeuille = trouverEntite(livreurId);
        BigDecimal retrait = arrondir(request.montant());
        if (arrondir(portefeuille.getSolde()).compareTo(retrait) < 0) {
            throw new ConflitException("Solde insuffisant : solde " + portefeuille.getSolde()
                    + ", retrait demandé " + retrait);
        }
        String description = request.description() == null || request.description().isBlank()
                ? "Retrait"
                : request.description();
        return enregistrer(portefeuille, null, retrait.negate(), TypeTransaction.RETRAIT, description);
    }

    public TransactionResponse ajuster(Long livreurId, AjustementRequest request) {
        Portefeuille portefeuille = trouverEntite(livreurId);
        BigDecimal ajustement = arrondir(request.montant());
        if (arrondir(portefeuille.getSolde()).add(ajustement).compareTo(BigDecimal.ZERO) < 0) {
            throw new ConflitException("Ajustement refusé : le solde deviendrait négatif");
        }
        return enregistrer(portefeuille, null, ajustement, TypeTransaction.AJUSTEMENT, request.motif());
    }

    /** Total et nombre des GAIN_LIVRAISON, sur une période optionnelle. */
    @Transactional(readOnly = true)
    public GainsResponse gains(Long livreurId, LocalDateTime debut, LocalDateTime fin) {
        if (debut != null && fin != null && debut.isAfter(fin)) {
            throw new RequeteInvalideException("La date de début doit être avant la date de fin");
        }
        Portefeuille portefeuille = trouverEntite(livreurId);
        LocalDateTime de = debut != null ? debut : DEBUT_MIN;
        LocalDateTime a = fin != null ? fin : FIN_MAX;

        Double total = transactionRepository.sommeParTypeEtPeriode(
                portefeuille.getId(), TypeTransaction.GAIN_LIVRAISON, de, a);
        long nombre = transactionRepository.compterParTypeEtPeriode(
                portefeuille.getId(), TypeTransaction.GAIN_LIVRAISON, de, a);

        return new GainsResponse(livreurId, arrondir(total).doubleValue(), nombre, debut, fin);
    }

    // ===================== Outils =====================

    @Transactional(readOnly = true)
    public Portefeuille trouverEntite(Long livreurId) {
        return portefeuilleRepository.findByLivreurId(livreurId)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucun portefeuille pour le livreur " + livreurId));
    }

    /** Ajoute une ligne au journal et met à jour le solde. */
    private TransactionResponse enregistrer(Portefeuille portefeuille, Long livraisonId, BigDecimal montant,
                                            TypeTransaction type, String description) {
        Transaction transaction = transactionRepository.save(
                new Transaction(portefeuille, livraisonId, montant.doubleValue(), type, description));
        BigDecimal nouveauSolde = arrondir(portefeuille.getSolde()).add(montant);
        portefeuille.setSolde(nouveauSolde.setScale(3, RoundingMode.HALF_UP).doubleValue());
        portefeuilleRepository.save(portefeuille);
        return TransactionResponse.from(transaction);
    }

    /**
     * livreurId = id de l'entité Livreur (livraison-service), pas l'iduser du user-service :
     * 1) livraison-service GET /api/livreurs/{livreurId} -> clientid (iduser) ;
     * 2) user-service GET /api/User/afficheruser/{clientid} -> statut.
     * Si clientid est absent et que l'appelant est le LIVREUR lui-même : GET /api/User/me.
     * Les deux appels relaient le jeton de la requête (FeignConfig).
     */
    private void verifierLivreur(Long livreurId) {
        LivreurDto livreurLivraison;
        try {
            livreurLivraison = livreurClient.trouverLivreur(livreurId);
        } catch (FeignException.NotFound exception) {
            throw new RessourceIntrouvableException("Livreur introuvable: " + livreurId);
        } catch (FeignException exception) {
            throw new ServiceIndisponibleException("Le service livraison est indisponible");
        }
        if (livreurLivraison == null) {
            throw new RessourceIntrouvableException("Livreur introuvable: " + livreurId);
        }

        UtilisateurDto livreur;
        try {
            if (livreurLivraison.clientid() != null) {
                livreur = utilisateurClient.trouverUtilisateur(livreurLivraison.clientid());
            } else if (appelantALeRole("ROLE_LIVREUR")) {
                livreur = utilisateurClient.moi();
            } else {
                log.warn("Livreur {} sans compte utilisateur (clientid) : statut non vérifié", livreurId);
                return;
            }
        } catch (FeignException.NotFound exception) {
            throw new RessourceIntrouvableException("Compte utilisateur du livreur introuvable: " + livreurId);
        } catch (FeignException exception) {
            throw new ServiceIndisponibleException("Le service utilisateur est indisponible");
        }
        if (livreur == null) {
            throw new RessourceIntrouvableException("Compte utilisateur du livreur introuvable: " + livreurId);
        }
        if ("Bloque".equalsIgnoreCase(livreur.statut())) {
            throw new ConflitException("Livreur bloqué : retrait impossible");
        }
    }

    private static boolean appelantALeRole(String role) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private PortefeuilleResponse versResponse(Portefeuille portefeuille) {
        long nombre = portefeuille.getId() == null ? 0 : transactionRepository.countByPortefeuille_Id(portefeuille.getId());
        return PortefeuilleResponse.from(portefeuille, nombre);
    }

    private static BigDecimal arrondir(Double valeur) {
        return BigDecimal.valueOf(valeur == null ? 0.0 : valeur).setScale(3, RoundingMode.HALF_UP);
    }
}
