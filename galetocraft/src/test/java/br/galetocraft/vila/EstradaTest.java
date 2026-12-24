package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/** Quem vem de longe até um jogador: procurar o caminho é caro, e com muita gente ligada cada um tem a sua vez. */
class EstradaTest {
	@Test
	void cadaJogadorTemOTiqueDele() {
		final int intervalo = 200, primeiro = 371;
		final int[] vezes = new int[10];
		for (int tique = 5000; tique < 5000 + intervalo; tique++) {
			final int agora = tique;
			final int[] quem = IntStream.range(0, 10).filter(i -> Estrada.vez(agora, primeiro + i, intervalo)).toArray();
			assertTrue(quem.length <= 1, "no tique " + tique + " o servidor procura caminho até " + quem.length + " jogadores de uma vez");
			for (int i : quem)
				vezes[i]++;
		}
		for (int i = 0; i < 10; i++)
			assertEquals(1, vezes[i], "o jogador " + i + " tem uma vez a cada volta");
	}
}
