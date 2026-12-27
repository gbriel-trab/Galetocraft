package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** A matriz dos oito elementos (COMBATE.md, "Quem vence quem"). */
class ElementosTest {
	private final DadosGaletocraft d = DadosGaletocraft.get();

	private Set<Elemento> contra(Elemento e, double quanto) {
		return Elemento.OITO.stream().filter(o -> d.multiplicador(e, o) == quanto).collect(Collectors.toCollection(() -> EnumSet.noneOf(Elemento.class)));
	}

	/** Nenhum elemento nasce melhor que outro: cada um vence três, perde para três e empata com um e consigo mesmo. */
	@Test
	void cadaUmVenceTresEPerdeParaTres() {
		for (Elemento e : Elemento.OITO) {
			assertEquals(3, contra(e, 2).size(), e + " vence");
			assertEquals(3, contra(e, 0.5).size(), e + " perde");
			assertEquals(2, contra(e, 1).size(), e + " empata");
			assertEquals(1.0, d.multiplicador(e, e), e + " contra ele mesmo");
		}
	}

	/** Vantagem de ida é desvantagem de volta, também com o Nexo. */
	@Test
	void todaSetaTemVolta() {
		final List<Elemento> todos = EnumSet.complementOf(EnumSet.of(Elemento.NEUTRO)).stream().toList();
		for (Elemento a : todos)
			for (Elemento b : todos)
				assertEquals(1.0, d.multiplicador(a, b) * d.multiplicador(b, a), a + " e " + b);
	}

	/** O que já valia entre os seis primeiros não mudou com a chegada dos outros dois. */
	@Test
	void osSeisDeAntesContinuamIguais() {
		final Map<Elemento, Set<Elemento>> antes = Map.of(Elemento.FOGO, Set.of(Elemento.PLANTA, Elemento.AR), Elemento.AGUA, Set.of(Elemento.FOGO, Elemento.TERRA),
				Elemento.PLANTA, Set.of(Elemento.AGUA, Elemento.ELETRICO), Elemento.TERRA, Set.of(Elemento.FOGO, Elemento.ELETRICO),
				Elemento.AR, Set.of(Elemento.PLANTA, Elemento.TERRA), Elemento.ELETRICO, Set.of(Elemento.AGUA, Elemento.AR));
		antes.forEach((e, vence) -> {
			final Set<Elemento> hoje = contra(e, 2);
			hoje.removeAll(Set.of(Elemento.GELO, Elemento.ESCURIDAO));
			assertEquals(vence, hoje, e.nome);
		});
	}

	@Test
	void geloEEscuridaoSaoOEspelhoUmDoOutro() {
		assertEquals(Set.of(Elemento.AGUA, Elemento.PLANTA, Elemento.AR), contra(Elemento.GELO, 2));
		assertEquals(Set.of(Elemento.FOGO, Elemento.TERRA, Elemento.ELETRICO), contra(Elemento.ESCURIDAO, 2));
		assertEquals(contra(Elemento.GELO, 2), contra(Elemento.ESCURIDAO, 0.5));
		assertEquals(contra(Elemento.ESCURIDAO, 2), contra(Elemento.GELO, 0.5));
		assertEquals(1.0, d.multiplicador(Elemento.GELO, Elemento.ESCURIDAO));
	}

	/** A eficácia final do #023 é fixa, mas não pode discordar da conta: Ar × Planta × Nexo. */
	@Test
	void eficaciaDoQuetzalcocoEOProduto() {
		for (Elemento e : Elemento.OITO)
			assertEquals(d.multiplicador(e, Elemento.AR) * d.multiplicador(e, Elemento.PLANTA) * d.multiplicador(e, Elemento.NEXO), d.eficaciaQuetzalcoco(e), e.nome);
	}

	/** Elemento sem galeto nenhum não conta como ameaça nem aparece nos filtros. */
	@Test
	void soContaElementoQueAlgumGaletoTem() {
		for (Elemento e : Elemento.values()) {
			boolean alguem = false;
			for (Especie x : d.especies())
				alguem |= x.elementos().contains(e);
			assertEquals(alguem, d.emJogo().contains(e), e.nome);
			assertEquals(alguem && Elemento.OITO.contains(e), d.elementosDosGaletos().contains(e), e.nome);
		}
		assertTrue(d.emJogo().contains(Elemento.NEXO));
		assertFalse(d.elementosDosGaletos().contains(Elemento.NEXO));
	}
}
