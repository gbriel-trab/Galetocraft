package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

	/** No largo cheio sempre há mais um para dar bom-dia: sem a brecha entre eles, ninguém ouvia conversa nenhuma. */
	@Test
	void entreUmBomDiaEOutroSeOuveConversa() {
		final UUID jogador = new UUID(1, 2);
		assertTrue(Povo.podeCumprimentar(jogador, 1000, true));
		assertFalse(Povo.podeOuvir(jogador, 1000 + Rotina.FALA - 1, 2 * Rotina.FALA), "uma fala de cada vez");
		assertFalse(Povo.podeCumprimentar(jogador, 1000 + Rotina.FALA, true), "o próximo bom-dia espera mais um pouco");
		assertTrue(Povo.podeOuvir(jogador, 1000 + Rotina.FALA, 2 * Rotina.FALA), "e quem está de prosa aproveita");
		assertFalse(Povo.podeCumprimentar(jogador, 1000 + DadosDaVila.OI_POR_JOGADOR, true), "ninguém fala por cima dos dois");
		assertTrue(Povo.podeCumprimentar(jogador, 1000 + 3 * Rotina.FALA, true));
	}

	@Test
	void quemSoAcenaNaoCalaNinguem() {
		final UUID jogador = new UUID(3, 4);
		assertTrue(Povo.podeCumprimentar(jogador, 1000, false));
		assertTrue(Povo.podeOuvir(jogador, 1000, 2 * Rotina.FALA));
		assertFalse(Povo.podeCumprimentar(jogador, 1001, false), "a praça inteira não acena de uma vez");
		assertTrue(Povo.podeCumprimentar(jogador, 1000 + DadosDaVila.OI_POR_JOGADOR, false), "acenar não atrapalha quem conversa");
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
