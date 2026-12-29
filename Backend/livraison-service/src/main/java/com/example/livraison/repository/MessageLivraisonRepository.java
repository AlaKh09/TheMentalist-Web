package com.example.livraison.repository;

import com.example.livraison.entity.MessageLivraison;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageLivraisonRepository extends JpaRepository<MessageLivraison, Long> {
    List<MessageLivraison> findTop100ByLivraisonIdAndClientIdAndUtilisateurLivreurIdOrderByIdDesc(
            Long livraisonId, Long clientId, Long utilisateurLivreurId);
}
