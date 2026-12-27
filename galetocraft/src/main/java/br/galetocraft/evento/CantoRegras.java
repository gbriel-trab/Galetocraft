package br.galetocraft.evento;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os números de "Segura a nota!" (galetocraft_dados/canto.json) e as contas do concurso, sem nada do mundo: quem chama sorteia. */
public record CantoRegras(int vale, double[] desafina, int desde, int cada, int primeiro, int desafinar, int rodadas, double ouve, int[] jeitos, Tempos tempos, float[] tom, int fecha) {
	/** Em ticks. */
	public record Tempos(int chegam, int pedido, int folego, int desafina, int palmas, int desiste, int fim) {}

	/** O que o povo pede antes de cada rodada. */
	public enum Pedido {
		COMPRIDO, FORTE, ENGRACADO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Pedido de(int i) {
			return values()[Math.floorMod(i, values().length)];
		}
	}

	public static final CantoRegras N = ler();

	private static CantoRegras ler() {
		try (InputStream in = CantoRegras.class.getResourceAsStream("/galetocraft_dados/canto.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), comprido = o.getAsJsonObject("comprido"),
					rivais = o.getAsJsonObject("rivais"), t = o.getAsJsonObject("tempos");
			final JsonArray tons = o.getAsJsonArray("tom");
			final float[] tom = new float[tons.size()];
			for (int i = 0; i < tom.length; i++)
				tom[i] = tons.get(i).getAsFloat();
			return new CantoRegras(o.get("vale").getAsInt(), o.getAsJsonArray("desafina").asList().stream().mapToDouble(x -> x.getAsDouble() / 100).toArray(), comprido.get("desde").getAsInt(),
					comprido.get("cada").getAsInt(), o.getAsJsonObject("forte").get("primeiro").getAsInt(), o.getAsJsonObject("engracado").get("desafinar").getAsInt(), o.get("rodadas").getAsInt(),
					rivais.get("ouve").getAsDouble(), rivais.getAsJsonArray("jeitos").asList().stream().mapToInt(JsonElement::getAsInt).toArray(),
					new Tempos(t.get("chegam").getAsInt(), t.get("pedido").getAsInt(), t.get("folego").getAsInt(), t.get("desafina").getAsInt(), t.get("palmas").getAsInt(),
							t.get("desiste").getAsInt(), t.get("fim").getAsInt()),
					tom, o.get("fecha").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo canto.json", e);
		}
	}

	/** Até quantos fôlegos cabem numa nota. */
	public int folegos() {
		return desafina.length;
	}

	/** Quanto soma o fôlego de número {@code n} (o primeiro é 1). */
	public int soma(Pedido p, int n) {
		return switch (p) {
			case COMPRIDO -> n >= desde ? cada : vale;
			case FORTE -> n == 1 ? primeiro : vale;
			case ENGRACADO -> vale;
		};
	}

	/** Quanto vale parar agora, com tantos fôlegos dados. */
	public int valor(Pedido p, int n) {
		int v = 0;
		for (int i = 1; i <= n; i++)
			v += soma(p, i);
		return v;
	}

	/** Quanto leva quem desafina. */
	public int furado(Pedido p) {
		return p == Pedido.ENGRACADO ? desafinar : 0;
	}

	/** A chance de desafinar no próximo fôlego de quem já deu {@code n}. */
	public double chance(int n) {
		return desafina[n];
	}

	/** Em que fôlego parar rende mais, em média: até ali, mais um fôlego vale o risco. */
	public int melhor(Pedido p) {
		double daqui = valor(p, folegos());
		int para = folegos();
		for (int n = folegos() - 1; n >= 1; n--) {
			final double segue = (1 - chance(n)) * daqui + chance(n) * furado(p);
			daqui = Math.max(valor(p, n), segue);
			if (valor(p, n) >= segue)
				para = n;
		}
		return para;
	}

	/** Quantos fôlegos o rival número {@code qual} quer dar nesta rodada. */
	public int rival(Pedido p, int qual, Random sorte) {
		final int quer = sorte.nextDouble() < ouve ? melhor(p) + new int[] { -1, 0, 0, 1 }[sorte.nextInt(4)] : jeitos[qual % jeitos.length] + sorte.nextInt(3) - 1;
		return Math.clamp(quer, 1, folegos());
	}

	/** Quantas vezes mais aguda que o primeiro fôlego a voz fica neste (o primeiro é 1). */
	public float sobe(int n) {
		return tom[Math.clamp(n, 1, tom.length) - 1];
	}
}
