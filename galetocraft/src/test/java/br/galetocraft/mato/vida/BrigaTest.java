package br.galetocraft.mato.vida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BrigaTest {
	@Test
	void quemTemMaisNivelBateMaisForteMasNaoResolveSozinho() {
		assertEquals(1, BrigaGoal.tira(10, 10));
		assertEquals(1.5, BrigaGoal.tira(20, 10), 1e-9);
		assertEquals(0.5, BrigaGoal.tira(10, 20), 1e-9);
		assertEquals(1.6, BrigaGoal.tira(50, 1), 1e-9);
		assertEquals(0.5, BrigaGoal.tira(1, 50), 1e-9);
		assertTrue(BrigaGoal.tira(12, 10) > 1);
	}
}
