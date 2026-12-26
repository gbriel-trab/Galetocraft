package br.galetocraft.entidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evento.CantoRegras;

/** Cada galo, sua voz: todas diferentes, e as da mesma ala sem chance de confundir. */
class VozesTest {
	private static final List<Especie> ESPECIES = new ArrayList<>();

	static {
		DadosGaletocraft.get().especies().forEach(ESPECIES::add);
	}

	private static Set<String> alas(Especie e) {
		final Set<String> a = new HashSet<>();
		if (e.alaPrincipal() != null)
			a.add(e.alaPrincipal());
		if (e.alaSecundaria() != null)
			a.add(e.alaSecundaria());
		return a;
	}

	private static double razao(Especie a, Especie b) {
		final double x = Vozes.tom(a.id()), y = Vozes.tom(b.id());
		return Math.max(x, y) / Math.min(x, y);
	}

	@Test
	void todaEspecieTemUmTomQueOJogoToca() {
		for (Especie e : ESPECIES) {
			assertNotEquals(1f, Vozes.tom(e.id()), e.id() + " sem voz própria");
			assertTrue(Vozes.tom(e.id()) >= 0.5f && Vozes.tom(e.id()) * 1.04f <= 2, e.id() + ": " + Vozes.tom(e.id()));
		}
	}

	@Test
	void naMesmaAlaNinguemSoaIgual() {
		final List<String> parecidas = new ArrayList<>();
		for (int i = 0; i < ESPECIES.size(); i++)
			for (int j = i + 1; j < ESPECIES.size(); j++) {
				final Especie a = ESPECIES.get(i), b = ESPECIES.get(j);
				final Set<String> juntas = alas(a);
				juntas.retainAll(alas(b));
				// cada canto varia até 4% para cada lado
				if (razao(a, b) < (juntas.isEmpty() ? 1.02 : 1.04 / 0.96))
					parecidas.add(a.id() + " e " + b.id() + " " + juntas);
			}
		assertEquals(List.of(), parecidas);
	}

	@Test
	void osGigantesCantamGrossoEOsMiudosFino() {
		for (String grande : List.of("quetzalcoco", "frankoco", "cocorak", "cabacoco"))
			for (String pequeno : List.of("vagalo", "libeloco", "morcegalo", "axococo"))
				assertTrue(Vozes.tom(pequeno) > 2 * Vozes.tom(grande), grande + " e " + pequeno);
	}

	/** No concurso de canto, a nota é tão comprida quanto o clipe em toda espécie e em todo fôlego: o tom do som nunca se afasta muito de 1. */
	@Test
	void aNotaDuraQuaseOMesmoEmTodaVoz() {
		for (Especie e : ESPECIES)
			for (int n = 1; n <= CantoRegras.N.folegos(); n++) {
				final double tom = Vozes.tomDoSom(Vozes.tom(e.id()) * CantoRegras.N.sobe(n));
				assertTrue(tom > 0.79 && tom < 1.28, e.id() + ", fôlego " + n + ": tom " + tom);
			}
	}

	@Test
	void terreiroCheioNaoViraBarulheira() {
		// o jogo espera o intervalo e depois sorteia: em média, mais uns 40 ticks
		for (int galetos = 1; galetos <= 12; galetos++) {
			final double segundosEntreCantos = (Vozes.intervalo(galetos) + 40) / 20.0 / galetos;
			assertTrue(segundosEntreCantos >= 6 && segundosEntreCantos <= 8.5, galetos + " galetos: um canto a cada " + segundosEntreCantos + " s");
		}
	}

	/** O jogo toca min(volume, 1) e o baixa em linha reta até zero em 16 blocos × max(volume, 1): a conta tem de dar a altura pedida. */
	@Test
	void volumeQueChegaNaAlturaPedida() {
		for (double altura : new double[] { 0.3, 0.45, 0.6 })
			for (double longe : new double[] { 0, 3, 8, 15, 30, 64 }) {
				final double v = Vozes.volume(longe, altura), ouve = Math.min(v, 1) * (1 - longe / (Vozes.ALCANCE * Math.max(v, 1)));
				assertEquals(altura, ouve, 1e-4, "a " + longe + " blocos");
			}
	}
}
