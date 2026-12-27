package br.galetocraft.trabalho.base;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Quem vai para onde: o melhor no lugar certo, a base rendendo o máximo, e ninguém trocando de lugar à toa. */
class EscalaTest {
	private static final double FOLGA = 0.25;

	private static int[] ninguem(int quantos) {
		final int[] a = new int[quantos];
		Arrays.fill(a, -1);
		return a;
	}

	private static double soma(double[][] ritmo, int[] onde) {
		double s = 0;
		for (int i = 0; i < onde.length; i++)
			s += onde[i] < 0 ? 0 : ritmo[i][onde[i]];
		return s;
	}

	/** A maior soma que existe, tentando tudo. */
	private static double melhorSoma(double[][] ritmo, int i, int tomados) {
		if (i == ritmo.length)
			return 0;
		double melhor = melhorSoma(ritmo, i + 1, tomados);
		for (int j = 0; j < ritmo[i].length; j++)
			if ((tomados & 1 << j) == 0 && ritmo[i][j] > 0)
				melhor = Math.max(melhor, ritmo[i][j] + melhorSoma(ritmo, i + 1, tomados | 1 << j));
		return melhor;
	}

	private static double[][] sorteio(Random r) {
		final double[][] ritmo = new double[1 + r.nextInt(5)][1 + r.nextInt(5)];
		for (double[] l : ritmo)
			for (int j = 0; j < l.length; j++)
				l[j] = r.nextInt(3) == 0 ? 0 : (1 + r.nextInt(4)) * (1 + r.nextInt(51) / 100.0);
		return ritmo;
	}

	@Test
	void cadaUmOndeRendeMais() {
		// o primeiro sabe os dois trabalhos; o segundo, só um: os dois postos andam
		assertArrayEquals(new int[] {1, 0}, Escala.distribuir(new double[][] {{3, 2}, {2, 0}}, ninguem(2), FOLGA));
		assertArrayEquals(new int[] {0, 1}, Escala.distribuir(new double[][] {{3, 1}, {1, 3}}, ninguem(2), FOLGA));
	}

	@Test
	void umPostoSoFicaComOMelhor() {
		assertArrayEquals(new int[] {-1, 0, -1}, Escala.distribuir(new double[][] {{1.1}, {3.2}, {2}}, ninguem(3), FOLGA));
	}

	@Test
	void quemNaoSabeNaoVai() {
		assertArrayEquals(new int[] {-1, -1}, Escala.distribuir(new double[][] {{0, 0}, {0, 0}}, ninguem(2), FOLGA));
		assertArrayEquals(new int[] {-1, 1}, Escala.distribuir(new double[][] {{0, 0}, {0, 1}}, ninguem(2), FOLGA));
	}

	@Test
	void ninguemOuNenhumPosto() {
		assertEquals(0, Escala.distribuir(new double[0][0], new int[0], FOLGA).length);
		assertArrayEquals(new int[] {-1}, Escala.distribuir(new double[1][0], ninguem(1), FOLGA));
	}

	@Test
	void soTrocaPorQuemEBemMelhor() {
		assertArrayEquals(new int[] {0, -1}, Escala.distribuir(new double[][] {{2}, {2.4}}, new int[] {0, -1}, FOLGA));
		assertArrayEquals(new int[] {-1, 0}, Escala.distribuir(new double[][] {{2}, {2.6}}, new int[] {0, -1}, FOLGA));
	}

	@Test
	void aSomaEAMaiorQueExiste() {
		final Random r = new Random(5);
		for (int vez = 0; vez < 3000; vez++) {
			final double[][] ritmo = sorteio(r);
			final int[] onde = Escala.distribuir(ritmo, ninguem(ritmo.length), 0);
			assertEquals(onde.length, Arrays.stream(onde).filter(j -> j < 0).count() + Arrays.stream(onde).filter(j -> j >= 0).distinct().count(), "dois no mesmo lugar");
			for (int i = 0; i < onde.length; i++)
				assertTrue(onde[i] < 0 || ritmo[i][onde[i]] > 0, "foi para onde não sabe trabalhar");
			assertEquals(melhorSoma(ritmo, 0, 0), soma(ritmo, onde), 1e-9, Arrays.deepToString(ritmo));
		}
	}

	@Test
	void repetirAContaNaoMexeEmNinguem() {
		final Random r = new Random(7);
		for (int vez = 0; vez < 3000; vez++) {
			final double[][] ritmo = sorteio(r);
			final int[] antes = Escala.distribuir(ritmo, ninguem(ritmo.length), FOLGA);
			assertArrayEquals(antes, Escala.distribuir(ritmo, antes, FOLGA), Arrays.deepToString(ritmo));
		}
	}
}
