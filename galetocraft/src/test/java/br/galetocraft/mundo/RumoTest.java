package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Para que lado fica: o norte do Minecraft é o z que diminui, e o leste é o x que aumenta. */
class RumoTest {
	@Test
	void osOitoRumos() {
		final int[][] pontos = { { 0, -10 }, { 10, -10 }, { 10, 0 }, { 10, 10 }, { 0, 10 }, { -10, 10 }, { -10, 0 }, { -10, -10 } };
		for (int i = 0; i < pontos.length; i++)
			assertEquals(i, Rumo.de(pontos[i][0], pontos[i][1]));
		assertEquals(0, Rumo.de(3, -10), "quase ao norte ainda é norte");
		assertEquals(1, Rumo.de(6, -10));
	}
}
