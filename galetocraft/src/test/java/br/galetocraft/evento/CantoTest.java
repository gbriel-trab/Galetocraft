package br.galetocraft.evento;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import br.galetocraft.evento.CantoRegras.Pedido;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.DadosDaVila;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** O concurso de canto: as contas da ficha aprovada, e quanto cada jeito de cantar ganha. */
class CantoTest {
	private static final CantoRegras N = CantoRegras.N;
	private static final int CONCURSOS = 12_000;

	/** Decide se quem já deu {@code n} fôlegos dá mais um. */
	private interface Jeito {
		boolean segura(Pedido p, int n, int rodada, int meu, int doMelhor);
	}

	private static int[] valores(Pedido p) {
		return IntStream.rangeClosed(1, N.folegos()).map(n -> N.valor(p, n)).toArray();
	}

	@Test
	void osPontosSaoOsDaFicha() {
		assertArrayEquals(new int[] { 10, 20, 40, 60, 80 }, valores(Pedido.COMPRIDO), "do terceiro fôlego em diante vale o dobro");
		assertArrayEquals(new int[] { 30, 40, 50, 60, 70 }, valores(Pedido.FORTE), "o primeiro vale 30");
		assertArrayEquals(new int[] { 10, 20, 30, 40, 50 }, valores(Pedido.ENGRACADO));
		assertArrayEquals(new int[] { 0, 0, 40 }, Arrays.stream(Pedido.values()).mapToInt(N::furado).toArray(), "desafinar zera, menos quando o povo quer rir");
		assertArrayEquals(new double[] { 0, 0.1, 0.2, 0.3, 0.4 }, IntStream.range(0, 5).mapToDouble(N::chance).toArray(), 1e-9);
	}

	@Test
	void cadaPedidoPedeOutroJeito() {
		assertArrayEquals(new int[] { 4, 2, 5 }, Arrays.stream(Pedido.values()).mapToInt(N::melhor).toArray(), "onde parar rende mais, em cada pedido");
		final Random sorte = new Random(3);
		for (Pedido p : Pedido.values())
			for (int i = 0; i < 600; i++) {
				final int n = N.rival(p, i % 3, sorte);
				assertTrue(n >= 1 && n <= N.folegos(), "um rival quis " + n + " fôlegos");
			}
	}

	/** Um canto: devolve os pontos. */
	private static int canta(Pedido p, Random sorte, java.util.function.IntPredicate segura) {
		int n = 0;
		while (n < N.folegos() && (n == 0 || segura.test(n))) {
			if (sorte.nextDouble() < N.chance(n))
				return N.furado(p);
			n++;
		}
		return N.valor(p, n);
	}

	/** Vitórias em cem, com o empate valendo para os dois; os três da vila cantam antes. */
	private static double ganha(Jeito jeito) {
		final Random sorte = new Random(11);
		int venceu = 0;
		for (int c = 0; c < CONCURSOS; c++) {
			final int[] total = new int[4];
			for (int r = 0; r < N.rodadas(); r++) {
				final Pedido p = Pedido.de(sorte.nextInt(3));
				for (int i = 1; i <= 3; i++) {
					final int quer = N.rival(p, i - 1, sorte);
					total[i] += canta(p, sorte, n -> n < quer);
				}
				final int rodada = r, meu = total[0], melhor = Arrays.stream(total, 1, 4).max().getAsInt();
				total[0] += canta(p, sorte, n -> jeito.segura(p, n, rodada, meu, melhor));
			}
			if (total[0] >= Arrays.stream(total, 1, 4).max().getAsInt())
				venceu++;
		}
		return 100.0 * venceu / CONCURSOS;
	}

	@Test
	void ouvirOPovoGanhaMais() {
		final double tres = ganha((p, n, r, meu, dele) -> n < 3), ouve = ganha((p, n, r, meu, dele) -> n < N.melhor(p)),
				placar = ganha((p, n, r, meu, dele) -> r == N.rodadas() - 1 ? meu + N.valor(p, n) < dele : n < N.melhor(p)), tudo = ganha((p, n, r, meu, dele) -> true);
		System.out.printf("Segura a nota!, vitórias em 100: sempre três %.1f | sempre cinco %.1f | ouve o povo %.1f | ouve e olha o placar %.1f%n", tres, tudo, ouve, placar);
		assertEquals(30, tres, 3, "segurar sempre três vezes (a ficha promete 30)");
		assertEquals(46, ouve, 3, "ouvir o povo (a ficha promete 46)");
		assertEquals(56, placar, 3, "ouvir o povo e olhar o placar (a ficha promete 55)");
		assertTrue(tudo < 35, "ir sempre até o fim não pode ser um bom plano: " + tudo);
	}

	@Test
	void cadaFolegoEMaisAgudo() {
		for (int n = 2; n <= N.folegos(); n++)
			assertTrue(N.sobe(n) > N.sobe(n - 1), "a voz tem de subir no fôlego " + n);
	}

	private static JsonObject ler(String arquivo) throws Exception {
		try (var in = new InputStreamReader(CantoTest.class.getResourceAsStream(arquivo), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	/** Povo novo precisa de uma função em ferramentas/gerar_palco.py. */
	@Test
	void todaVilaTemOSeuCaixote() throws Exception {
		final JsonObject estados = ler("/assets/galetocraft/blockstates/palco.json").getAsJsonObject("variants"), lugares = ler("/galetocraft_dados/pedidos.json").getAsJsonObject("palco");
		for (String estilo : DadosDaVila.estilos()) {
			for (String lado : new String[] { "north", "south", "east", "west" })
				assertTrue(estados.has("facing=" + lado + ",povo=" + estilo), estilo + " sem caixote virado para " + lado);
			assertNotNull(CantoTest.class.getResource("/assets/galetocraft/models/block/palco/" + estilo + ".json"), estilo);
			assertNotNull(CantoTest.class.getResource("/assets/galetocraft/textures/block/palco/" + estilo + ".png"), estilo);
		}
		for (String tamanho : new String[] { "sitio", "vila", "cidade" })
			assertTrue(lugares.getAsJsonArray(tamanho).size() >= 3, tamanho);
	}

	/** Os sons do mod que são do mod têm de estar no pacote. */
	@Test
	void osSonsEstaoLa() throws Exception {
		int nossos = 0;
		for (Map.Entry<String, JsonElement> e : ler("/assets/galetocraft/sounds.json").entrySet())
			for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				final String nome = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
				if (!nome.startsWith("galetocraft:"))
					continue;
				if (nome.startsWith("galetocraft:concurso/"))
					nossos++;
				assertNotNull(CantoTest.class.getResource("/assets/galetocraft/sounds/" + nome.substring(12) + ".ogg"), e.getKey());
			}
		assertEquals(9, nossos, "quatro alturas de nota, quatro de desafinada e as palmas");
	}

	@Test
	void oPovoTemOQueDizer() {
		for (Pedido p : Pedido.values()) {
			assertTrue(Textos.tem("canto.pedido." + p.id()) && Textos.tem("canto.pedido." + p.id() + ".regra"), p.id());
			assertEquals(2, Textos.quantos("canto.pede." + p.id() + ".%d", 1), p.id());
		}
		assertEquals(2, Textos.quantos("canto.ih.%d", 1));
		assertEquals(2, Textos.quantos("canto.riso.%d", 1));
	}
}
