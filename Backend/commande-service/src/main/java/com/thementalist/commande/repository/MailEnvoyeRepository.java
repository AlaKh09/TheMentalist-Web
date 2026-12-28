package com.thementalist.commande.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.thementalist.commande.entity.MailEnvoye;

public interface MailEnvoyeRepository extends JpaRepository<MailEnvoye, Long> {}
