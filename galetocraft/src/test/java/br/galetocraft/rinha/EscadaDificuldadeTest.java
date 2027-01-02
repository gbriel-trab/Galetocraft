package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A escada do galinheiro no motor de verdade: um time razoável sobe fácil no começo e briga no degrau 15, sem parede no caminho. */
class EscadaDificuldadeTest {
	/** Com 250 o sorteio andava 5 pontos sozinho (59% virava 65%). */
	private static final int LUTAS = 1500;

	@Test
	void aChanceDeVencerCaiAosPoucos() {
		final int[] degraus = { 1, 5, 8, 11, 15, 20, 30 };
		final double[] vence = java.util.Arrays.stream(degraus).parallel()
				.mapToDouble(d -> (SimuladorRinha.vitoriasNaEscada(d, 12, LUTAS) + SimuladorRinha.vitoriasNaEscada(d, 30, LUTAS)) / 2).toArray();
		final String lido = java.util.Arrays.toString(vence);
		assertTrue(vence[0] > 0.78 && vence[0] < 0.94, "no primeiro degrau, perto de 85%: " + lido);
		assertTrue(vence[4] > 0.43 && vence[4] < 0.63, "no degrau 15, perto de 50%: " + lido);
		assertTrue(vence[6] > 0.15, "nem lá no alto é impossível: " + lido);
		for (int i = 1; i < vence.length; i++)
			assertTrue(vence[i] < vence[i - 1] + 0.05 && vence[i] > vence[i - 1] - 0.22, "do " + degraus[i - 1] + " ao " + degraus[i] + ": " + lido);
	}

	/** Diferença pequena pede muita luta: com 400 o ruído (perto de 3 pontos) já invertia a ordem. */
	private static final int LUTAS_DO_CARREGADO = 4000;

	/** Pela média, um nível 58 carregando dois novatos vencia 83 em 100 no degrau 30, e um trio de nível 20 só 26. */
	@Test
	void umGaletoForteNaoSobeCarregandoDoisNovatos() {
		final double[] vence = java.util.stream.Stream.of(new int[] { 20, 20, 20 }, new int[] { 58, 1, 1 }).parallel()
				.mapToDouble(time -> SimuladorRinha.vitoriasNaEscada(30, time, LUTAS_DO_CARREGADO)).toArray();
		final double trio = vence[0], carregado = vence[1];
		assertTrue(trio > 0.18 && trio < 0.38, "o trio parelho continua perto de 32% (35% enquanto o Abissário, que é sorteado entre os Míticos, não tem a passiva dele): " + trio);
		assertTrue(carregado > 0.08 && carregado < trio, "o carregado fica perto de 24%, abaixo do trio parelho: " + carregado);
	}
}
