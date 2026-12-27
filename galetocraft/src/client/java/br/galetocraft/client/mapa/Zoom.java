package br.galetocraft.client.mapa;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Quanto o mapa está perto: um bloco vale tantos pixels de verdade da tela ou, de longe, um pixel vale tantos blocos. Sempre
 * número inteiro, para o chão não tremer quando a pessoa anda.
 */
public record Zoom(int pixels, int blocos) {
	/** Do mais longe para o mais perto. */
	static final List<Zoom> TODOS = Stream.concat(Stream.of(new Zoom(1, 4), new Zoom(1, 2)),
			Stream.of(1, 2, 3, 4, 5, 6, 8, 10, 12, 16, 20, 24, 32).map(n -> new Zoom(n, 1))).toList();
	/** Quantos blocos o mapinha mostra do meio até a beira em cada distância, mais ou menos: vale o zoom inteiro mais parecido. */
	private static final int[] DISTANCIAS = { 48, 80, 128 };

	/** Pixels por bloco. */
	public double vezes() {
		return (double) pixels / blocos;
	}

	/** Qual versão da {@link Folha} usar: 0 = inteira, 1 = metade, 2 = quarta parte. */
	int nivel() {
		return Integer.numberOfTrailingZeros(blocos);
	}

	/** O zoom inteiro mais parecido com este. */
	public static Zoom perto(double vezes) {
		return TODOS.stream().min(Comparator.comparingDouble(z -> Math.abs(Math.log(z.vezes() / vezes)))).orElseThrow();
	}

	/** Um passo mais perto (1) ou mais longe (−1), sem passar das pontas. */
	public Zoom passo(int d) {
		return TODOS.get(Math.clamp(TODOS.indexOf(this) + d, 0, TODOS.size() - 1));
	}

	/** O zoom do mapinha com este raio, em pixels, na distância 0 (perto), 1 ou 2 (longe). As três são sempre diferentes. */
	static Zoom doMapinha(double raio, int distancia) {
		Zoom z = perto(raio / DISTANCIAS[0]);
		for (int i = 1; i <= distancia; i++) {
			final Zoom ideal = perto(raio / DISTANCIAS[i]);
			z = ideal.vezes() < z.vezes() ? ideal : z.passo(-1);
		}
		return z;
	}
}
