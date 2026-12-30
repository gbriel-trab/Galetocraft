package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** As setinhas da barra do time e os desenhos do Bando dizem a mesma coisa que a conta da Rinha. */
class VantagemTest {
	private final DadosGaletocraft d = DadosGaletocraft.get();

	private Especie e(String id) {
		return d.especie(id).orElseThrow();
	}

	@Test
	void umElementoSo() {
		assertEquals(List.of(Elemento.PLANTA, Elemento.AR), Vantagem.fortes(Elemento.FOGO).stream().filter(x -> x != Elemento.GELO && x != Elemento.ESCURIDAO).toList());
		assertEquals(List.of(), Vantagem.fortes(null), "golpe de apoio não tem elemento");
		assertEquals(List.of(), Vantagem.fortes(Elemento.NEUTRO));
		assertEquals(Vantagem.fortes(Elemento.FOGO), Vantagem.bomContra(e("pirococo")));
	}

	/** Quem tem dois elementos soma o alcance dos dois, e só se cuida do que ainda bate mais forte com os dois juntos. */
	@Test
	void doisElementos() {
		for (Especie x : d.especies()) {
			for (Elemento meu : x.elementos())
				assertTrue(Vantagem.bomContra(x).containsAll(Vantagem.fortes(meu)), x.id());
			for (Elemento outro : Elemento.OITO)
				assertEquals(Regras.multiplicadorElemental(d, outro, x) > 1, Vantagem.cuidadoCom(x).contains(outro), x.id() + " e " + outro);
		}
		// Gelo e Escuridão são o espelho um do outro: juntos, não sobra elemento que bata em dobro
		assertEquals(List.of(), Vantagem.cuidadoCom(e("vesperon")));
	}

	@Test
	void aSetaDeUmEOContrarioDaSetaDoOutro() {
		for (Especie a : d.especies())
			for (Especie b : d.especies())
				assertEquals(Vantagem.contra(a, b), -Vantagem.contra(b, a), a.id() + " e " + b.id());
		assertEquals(1, Vantagem.contra(e("sirenoco"), e("pirococo")), "Água contra Fogo");
		assertEquals(-1, Vantagem.contra(e("pirococo"), e("sirenoco")));
		assertEquals(0, Vantagem.contra(e("pirococo"), e("pirococo")));
		assertEquals(0, Vantagem.contra(null, e("pirococo")), "ninguém na mira, nenhuma seta");
	}
}
