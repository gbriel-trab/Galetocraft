package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Fita;
import br.galetocraft.texto.Textos;

/** O pedido de estandarte que chega do cliente: o que não existe, não é dele ou não pode é recusado; o resto é limpo e guardado. */
class EstandarteTest {
	private static final Estandarte BOM = new Estandarte("blue", "sol", "", "");

	private static Estandarte conferir(Estandarte e) {
		return Estandarte.conferir(e, "", true, 0, "pirococo"::equals, t -> false);
	}

	@Test
	void aceitaTudoOQueAPaginaOferece() {
		assertTrue(Estandarte.CORES.size() >= 8 && Estandarte.DESENHOS.size() >= 11);
		for (String cor : Estandarte.CORES)
			for (String desenho : Estandarte.DESENHOS)
				for (String nome : Estandarte.NOMES) {
					final Estandarte e = new Estandarte(cor, desenho, desenho.equals(Estandarte.GALETO) ? "pirococo" : "", "#" + nome);
					assertEquals(e, conferir(e));
				}
		assertEquals(Estandarte.PADRAO, conferir(Estandarte.PADRAO));
	}

	@Test
	void vermelhoERosaSaoSoDoAdversario() {
		for (String cor : new String[] { "red", "pink", "magenta", "", "stone", "green_wool\"" })
			assertNull(conferir(BOM.comCor(cor)), cor);
	}

	@Test
	void desenhoTemDeExistirEASilhuetaSerDeQuemEleJaTeve() {
		assertNull(conferir(BOM.comDesenho("bandeirinha", "")));
		assertNull(conferir(BOM.comDesenho(Estandarte.GALETO, "wukoco")));
		assertNull(conferir(BOM.comDesenho(Estandarte.GALETO, "")));
		assertNotNull(conferir(BOM.comDesenho(Estandarte.GALETO, "pirococo")));
		assertEquals("", conferir(new Estandarte("blue", "sol", "wukoco", "")).especie(), "desenho comum não leva espécie");
	}

	/** Cada fita da escada solta o desenho dela, e ninguém pega um antes da hora. */
	@Test
	void desenhoDaFitaSoComORecorde() {
		assertEquals(Fita.values().length - 1, Estandarte.PRENDAS.size());
		for (String desenho : Estandarte.PRENDAS) {
			assertFalse(Estandarte.DESENHOS.contains(desenho), desenho + " não é de todo mundo");
			final int degrau = Fita.daPrenda(desenho).degrau();
			assertNull(Estandarte.conferir(BOM.comDesenho(desenho, ""), "", true, degrau - 1, e -> true, t -> true), desenho);
			assertEquals(desenho, Estandarte.conferir(BOM.comDesenho(desenho, ""), "", true, degrau, e -> true, t -> true).desenho());
		}
		assertFalse(Estandarte.liberada("bandeirinha", 400));
	}

	/** Troféu só vale para quem ganhou; os outros desenhos não se misturam com eles. Cada um tem nome e o jeito de ganhar nas duas línguas. */
	@Test
	void trofeuSoDeQuemGanhou() {
		assertFalse(Trofeus.TODOS.isEmpty());
		for (br.galetocraft.dados.Especie e : br.galetocraft.dados.DadosGaletocraft.get().especies())
			if (br.galetocraft.dados.Regras.lendario(e.raridade()))
				assertTrue(Trofeus.TODOS.contains(Trofeus.daLenda(e.id())), e.id());
		assertNotEquals(Trofeus.daLenda("quetzalcoco"), Trofeus.daLenda("nidharok"), "o Devorador dá o desenho dele");
		assertEquals(Trofeus.TODOS.size(), new HashSet<>(Trofeus.TODOS).size());
		for (String t : Trofeus.TODOS) {
			assertFalse(Estandarte.DESENHOS.contains(t) || Estandarte.PRENDAS.contains(t), t);
			assertNull(Estandarte.conferir(BOM.comDesenho(t, ""), "", true, 400, e -> true, x -> !x.equals(t)), t);
			assertEquals(t, Estandarte.conferir(BOM.comDesenho(t, ""), "", true, 0, e -> true, t::equals).desenho());
			assertNotNull(getClass().getResource("/assets/galetocraft/textures/item/estandarte/" + t + ".png"), t);
			for (Textos.Lingua l : Textos.Lingua.values())
				for (String chave : new String[] { "estandarte.desenho." + t, "estandarte.como." + t })
					assertFalse(Textos.em(l, chave).contains("estandarte."), chave);
		}
	}

	@Test
	void nomeELimpoESoOsProntosPassamPelaRegra() {
		assertEquals("Terreiro da Serra", conferir(BOM.comNome("  §Terreiro\n da  Serra ")).nome());
		assertEquals(Apelidos.TAMANHO, conferir(BOM.comNome("x".repeat(100))).nome().length());
		assertEquals("", conferir(BOM.comNome("§§ ")).nome());
		assertNull(conferir(BOM.comNome("#nao_existe")));
		assertNull(Estandarte.conferir(BOM.comNome("Meu Terreiro"), "", false, 0, e -> true, t -> true));
		assertNotNull(Estandarte.conferir(BOM.comNome("#serra"), "", false, 0, e -> true, t -> true));
		assertNotNull(Estandarte.conferir(BOM, "", false, 0, e -> true, t -> true), "sem nome vale sempre");
	}

	/** A regra dos nomes prontos foi ligada depois de ele escrever o nome. */
	@Test
	void comARegraLigadaDepoisAindaTrocaPanoEDesenho() {
		final Estandarte antigo = BOM.comNome("Meu Terreiro");
		assertEquals(antigo.comCor("brown"), Estandarte.conferir(antigo.comCor("brown"), "Meu Terreiro", false, 0, e -> true, t -> true));
		assertEquals(antigo.comDesenho("lua", ""), Estandarte.conferir(antigo.comDesenho("lua", ""), "Meu Terreiro", false, 0, e -> true, t -> true));
		assertNull(Estandarte.conferir(antigo.comNome("Outro"), "Meu Terreiro", false, 0, e -> true, t -> true), "outro nome escrito, não");
	}

	@Test
	void todoDesenhoTemFiguraETodoNomeCabe() {
		final var especies = Stream.iterate(1, n -> n <= DadosGaletocraft.get().totalEspecies(), n -> n + 1).map(n -> DadosGaletocraft.get().especie(n).id());
		Stream.concat(Stream.concat(Estandarte.DESENHOS.stream(), Estandarte.PRENDAS.stream()).filter(d -> !d.equals(Estandarte.GALETO)), especies.map(e -> "galeto_" + e))
				.forEach(d -> assertNotNull(getClass().getResource("/assets/galetocraft/textures/item/estandarte/" + d + ".png"), d));
		assertEquals(Estandarte.NOMES.size(), new HashSet<>(Estandarte.NOMES).size());
		for (String n : Estandarte.NOMES)
			for (Textos.Lingua l : Textos.Lingua.values()) {
				final String nome = Textos.em(l, "estandarte.nome." + n);
				assertTrue(nome.length() <= Apelidos.TAMANHO, nome);
			}
	}
}
