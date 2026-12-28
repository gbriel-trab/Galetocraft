package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** Cada mote da cadeira na calçada (ideia 22), dos dois lados: o do jogador e o do Mestre. */
class MotesTest {
	/** Uma cena sob o mote, com o dado na mão. */
	private static Cena sob(Mote mote, String meus, String deles) {
		final Cena c = new Cena(meus, deles);
		// galetos novos: os da cena já entraram em campo numa Rinha sem mote
		c.meus.replaceAll(x -> Cena.galeto(x.id()));
		c.deles.replaceAll(x -> Cena.galeto(x.id()));
		c.rinha = new Rinha(c.meus, c.deles, c.dado, 0, true, Lingua.PT, mote);
		c.rinha.narracao = c.narracao;
		return c;
	}

	private static Golpe suporteDe(Combatente c) {
		return c.golpes.stream().filter(g -> !Rinha.ofensivo(g) && !Combatente.concentracao(g)).findFirst().orElseThrow();
	}

	private static Golpe ataqueDe(Combatente c) {
		return c.golpes.stream().filter(Rinha::ofensivo).findFirst().orElseThrow();
	}

	private static RedeRinha.Acao troca(int i) {
		return new RedeRinha.Acao("troca", i, 0, 0, -1);
	}

	private static RedeRinha.Acao golpe(int i) {
		return new RedeRinha.Acao("golpe", i, 0, 0, -1);
	}

	@Test
	void soCaipiraEOElementoDizemQuemEntra() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		int caipiras = 0;
		for (int n = 1; n <= d.totalEspecies(); n++) {
			final Especie e = d.especie(n);
			assertEquals(!"Comum".equals(e.raridade()), Mote.CAIPIRA.barra(e, null), e.id());
			assertEquals(!e.elementos().contains(Elemento.FOGO), Mote.ELEMENTO.barra(e, Elemento.FOGO), e.id());
			caipiras += Mote.CAIPIRA.barra(e, null) ? 0 : 1;
			for (Mote m : Mote.values())
				assertTrue(m.deEntrada() || !m.barra(e, Elemento.FOGO), m + " não barra ninguém");
		}
		assertTrue(caipiras >= 6);
		assertEquals(2, Mote.quantos(Mote.DUPLA));
		assertEquals(3, Mote.quantos(null));
		assertEquals(3, Mote.quantos(Mote.CAIPIRA));
	}

	@Test
	void semMoteNadaMuda() {
		final Cena c = sob(null, "taturico+axococo", "salambrasa+vagalo");
		assertEquals(Regras.ENERGIA_MAX, c.eu().energia);
		assertNull(c.rinha.campo.clima);
		assertNull(c.rinha.motivo(suporteDe(c.eu()), c.eu()));
		assertTrue(c.rinha.maisRapido(10, 5));
	}

	@Test
	void porteiraFechadaNinguemTroca() {
		final Cena c = sob(Mote.SEM_TROCA, "taturico+axococo", "salambrasa+taturico");
		final Combatente eu = c.eu();
		c.rinha.acao(troca(1));
		assertEquals(eu, c.eu(), "o jogador não troca");
		assertEquals(1, c.rinha.turno(), "a recusa não gasta a rodada");
		assertTrue(c.narrou("porteira"));
		// salambrasa (Fogo) apanha de Água; em campo há uma rodada, o Mestre trocaria
		final Cena livre = sob(null, "axococo", "salambrasa+taturico+vagalo"), fechada = sob(Mote.SEM_TROCA, "axococo", "salambrasa+taturico+vagalo");
		livre.ele().acoesEmCampo = fechada.ele().acoesEmCampo = 1;
		assertTrue(livre.rinha.trocaDoMestre() >= 0, "sem o mote o Mestre trocaria");
		assertEquals(-1, fechada.rinha.trocaDoMestre(), "com o mote, não");
		// quem cai ainda dá lugar ao próximo
		c.ele().hp = 0;
		c.fimDaRodada();
		assertEquals("taturico", c.ele().id());
		c.eu().hp = 0;
		c.fimDaRodada();
		assertTrue(c.rinha.trocaObrigatoria());
		c.rinha.acao(troca(1));
		assertEquals("axococo", c.eu().id());
	}

	@Test
	void soNoBicoSuporteNaoVale() {
		final Cena c = sob(Mote.SEM_SUPORTE, "taturico", "axococo");
		for (Combatente x : List.of(c.eu(), c.ele())) {
			assertNotNull(c.rinha.motivo(suporteDe(x), x), x.id());
			assertNull(c.rinha.motivo(ataqueDe(x), x), x.id());
			x.golpes.stream().filter(Combatente::concentracao).forEach(g -> assertNull(c.rinha.motivo(g, x), "a Concentração vale"));
		}
		for (Golpe g : escolhasDoMestre(Mote.SEM_SUPORTE))
			assertTrue(Rinha.ofensivo(g) || Combatente.concentracao(g), "o Mestre não usa " + g.nome());
	}

	@Test
	void torcidaQuenteComecaIgual() {
		final Cena c = sob(Mote.TORCIDA, "taturico", "axococo");
		c.rinha.executar(c.eu(), c.ele(), ataqueDe(c.eu()), false, true, 0);
		assertTrue(c.eu().torcida == 50, "a do jogador: " + c.eu().torcida);
		c.rinha.executar(c.ele(), c.eu(), ataqueDe(c.ele()), false, false, 0);
		assertTrue(c.ele().torcida == 50, "a do Mestre: " + c.ele().torcida);
		final Rinha cheia = new Rinha(List.of(Cena.galeto("taturico")), List.of(Cena.galeto("axococo")), new Cena.Dado(), 100, true, Lingua.PT, Mote.TORCIDA);
		cheia.executar(cheia.meu(), cheia.adv, ataqueDe(cheia.meu()), false, true, 0);
		assertEquals(50, cheia.meu().torcida, "nem quem chega de Torcida cheia sai na frente");
	}

	@Test
	void noiteDeChuvaNaoSecaNunca() {
		final Cena c = sob(Mote.CHUVA, "taturico", "salambrasa");
		assertEquals("chuva", c.rinha.campo.clima);
		c.uso("coro_das_dunas");
		assertEquals("chuva", c.rinha.campo.clima, "outro clima não pega, mas o resto do golpe vale");
		assertTrue(c.eu().mods.stream().anyMatch(m -> m.fonte.startsWith("coro_das_dunas")));
		assertNotNull(c.rinha.motivo(Cena.golpe("G011"), c.eu()), "golpe que só chama clima não vale, para um lado");
		assertNotNull(c.rinha.motivo(Cena.golpe("G011"), c.ele()), "nem para o outro");
		assertNull(c.rinha.motivo(Cena.golpe("G081"), c.eu()), "santuário não é clima");
		c.usa("G081");
		assertEquals(List.of("santuario_raios"), c.rinha.campo.dissipar(), "limpar o terreiro leva só o santuário");
		c.rinha.campo.acabarClima();
		for (int i = 0; i < 40; i++)
			c.rinha.campo.contarRodada();
		assertEquals("chuva", c.rinha.campo.clima);
		// a Soberania dos Ventos Eternos também espera
		assertEquals("chuva", sob(Mote.CHUVA, "quetzalcoco", "taturico").rinha.campo.clima);
		assertEquals("ventania", sob(null, "quetzalcoco", "taturico").rinha.campo.clima);
	}

	/** O golpe de suporte que o mote deixou escolher funciona na hora: "o último" já é ele mesmo, e isso não é repetir. */
	@Test
	void semRepetirNaoEstragaOSuporte() {
		final Cena c = sob(Mote.SEM_REPETIR, "taturico", "axococo");
		c.uso("G042");
		assertFalse(c.eu().mods.isEmpty() && c.eu().protecoes.isEmpty(), "" + c.narracao);
	}

	@Test
	void semRepetirNosDoisLados() {
		final Cena c = sob(Mote.SEM_REPETIR, "taturico", "axococo");
		for (boolean meu : new boolean[] { true, false }) {
			final Combatente x = meu ? c.eu() : c.ele(), y = meu ? c.ele() : c.eu();
			final Golpe g = ataqueDe(x);
			c.rinha.executar(x, y, g, false, meu, 0);
			assertNotNull(c.rinha.motivo(g, x), "não repete");
			final Golpe conc = x.golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow();
			c.rinha.executar(x, y, conc, false, meu, 0);
			assertNull(c.rinha.motivo(conc, x), "a Concentração pode repetir");
			assertNull(c.rinha.motivo(g, x), "depois de outro, volta a valer");
			c.descansar();
		}
		String antes = null;
		for (Golpe g : escolhasDoMestre(Mote.SEM_REPETIR)) {
			assertFalse(g.id().equals(antes) && !Combatente.concentracao(g), "o Mestre repetiu " + g.nome());
			antes = g.id();
		}
	}

	@Test
	void meioFolegoParaTodos() {
		final Cena c = sob(Mote.MEIO_FOLEGO, "taturico+axococo", "salambrasa+vagalo");
		assertEquals(50, c.eu().energia);
		assertEquals(50, c.ele().energia);
		c.rinha.acao(troca(1));
		assertEquals("axococo", c.eu().id());
		assertTrue(c.eu().energia <= 50 + Regras.ENERGIA_REGEN, "quem entra depois também: " + c.eu().energia);
		c.ele().hp = 0;
		c.fimDaRodada();
		assertEquals("vagalo", c.ele().id());
		assertTrue(c.ele().energia <= 50 + Regras.ENERGIA_REGEN, "e quem o Mestre manda: " + c.ele().energia);
	}

	@Test
	void devagarNaFrente() {
		final Cena c = sob(Mote.DEVAGAR, "taturico", "axococo");
		assertFalse(c.rinha.maisRapido(10, 5));
		assertTrue(c.rinha.maisRapido(5, 10));
		// na rodada de verdade: o mais lento fala primeiro, de um lado e do outro
		for (String[] par : new String[][] { { "taturico", "libeloco" }, { "libeloco", "taturico" } })
			for (Mote m : new Mote[] { null, Mote.DEVAGAR }) {
				final Cena r = sob(m, par[0], par[1]);
				r.rinha.escolhaAdv = x -> ataqueDe(x.adv);
				final boolean euSouRapido = r.eu().atrEfetivo(br.galetocraft.dados.Atributo.VELOCIDADE) > r.ele().atrEfetivo(br.galetocraft.dados.Atributo.VELOCIDADE);
				r.rinha.acao(golpe(r.eu().golpes.indexOf(ataqueDe(r.eu()))));
				final String primeira = r.narracao.stream().filter(n -> n.contains(" usou ")).findFirst().orElseThrow();
				assertEquals(euSouRapido == (m == null), primeira.startsWith(r.eu().nome() + " usou"), m + ": " + primeira);
			}
	}

	/** O que a escolha automática do adversário faz em muitas rodadas sob o mote, contra um alvo que não cai. */
	private static List<Golpe> escolhasDoMestre(Mote mote) {
		final List<Golpe> l = new ArrayList<>();
		for (String quem : List.of("axococo", "salambrasa", "quartzalo", "cabacoco", "sirenoco")) {
			SimuladorRinha.ligarRegistros();
			final Rinha r = new Rinha(List.of(Cena.galeto("taturico")), List.of(Cena.galeto(quem)), RandomSource.create(11), 0, true, Lingua.PT, mote);
			r.comandante = Comandante.MESTRE; // sem ele, o galeto joga como indomado e nunca lembra dos golpes de suporte
			for (int i = 0; i < 40; i++) {
				final Golpe g = r.escolherGolpeIA();
				assertNull(r.motivo(g, r.adv), mote + ": " + g.nome() + " não podia");
				l.add(g);
				r.executar(r.adv, r.meu(), g, false, false, 0);
				r.meu().hp = r.meu().hpMax;
				r.adv.hp = r.adv.hpMax / (i % 3 + 1);
				r.adv.ganharEnergia(Regras.ENERGIA_REGEN);
			}
		}
		return l;
	}

	@Test
	void oMestreObedeceATodosOsMotes() {
		for (Mote m : Mote.values())
			assertEquals(200, escolhasDoMestre(m).size(), m.name());
	}

	/** Rinhas inteiras sob cada mote: sempre acabam, e ninguém fica sem o que fazer. */
	@Test
	void todaRinhaComMoteAcaba() {
		SimuladorRinha.ligarRegistros();
		for (Mote m : Mote.values())
			for (int semente = 0; semente < 6; semente++) {
				final RandomSource rnd = RandomSource.create(semente);
				final Rinha r = new Rinha(List.of(Cena.galeto("taturico"), Cena.galeto("sirenoco")), List.of(Cena.galeto("salambrasa"), Cena.galeto("cabacoco")), rnd, 0, true, Lingua.PT, m);
				int rodadas = 0;
				while (!r.encerrada() && rodadas++ < 400) {
					if (r.trocaObrigatoria()) {
						r.acao(troca(r.meus.get(0).vivo() ? 0 : 1));
						continue;
					}
					final Combatente eu = r.meu();
					final List<Golpe> pode = eu.golpes.stream().filter(g -> eu.podeUsar(g) && r.motivo(g, eu) == null).toList();
					assertFalse(pode.isEmpty(), m + ": " + eu.nome() + " sem nenhum golpe");
					r.acao(golpe(eu.golpes.indexOf(pode.get(rnd.nextInt(pode.size())))));
				}
				assertTrue(r.encerrada(), m + " não acabou em 400 rodadas");
			}
	}

	/**
	 * A chuva que não passa cura o Cocórrego toda rodada. Quem começou o jogo com ele e só ataca acaba a luta mesmo em nível
	 * baixo, porque a Mestra Maré leva a Sirenocó no lugar do Cocórrego dela (com o dela, quase nenhuma acabava).
	 */
	@Test
	void naChuvaOCocorregoDoJogadorTerminaALuta() {
		SimuladorRinha.ligarRegistros();
		final DadosGaletocraft d = DadosGaletocraft.get();
		for (int nivel : new int[] { 8, 12, 20 })
			for (int semente = 0; semente < 12; semente++) {
				final RandomSource rnd = RandomSource.create(semente);
				final int n = nivel;
				final java.util.function.Function<String, Combatente> galeto = id -> new Combatente(d.especie(id),
						br.galetocraft.galo.Individuo.novo(d.especie(id), rnd, n), null, null);
				final Rinha r = new Rinha(new ArrayList<>(List.of("cocorrego", "taturico", "vagalo").stream().map(galeto).toList()),
						new ArrayList<>(List.of("axococo", "sirenoco", "salambrasa").stream().map(galeto).toList()), rnd, 0, true, Lingua.PT, Mote.CHUVA);
				r.comandante = Comandante.MESTRE;
				SimuladorRinha.lutar(r, null, new int[1], true);
				assertNotNull(r.venceu, "nível " + nivel + ", semente " + semente + ": 60 rodadas e nada");
			}
	}
}
