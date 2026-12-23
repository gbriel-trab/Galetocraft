package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;

/** O pedido de estandarte que chega do cliente: o que não existe, não é dele ou não pode é recusado; o resto é limpo e guardado. */
class EstandarteTest {
	private static final Estandarte BOM = new Estandarte("blue", "sol", "", "");

	private static Estandarte conferir(Estandarte e) {
		return Estandarte.conferir(e, "", true, "pirococo"::equals);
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

	@Test
	void nomeELimpoESoOsProntosPassamPelaRegra() {
		assertEquals("Terreiro da Serra", conferir(BOM.comNome("  §Terreiro\n da  Serra ")).nome());
		assertEquals(Apelidos.TAMANHO, conferir(BOM.comNome("x".repeat(100))).nome().length());
		assertEquals("", conferir(BOM.comNome("§§ ")).nome());
		assertNull(conferir(BOM.comNome("#nao_existe")));
		assertNull(Estandarte.conferir(BOM.comNome("Meu Terreiro"), "", false, e -> true));
		assertNotNull(Estandarte.conferir(BOM.comNome("#serra"), "", false, e -> true));
		assertNotNull(Estandarte.conferir(BOM, "", false, e -> true), "sem nome vale sempre");
	}

	/** Quem escreveu o nome antes de ligarem a regra não fica preso ao pano e ao desenho de antes. */
	@Test
	void oNomeDeAntesDaRegraNaoTravaOPanoNemODesenho() {
		final Estandarte antes = BOM.comNome("Meu Terreiro");
		assertEquals(antes.comCor("lime"), Estandarte.conferir(antes.comCor("lime"), "Meu Terreiro", false, e -> true));
		assertEquals(antes.comDesenho("lua", ""), Estandarte.conferir(antes.comDesenho("lua", ""), "Meu Terreiro", false, e -> true));
		assertNull(Estandarte.conferir(antes.comNome("Meu Terreiro 2"), "Meu Terreiro", false, e -> true));
	}

	@Test
	void todoDesenhoTemFiguraETodoNomeCabe() {
		final var especies = Stream.iterate(1, n -> n <= DadosGaletocraft.get().totalEspecies(), n -> n + 1).map(n -> DadosGaletocraft.get().especie(n).id());
		Stream.concat(Estandarte.DESENHOS.stream().filter(d -> !d.equals(Estandarte.GALETO)), especies.map(e -> "galeto_" + e))
				.forEach(d -> assertNotNull(getClass().getResource("/assets/galetocraft/textures/item/estandarte/" + d + ".png"), d));
		assertEquals(Estandarte.NOMES.size(), new HashSet<>(Estandarte.NOMES).size());
		for (String n : Estandarte.NOMES)
			for (Textos.Lingua l : Textos.Lingua.values()) {
				final String nome = Textos.em(l, "estandarte.nome." + n);
				assertTrue(nome.length() <= Apelidos.TAMANHO, nome);
			}
	}
}
