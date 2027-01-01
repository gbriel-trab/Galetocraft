package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** O que o dono pediu para equilibrar fica equilibrado: uma ficha ou um golpe mexido sem medir aparece aqui. */
class EquilibrioTest {
	private static final int LUTAS = 10;

	/**
	 * O Vésperon briga como um Encantado do começo ao fim: antes de 01/01/2027 ele vencia 94% dos duelos no nível 12 e 90% no 25,
	 * mais do que as Lendas no 50. Os outros Encantados ficam entre 42% e 82%.
	 */
	@Test
	void oVesperonVenceComoUmEncantadoEmTodosOsNiveis() {
		SimuladorRinha.ligarRegistros();
		for (int nivel : new int[] { 12, 25, 37, 50 }) {
			final double vence = SimuladorRinha.duelos("vesperon", nivel, LUTAS);
			assertTrue(vence > 60 && vence < 84, "nível " + nivel + ": vence " + vence + "% dos duelos");
		}
	}
}
