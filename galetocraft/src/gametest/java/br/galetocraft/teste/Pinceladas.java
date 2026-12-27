package br.galetocraft.teste;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.Minecraft;

/**
 * Quanto cada tela custa a cada quadro. O Minecraft guarda numa lista tudo o que se pinta na interface e confere cada pincelada nova contra
 * as que já estão lá: o dobro de pinceladas custa quatro vezes mais, e uma tela pintada ponto a ponto trava o jogo sem dar erro nenhum.
 * Aqui conta-se, em qualquer cena, o quadro mais caro de cada tela (e o do jogo sem tela aberta).
 */
public final class Pinceladas {
	/** A tela mais cheia do jogo (o álbum) fica em 850 e 260 mil. Daqui para cima alguém está pintando ponto a ponto. */
	public static final long PINCELADAS = 1200, CONFERENCIAS = 400_000;

	private static final class Conta {
		long quadros, pinceladas, conferencias, soma, pior;
		/** Quantas conferências já foram para o log: se o jogo for cortado no meio, a conta não se perde. */
		long contadas;
	}

	private static final Map<String, Conta> TELAS = new TreeMap<>();
	private static long pinceladas, conferencias, comecou, durou;
	private static String tela = "";

	private Pinceladas() {}

	public static void mais() {
		pinceladas++;
	}

	public static void conferiu(int quantas) {
		conferencias += quantas;
	}

	/** Um quadro vai começar: o que se contou é do anterior. */
	public static void quadro() {
		if (!tela.isEmpty()) {
			final Conta c = TELAS.computeIfAbsent(tela, k -> new Conta());
			c.quadros++;
			c.pinceladas = Math.max(c.pinceladas, pinceladas);
			c.conferencias = Math.max(c.conferencias, conferencias);
			c.soma += durou;
			c.pior = Math.max(c.pior, durou);
		}
		pinceladas = conferencias = durou = 0;
		final Minecraft mc = Minecraft.getInstance();
		final String agora = mc.level == null ? "" : mc.screen == null ? "(sem tela)" : mc.screen.getClass().getSimpleName();
		final Conta c = agora.equals(tela) ? null : TELAS.get(tela);
		if (c != null && c.conferencias > c.contadas * 1.1) {
			c.contadas = c.conferencias;
			System.out.println(linha(tela, c));
		}
		tela = agora;
	}

	public static void comecou() {
		comecou = System.nanoTime();
	}

	public static void acabou() {
		durou += System.nanoTime() - comecou;
	}

	/** As telas que passam da conta, em frases. */
	public static List<String> demais() {
		return TELAS.entrySet().stream().filter(e -> e.getKey().startsWith("Tela") || e.getKey().startsWith("(")).filter(e -> e.getValue().pinceladas > PINCELADAS || e.getValue().conferencias > CONFERENCIAS)
				.map(e -> e.getKey() + ": " + e.getValue().pinceladas + " pinceladas e " + e.getValue().conferencias + " conferências num quadro").toList();
	}

	public static void contar() {
		TELAS.entrySet().stream().sorted(Comparator.comparingLong(e -> -e.getValue().conferencias)).forEach(e -> System.out.println(linha(e.getKey(), e.getValue())));
	}

	private static String linha(String tela, Conta c) {
		return String.format("[Pinceladas] %-24s %6d quadros | %6d pinceladas | %11d conferências | média %7.2f ms, pior %7.2f ms", tela, c.quadros, c.pinceladas, c.conferencias,
				c.soma / 1e6 / Math.max(1, c.quadros), c.pior / 1e6);
	}
}
