package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.minecraft.util.RandomSource;

/** As façanhas que valem nome de guerra: quando cada uma vale, quando não vale e de quantas em quantas vitórias ela sai. */
class FacanhasTest {
	private static final String GOLPE = "garra_afiada";

	private static EnumSet<Facanha> feitos(Cena c, Combatente quem) {
		return c.rinha.feitos.de(quem, c.meus, quem == c.eu(), false);
	}

	/** O adversário fica com 1 de Vigor e o meu o derruba. */
	private static void derrubar(Cena c) {
		c.ele().hp = 1;
		c.eu().energia = 100;
		c.uso(GOLPE);
		assertFalse(c.ele().vivo(), "não caiu");
	}

	@Test
	void teimosoVencePorUmFio() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.eu().hp = Cena.pct(c.eu(), 10) - 1;
		derrubar(c);
		assertTrue(feitos(c, c.eu()).contains(Facanha.TEIMOSO));
		c.eu().hp = Cena.pct(c.eu(), 12);
		assertFalse(feitos(c, c.eu()).contains(Facanha.TEIMOSO), "12% já não é um fio");
	}

	@Test
	void saboneteEsquivaTresVezes() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.dado.valor = Cena.SEMPRE;
		for (int i = 1; i <= 3; i++) {
			assertFalse(feitos(c, c.eu()).contains(Facanha.SABONETE), "com " + (i - 1) + " esquivas");
			c.ele().energia = 100;
			assertEquals(0, c.usa(GOLPE), "não esquivou");
		}
		assertTrue(feitos(c, c.eu()).contains(Facanha.SABONETE));
	}

	/** Um adversário miúdo por dentro (Vigor de nível 1) com o nível do cartão que o teste quiser. */
	private static Combatente miudo(int nivel) {
		final Especie e = DadosGaletocraft.get().especie("axococo");
		final Combatente c = new Combatente(e, Individuo.novo(e, RandomSource.create(7), 1), null);
		c.individuo.definirNivel(nivel);
		return c;
	}

	private static EnumSet<Facanha> numGolpe(Combatente ele, boolean comEmbalo, int meuVigor) {
		SimuladorRinha.ligarRegistros();
		final Combatente eu = Cena.galeto("taturico");
		eu.hp = Cena.pct(eu, meuVigor);
		final Rinha r = new Rinha(List.of(eu), List.of(ele), new Cena.Dado(), comEmbalo ? 100 : 0, false);
		r.narracao = new ArrayList<>();
		final int ataque = eu.golpes.indexOf(SimuladorRinha.melhor(r, eu, ele));
		r.acao(new RedeRinha.Acao("golpe", ataque, comEmbalo ? 1 : 0, -1, -1));
		assertEquals(Boolean.TRUE, r.venceu, "não derrubou num golpe: " + ele.hpMax + " de Vigor, " + r.narracao);
		return r.feitos.de(eu, r.meus, true, false);
	}

	@Test
	void peDeRaioDerrubaNumGolpeSo() {
		assertTrue(numGolpe(miudo(50), false, 100).contains(Facanha.PE_DE_RAIO));
		assertFalse(numGolpe(miudo(49), false, 100).contains(Facanha.PE_DE_RAIO), "mais fraco que ele não conta");
		assertFalse(numGolpe(miudo(50), true, 100).contains(Facanha.PE_DE_RAIO), "com a Torcida empurrando não conta");
		final Cena c = new Cena("taturico", "cocorrego");
		derrubar(c); // o outro já estava ferido
		assertFalse(feitos(c, c.eu()).contains(Facanha.PE_DE_RAIO));
	}

	@Test
	void queridinhoDerrubaNasUltimasComOEmbalo() {
		assertTrue(numGolpe(miudo(50), true, 24).contains(Facanha.QUERIDINHO));
		assertFalse(numGolpe(miudo(50), true, 60).contains(Facanha.QUERIDINHO), "inteiro não é nas últimas");
		assertFalse(numGolpe(miudo(50), false, 24).contains(Facanha.QUERIDINHO), "sem Embalo");
	}

	@Test
	void voltaPorCimaCuraEVence() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.eu().hp = Cena.pct(c.eu(), 28);
		c.uso("concentracao");
		c.eu().hp = Cena.pct(c.eu(), 55); // curou-se
		derrubar(c);
		assertTrue(feitos(c, c.eu()).contains(Facanha.VOLTA_POR_CIMA));

		final Cena d = new Cena("taturico", "cocorrego");
		d.eu().hp = Cena.pct(d.eu(), 40);
		d.uso("concentracao");
		d.eu().hp = Cena.pct(d.eu(), 90);
		derrubar(d);
		assertFalse(feitos(d, d.eu()).contains(Facanha.VOLTA_POR_CIMA), "com 40% ele não quase caiu");
	}

	@Test
	void duroNaQuedaAguentaDoisGolpesSuperEficazes() {
		final Cena c = new Cena("taturico", "axococo");
		final Golpe agua = c.ele().golpes.stream().filter(g -> Rinha.ofensivo(g)
				&& br.galetocraft.dados.Regras.multiplicadorElemental(DadosGaletocraft.get(), g.elemento(), c.eu().especie) >= 2).findFirst().orElseThrow();
		for (int i = 0; i < 2; i++) {
			assertFalse(c.rinha.feitos.de(c.eu(), c.meus, true, false).contains(Facanha.DURO_NA_QUEDA));
			c.rinha.feitos.vaiAgir(c.eu());
			c.eu().hp -= Cena.pct(c.eu(), 30);
			c.rinha.feitos.agiu(c.ele(), c.eu(), agua, c.meus);
		}
		assertFalse(feitos(c, c.eu()).contains(Facanha.DURO_NA_QUEDA), "ainda não derrubou ninguém");
		derrubar(c);
		assertTrue(feitos(c, c.eu()).contains(Facanha.DURO_NA_QUEDA));
	}

	@Test
	void seteFolegosVenceUmDueloComprido() {
		final Cena c = new Cena("taturico", "cocorrego");
		for (int i = 0; i < 9; i++) {
			c.eu().energia = 100;
			c.uso("concentracao");
		}
		derrubar(c); // a décima ação
		assertTrue(feitos(c, c.eu()).contains(Facanha.SETE_FOLEGOS));

		final Cena d = new Cena("taturico", "cocorrego");
		for (int i = 0; i < 8; i++)
			d.uso("concentracao");
		derrubar(d);
		assertFalse(feitos(d, d.eu()).contains(Facanha.SETE_FOLEGOS), "nove ações");
	}

	@Test
	void bateuLevouQuandoOOutroCaiDoProprioGolpe() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.uso("G143"); // Armadura de Brasa: quem bate perde Vigor
		c.ele().hp = 1;
		c.usa(GOLPE);
		assertFalse(c.ele().vivo(), "os espinhos não derrubaram");
		assertTrue(feitos(c, c.eu()).contains(Facanha.BATEU_LEVOU));
	}

	@Test
	void atrevidoPrecisaFazerOEstrago() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.ele().individuo.definirNivel(55);
		while (c.ele().vivo()) {
			c.eu().energia = 100;
			c.uso(GOLPE);
		}
		assertTrue(feitos(c, c.eu()).contains(Facanha.ATREVIDO));

		final Cena d = new Cena("taturico", "cocorrego");
		d.ele().individuo.definirNivel(55);
		derrubar(d); // só deu o último golpe
		assertFalse(feitos(d, d.eu()).contains(Facanha.ATREVIDO));
	}

	@Test
	void engomadinhoVenceSemPerderVigor() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.dado.valor = Cena.SEMPRE;
		c.usa(GOLPE); // esquivou
		c.dado.valor = Cena.NUNCA;
		derrubar(c);
		assertTrue(feitos(c, c.eu()).contains(Facanha.ENGOMADINHO));

		final Cena d = new Cena("taturico", "cocorrego");
		d.usa(GOLPE); // acertou
		derrubar(d);
		assertFalse(feitos(d, d.eu()).contains(Facanha.ENGOMADINHO));

		final Cena e = new Cena("taturico", "cocorrego");
		derrubar(e); // ninguém o atacou
		assertFalse(feitos(e, e.eu()).contains(Facanha.ENGOMADINHO));
	}

	@Test
	void rapaTudoESemAjuda() {
		final Cena c = new Cena("taturico+cocorak+pirococo", "axococo+vagalo+morcegalo");
		for (int i = 0; i < 3; i++) {
			assertFalse(feitos(c, c.eu()).contains(Facanha.RAPA_TUDO));
			derrubar(c);
			c.fimDaRodada();
		}
		assertEquals(Boolean.TRUE, c.rinha.venceu);
		assertTrue(feitos(c, c.eu()).contains(Facanha.RAPA_TUDO));
		assertFalse(feitos(c, c.eu()).contains(Facanha.QUEBRA_GALHO), "o bando estava de pé");
		assertTrue(feitos(c, c.meus.get(1)).isEmpty(), "quem não lutou não faz façanha");
		c.meus.get(1).entrar();
		assertFalse(feitos(c, c.eu()).contains(Facanha.RAPA_TUDO), "outro também lutou");
	}

	@Test
	void quebraGalhoFicaSozinhoEAcaba() {
		final Cena c = new Cena("taturico+cocorak+pirococo", "axococo+vagalo+morcegalo");
		derrubar(c);
		c.fimDaRodada();
		c.meus.get(1).hp = 0;
		c.meus.get(2).hp = 0;
		derrubar(c);
		c.fimDaRodada();
		assertFalse(feitos(c, c.eu()).contains(Facanha.QUEBRA_GALHO), "sozinho, só derrubou um");
		derrubar(c);
		c.fimDaRodada();
		assertTrue(feitos(c, c.eu()).contains(Facanha.QUEBRA_GALHO));
	}

	@Test
	void nocauteDoVenenoEDeQuemEstaEmCampo() {
		final Cena c = new Cena("taturico", "axococo+vagalo+morcegalo");
		for (int i = 0; i < 3; i++) {
			c.ele().hp = 1;
			c.ele().estado = "Envenenamento";
			c.fimDaRodada();
		}
		assertEquals(Boolean.TRUE, c.rinha.venceu);
		assertTrue(feitos(c, c.eu()).contains(Facanha.RAPA_TUDO));
	}

	@Test
	void aMaisRaraEADoRival() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.dado.valor = Cena.SEMPRE;
		for (int i = 0; i < 3; i++) {
			c.ele().energia = 100;
			c.usa(GOLPE);
		}
		c.dado.valor = Cena.NUNCA;
		c.eu().hp = 1;
		derrubar(c);
		final EnumSet<Facanha> todas = feitos(c, c.eu());
		assertTrue(todas.contains(Facanha.SABONETE) && todas.contains(Facanha.TEIMOSO));
		assertEquals(Facanha.SABONETE, c.rinha.feitos.melhores(c.rinha).get(c.eu()), "a mais rara das duas");
		c.ele().apelido = "#topetudo";
		assertEquals(Facanha.BAIXA_CRISTA, c.rinha.feitos.melhores(c.rinha).get(c.eu()), "vencer o rival passa na frente");
		c.eu().hp = 0;
		assertNull(c.rinha.feitos.melhores(c.rinha).get(c.eu()), "quem caiu não ganha nome");
	}

	@Test
	void todaFacanhaTemNomeEHistoriaNasDuasLinguas() {
		for (Facanha f : Facanha.values()) {
			assertEquals(f, Facanha.de(f.id()));
			for (Textos.Lingua l : Textos.Lingua.values())
				for (int sexo = 0; sexo < 2; sexo++) {
					final Individuo i = deSexo(sexo == 0 ? Individuo.Sexo.MACHO : Individuo.Sexo.FEMEA);
					final String nome = Apelidos.apelido(l, i, f.apelido());
					assertFalse(nome.contains("galetocraft"), f + " sem nome em " + l);
					assertTrue(nome.length() <= Apelidos.TAMANHO, nome + " é comprido demais");
					assertFalse(Textos.em(l, "facanha." + f.id(), 3).contains("galetocraft"), f + " sem história em " + l);
				}
		}
		assertEquals("Taturico, o Teimoso", Apelidos.nome(Textos.Lingua.PT, "taturico", deSexo(Individuo.Sexo.MACHO), "#teimoso"));
		assertEquals("Taturico, a Teimosa", Apelidos.nome(Textos.Lingua.PT, "taturico", deSexo(Individuo.Sexo.FEMEA), "#teimoso"));
		assertEquals("Taturico the Stubborn", Apelidos.nome(Textos.Lingua.EN, "taturico", deSexo(Individuo.Sexo.FEMEA), "#teimoso"));
		assertEquals("Taturico, o Zé", Apelidos.nome(Textos.Lingua.PT, "taturico", deSexo(Individuo.Sexo.MACHO), "Zé"));
		assertEquals("Taturico", Apelidos.nome(Textos.Lingua.PT, "taturico", deSexo(Individuo.Sexo.MACHO), ""));
	}

	private static Individuo deSexo(Individuo.Sexo sexo) {
		final Especie e = DadosGaletocraft.get().especie("taturico");
		for (int i = 0; i < 200; i++) {
			final Individuo ind = Individuo.novo(e, RandomSource.create(i), 10);
			if (ind.sexo() == sexo)
				return ind;
		}
		throw new AssertionError("nenhum " + sexo);
	}

	/**
	 * O ensaio da frequência: contra um indomado, cada façanha sai em no máximo 1 de cada 12 vitórias, e uma vitória em cada
	 * 5 a 12 rende algum nome. Contra um Mestre (três de cada lado) há mais história, e o nome sai em até 2 de cada 3.
	 */
	@Test
	void cadaFacanhaERara() {
		SimuladorRinha.ligarRegistros();
		final List<String> longe = new ArrayList<>();
		for (int nivel : new int[] { 12, 50 }) {
			final SimuladorRinha.Facanhas mato = SimuladorRinha.facanhas(SimuladorRinha.Lugar.BANDO, nivel, 6000, 5); // com 1200 o sorteio andava 3 pontos sozinho
			for (Facanha f : Facanha.values())
				if (mato.vezes()[f.ordinal()] * 12 > mato.vitorias())
					longe.add(f + " no nível " + nivel + ": " + mato.vezes()[f.ordinal()] + " em " + mato.vitorias());
			assertTrue(mato.comNome() * 5 <= mato.vitorias() && mato.comNome() * 12 >= mato.vitorias(),
					"com nome no nível " + nivel + ": " + mato.comNome() + " de " + mato.vitorias());
		}
		assertTrue(longe.isEmpty(), "comum demais: " + longe);
		final SimuladorRinha.Facanhas mestre = SimuladorRinha.facanhas(SimuladorRinha.Lugar.MESTRE, 35, 600, 5);
		assertTrue(mestre.comNome() * 3 <= mestre.vitorias() * 2, "contra Mestre: " + mestre.comNome() + " de " + mestre.vitorias());
	}
}
