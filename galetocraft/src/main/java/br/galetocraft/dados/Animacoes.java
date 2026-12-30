package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.phys.Vec3;

/**
 * Os clipes de animação de cada espécie (resources/galetocraft_dados/animacoes.json, gerado por
 * ferramentas/animacao/mestre/gerar_galetos.py junto com os clipes): nome → duração em ticks, a velocidade de chão
 * em que o pé não patina no andar, no trotar e no correr, e o que o fim da Rinha desenha em volta de quem caiu. O jogo só dispara um
 * clipe que está aqui.
 */
public final class Animacoes {
	/**
	 * @param clipes nome do clipe ("walk", "canto"...) → duração em ticks
	 * @param andar  velocidade (blocos/s) em que o "walk" combina com o chão; 0 = a espécie paira (sem pernas)
	 * @param trotar o mesmo para o "trote", o passo do meio
	 * @param correr o mesmo para a "corrida"
	 * @param estrelas o meio do anel de estrelas em volta da cabeça de quem caiu, em blocos a partir dos pés: x = para a
	 *               esquerda dele, y = para cima, z = para a frente
	 * @param raioEstrelas o raio desse anel, em blocos
	 * @param penas  as cores (RGB) das penas que ele solta quando se sacode
	 * @param danca  o espaço que ele pede para dançar
	 */
	public record Ficha(Map<String, Integer> clipes, double andar, double trotar, double correr, Vec3 estrelas, double raioEstrelas, List<Integer> penas, Danca danca) {
		public boolean tem(String clipe) {
			return clipes.containsKey(clipe);
		}

		/**
		 * Passeia pelo ar por conta própria: o "voo" dela é um laço. O do Alvorante é uma cena (sobe, paira e pousa), então ele
		 * também tem o "esvoacar" de todo mundo e fica no chão.
		 */
		public boolean voa() {
			return tem("voo") && !tem("esvoacar");
		}

		/**
		 * Com que passo ele vai nesta velocidade (blocos/s): 0 = andando, 1 = trotando, 2 = correndo. {@code antes} é o passo de agora:
		 * na divisa ele não fica trocando de um para o outro. Quem não pisa no chão fica sempre em 0.
		 */
		public int passo(double velocidade, int antes) {
			if (this.andar <= 0)
				return 0;
			final double folga = 1.12, meio = Math.sqrt(this.andar * this.trotar) * 1.1, cima = Math.sqrt(this.trotar * this.correr);
			if (velocidade > cima * (antes == 2 ? 1 / folga : folga))
				return 2;
			return velocidade > meio * (antes >= 1 ? 1 / folga : folga) ? 1 : 0;
		}

		/** A velocidade de chão em que este passo não patina. */
		public double natural(int passo) {
			return passo == 0 ? this.andar : passo == 1 ? this.trotar : this.correr;
		}

		/** Duração em ticks (0 se a espécie não tem o clipe). */
		public int ticks(String clipe) {
			return clipes.getOrDefault(clipe, 0);
		}
	}

	/** Quanto o corpo alcança no arrasta-pé, em blocos a partir do meio dele: para a frente, para a frente durante a voltinha (a cauda) e para os lados. */
	public record Danca(double frente, double roda, double lado) {}

	private static final Ficha VAZIA = new Ficha(Map.of(), 0, 0, 0, Vec3.ZERO, 0.4, List.of(0xFFFFFF), new Danca(0.6, 1, 1.2));
	private static final Map<String, Ficha> FICHAS = ler();

	private Animacoes() {}

	/** Os clipes de uma espécie pelo id ("pirococo"); vazio se ela não estiver no arquivo. */
	public static Ficha de(String especie) {
		return FICHAS.getOrDefault(especie, VAZIA);
	}

	private static Map<String, Ficha> ler() {
		final Map<String, Ficha> fichas = new LinkedHashMap<>();
		try (InputStream in = Animacoes.class.getResourceAsStream("/galetocraft_dados/animacoes.json")) {
			if (in == null)
				throw new IllegalStateException("animacoes.json ausente");
			final JsonObject especies = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.getAsJsonObject("especies");
			for (Map.Entry<String, JsonElement> e : especies.entrySet()) {
				final JsonObject o = e.getValue().getAsJsonObject();
				final Map<String, Integer> clipes = new LinkedHashMap<>();
				o.getAsJsonObject("clipes").entrySet().forEach(c -> clipes.put(c.getKey(), c.getValue().getAsInt()));
				final JsonArray estrelas = o.getAsJsonArray("estrelas"), danca = o.getAsJsonArray("danca");
				fichas.put(e.getKey(), new Ficha(Map.copyOf(clipes), numero(o, "andar"), numero(o, "trotar"), numero(o, "correr"),
						new Vec3(estrelas.get(0).getAsDouble(), estrelas.get(1).getAsDouble(), estrelas.get(2).getAsDouble()), estrelas.get(3).getAsDouble(),
						o.getAsJsonArray("penas").asList().stream().map(c -> Integer.parseInt(c.getAsString().substring(1), 16)).toList(),
						new Danca(danca.get(0).getAsDouble(), danca.get(1).getAsDouble(), danca.get(2).getAsDouble())));
			}
			return Map.copyOf(fichas);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo animacoes.json", e);
		}
	}

	private static double numero(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsDouble() : 0;
	}
}
