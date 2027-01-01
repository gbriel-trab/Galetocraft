package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import org.junit.jupiter.api.Test;

/** Quem dança com quem no arrasta-pé, a que distância e quando se entra e se sai. */
class DancaTest {
	private static void formam(List<Double> tamanhos, int[]... pares) {
		final List<int[]> veio = Danca.formar(tamanhos);
		assertEquals(pares.length, veio.size(), tamanhos.toString());
		for (int i = 0; i < pares.length; i++)
			assertArrayEquals(pares[i], veio.get(i), tamanhos + " par " + i);
	}

	@Test
	void tamanhosParecidosDancamJuntos() {
		formam(List.of());
		formam(List.of(2.0), new int[] { 0 });
		formam(List.of(4.0, 1.0, 3.9, 1.1), new int[] { 1, 3 }, new int[] { 2, 0 });
	}

	@Test
	void sobraQuemMaisDestoa() {
		// o grandão sobra, e não um dos pequenos
		formam(List.of(5.0, 1.0, 1.1), new int[] { 1, 2 }, new int[] { 0 });
		// o miudinho sobra
		formam(List.of(3.0, 0.5, 3.1), new int[] { 0, 2 }, new int[] { 1 });
		// o do meio sobra entre dois pares parecidos
		formam(List.of(1.0, 1.1, 3.0, 5.0, 5.1), new int[] { 0, 1 }, new int[] { 3, 4 }, new int[] { 2 });
	}

	@Test
	void aCaudaDeQuemRodaNaoPegaOPar() {
		for (Especie a : DadosGaletocraft.get().especies())
			for (Especie b : DadosGaletocraft.get().especies()) {
				final Animacoes.Danca x = Animacoes.de(a.id()).danca(), y = Animacoes.de(b.id()).danca();
				final double d = Danca.distancia(x, y);
				assertTrue(d > x.roda() + y.frente() && d > x.frente() + y.roda() && d > x.frente() + y.frente(), a.id() + " e " + b.id());
				assertEquals(d, Danca.distancia(y, x), 1e-9);
				// o Nidhárok é do tamanho de uma casa, e o par dele dança mais longe
				final int gigantes = (a.id().equals("nidharok") ? 1 : 0) + (b.id().equals("nidharok") ? 1 : 0);
				assertTrue(d < 5.5 + 2.3 * gigantes, a.id() + " e " + b.id() + " ainda dançam juntos: " + d);
			}
	}

	@Test
	void entraNaViradaEAcabaAVoltinha() {
		int viradas = 0;
		for (int t = 0; t < 240; t++)
			viradas += GaloEntity.viradaDoCompasso(t) ? 1 : 0;
		assertEquals(2, viradas, "uma vez por volta");
		assertTrue(GaloEntity.viradaDoCompasso(GaloEntity.COMPASSO * 7L - GaloEntity.PASSAGEM));
		assertTrue(GaloEntity.naVoltinha(90, false) && GaloEntity.naVoltinha(110, true));
		assertFalse(GaloEntity.naVoltinha(110, false) || GaloEntity.naVoltinha(90, true) || GaloEntity.naVoltinha(40, false) || GaloEntity.naVoltinha(0, true));
	}
}
