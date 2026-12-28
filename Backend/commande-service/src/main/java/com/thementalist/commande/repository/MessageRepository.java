package com.thementalist.commande.repository;

import com.thementalist.commande.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {}
