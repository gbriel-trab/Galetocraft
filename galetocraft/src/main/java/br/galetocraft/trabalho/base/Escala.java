package br.galetocraft.trabalho.base;

import java.util.Arrays;

/** Quem vai para onde: a escala em que a base rende mais, sem tirar ninguém do lugar à toa. */
final class Escala {
	private Escala() {}

	/**
	 * Põe cada um num lugar, no máximo um em cada, de modo que a soma dos ritmos seja a maior possível. Quem já está num lugar vale mais
	 * nele: só sai se a escala nova render bem mais. Por isso repetir a conta com o resultado dela não muda nada.
	 *
	 * @param ritmo {@code ritmo[morador][lugar]}: quanto cada um rende em cada lugar (0 = não sabe)
	 * @param atual o lugar em que cada um está agora (−1 = nenhum)
	 * @param folga quanto vale a mais ficar onde está (0,25 = só sai por quem rende 25% mais)
	 * @return o lugar de cada morador (−1 = sobrou)
	 */
	static int[] distribuir(double[][] ritmo, int[] atual, double folga) {
		final int n = ritmo.length, lugares = n == 0 ? 0 : ritmo[0].length, m = Math.max(n, lugares);
		// o método húngaro, com o custo igual ao ritmo negativo; as linhas e colunas contam de 1, e a coluna 0 é a de quem entra agora
		final double[] u = new double[n + 1], v = new double[m + 1];
		final int[] dono = new int[m + 1], veio = new int[m + 1];
		for (int i = 1; i <= n; i++) {
			final double[] menor = new double[m + 1];
			final boolean[] visto = new boolean[m + 1];
			Arrays.fill(menor, Double.POSITIVE_INFINITY);
			dono[0] = i;
			int j0 = 0;
			do {
				visto[j0] = true;
				final int quem = dono[j0];
				double passo = Double.POSITIVE_INFINITY;
				int j1 = 0;
				for (int j = 1; j <= m; j++) {
					if (visto[j])
						continue;
					final double custo = (j > lugares ? 0 : -ritmo[quem - 1][j - 1] * (atual[quem - 1] == j - 1 ? 1 + folga : 1)) - u[quem] - v[j];
					if (custo < menor[j]) {
						menor[j] = custo;
						veio[j] = j0;
					}
					if (menor[j] < passo) {
						passo = menor[j];
						j1 = j;
					}
				}
				for (int j = 0; j <= m; j++)
					if (visto[j]) {
						u[dono[j]] += passo;
						v[j] -= passo;
					} else {
						menor[j] -= passo;
					}
				j0 = j1;
			} while (dono[j0] != 0);
			for (; j0 != 0; j0 = veio[j0])
				dono[j0] = dono[veio[j0]];
		}
		final int[] onde = new int[n];
		Arrays.fill(onde, -1);
		for (int j = 1; j <= lugares; j++)
			if (dono[j] > 0 && ritmo[dono[j] - 1][j - 1] > 0)
				onde[dono[j] - 1] = j - 1;
		return onde;
	}
}
