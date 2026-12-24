package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jspecify.annotations.Nullable;

/** Um jogador em cada vila: o mundo tem um limite de gente acordada, e nenhuma vila fica sem quem venda por causa das outras. */
class PovoTest {
	private record Pessoa(int vila, boolean vende) {}

	private static List<Pessoa> aToa(List<Pessoa> mundo) {
		return mundo.stream().filter(p -> !p.vende).toList();
	}

	private static long quantos(List<Pessoa> mundo, int vila, boolean vende) {
		return mundo.stream().filter(p -> p.vila == vila && p.vende == vende).count();
	}

	private static @Nullable Pessoa quemSai(List<Pessoa> mundo, Pessoa chega) {
		return Povo.quemSai(aToa(mundo), Pessoa::vila, chega.vila, chega.vende, p -> false);
	}

	/** Uma volta: cada vila chama quem ainda falta nela, como faz de tempos em tempos. Devolve quantas trocas houve. */
	private static int volta(List<Pessoa> mundo, int vilas, int bancas, int moradores) {
		int trocas = 0;
		for (int v = 0; v < vilas; v++)
			for (boolean vende : new boolean[] { false, true }) // os que passeiam chamam antes: é o pior caso para quem vende
				for (long falta = (vende ? bancas : moradores) - quantos(mundo, v, vende); falta > 0; falta--) {
					final Pessoa chega = new Pessoa(v, vende);
					if (mundo.size() >= DadosDaVila.NO_MAXIMO) {
						final Pessoa sai = quemSai(mundo, chega);
						if (sai == null)
							continue;
						mundo.remove(sai);
						trocas++;
					}
					mundo.add(chega);
				}
		return trocas;
	}

	@Test
	void comUmJogadorEmCadaCidadeTodasTemQuemVenda() {
		for (int cidades : new int[] { 2, 3, 4, 7, 10 }) {
			final List<Pessoa> mundo = new ArrayList<>();
			for (int i = 0; i < 20; i++)
				volta(mundo, cidades, 12, 33);
			assertEquals(0, volta(mundo, cidades, 12, 33), cidades + " cidades: uma hora ninguém mais troca de lugar");
			assertEquals(Math.min(DadosDaVila.NO_MAXIMO, cidades * 45), mundo.size(), cidades + " cidades: nem mais nem menos que o combinado");
			long menos = Long.MAX_VALUE, mais = 0;
			for (int v = 0; v < cidades; v++) {
				assertEquals(12, quantos(mundo, v, true), cidades + " cidades: todas as bancas da cidade " + v + " têm quem venda");
				menos = Math.min(menos, quantos(mundo, v, false));
				mais = Math.max(mais, quantos(mundo, v, false));
			}
			assertTrue(mais - menos <= 1, cidades + " cidades: a rua de uma não é mais cheia que a da outra (de " + menos + " a " + mais + ")");
		}
	}

	@Test
	void soSaiQuemNinguemVe() {
		final List<Pessoa> mundo = List.of(new Pessoa(0, false), new Pessoa(0, false), new Pessoa(0, false), new Pessoa(1, false), new Pessoa(1, true));
		assertEquals(0, Povo.quemSai(aToa(mundo), Pessoa::vila, 2, true, p -> false).vila(), "sai da mais cheia");
		assertEquals(1, Povo.quemSai(aToa(mundo), Pessoa::vila, 2, true, p -> p.vila == 0).vila(), "se lá todos estão à vista, sai de outra");
		assertNull(Povo.quemSai(aToa(mundo), Pessoa::vila, 2, true, p -> true), "à vista de alguém ninguém some");
		assertNull(quemSai(List.of(new Pessoa(0, true)), new Pessoa(1, true)), "quem vende não sai");
	}
}
