package com.thementalist.commande;

import com.thementalist.commande.entity.StatutCommande;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandeServiceApplicationTests {

	@Test
	void autoriseLesTransitionsValides() {
		assertTrue(StatutCommande.CREEE.peutPasserA(StatutCommande.CONFIRMEE));
		assertTrue(StatutCommande.CONFIRMEE.peutPasserA(StatutCommande.EN_LIVRAISON));
		assertTrue(StatutCommande.EN_LIVRAISON.peutPasserA(StatutCommande.LIVREE));
	}

	@Test
	void refuseLesTransitionsInvalides() {
		assertFalse(StatutCommande.CREEE.peutPasserA(StatutCommande.LIVREE));
		assertFalse(StatutCommande.LIVREE.peutPasserA(StatutCommande.CONFIRMEE));
	}

}
