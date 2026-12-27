package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FigurasTest {
	/**
	 * Da menor escala até a de uma tela 4K, a figura tem no mínimo três quartos do tamanho com que o mapa conta: menor do que isso, a setinha e o
	 * número flutuam longe dela, e o anel de quem segue um lugar some embaixo do desenho dele.
	 */
	@Test
	void naoEncolheNaTelaGrande() {
		for (int escala = 1; escala <= 9; escala++)
			for (int pontos : new int[] { 14, 18, 28 }) {
				final int pedido = pontos * escala;
				final float tem = Figuras.folha(pedido) * Figuras.aumento(pedido) / pedido;
				assertTrue(tem >= 0.74 && tem < 1.1, pontos + " pontos na escala " + escala + ": " + tem);
			}
	}

	/** Até 1080p cada tamanho tem a folha dele, ponto por ponto: nada de borrar a arte. */
	@Test
	void naoEsticaNoTamanhoDeSempre() {
		for (int escala = 1; escala <= 4; escala++)
			for (int pontos : new int[] { 14, 18, 28 })
				assertEquals(1, Figuras.aumento(pontos * escala));
	}
}
