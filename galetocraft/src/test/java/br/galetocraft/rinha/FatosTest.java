package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Golpe;
import br.galetocraft.rinha.EventosRinha.Fato;

/** O que a Rinha conta para a cartela do terreiro ({@link EventosRinha.Fato}), com o motor de verdade. */
class FatosTest {
	private static Set<Fato> fatos(Cena c) {
		return c.rinha.feitos.fatos(c.rinha);
	}

	@Test
	void nadaAconteceuNoComeco() {
		assertEquals(Set.of(Fato.FOLGADO), fatos(new Cena("taturico", "taturico")));
	}

	@Test
	void chuvaDeGolpeEChuvaQueJaEstavaLa() {
		final Cena c = new Cena("cocorrego", "taturico");
		c.uso("G025"); // Canto das Nuvens, o que os indomados de Água também usam
		assertTrue(c.rinha.campo.ativo("chuva"));
		c.rinha.feitos.olhar(c.meus);
		assertTrue(fatos(c).contains(Fato.CHUVA));
		assertTrue(fatos(c).contains(Fato.SUPORTE));
		assertFalse(fatos(c).contains(Fato.CONCENTRACAO));
		c.rinha.campo.acabarClima();
		assertTrue(fatos(c).contains(Fato.CHUVA), "a que já passou também conta");

		final Cena doCeu = new Cena("taturico", "taturico");
		doCeu.rinha.campo.invocar("chuva");
		doCeu.uso("concentracao");
		assertTrue(fatos(doCeu).contains(Fato.CHUVA));
		assertTrue(fatos(doCeu).contains(Fato.CONCENTRACAO));
		assertFalse(fatos(doCeu).contains(Fato.SUPORTE), "respirar fundo não é golpe de suporte");
		final Cena sol = new Cena("taturico", "taturico");
		sol.rinha.campo.invocar("ensolarado");
		sol.uso("concentracao");
		assertFalse(fatos(sol).contains(Fato.CHUVA));
	}

	@Test
	void superEficazSoDoJogadorESoSeTirouVigor() {
		final Cena c = new Cena("axococo", "salambrasa");
		final Golpe deAgua = c.eu().golpes.stream().filter(g -> Rinha.ofensivo(g) && g.elemento() == br.galetocraft.dados.Elemento.AGUA).findFirst().orElseThrow();
		c.dado.valor = Cena.SEMPRE; // todo mundo esquiva
		assertEquals(0, c.uso(deAgua.id()));
		assertFalse(fatos(c).contains(Fato.SUPER_EFICAZ), "errou");
		c.descansar();
		c.dado.valor = Cena.NUNCA;
		assertTrue(c.uso(deAgua.id()) > 0);
		assertTrue(fatos(c).contains(Fato.SUPER_EFICAZ));

		final Cena contra = new Cena("salambrasa", "axococo");
		assertTrue(contra.usa(deAgua.id()) > 0);
		assertFalse(fatos(contra).contains(Fato.SUPER_EFICAZ), "o do outro não conta");
		assertTrue(contra.uso(deAgua.id()) > 0);
		assertFalse(fatos(contra).contains(Fato.SUPER_EFICAZ), "água em quem é de água não é super eficaz");
	}

	@Test
	void quatroGolpesDiferentesSemContarAConcentracao() {
		final Cena c = new Cena("taturico", "cocorak");
		for (String g : new String[] { "concentracao", "G025", "coro_das_dunas", "G025", "G011" }) {
			c.uso(g);
			c.descansar();
			assertFalse(fatos(c).contains(Fato.QUATRO_GOLPES), "cedo demais, no " + g);
		}
		c.uso(c.eu().golpes.stream().filter(Rinha::ofensivo).findFirst().orElseThrow().id());
		assertTrue(fatos(c).contains(Fato.QUATRO_GOLPES));
	}

	@Test
	void embaloEEstado() {
		final Cena c = new Cena("taturico", "cocorrego");
		final Golpe g = c.eu().golpes.stream().filter(Rinha::ofensivo).findFirst().orElseThrow();
		c.ele().estado = "Envenenamento";
		c.rinha.feitos.vaiAgir(c.ele());
		c.rinha.feitos.agiu(c.eu(), c.ele(), g, c.meus);
		assertFalse(fatos(c).contains(Fato.ESTADO), "já estava assim");
		assertFalse(fatos(c).contains(Fato.EMBALO));
		c.eu().embalado = true;
		c.rinha.feitos.vaiAgir(c.ele());
		c.ele().estado = "Queimadura";
		c.rinha.feitos.agiu(c.eu(), c.ele(), g, c.meus);
		assertTrue(fatos(c).containsAll(Set.of(Fato.ESTADO, Fato.EMBALO)));
	}

	/** Os suportes que deixam o estado depois, na vez do outro: também é o jogador que deixa. */
	@Test
	void estadoQueVemDaArmadilhaOuDaProtecao() {
		for (String[] g : new String[][] { { "G012", "G002" }, { "G084", "G006" }, { "G040", "G002" }, { "G083", "G002" }, { "N006", "G002" }, { "gc020a021", "G002" } }) {
			final Cena c = new Cena("taturico", "cocorak");
			c.uso(g[0]);
			assertFalse(fatos(c).contains(Fato.ESTADO), "armou, e ninguém caiu ainda: " + g[0]);
			c.usa(g[1]);
			assertTrue(c.ele().estado != null, g[0] + ": " + c.narracao);
			assertTrue(fatos(c).contains(Fato.ESTADO), g[0]);

			final Cena contra = new Cena("cocorak", "taturico");
			contra.usa(g[0]);
			contra.uso(g[1]);
			assertTrue(contra.eu().estado != null, g[0] + ": " + contra.narracao);
			assertFalse(fatos(contra).contains(Fato.ESTADO), "a armadilha do outro não conta: " + g[0]);
		}
		final Cena devolve = new Cena("renacoco", "cocorak");
		devolve.uso("gc019a024");
		devolve.usa("choque_estatico"); // Choque garantido
		assertTrue(devolve.ele().estado != null && devolve.eu().estado == null, devolve.narracao.toString());
		assertTrue(fatos(devolve).contains(Fato.ESTADO));
	}

	@Test
	void ultimoDePeEFolga() {
		final Cena c = new Cena("taturico+axococo+vagalo", "cocorrego");
		assertFalse(fatos(c).contains(Fato.ULTIMO_DE_PE));
		c.meus.get(1).hp = 0;
		assertFalse(fatos(c).contains(Fato.ULTIMO_DE_PE), "ainda há dois");
		c.meus.get(2).hp = 0;
		assertTrue(fatos(c).contains(Fato.ULTIMO_DE_PE));
		assertFalse(fatos(new Cena("taturico", "cocorrego")).contains(Fato.ULTIMO_DE_PE), "quem levou um só não ficou por último");
		c.eu().hp = c.eu().hpMax / 2 + 1;
		assertTrue(fatos(c).contains(Fato.FOLGADO));
		c.eu().hp = c.eu().hpMax / 2;
		assertFalse(fatos(c).contains(Fato.FOLGADO), "metade não é sobra");
	}

	@Test
	void maisForteContaONivelDeAntesDaXp() {
		final Cena c = new Cena("taturico+axococo", "cocorrego");
		c.ele().individuo.definirNivel(52);
		c.rinha.feitos.olhar(c.meus);
		assertTrue(fatos(c).contains(Fato.MAIS_FORTE));
		c.eu().individuo.definirNivel(52); // subiu com a XP desta vitória
		assertTrue(fatos(c).contains(Fato.MAIS_FORTE), "na luta ele era mais fraco");
		final Cena igual = new Cena("taturico", "cocorrego");
		igual.rinha.feitos.olhar(igual.meus);
		assertFalse(fatos(igual).contains(Fato.MAIS_FORTE), "do mesmo nível não é mais forte");
	}
}
