package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Lutas seguidas numa Rinha só ({@link Desafio.Seguidas}): a ordem, o fôlego entre uma e outra, o chefe no fim e o que cada uma paga. */
class SeguidasTest {
	@BeforeAll
	static void ligar() {
		SimuladorRinha.ligarRegistros();
	}

	private static Combatente galeto(String id, int nivel, RandomSource rnd) {
		return SimuladorRinha.galeto(DadosGaletocraft.get().especie(id), nivel, rnd, null);
	}

	/** Dois galetos fortes contra três moradores e um dono com o Vigor de três. */
	private static Rinha rinha(long semente, int nivelDeles) {
		final RandomSource rnd = RandomSource.create(semente);
		final List<Combatente> meus = new ArrayList<>(Stream.of("cocorion", "pirococo").map(e -> galeto(e, 80, rnd)).toList()),
				deles = new ArrayList<>(Stream.of("quartzalo", "carangoco", "libeloco", "esporoco").map(e -> galeto(e, nivelDeles, rnd)).toList());
		final Rinha r = new Rinha(meus, deles, rnd, 0, true, Lingua.PT, null, Chefes.daRuina(3), true);
		r.narracao = new ArrayList<>();
		return r;
	}

	@Test
	void vemUmDepoisDoOutroEOChefeEOUltimo() {
		IntStream.range(0, 30).forEach(k -> {
			final Rinha r = rinha(k, 40);
			final Combatente dono = r.advs.getLast();
			assertSame(dono, r.chefe.quem);
			assertEquals(3, dono.vezes);
			assertTrue(r.advs.subList(0, 3).stream().allMatch(c -> c.vezes == 1));
			final List<Combatente> ordem = new ArrayList<>(List.of(r.adv));
			while (r.venceu == null && r.turno() < 400) {
				assertEquals(-1, r.trocaDoMestre(), "nenhum deles troca com quem espera");
				SimuladorRinha.lutar(r, null, new int[1], true, r.turno() + 1);
				if (r.adv != ordem.getLast())
					ordem.add(r.adv);
			}
			assertEquals(Boolean.TRUE, r.venceu);
			assertEquals(r.advs.subList(0, ordem.size()), ordem.subList(0, ordem.size()), "na ordem da fila");
			assertSame(dono, ordem.getLast());
		});
	}

	@Test
	void entreUmaLutaEOutraSoOVigorFicaComoEstava() {
		final Rinha r = rinha(7, 40);
		final Combatente eu = r.meu(), banco = r.meus.getLast();
		eu.energia = 30;
		eu.estado = "Queimadura";
		banco.estado = "Envenenamento";
		banco.ocorrenciasVeneno = 4;
		banco.hp = 9;
		eu.hp = eu.hpMax / 2;
		r.adv.hp = 0;
		final int antes = eu.hp;
		r.fimDaRodada();
		assertSame(r.advs.get(1), r.adv, "entra o seguinte");
		assertTrue(eu.hp <= antes, "o Vigor não volta");
		assertEquals(9, banco.hp);
		assertNull(eu.estado);
		assertNull(banco.estado);
		assertEquals(0, banco.ocorrenciasVeneno);
		assertTrue(eu.energia >= Regras.ENERGIA_MAX, "o fôlego, sim: " + eu.energia);
		assertTrue(r.narracao.contains(r.t("rinha.seguidas.folego_e_troca")), r.narracao.toString());
		assertEquals(0, r.torcida(false).valor(), "a torcida de lá não passa de um para o outro");
	}

	@Test
	void aPrimeiraTrocaDeCadaLutaNaoGastaAVez() {
		final Rinha r = rinha(11, 40);
		assertFalse(r.trocaDeGraca(), "na primeira luta a pessoa já escolheu quem entra");
		r.adv.hp = 0;
		r.fimDaRodada();
		assertTrue(r.trocaDeGraca());
		final int turno = r.turno(), vigor = r.meus.getLast().hp;
		r.acao(new RedeRinha.Acao("troca", 1, 0, 0, 0));
		assertSame(r.meus.getLast(), r.meu());
		assertEquals(turno, r.turno(), "a vez continua sendo da pessoa");
		assertEquals(vigor, r.meu().hp, "e ninguém bateu nele");
		assertFalse(r.trocaDeGraca());
		r.acao(new RedeRinha.Acao("troca", 0, 0, 0, 0));
		assertEquals(turno + 1, r.turno(), "a segunda troca já gasta");
		// sem usar, ela passa com a primeira jogada
		r.adv.hp = 0;
		r.fimDaRodada();
		assertTrue(r.trocaDeGraca());
		r.adv.hp = r.adv.hpMax;
		r.escolhaAdv = x -> SimuladorRinha.melhor(x, x.adv, x.meu());
		r.acao(new RedeRinha.Acao("golpe", r.meu().golpes.indexOf(SimuladorRinha.melhor(r, r.meu(), r.adv)), 1, -1, -1));
		if (r.adv == r.advs.get(2))
			assertFalse(r.trocaDeGraca());
	}

	@Test
	void oCataVentoSoGiraQuandoATrocaCustariaAVez() {
		final Rinha r = rinha(13, 40);
		r.meus.forEach(c -> c.agrado = br.galetocraft.itens.ItemDeRinha.CATAVENTO);
		r.adv.hp = 0;
		r.fimDaRodada();
		final int turno = r.turno();
		r.acao(new RedeRinha.Acao("troca", 1, 0, 0, 0));
		assertEquals(0, r.meu().agradoUsos, "esta troca já era de graça");
		r.acao(new RedeRinha.Acao("troca", 0, 0, 0, 0));
		assertEquals(1, r.meu().agradoUsos, "nesta, sim");
		assertEquals(turno, r.turno(), "e as duas na mesma rodada");
	}

	@Test
	void numTimeComumNadaDissoMuda() {
		final RandomSource rnd = RandomSource.create(3);
		final Rinha r = new Rinha(new ArrayList<>(List.of(galeto("cocorion", 80, rnd))), new ArrayList<>(List.of(galeto("quartzalo", 40, rnd), galeto("carangoco", 40, rnd))), rnd, 0, true);
		r.narracao = new ArrayList<>();
		r.meu().estado = "Queimadura";
		r.adv.hp = 0;
		r.fimDaRodada();
		assertEquals("Queimadura", r.meu().estado);
		assertFalse(r.narracao.contains(r.t("rinha.seguidas.folego")));
		assertEquals(Torcida.AZARAO, r.torcida(false).valor(), "a torcida abraça o azarão");
	}

	private static Desafio desafio(int lutas, int pagaDesde) {
		final Guardado g = new Guardado(UUID.randomUUID(), "taturico", galeto("taturico", 20, RandomSource.create(1)).individuo);
		return new Desafio(Desafio.Tipo.RUINA, "O templo", "O templo", java.util.Collections.nCopies(lutas, g)).seguidas(java.util.Collections.nCopies(lutas, "vem"), pagaDesde);
	}

	private static EventosRinha.Resultado fim(Desafio d, Fim como, List<Integer> cairam) {
		return new EventosRinha.Resultado(null, d, como, List.of(), List.of(), 43, null, 9, Set.of(), EventosRinha.Sobra.NADA, cairam);
	}

	@Test
	void cadaUmQueCaiValeUmaVitoriaMesmoQueAPessoaPercaDepois() {
		assertEquals(5, desafio(5, 0).cabemDele, "cabem todos, e não só três");
		assertEquals(List.of(35, 35, 35), fim(desafio(5, 0), Fim.DERROTA, List.of(35, 35, 35)).premiadas());
		assertEquals(List.of(35), fim(desafio(5, 0), Fim.FUGA, List.of(35)).premiadas());
		assertEquals(List.of(35, 43), fim(desafio(5, 3), Fim.VITORIA, List.of(35, 35, 35, 35, 43)).premiadas(), "as três primeiras já tinham dado");
		assertEquals(List.of(), fim(desafio(5, 3), Fim.DERROTA, List.of(35, 35)).premiadas());
		assertEquals(List.of(35), fim(desafio(2, -3), Fim.FUGA, List.of(35)).premiadas(), "nenhuma tinha dado ainda");
		assertEquals(List.of(), fim(desafio(5, 0), Fim.DERROTA, List.of()).premiadas());
	}

	@Test
	void umaRinhaDeSempreValeUmaESoVencida() {
		assertEquals(List.of(43), fim(null, Fim.VITORIA, List.of(43, 20)).premiadas());
		assertEquals(List.of(43), fim(null, Fim.CAPTURA, List.of()).premiadas());
		assertEquals(List.of(), fim(null, Fim.DERROTA, List.of(20)).premiadas());
		assertEquals(List.of(), fim(new Desafio(Desafio.Tipo.ESCADA, "a", "a", List.of()).semXp(), Fim.VITORIA, List.of(43)).premiadas());
		assertNotNull(fim(null, Fim.FUGA, List.of()).premiadas());
	}
}
